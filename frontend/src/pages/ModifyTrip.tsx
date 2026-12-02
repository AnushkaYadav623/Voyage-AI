import { useEffect, useState } from "react";
import { Link, useNavigate, useParams } from "react-router-dom";
import { ArrowLeft, Save } from "lucide-react";
import { getApiErrorMessage } from "../services/api";
import { describeTripMetadata, getTrip, getTripMetadata, updateTrip } from "../services/tripService";

const interestOptions = ["Adventure", "Food", "Sightseeing", "Relaxation", "Nature", "Shopping", "Nightlife", "Culture"];

interface TripForm {
  name: string;
  destination: string;
  startDate: string;
  endDate: string;
  budget: string;
  travelers: string;
  interests: string[];
}

export default function ModifyTrip() {
  const { tripId } = useParams();
  const id = Number(tripId);
  const navigate = useNavigate();
  const [trip, setTrip] = useState<TripForm | null>(null);
  const [loading, setLoading] = useState(true);
  const [saving, setSaving] = useState(false);
  const [error, setError] = useState("");
  const [message, setMessage] = useState("");

  useEffect(() => {
    let active = true;
    getTrip(id)
      .then((data) => {
        if (!active) return;
        const metadata = getTripMetadata(data.description || "");
        setTrip({
          name: data.name,
          destination: metadata.destination,
          startDate: data.startDate,
          endDate: data.endDate,
          budget: metadata.budget == null ? "" : String(metadata.budget),
          travelers: metadata.travelers == null ? "" : String(metadata.travelers),
          interests: metadata.interests,
        });
      })
      .catch((requestError: unknown) => { if (active) setError(getApiErrorMessage(requestError)); })
      .finally(() => { if (active) setLoading(false); });
    return () => { active = false; };
  }, [id]);

  const updateField = (field: keyof TripForm, value: string | string[]) => {
    setTrip((current) => current ? { ...current, [field]: value } : current);
  };

  const toggleInterest = (interest: string) => {
    if (!trip) return;
    updateField("interests", trip.interests.includes(interest)
      ? trip.interests.filter((item) => item !== interest)
      : [...trip.interests, interest]);
  };

  const handleSubmit = async (event: React.FormEvent<HTMLFormElement>) => {
    event.preventDefault();
    if (!trip) return;
    setError("");
    setMessage("");
    if (!trip.name.trim() || !trip.destination.trim() || !trip.startDate || !trip.endDate || trip.endDate < trip.startDate) {
      setError("Enter a trip name, destination, and valid travel dates.");
      return;
    }
    if (trip.budget && Number(trip.budget) <= 0) {
      setError("Budget must be greater than zero.");
      return;
    }
    setSaving(true);
    try {
      await updateTrip(id, {
        name: trip.name.trim(),
        description: describeTripMetadata({
          destination: trip.destination.trim(),
          budget: trip.budget ? Number(trip.budget) : null,
          travelers: trip.travelers ? Number(trip.travelers) : null,
          interests: trip.interests,
        }),
        startDate: trip.startDate,
        endDate: trip.endDate,
      });
      setMessage("Trip details updated.");
      window.setTimeout(() => navigate(`/trips/${id}`), 700);
    } catch (requestError: unknown) {
      setError(getApiErrorMessage(requestError));
    } finally {
      setSaving(false);
    }
  };

  if (loading) return <div className="state-panel min-h-screen" role="status">Loading trip details…</div>;
  if (error && !trip) return <div className="state-panel min-h-screen" role="alert"><p>{error}</p><Link to="/dashboard" className="mt-4 inline-block font-semibold text-[#174d42]">Back to Dashboard</Link></div>;
  if (!trip) return null;

  return (
    <div className="min-h-screen bg-[#f8f8f3] px-4 py-10">
      <main className="mx-auto max-w-3xl">
        <Link to={`/trips/${id}`} className="inline-flex items-center gap-2 text-sm font-medium text-[#174d42]"><ArrowLeft size={17} />Back to Trip Workspace</Link>
        <header className="mb-8 mt-6"><h1 className="text-3xl font-bold text-[#193b35]">Modify Your Trip</h1><p className="mt-3 text-gray-600">Update the trip details stored in your shared workspace.</p></header>
        <form onSubmit={handleSubmit} className="space-y-6 rounded-2xl border border-gray-100 bg-white p-6 shadow-sm md:p-8">
          <Field label="Trip name"><input required maxLength={200} value={trip.name} onChange={(event) => updateField("name", event.target.value)} className="form-input" /></Field>
          <Field label="Destination"><input required value={trip.destination} onChange={(event) => updateField("destination", event.target.value)} className="form-input" /></Field>
          <div className="grid gap-5 sm:grid-cols-2"><Field label="Start date"><input required type="date" value={trip.startDate} onChange={(event) => updateField("startDate", event.target.value)} className="form-input" /></Field><Field label="End date"><input required type="date" value={trip.endDate} onChange={(event) => updateField("endDate", event.target.value)} className="form-input" /></Field></div>
          <div className="grid gap-5 sm:grid-cols-2"><Field label="Group budget (₹)"><input type="number" min="1" value={trip.budget} onChange={(event) => updateField("budget", event.target.value)} className="form-input" /></Field><Field label="Expected travelers"><input type="number" min="1" value={trip.travelers} onChange={(event) => updateField("travelers", event.target.value)} className="form-input" /></Field></div>
          <section><h2 className="mb-3 text-sm font-semibold text-[#193b35]">Trip interests</h2><div className="grid grid-cols-2 gap-3 sm:grid-cols-4">{interestOptions.map((interest) => <button key={interest} type="button" aria-pressed={trip.interests.includes(interest)} onClick={() => toggleInterest(interest)} className={`rounded-xl border px-3 py-3 text-sm ${trip.interests.includes(interest) ? "border-[#174d42] bg-[#e1eee7] font-semibold text-[#174d42]" : "border-gray-200 text-gray-600"}`}>{trip.interests.includes(interest) ? "✓ " : ""}{interest}</button>)}</div></section>
          {error && <p role="alert" className="rounded-lg bg-red-50 p-3 text-sm text-red-700">{error}</p>}
          {message && <p role="status" className="rounded-lg bg-[#e1eee7] p-3 text-sm text-[#174d42]">{message}</p>}
          <button type="submit" disabled={saving} className="flex w-full items-center justify-center gap-2 rounded-xl bg-[#174d42] px-6 py-3 font-semibold text-white disabled:opacity-60"><Save size={18} />{saving ? "Saving…" : "Save Changes"}</button>
        </form>
      </main>
    </div>
  );
}

function Field({ label, children }: { label: string; children: React.ReactNode }) {
  return <label className="block"><span className="mb-2 block text-sm font-medium text-gray-700">{label}</span>{children}</label>;
}
