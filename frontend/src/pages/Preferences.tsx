import { useEffect, useState } from "react";
import { Link, useParams } from "react-router-dom";
import { ArrowLeft, Heart } from "lucide-react";
import { getApiErrorMessage } from "../services/api";
import { getMyPreferences, submitPreferences, updatePreferences } from "../services/tripService";
import type { PreferenceRequest } from "../types";

const interestOptions = ["Adventure", "Food", "Sightseeing", "Nature", "Shopping", "Nightlife", "Relaxation", "Culture"];

export default function Preferences() {
  const { tripId } = useParams();
  const id = Number(tripId);
  const [saved, setSaved] = useState(false);
  const [loading, setLoading] = useState(true);
  const [saving, setSaving] = useState(false);
  const [error, setError] = useState("");
  const [message, setMessage] = useState("");
  const [minBudget, setMinBudget] = useState("");
  const [maxBudget, setMaxBudget] = useState("");
  const [destinationsText, setDestinationsText] = useState("");
  const [interests, setInterests] = useState<string[]>([]);
  const [travelPace, setTravelPace] = useState<"RELAXED" | "BALANCED" | "PACKED" | "">("");
  const [startDate, setStartDate] = useState("");
  const [endDate, setEndDate] = useState("");
  const [foodPreferences, setFoodPreferences] = useState("");
  const [accommodationPreferences, setAccommodationPreferences] = useState("");
  const [transportationPreferences, setTransportationPreferences] = useState("");

  useEffect(() => {
    let active = true;
    getMyPreferences(id)
      .then((preference) => {
        if (!active || !preference) return;
        setSaved(true);
        setMinBudget(String(preference.minBudget));
        setMaxBudget(String(preference.maxBudget));
        setTravelPace(preference.travelPace || "");
        setStartDate(preference.dateRanges[0]?.startDate || "");
        setEndDate(preference.dateRanges[0]?.endDate || "");
        setDestinationsText(preference.destinations.join(", "));
        setInterests(preference.interests);
        setFoodPreferences(preference.foodPreferences || "");
        setAccommodationPreferences(preference.accommodationPreferences || "");
        setTransportationPreferences(preference.transportationPreferences || "");
      })
      .catch((requestError: unknown) => {
        if (active) setError(getApiErrorMessage(requestError));
      })
      .finally(() => {
        if (active) setLoading(false);
      });
    return () => { active = false; };
  }, [id]);

  const toggleInterest = (item: string) => {
    setInterests((current) => current.includes(item) ? current.filter((value) => value !== item) : [...current, item]);
  };

  const handleSubmit = async (event: React.FormEvent<HTMLFormElement>) => {
    event.preventDefault();
    setError("");
    setMessage("");
    if (!Number(minBudget) || !Number(maxBudget) || Number(maxBudget) < Number(minBudget)) {
      setError("Enter positive minimum and maximum budgets, with the maximum at least the minimum.");
      return;
    }
    if (interests.length === 0) {
      setError("Select at least one interest.");
      return;
    }
    if (Boolean(startDate) !== Boolean(endDate) || (startDate && endDate && endDate < startDate)) {
      setError("Choose both valid dates for your availability, or leave both empty.");
      return;
    }
    const request: PreferenceRequest = {
      minBudget: Number(minBudget),
      maxBudget: Number(maxBudget),
      travelPace: travelPace || null,
      dateRanges: startDate && endDate ? [{ startDate, endDate }] : [],
      destinations: destinationsText.split(",").map((value) => value.trim()).filter(Boolean),
      interests,
      foodPreferences,
      accommodationPreferences,
      transportationPreferences,
    };
    setSaving(true);
    try {
      if (saved) await updatePreferences(id, request);
      else await submitPreferences(id, request);
      setSaved(true);
      setMessage("Your preferences have been saved to this trip.");
    } catch (requestError: unknown) {
      setError(getApiErrorMessage(requestError));
    } finally {
      setSaving(false);
    }
  };

  return (
    <div className="min-h-screen bg-[#f8f8f3] px-4 py-10">
      <main className="mx-auto max-w-3xl">
        <Link to={`/trips/${tripId}`} className="inline-flex items-center gap-2 text-sm font-medium text-[#174d42]"><ArrowLeft size={16} />Back to Trip Workspace</Link>
        <header className="mb-8 mt-6"><p className="text-sm font-semibold uppercase tracking-wider text-[#75a995]">Plan Together</p><h1 className="mt-2 text-3xl font-bold text-[#193b35]">Your Travel Preferences</h1><p className="mt-3 text-gray-600">Share your budget, dates, pace, destinations, and needs with the group.</p></header>
        {loading ? <div className="state-panel" role="status">Loading your preferences…</div> : (
          <form onSubmit={handleSubmit} className="space-y-7 rounded-2xl border border-gray-100 bg-white p-6 shadow-sm md:p-8">
            <section><h2 className="mb-3 text-lg font-semibold text-[#193b35]">Budget range (₹)</h2><div className="grid gap-4 sm:grid-cols-2"><Field label="Minimum budget"><input type="number" min="1" value={minBudget} onChange={(event) => setMinBudget(event.target.value)} className="form-input" required /></Field><Field label="Maximum budget"><input type="number" min="1" value={maxBudget} onChange={(event) => setMaxBudget(event.target.value)} className="form-input" required /></Field></div></section>
            <section className="grid gap-4 sm:grid-cols-2"><Field label="Available from"><input type="date" value={startDate} onChange={(event) => setStartDate(event.target.value)} className="form-input" /></Field><Field label="Available until"><input type="date" value={endDate} onChange={(event) => setEndDate(event.target.value)} className="form-input" /></Field></section>
            <section><Field label="Destinations you are interested in"><input value={destinationsText} onChange={(event) => setDestinationsText(event.target.value)} placeholder="Goa, Manali, Jaipur" className="form-input" /><span className="mt-1 block text-xs text-gray-500">Separate multiple destinations with commas.</span></Field></section>
            <section><Field label="Travel pace"><select value={travelPace} onChange={(event) => setTravelPace(event.target.value as typeof travelPace)} className="form-input"><option value="">No preference</option><option value="RELAXED">Relaxed</option><option value="BALANCED">Balanced</option><option value="PACKED">Packed schedule</option></select></Field></section>
            <section><h2 className="mb-3 text-lg font-semibold text-[#193b35]">Your interests</h2><div className="flex flex-wrap gap-2">{interestOptions.map((item) => <button key={item} type="button" aria-pressed={interests.includes(item)} onClick={() => toggleInterest(item)} className={`rounded-full border px-4 py-2 text-sm ${interests.includes(item) ? "border-[#174d42] bg-[#e1eee7] font-semibold text-[#174d42]" : "border-gray-200 text-gray-600"}`}>{interests.includes(item) ? "✓ " : ""}{item}</button>)}</div></section>
            <section className="grid gap-4 sm:grid-cols-3"><Field label="Food"><input value={foodPreferences} onChange={(event) => setFoodPreferences(event.target.value)} placeholder="Vegetarian" className="form-input" /></Field><Field label="Accommodation"><input value={accommodationPreferences} onChange={(event) => setAccommodationPreferences(event.target.value)} placeholder="Hotel, hostel…" className="form-input" /></Field><Field label="Transportation"><input value={transportationPreferences} onChange={(event) => setTransportationPreferences(event.target.value)} placeholder="Flight, train…" className="form-input" /></Field></section>
            {error && <p role="alert" className="rounded-lg bg-red-50 p-3 text-sm text-red-700">{error}</p>}
            {message && <p role="status" className="rounded-lg bg-[#e1eee7] p-3 text-sm text-[#174d42]">{message}</p>}
            <button type="submit" disabled={saving} className="inline-flex w-full items-center justify-center gap-2 rounded-xl bg-[#174d42] px-6 py-3 font-semibold text-white disabled:opacity-60"><Heart size={17} />{saving ? "Saving…" : "Save My Preferences"}</button>
          </form>
        )}
      </main>
    </div>
  );
}

function Field({ label, children }: { label: string; children: React.ReactNode }) {
  return <label className="block"><span className="mb-2 block text-sm font-semibold text-gray-700">{label}</span>{children}</label>;
}
