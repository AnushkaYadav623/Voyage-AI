import { useState } from "react";
import { Link, useNavigate } from "react-router-dom";
import { ArrowLeft, CalendarDays, MapPin, Sparkles, Wallet, Users } from "lucide-react";
import { createTrip, describeTripMetadata } from "../services/tripService";
import { getApiErrorMessage } from "../services/api";

export default function CreateTrip() {
  const navigate = useNavigate();
  const [name, setName] = useState("");
  const [destination, setDestination] = useState("");
  const [startDate, setStartDate] = useState("");
  const [endDate, setEndDate] = useState("");
  const [budget, setBudget] = useState("");
  const [travelers, setTravelers] = useState("2");
  const [interests, setInterests] = useState<string[]>([]);
  const [error, setError] = useState("");
  const [saving, setSaving] = useState(false);

  const toggleInterest = (interest: string) => {
    setInterests((current) => current.includes(interest)
      ? current.filter((item) => item !== interest)
      : [...current, interest]);
  };

  const handleSubmit = async (event: React.FormEvent<HTMLFormElement>) => {
    event.preventDefault();
    setError("");
    if (endDate < startDate) {
      setError("Return date must be on or after the departure date.");
      return;
    }
    if (Number(budget) <= 0 || Number(travelers) <= 0) {
      setError("Budget and number of travelers must be greater than zero.");
      return;
    }

    setSaving(true);
    try {
      const trip = await createTrip({
        name: name.trim(),
        description: describeTripMetadata({
          destination: destination.trim(),
          budget: Number(budget),
          travelers: Number(travelers),
          interests,
        }),
        startDate,
        endDate,
      });
      navigate(`/trips/${trip.id}`);
    } catch (requestError: unknown) {
      setError(getApiErrorMessage(requestError));
    } finally {
      setSaving(false);
    }
  };

  return (
    <div className="min-h-screen bg-[#f6f8f5] px-5 py-8 md:px-10">
      <div className="mx-auto max-w-4xl">
        <Link to="/dashboard" className="inline-flex items-center gap-2 text-sm font-semibold text-[#174d42]"><ArrowLeft size={17} />Back to Dashboard</Link>
        <header className="mt-7 rounded-[28px] bg-[#174d42] p-7 text-white shadow-lg md:p-10">
          <Sparkles size={25} />
          <p className="mt-4 text-sm font-medium text-emerald-100">LET'S PLAN SOMETHING AMAZING</p>
          <h1 className="mt-3 text-3xl font-bold md:text-4xl">Create your next adventure</h1>
          <p className="mt-3 max-w-xl text-sm leading-6 text-emerald-100">Start a shared trip workspace. Your trip details will be saved to Voyage AI.</p>
        </header>

        <form onSubmit={handleSubmit} className="mt-8 space-y-8 rounded-3xl border border-[#e8ece7] bg-white p-6 shadow-sm md:p-9">
          <section>
            <h2 className="text-xl font-bold text-[#193b35]">Trip Information</h2>
            <div className="mt-5 grid gap-5 md:grid-cols-2">
              <Field label="Trip name"><input required maxLength={200} value={name} onChange={(event) => setName(event.target.value)} placeholder="e.g. Summer in Goa" className="form-input" /></Field>
              <Field label="Destination"><div className="relative"><MapPin className="absolute left-3 top-3.5 text-gray-400" size={18} /><input required value={destination} onChange={(event) => setDestination(event.target.value)} placeholder="e.g. Goa, India" className="form-input pl-10" /></div></Field>
            </div>
          </section>
          <section>
            <h2 className="flex items-center gap-2 text-xl font-bold text-[#193b35]"><CalendarDays size={21} />Travel Dates</h2>
            <div className="mt-5 grid gap-5 md:grid-cols-2">
              <Field label="Departure date"><input required type="date" value={startDate} onChange={(event) => setStartDate(event.target.value)} className="form-input" /></Field>
              <Field label="Return date"><input required type="date" min={startDate} value={endDate} onChange={(event) => setEndDate(event.target.value)} className="form-input" /></Field>
            </div>
          </section>
          <section>
            <h2 className="text-xl font-bold text-[#193b35]">Budget & Group</h2>
            <div className="mt-5 grid gap-5 md:grid-cols-2">
              <Field label="Total group budget (₹)"><div className="relative"><Wallet className="absolute left-3 top-3.5 text-gray-400" size={18} /><input required type="number" min="1" value={budget} onChange={(event) => setBudget(event.target.value)} className="form-input pl-10" /></div></Field>
              <Field label="Expected travelers"><div className="relative"><Users className="absolute left-3 top-3.5 text-gray-400" size={18} /><input required type="number" min="1" value={travelers} onChange={(event) => setTravelers(event.target.value)} className="form-input pl-10" /></div></Field>
            </div>
            <p className="mt-2 text-xs text-gray-500">Budget and planning details are stored in the trip description; live member count comes from the backend.</p>
          </section>
          <section>
            <h2 className="text-xl font-bold text-[#193b35]">Travel interests</h2>
            <div className="mt-4 flex flex-wrap gap-2">
              {["Adventure", "Food", "Sightseeing", "Nature", "Shopping", "Nightlife", "Relaxation", "Culture"].map((item) => (
                <button key={item} type="button" aria-pressed={interests.includes(item)} onClick={() => toggleInterest(item)} className={`rounded-full border px-4 py-2 text-sm transition ${interests.includes(item) ? "border-[#174d42] bg-[#e1eee7] font-semibold text-[#174d42]" : "border-gray-200 text-gray-600 hover:border-[#75a995]"}`}>{item}</button>
              ))}
            </div>
          </section>
          {error && <p role="alert" className="rounded-xl bg-red-50 p-3 text-sm text-red-700">{error}</p>}
          <div className="flex justify-end border-t border-gray-100 pt-6">
            <button type="submit" disabled={saving} className="rounded-xl bg-[#174d42] px-6 py-3 font-semibold text-white transition hover:bg-[#10372f] disabled:opacity-60">
              {saving ? "Creating trip…" : "Create Trip"}
            </button>
          </div>
        </form>
      </div>
    </div>
  );
}

function Field({ label, children }: { label: string; children: React.ReactNode }) {
  return <label className="block"><span className="mb-2 block text-sm font-semibold text-[#193b35]">{label}</span>{children}</label>;
}
