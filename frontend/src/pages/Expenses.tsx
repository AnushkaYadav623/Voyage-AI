
import { useEffect, useState } from "react";
import { Link, useParams } from "react-router-dom";
import {
  ArrowLeft,
  Wallet,
  Plus,
  Trash2,
  Receipt,
  TrendingDown,
  PiggyBank,
} from "lucide-react";
import { getTripById } from "../services/api";
import type { Trip } from "../types";

interface Expense {
  id: number;
  title: string;
  amount: number;
  category: string;
  date: string;
}

export default function Expenses() {
  const { tripId } = useParams();

  const [trip, setTrip] = useState<Trip | null>(null);
  const [expenses, setExpenses] = useState<Expense[]>([]);
  const [title, setTitle] = useState("");
  const [amount, setAmount] = useState("");
  const [category, setCategory] = useState("Food");
  const [date, setDate] = useState(
    new Date().toISOString().split("T")[0]
  );
  const [error, setError] = useState("");
  const [loadedTripId, setLoadedTripId] = useState<string | null>(null);
  const [tripLoadError, setTripLoadError] = useState("");

  const storageKey = `voyageExpenses_${tripId}`;

  useEffect(() => {
    if (!tripId) return;

    getTripById(tripId)
      .then((tripDetails) => {
        setTrip(tripDetails);
        const savedExpenses = JSON.parse(
          localStorage.getItem(`voyageExpenses_${tripId}`) || "[]"
        );
        setExpenses(savedExpenses);
      })
      .catch(() => {
        setTrip(null);
        setTripLoadError("Unable to load trip details.");
      })
      .finally(() => setLoadedTripId(tripId));
  }, [tripId]);

  const totalExpenses = expenses.reduce(
    (total, expense) => total + expense.amount,
    0
  );

  const budget = trip?.budget ?? 0;
  const remainingBudget = budget - totalExpenses;

  const handleAddExpense = (e: React.FormEvent<HTMLFormElement>) => {
    e.preventDefault();
    setError("");

    const numericAmount = Number(amount);

    if (!title.trim() || !date || !Number.isFinite(numericAmount) || numericAmount <= 0) {
      setError("Please enter valid expense details.");
      return;
    }

    const newExpense: Expense = {
      id: Date.now(),
      title: title.trim(),
      amount: numericAmount,
      category,
      date,
    };

    const updatedExpenses = [...expenses, newExpense];

    setExpenses(updatedExpenses);
    localStorage.setItem(storageKey, JSON.stringify(updatedExpenses));

    setTitle("");
    setAmount("");
    setCategory("Food");
    setDate(new Date().toISOString().split("T")[0]);
  };

  const handleDeleteExpense = (id: number) => {
    const updatedExpenses = expenses.filter(
      (expense) => expense.id !== id
    );

    setExpenses(updatedExpenses);
    localStorage.setItem(storageKey, JSON.stringify(updatedExpenses));
  };

  if (!tripId) {
    return (
      <div className="flex min-h-screen items-center justify-center bg-[#f6f8f5]">
        <p className="text-gray-500">Trip ID is missing.</p>
      </div>
    );
  }

  if (loadedTripId !== tripId) {
    return (
      <div className="flex min-h-screen items-center justify-center bg-[#f6f8f5]">
        <p className="text-gray-500">Loading trip details...</p>
      </div>
    );
  }

  if (!trip) {
    return (
      <div className="flex min-h-screen items-center justify-center bg-[#f6f8f5]">
        <div className="text-center">
          <h2 className="text-xl font-bold text-[#193b35]">
            {tripLoadError ? "Unable to load trip" : "Trip not found"}
          </h2>
          {tripLoadError && <p className="mt-2 text-sm text-red-600">{tripLoadError}</p>}
          <Link to="/dashboard" className="mt-4 inline-block text-[#174d42]">
            Back to Dashboard
          </Link>
        </div>
      </div>
    );
  }

  return (
    <div className="min-h-screen bg-[#f6f8f5] px-5 py-8 md:px-10">
      <main className="mx-auto max-w-6xl">
        <Link
          to={`/trips/${tripId}`}
          className="inline-flex items-center gap-2 text-sm font-semibold text-[#174d42]"
        >
          <ArrowLeft size={17} />
          Back to Trip Workspace
        </Link>

        <div className="mt-7">
          <h1 className="text-3xl font-bold text-[#193b35]">
            Group Expenses
          </h1>
          <p className="mt-2 text-gray-500">
            Track your group's spending for {trip.name}.
          </p>
        </div>

        {/* Budget overview */}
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

        {/* Budget progress */}
        <section className="mt-7 rounded-2xl border border-[#e8ece7] bg-white p-6">
          <div className="flex items-center justify-between gap-3">
            <div>
              <h2 className="font-bold text-[#193b35]">
                Budget Usage
              </h2>
              <p className="mt-1 text-sm text-gray-500">
                {budget > 0
                  ? `${Math.round((totalExpenses / budget) * 100)}% of your budget used`
                  : "No budget available"}
              </p>
            </div>
            <Receipt className="text-[#75a995]" size={25} />
          </div>

          <div className="mt-5 h-3 overflow-hidden rounded-full bg-[#e8ece7]">
            <div
              className={`h-full rounded-full transition-all ${
                remainingBudget < 0 ? "bg-red-500" : "bg-[#174d42]"
              }`}
              style={{
                width: `${budget > 0 ? Math.min((totalExpenses / budget) * 100, 100) : 0}%`,
              }}
            />
          </div>
        </section>

        {/* Add expense */}
        <section className="mt-7 rounded-2xl border border-[#e8ece7] bg-white p-6">
          <h2 className="text-xl font-bold text-[#193b35]">
            Add New Expense
          </h2>

          <form onSubmit={handleAddExpense} className="mt-5 space-y-4">
            <div className="grid gap-4 sm:grid-cols-2">
              <div>
                <label className="mb-2 block text-sm font-medium text-gray-700">
                  Expense Title
                </label>
                <input
                  value={title}
                  onChange={(e) => setTitle(e.target.value)}
                  placeholder="e.g. Hotel booking"
                  className="form-input"
                  required
                />
              </div>

              <div>
                <label className="mb-2 block text-sm font-medium text-gray-700">
                  Amount (₹)
                </label>
                <input
                  type="number"
                  min="1"
                  step="0.01"
                  value={amount}
                  onChange={(e) => setAmount(e.target.value)}
                  placeholder="Enter amount"
                  className="form-input"
                  required
                />
              </div>

              <div>
                <label className="mb-2 block text-sm font-medium text-gray-700">
                  Category
                </label>
                <select
                  value={category}
                  onChange={(e) => setCategory(e.target.value)}
                  className="form-input"
                >
                  <option>Food</option>
                  <option>Transport</option>
                  <option>Accommodation</option>
                  <option>Activities</option>
                  <option>Shopping</option>
                  <option>Other</option>
                </select>
              </div>

              <div>
                <label className="mb-2 block text-sm font-medium text-gray-700">
                  Expense Date
                </label>
                <input
                  type="date"
                  value={date}
                  onChange={(e) => setDate(e.target.value)}
                  className="form-input"
                  required
                />
              </div>
            </div>

            {error && (
              <p className="rounded-lg bg-red-50 p-3 text-sm text-red-600">
                {error}
              </p>
            )}

            <button
              type="submit"
              className="inline-flex items-center gap-2 rounded-xl bg-[#174d42] px-6 py-3 text-sm font-semibold !text-white hover:bg-[#10372f]"
            >
              <Plus size={18} />
              Add Expense
            </button>
          </form>
        </section>

        {/* Expense history */}
        <section className="mt-7 pb-12">
          <h2 className="text-xl font-bold text-[#193b35]">
            Expense History
          </h2>

          <div className="mt-5 overflow-hidden rounded-2xl border border-[#e8ece7] bg-white">
            {expenses.length === 0 ? (
              <div className="p-10 text-center">
                <Receipt size={35} className="mx-auto text-[#75a995]" />
                <h3 className="mt-4 font-bold text-[#193b35]">
                  No expenses yet
                </h3>
                <p className="mt-2 text-sm text-gray-500">
                  Add your first expense to start tracking your budget.
                </p>
              </div>
            ) : (
              <div className="divide-y divide-gray-100">
                {expenses
                  .slice()
                  .sort((a, b) => b.date.localeCompare(a.date))
                  .map((expense) => (
                    <div
                      key={expense.id}
                      className="flex flex-wrap items-center justify-between gap-4 p-5"
                    >
                      <div>
                        <h3 className="font-semibold text-[#193b35]">
                          {expense.title}
                        </h3>
                        <p className="mt-1 text-sm text-gray-500">
                          {expense.category} · {expense.date}
                        </p>
                      </div>

                      <div className="flex items-center gap-4">
                        <span className="font-bold text-[#174d42]">
                          ₹{expense.amount.toLocaleString("en-IN")}
                        </span>

                        <button
                          type="button"
                          onClick={() => handleDeleteExpense(expense.id)}
                          aria-label={`Delete ${expense.title}`}
                          className="rounded-lg p-2 text-red-500 hover:bg-red-50"
                        >
                          <Trash2 size={18} />
                        </button>
                      </div>
                    </div>
                  ))}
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
      <h3 className={`mt-1 text-2xl font-bold ${warning ? "text-red-600" : "text-[#193b35]"}`}>
        {value}
      </h3>
    </div>
  );
}
