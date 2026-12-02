import { useEffect, useState } from "react";
import { Link, useParams } from "react-router-dom";
import { ArrowLeft, PiggyBank, Plus, Receipt, TrendingDown, Wallet } from "lucide-react";
import { useAuth } from "../context/useAuth";
import { getApiErrorMessage } from "../services/api";
import { createExpense, getExpenses, settleExpenseShare } from "../services/collaborationService";
import { getTrip, getTripMetadata } from "../services/tripService";
import type { Expense, Trip } from "../types";

export default function Expenses() {
  const { tripId } = useParams();
  const id = Number(tripId);
  const { user } = useAuth();
  const [trip, setTrip] = useState<Trip | null>(null);
  const [expenses, setExpenses] = useState<Expense[]>([]);
  const [loading, setLoading] = useState(true);
  const [saving, setSaving] = useState(false);
  const [settlingId, setSettlingId] = useState<number | null>(null);
  const [title, setTitle] = useState("");
  const [amount, setAmount] = useState("");
  const [category, setCategory] = useState("Food");
  const [date, setDate] = useState(new Date().toISOString().slice(0, 10));
  const [error, setError] = useState("");
  const [message, setMessage] = useState("");

  useEffect(() => {
    let active = true;
    Promise.all([getTrip(id), getExpenses(id)])
      .then(([tripData, expenseData]) => {
        if (!active) return;
        setTrip(tripData);
        setExpenses(expenseData);
      })
      .catch((requestError: unknown) => { if (active) setError(getApiErrorMessage(requestError)); })
      .finally(() => { if (active) setLoading(false); });
    return () => { active = false; };
  }, [id]);

  const totalExpenses = expenses.reduce((total, expense) => total + expense.amount, 0);
  const budget = trip ? getTripMetadata(trip.description || "").budget || 0 : 0;
  const remainingBudget = budget - totalExpenses;

  const handleAdd = async (event: React.FormEvent<HTMLFormElement>) => {
    event.preventDefault();
    setError("");
    setMessage("");
    setSaving(true);
    try {
      const created = await createExpense(id, {
        description: title.trim(),
        amount: Number(amount),
        category,
        expenseDate: date,
        splitType: "EQUAL",
      });
      setExpenses((current) => [created, ...current]);
      setTitle("");
      setAmount("");
      setMessage("Expense recorded and shared with trip members.");
    } catch (requestError: unknown) {
      setError(getApiErrorMessage(requestError));
    } finally {
      setSaving(false);
    }
  };

  const settle = async (expenseId: number) => {
    setError("");
    setSettlingId(expenseId);
    try {
      const updated = await settleExpenseShare(id, expenseId);
      setExpenses((current) => current.map((expense) => expense.id === updated.id ? updated : expense));
    } catch (requestError: unknown) {
      setError(getApiErrorMessage(requestError));
    } finally {
      setSettlingId(null);
    }
  };

  if (loading) return <div className="state-panel min-h-screen" role="status">Loading shared expenses…</div>;
  if (!trip) return <div className="state-panel min-h-screen" role="alert"><p>{error || "Trip not found."}</p><Link to="/dashboard" className="mt-4 inline-block font-semibold text-[#174d42]">Back to Dashboard</Link></div>;

  return (
    <div className="min-h-screen bg-[#f6f8f5] px-5 py-8 md:px-10">
      <main className="mx-auto max-w-6xl">
        <Link to={`/trips/${tripId}`} className="inline-flex items-center gap-2 text-sm font-semibold text-[#174d42]"><ArrowLeft size={17} />Back to Trip Workspace</Link>
        <header className="mt-7"><h1 className="text-3xl font-bold text-[#193b35]">Group Expenses</h1><p className="mt-2 text-gray-500">Shared spending for {trip.name}.</p></header>
        {error && <p role="alert" className="mt-5 rounded-xl bg-red-50 p-4 text-sm text-red-700">{error}</p>}
        {message && <p role="status" className="mt-5 rounded-xl bg-[#e1eee7] p-4 text-sm text-[#174d42]">{message}</p>}
        <section className="mt-8 grid gap-5 md:grid-cols-3">
          <SummaryCard icon={<Wallet size={22} />} title="Group budget" value={budget ? `₹${budget.toLocaleString("en-IN")}` : "Not set"} />
          <SummaryCard icon={<TrendingDown size={22} />} title="Total expenses" value={`₹${totalExpenses.toLocaleString("en-IN")}`} />
          <SummaryCard icon={<PiggyBank size={22} />} title="Remaining budget" value={budget ? `₹${remainingBudget.toLocaleString("en-IN")}` : "Not available"} warning={remainingBudget < 0} />
        </section>
        {budget > 0 && <section className="mt-6 rounded-2xl border border-[#e8ece7] bg-white p-6"><div className="flex justify-between gap-3"><div><h2 className="font-bold text-[#193b35]">Budget usage</h2><p className="mt-1 text-sm text-gray-500">{Math.round((totalExpenses / budget) * 100)}% of group budget recorded</p></div><Receipt className="text-[#75a995]" /></div><div className="mt-4 h-3 overflow-hidden rounded-full bg-gray-100"><div className={`h-full rounded-full ${remainingBudget < 0 ? "bg-red-500" : "bg-[#174d42]"}`} style={{ width: `${Math.min(totalExpenses / budget * 100, 100)}%` }} /></div></section>}
        <section className="mt-7 rounded-2xl border border-[#e8ece7] bg-white p-6">
          <h2 className="text-xl font-bold text-[#193b35]">Add a shared expense</h2>
          <form onSubmit={handleAdd} className="mt-5 space-y-4">
            <div className="grid gap-4 sm:grid-cols-2">
              <Field label="Expense description"><input required maxLength={300} value={title} onChange={(event) => setTitle(event.target.value)} placeholder="e.g. Hotel booking" className="form-input" /></Field>
              <Field label="Amount (₹)"><input required type="number" min="0.01" step="0.01" value={amount} onChange={(event) => setAmount(event.target.value)} className="form-input" /></Field>
              <Field label="Category"><select value={category} onChange={(event) => setCategory(event.target.value)} className="form-input">{["Food", "Transport", "Accommodation", "Activities", "Shopping", "Other"].map((item) => <option key={item}>{item}</option>)}</select></Field>
              <Field label="Expense date"><input required type="date" value={date} onChange={(event) => setDate(event.target.value)} className="form-input" /></Field>
            </div>
            <p className="text-xs text-gray-500">New expenses are split equally across trip members. Split changes are not currently supported by the API.</p>
            <button type="submit" disabled={saving} className="inline-flex items-center gap-2 rounded-xl bg-[#174d42] px-6 py-3 text-sm font-semibold text-white disabled:opacity-60"><Plus size={18} />{saving ? "Recording…" : "Add expense"}</button>
          </form>
        </section>
        <section className="mt-7 pb-12">
          <h2 className="text-xl font-bold text-[#193b35]">Shared expense history</h2>
          <div className="mt-5 overflow-hidden rounded-2xl border border-[#e8ece7] bg-white">
            {expenses.length === 0 ? <div className="state-panel border-0 shadow-none"><Receipt size={32} className="mx-auto text-[#75a995]" /><h3 className="mt-4 font-bold text-[#193b35]">No expenses yet</h3><p className="mt-2 text-sm text-gray-500">The first shared expense will appear here.</p></div> : (
              <div className="divide-y divide-gray-100">{expenses.map((expense) => {
                const mySplit = expense.splits.find((split) => split.userId === user?.id);
                return <article key={expense.id} className="flex flex-wrap items-center justify-between gap-4 p-5">
                  <div><h3 className="font-semibold text-[#193b35]">{expense.description}</h3><p className="mt-1 text-sm text-gray-500">{expense.category || "Other"} · Paid by {expense.paidByName}{expense.expenseDate ? ` · ${expense.expenseDate}` : ""}</p><p className="mt-1 text-xs text-gray-400">{expense.splitType === "EQUAL" ? "Split equally" : "Custom split"}{mySplit ? ` · Your share ₹${mySplit.shareAmount.toLocaleString("en-IN")}` : ""}</p></div>
                  <div className="flex items-center gap-4"><span className="font-bold text-[#174d42]">₹{expense.amount.toLocaleString("en-IN")}</span>{mySplit && !mySplit.isSettled && <button type="button" disabled={settlingId !== null} onClick={() => settle(expense.id)} className="rounded-lg border border-[#174d42] px-3 py-2 text-xs font-semibold text-[#174d42] disabled:opacity-50">{settlingId === expense.id ? "Saving…" : "Settle my share"}</button>}{mySplit?.isSettled && <span className="text-xs font-semibold text-emerald-700">Settled</span>}</div>
                </article>;
              })}</div>
            )}
          </div>
        </section>
      </main>
    </div>
  );
}

function Field({ label, children }: { label: string; children: React.ReactNode }) {
  return <label className="block"><span className="mb-2 block text-sm font-medium text-gray-700">{label}</span>{children}</label>;
}

function SummaryCard({ icon, title, value, warning = false }: { icon: React.ReactNode; title: string; value: string; warning?: boolean }) {
  return <div className="rounded-2xl border border-[#e8ece7] bg-white p-6 shadow-sm"><div className="flex h-11 w-11 items-center justify-center rounded-xl bg-[#e1eee7] text-[#174d42]">{icon}</div><p className="mt-4 text-sm text-gray-500">{title}</p><h3 className={`mt-1 text-2xl font-bold ${warning ? "text-red-600" : "text-[#193b35]"}`}>{value}</h3></div>;
}
