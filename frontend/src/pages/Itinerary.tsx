import { useEffect, useState } from "react";
import { Link, useParams } from "react-router-dom";
import { ArrowLeft, CalendarDays, Sparkles } from "lucide-react";
import ItineraryTimeline from "../components/ItineraryTimeline";
import TripMap from "../components/TripMap";
import { getApiErrorMessage } from "../services/api";
import { generateItinerary, getItineraries } from "../services/aiService";
import type { Itinerary as ItineraryModel } from "../types";

export default function Itinerary() {
  const { tripId } = useParams();
  const id = Number(tripId);
  const [itineraries, setItineraries] = useState<ItineraryModel[]>([]);
  const [loading, setLoading] = useState(true);
  const [generating, setGenerating] = useState(false);
  const [error, setError] = useState("");

  useEffect(() => {
    let active = true;
    getItineraries(id)
      .then((data) => { if (active) setItineraries(data); })
      .catch((requestError: unknown) => { if (active) setError(getApiErrorMessage(requestError)); })
      .finally(() => { if (active) setLoading(false); });
    return () => { active = false; };
  }, [id]);

  const latest = [...itineraries].sort((a, b) => b.version - a.version)[0];
  const routeStops = latest?.dayPlans.flatMap((day) =>
    day.activities
      .filter((activity) => activity.location?.trim())
      .map((activity) => ({
        label: activity.title,
        location: activity.location,
        dayNumber: day.dayNumber,
      }))
  ) ?? [];

  const generate = async () => {
    setGenerating(true);
    setError("");
    try {
      const created = await generateItinerary(id);
      setItineraries((current) => [created, ...current.filter((item) => item.id !== created.id)]);
    } catch (requestError: unknown) {
      setError(getApiErrorMessage(requestError));
    } finally {
      setGenerating(false);
    }
  };

  return (
    <div className="app-page px-4 py-10">
      <main className="mx-auto max-w-5xl">
        <Link to={`/trips/${tripId}`} className="mb-6 inline-flex items-center gap-2 text-sm font-medium text-[#174d42]"><ArrowLeft size={17} />Back to Trip Workspace</Link>
        <header className="page-heading mb-7 flex flex-wrap items-end justify-between gap-4"><div><div className="page-kicker"><Sparkles size={18} /><span>Your Travel Plan</span></div><h1 className="page-title">Trip Itinerary</h1><p className="page-description">Generate and explore the itinerary saved for your group.</p></div><button type="button" onClick={generate} disabled={generating} className="rounded-xl bg-[#174d42] px-5 py-3 text-sm font-semibold text-white shadow-sm transition hover:-translate-y-0.5 hover:bg-[#10372f] disabled:opacity-60">{generating ? "Generating itinerary…" : latest ? "Generate a new version" : "Generate itinerary"}</button></header>
        {error && <p role="alert" className="mb-5 rounded-xl bg-red-50 p-4 text-sm text-red-700">{error}</p>}
        {loading ? <div className="state-panel" role="status">Loading saved itineraries…</div> : !latest ? <div className="state-panel"><CalendarDays size={28} className="mx-auto text-[#75a995]" /><h2 className="mt-4 font-bold text-[#193b35]">No itinerary yet</h2><p className="mt-2 text-sm text-gray-500">Generate an AI itinerary after recommendations and group preferences are ready.</p></div> : (
          <>
            <section className="mb-6 grid gap-4 sm:grid-cols-3">
              <Summary label="Destination" value={latest.destinationName || "Not specified"} />
              <Summary label="Plan version" value={`Version ${latest.version}`} />
              <Summary label="Estimated total" value={latest.totalEstimatedCost == null ? "Not available" : `₹${latest.totalEstimatedCost.toLocaleString("en-IN")}`} />
            </section>
            <div className="mb-6"><TripMap location={latest.destinationName} routeStops={routeStops} /></div>
            <ItineraryTimeline days={latest.dayPlans || []} />
          </>
        )}
      </main>
    </div>
  );
}

function Summary({ label, value }: { label: string; value: string }) {
  return <div className="rounded-2xl border border-[#e8ece7] bg-white p-5"><p className="text-sm text-gray-500">{label}</p><p className="mt-2 font-bold text-[#193b35]">{value}</p></div>;
}
