import { useEffect, useState, type FormEvent } from "react";
import { Link, useParams } from "react-router-dom";
import {
  ArrowLeft,
  PiggyBank,
  Plus,
  Receipt,
  Trash2,
  TrendingDown,
  Wallet,
} from "lucide-react";
import api, { getTripById } from "../services/api";
import { useTripSyncListener } from "../hooks/useTripSocket";
import type { ExpenseOverview, Trip, TripMemberRecord } from "../types";

interface ApiResponse<T> {
  data: T;
}

export default function Expenses({ embedded = false }: { embedded?: boolean }) {
  const { tripId } = useParams();
  const [trip, setTrip] = useState<Trip | null>(null);
  const [overview, setOverview] = useState<ExpenseOverview | null>(null);
  const [members, setMembers] = useState<TripMemberRecord[]>([]);
  const [selectedMembers, setSelectedMembers] = useState<number[]>([]);
  const [title, setTitle] = useState("");
  const [amount, setAmount] = useState("");
  const [category, setCategory] = useState("Food");
  const [date, setDate] = useState(new Date().toISOString().slice(0, 10));
  const [error, setError] = useState("");
  const [loading, setLoading] = useState(true);
  const [saving, setSaving] = useState(false);

  useEffect(() => {
    if (!tripId) return;
    let cancelled = false;

    Promise.all([
      getTripById(tripId),
      api.get<ApiResponse<ExpenseOverview>>(`/trips/${tripId}/expenses`),
      api.get<ApiResponse<TripMemberRecord[]>>(`/trips/${tripId}/members`),
    ])
      .then(([tripResponse, expenseResponse, membersResponse]) => {
        if (cancelled) return;
        setTrip(tripResponse);
        setOverview(expenseResponse.data.data);
        setMembers(membersResponse.data.data);
        setSelectedMembers(membersResponse.data.data.map((member) => member.userId));
      })
      .catch(() => {
        if (!cancelled) setError("Unable to load trip expenses and members.");
      })
      .finally(() => {
        if (!cancelled) setLoading(false);
      });

    return () => {
      cancelled = true;
    };
  }, [tripId]);

  useTripSyncListener(tripId, (event) => {
    if (event.eventType !== "POLL_UPDATED" || !tripId) return;
    Promise.all([
      getTripById(tripId),
      api.get<ApiResponse<ExpenseOverview>>(`/trips/${tripId}/expenses`),
    ])
      .then(([tripResponse, expenseResponse]) => {
        setTrip(tripResponse);
        setOverview(expenseResponse.data.data);
      })
      .catch(() => setError("Unable to refresh the expense overview."));
  });

  const handleAddExpense = async (event: FormEvent<HTMLFormElement>) => {
    event.preventDefault();
    if (!tripId) return;
    setError("");

    const numericAmount = Number(amount);
    if (!title.trim() || !Number.isFinite(numericAmount) || numericAmount <= 0 || selectedMembers.length === 0) {
      setError("Enter a valid expense and select at least one member to split it with.");
      return;
    }

    setSaving(true);
    try {
      const response = await api.post<ApiResponse<ExpenseOverview>>(
        `/trips/${tripId}/expenses`,
        {
          description: title.trim(),
          amount: numericAmount,
          category,
          expenseDate: date || null,
          participantUserIds: selectedMembers,
        },
      );
      setOverview(response.data.data);
      setTitle("");
      setAmount("");
      setCategory("Food");
      setDate(new Date().toISOString().slice(0, 10));
    } catch {
      setError("Unable to add the expense. Please try again.");
    } finally {
      setSaving(false);
    }
  };

  const handleDeleteExpense = async (expenseId: number) => {
    if (!tripId) return;
    setError("");
    try {
      const response = await api.delete<ApiResponse<ExpenseOverview>>(
        `/trips/${tripId}/expenses/${expenseId}`,
      );
      setOverview(response.data.data);
    } catch {
      setError("Unable to delete this expense. You may not have permission.");
    }
  };

  const toggleMember = (userId: number) => {
    setSelectedMembers((current) =>
      current.includes(userId)
        ? current.filter((id) => id !== userId)
        : [...current, userId],
    );
  };

  if (!tripId) {
    return <PageMessage message="Trip ID is missing." />;
  }

  if (loading) {
    return <PageMessage message="Loading trip expenses..." />;
  }

  if (!trip) {
    return (
      <PageMessage
        message={error || "Trip not found."}
        backLink="/dashboard"
      />
    );
  }

  const totalExpenses = overview?.totalExpenses ?? 0;
  const budget = trip.budget ?? 0;
  const remainingBudget = budget - totalExpenses;

  return (
    <div className={embedded ? "" : "min-h-screen bg-[#f6f8f5] px-5 py-8 md:px-10"}>
      <main className={embedded ? "w-full" : "mx-auto max-w-6xl"}>
        {!embedded && (
          <Link
            to={`/trips/${tripId}`}
            className="inline-flex items-center gap-2 text-sm font-semibold text-[#174d42]"
          >
            <ArrowLeft size={17} />
            Back to Trip Workspace
          </Link>
        )}

        <header className={embedded ? "" : "mt-7"}>
          <h1 className="text-3xl font-bold text-[#193b35]">Group Expenses</h1>
          <p className="mt-2 text-gray-500">Track and settle spending for {trip.name}.</p>
        </header>

        <section className="mt-8 grid gap-5 md:grid-cols-3">
          <SummaryCard
            icon={<Wallet size={22} />}
            title="Total Budget"
            value={`₹${budget.toLocaleString("en-IN")}`}
          />
          <SummaryCard
            icon={<TrendingDown size={22} />}
            title="Total Expenses"
            value={`₹${totalExpenses.toLocaleString("en-IN")}`}
          />
          <SummaryCard
            icon={<PiggyBank size={22} />}
            title="Remaining Budget"
            value={`₹${remainingBudget.toLocaleString("en-IN")}`}
            warning={remainingBudget < 0}
          />
        </section>

        <section className="mt-7 rounded-2xl border border-[#e8ece7] bg-white p-6">
          <div className="flex items-center justify-between gap-3">
            <div>
              <h2 className="font-bold text-[#193b35]">Budget Usage</h2>
              <p className="mt-1 text-sm text-gray-500">
                {budget > 0
                  ? `${Math.round((totalExpenses / budget) * 100)}% of the trip budget used`
                  : "No budget available"}
              </p>
            </div>
            <Receipt className="text-[#75a995]" size={25} />
          </div>
          <div className="mt-5 h-3 overflow-hidden rounded-full bg-[#e8ece7]">
            <div
              className={`h-full rounded-full transition-all ${remainingBudget < 0 ? "bg-red-500" : "bg-[#174d42]"}`}
              style={{ width: `${budget > 0 ? Math.min((totalExpenses / budget) * 100, 100) : 0}%` }}
            />
          </div>
        </section>

        {error && (
          <p role="alert" className="mt-6 rounded-lg bg-red-50 p-3 text-sm text-red-700">
            {error}
          </p>
        )}

        <section className="mt-7 rounded-2xl border border-[#e8ece7] bg-white p-6">
          <h2 className="text-xl font-bold text-[#193b35]">Add Expense</h2>
          <form onSubmit={handleAddExpense} className="mt-5 space-y-5">
            <div className="grid gap-4 sm:grid-cols-2">
              <label className="text-sm font-medium text-gray-700">
                Expense title
                <input
                  value={title}
                  onChange={(event) => setTitle(event.target.value)}
                  placeholder="e.g. Hotel booking"
                  className="form-input mt-2"
                  required
                />
              </label>
              <label className="text-sm font-medium text-gray-700">
                Amount (₹)
                <input
                  type="number"
                  min="0.01"
                  step="0.01"
                  value={amount}
                  onChange={(event) => setAmount(event.target.value)}
                  placeholder="Enter amount"
                  className="form-input mt-2"
                  required
                />
              </label>
              <label className="text-sm font-medium text-gray-700">
                Category
                <select
                  value={category}
                  onChange={(event) => setCategory(event.target.value)}
                  className="form-input mt-2"
                >
                  {["Food", "Transport", "Accommodation", "Activities", "Shopping", "Other"].map((option) => (
                    <option key={option}>{option}</option>
                  ))}
                </select>
              </label>
              <label className="text-sm font-medium text-gray-700">
                Expense date
                <input
                  type="date"
                  value={date}
                  onChange={(event) => setDate(event.target.value)}
                  className="form-input mt-2"
                />
              </label>
            </div>

            <fieldset>
              <legend className="mb-2 text-sm font-semibold text-[#193b35]">Split between</legend>
              <div className="flex flex-wrap gap-3">
                {members.map((member) => (
                  <label
                    key={member.userId}
                    className="flex cursor-pointer items-center gap-2 rounded-lg border border-[#e8ece7] px-3 py-2 text-sm text-gray-700"
                  >
                    <input
                      type="checkbox"
                      checked={selectedMembers.includes(member.userId)}
                      onChange={() => toggleMember(member.userId)}
                      className="accent-[#174d42]"
                    />
                    {member.userName}
                  </label>
                ))}
              </div>
              {members.length === 0 && <p className="text-sm text-gray-500">No trip members found.</p>}
            </fieldset>

            <button
              type="submit"
              disabled={saving || members.length === 0}
              className="inline-flex items-center gap-2 rounded-xl bg-[#174d42] px-6 py-3 text-sm font-semibold !text-white hover:bg-[#10372f] disabled:opacity-60"
            >
              <Plus size={18} />
              {saving ? "Adding..." : "Add Expense"}
            </button>
          </form>
        </section>

        <section className="mt-7 rounded-2xl border border-[#e8ece7] bg-white p-6">
          <h2 className="text-xl font-bold text-[#193b35]">Smart Settlement Plan</h2>
          <p className="mt-1 text-sm text-gray-500">Minimum transfers to settle everyone's net balance.</p>
          {overview?.settlements.length ? (
            <div className="mt-4 divide-y divide-gray-100">
              {overview.settlements.map((settlement, index) => (
                <div key={`${settlement.fromUserId}-${settlement.toUserId}-${index}`} className="flex flex-wrap justify-between gap-2 py-3 text-sm">
                  <span className="font-medium text-[#193b35]">
                    {settlement.fromMember} pays {settlement.toMember}
                  </span>
                  <span className="font-bold text-[#174d42]">
                    ₹{settlement.amount.toLocaleString("en-IN")}
                  </span>
                </div>
              ))}
            </div>
          ) : (
            <p className="mt-4 rounded-xl bg-[#f6f8f5] p-4 text-sm text-gray-600">
              No transfers needed. The group is settled up.
            </p>
          )}
          {!!overview?.memberBalances.length && (
            <div className="mt-5 grid gap-3 sm:grid-cols-2 lg:grid-cols-3">
              {overview.memberBalances.map((balance) => (
                <div key={balance.userId} className="rounded-xl bg-[#f6f8f5] p-4">
                  <p className="font-semibold text-[#193b35]">{balance.userName}</p>
                  <p className="mt-1 text-xs text-gray-500">
                    Paid ₹{balance.totalPaid.toLocaleString("en-IN")} · Owes ₹{balance.totalOwed.toLocaleString("en-IN")}
                  </p>
                  <p className={`mt-2 text-sm font-bold ${balance.netBalance >= 0 ? "text-[#174d42]" : "text-red-600"}`}>
                    Net {balance.netBalance >= 0 ? "+" : ""}₹{balance.netBalance.toLocaleString("en-IN")}
                  </p>
                </div>
              ))}
            </div>
          )}
        </section>

        <section className="mt-7 pb-12">
          <h2 className="text-xl font-bold text-[#193b35]">Expense History</h2>
          <div className="mt-5 overflow-hidden rounded-2xl border border-[#e8ece7] bg-white">
            {overview?.expenses.length ? (
              <div className="divide-y divide-gray-100">
                {[...overview.expenses]
                  .sort((a, b) => (b.expenseDate ?? "").localeCompare(a.expenseDate ?? ""))
                  .map((expense) => (
                    <div key={expense.id} className="flex flex-wrap items-center justify-between gap-4 p-5">
                      <div>
                        <h3 className="font-semibold text-[#193b35]">{expense.description}</h3>
                        <p className="mt-1 text-sm text-gray-500">
                          {expense.category} · {expense.expenseDate ?? "Date not set"} · paid by {expense.paidByName}
                        </p>
                        <p className="mt-1 text-xs text-gray-400">
                          Split with {expense.splits.map((split) => split.userName).join(", ")}
                        </p>
                      </div>
                      <div className="flex items-center gap-4">
                        <span className="font-bold text-[#174d42]">₹{expense.amount.toLocaleString("en-IN")}</span>
                        <button
                          type="button"
                          onClick={() => void handleDeleteExpense(expense.id)}
                          aria-label={`Delete ${expense.description}`}
                          className="rounded-lg p-2 text-red-500 hover:bg-red-50"
                        >
                          <Trash2 size={18} />
                        </button>
                      </div>
                    </div>
                  ))}
              </div>
            ) : (
              <div className="p-10 text-center">
                <Receipt size={35} className="mx-auto text-[#75a995]" />
                <h3 className="mt-4 font-bold text-[#193b35]">No expenses yet</h3>
                <p className="mt-2 text-sm text-gray-500">Add the first expense to start tracking the group budget.</p>
              </div>
            )}
          </div>
        </section>
      </main>
    </div>
  );
}

function SummaryCard({
  icon,
  title,
  value,
  warning = false,
}: {
  icon: React.ReactNode;
  title: string;
  value: string;
  warning?: boolean;
}) {
  return (
    <div className="rounded-2xl border border-[#e8ece7] bg-white p-6 shadow-sm">
      <div className="flex h-11 w-11 items-center justify-center rounded-xl bg-[#e1eee7] text-[#174d42]">
        {icon}
      </div>
      <p className="mt-4 text-sm text-gray-500">{title}</p>
      <h3 className={`mt-1 text-2xl font-bold ${warning ? "text-red-600" : "text-[#193b35]"}`}>{value}</h3>
    </div>
  );
}

function PageMessage({ message, backLink }: { message: string; backLink?: string }) {
  return (
    <div className="flex min-h-screen items-center justify-center bg-[#f6f8f5]">
      <div className="text-center">
        <p className="text-gray-600">{message}</p>
        {backLink && <Link to={backLink} className="mt-4 inline-block text-[#174d42]">Back to Dashboard</Link>}
      </div>
    </div>
  );
}
