import { useEffect, useState } from "react";
import { Link, useParams } from "react-router-dom";
import { ArrowLeft, CalendarDays, GitCompareArrows, Sparkles } from "lucide-react";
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
  const [destinationPrompt, setDestinationPrompt] = useState("");
  const [selectedVersion, setSelectedVersion] = useState<number | null>(null);
  const [comparisonOpen, setComparisonOpen] = useState(false);
  const [comparisonVersions, setComparisonVersions] = useState<[number, number]>([0, 0]);

  useEffect(() => {
    let active = true;
    getItineraries(id)
      .then((data) => {
        if (!active) return;
        const sorted = [...data].sort((a, b) => b.version - a.version);
        setItineraries(sorted);
        setSelectedVersion(sorted[0]?.version ?? null);
        setComparisonVersions([sorted[0]?.version ?? 0, sorted[1]?.version ?? sorted[0]?.version ?? 0]);
      })
      .catch((requestError: unknown) => { if (active) setError(getApiErrorMessage(requestError)); })
      .finally(() => { if (active) setLoading(false); });
    return () => { active = false; };
  }, [id]);

  const versions = [...itineraries].sort((a, b) => b.version - a.version);
  const latest = versions[0];
  const selectedItinerary = versions.find((item) => item.version === selectedVersion) ?? latest;
  const comparisonItineraries = comparisonVersions.map((version) =>
    versions.find((item) => item.version === version)
  );
  const routeStops = selectedItinerary?.dayPlans.flatMap((day) =>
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
      const created = await generateItinerary(id, destinationPrompt);
      setItineraries((current) => [created, ...current.filter((item) => item.id !== created.id)]);
      setSelectedVersion(created.version);
      setDestinationPrompt("");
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
        <header className="page-heading mb-7 flex flex-wrap items-end justify-between gap-4"><div><div className="page-kicker"><Sparkles size={18} /><span>Your Travel Plan</span></div><h1 className="page-title">Trip Itinerary</h1><p className="page-description">Generate and explore every saved itinerary version for your group.</p></div><button type="button" onClick={generate} disabled={generating} className="rounded-xl bg-[#174d42] px-5 py-3 text-sm font-semibold text-white shadow-sm transition hover:-translate-y-0.5 hover:bg-[#10372f] disabled:opacity-60">{generating ? "Generating itinerary…" : latest ? "Generate a new version" : "Generate itinerary"}</button></header>
        <label className="mb-6 block max-w-xl">
          <span className="mb-2 block text-sm font-semibold text-[#193b35]">Destination for this version (optional)</span>
          <input
            value={destinationPrompt}
            onChange={(event) => setDestinationPrompt(event.target.value)}
            placeholder="Uses the selected recommendation or trip destination"
            className="form-input"
          />
        </label>
        {error && <p role="alert" className="mb-5 rounded-xl bg-red-50 p-4 text-sm text-red-700">{error}</p>}
        {loading ? <div className="state-panel" role="status">Loading saved itineraries…</div> : !latest ? <div className="state-panel"><CalendarDays size={28} className="mx-auto text-[#75a995]" /><h2 className="mt-4 font-bold text-[#193b35]">No itinerary yet</h2><p className="mt-2 text-sm text-gray-500">Select a recommendation, enter a destination above, or set one in the trip details before generating.</p></div> : (
          <>
            <section className="mb-6 rounded-2xl border border-[#e8ece7] bg-white p-4">
              <div className="flex flex-wrap items-center justify-between gap-3">
                <div className="flex flex-wrap gap-2" role="tablist" aria-label="Itinerary versions">
                  {versions.map((version) => (
                    <button
                      key={version.id}
                      type="button"
                      role="tab"
                      aria-selected={selectedItinerary?.version === version.version}
                      aria-controls="selected-itinerary"
                      onClick={() => setSelectedVersion(version.version)}
                      className={`rounded-xl border px-4 py-2 text-sm font-semibold transition ${
                        selectedItinerary?.version === version.version
                          ? "border-[#174d42] bg-[#e1eee7] text-[#174d42]"
                          : "border-gray-200 text-gray-600 hover:border-[#75a995]"
                      }`}
                    >
                      Version {version.version}
                    </button>
                  ))}
                </div>
                {versions.length > 1 && (
                  <button
                    type="button"
                    aria-expanded={comparisonOpen}
                    onClick={() => setComparisonOpen((open) => !open)}
                    className="inline-flex items-center gap-2 rounded-xl border border-[#dce8df] px-4 py-2 text-sm font-semibold text-[#174d42] transition hover:bg-[#f5faf6]"
                  >
                    <GitCompareArrows size={16} />{comparisonOpen ? "Hide comparison" : "Compare versions"}
                  </button>
                )}
              </div>
            </section>
            {comparisonOpen && versions.length > 1 && (
              <section className="mb-7 rounded-2xl border border-[#dce8df] bg-[#f5faf6] p-5">
                <div className="mb-5 flex flex-wrap gap-4">
                  {([0, 1] as const).map((index) => (
                    <label key={index} className="min-w-48 flex-1">
                      <span className="mb-2 block text-xs font-semibold uppercase tracking-wide text-[#688276]">
                        {index === 0 ? "Compare version" : "With version"}
                      </span>
                      <select
                        value={comparisonVersions[index]}
                        onChange={(event) => setComparisonVersions((current) => {
                          const next: [number, number] = [current[0], current[1]];
                          next[index] = Number(event.target.value);
                          return next;
                        })}
                        className="form-input"
                      >
                        {versions.map((version) => <option key={version.id} value={version.version}>Version {version.version}</option>)}
                      </select>
                    </label>
                  ))}
                </div>
                <div className="grid items-start gap-5 xl:grid-cols-2">
                  {comparisonItineraries.map((version, index) => version && (
                    <div key={`${version.id}-${index}`} className="min-w-0 space-y-3">
                      <h2 className="font-bold text-[#193b35]">Version {version.version} · {version.destinationName}</h2>
                      <p className="text-sm text-gray-600">{version.totalDays} days · {version.totalEstimatedCost == null ? "Cost unavailable" : `₹${version.totalEstimatedCost.toLocaleString("en-IN")}`}</p>
                      <ItineraryTimeline days={version.dayPlans || []} />
                    </div>
                  ))}
                </div>
              </section>
            )}
            <section className="mb-6 grid gap-4 sm:grid-cols-3">
              <Summary label="Destination" value={selectedItinerary?.destinationName || "Not specified"} />
              <Summary label="Plan version" value={`Version ${selectedItinerary?.version}`} />
              <Summary label="Estimated total" value={selectedItinerary?.totalEstimatedCost == null ? "Not available" : `₹${selectedItinerary.totalEstimatedCost.toLocaleString("en-IN")}`} />
            </section>
            <div id="selected-itinerary" className="mb-6"><TripMap location={selectedItinerary?.destinationName ?? ""} routeStops={routeStops} /></div>
            <ItineraryTimeline days={selectedItinerary?.dayPlans || []} />
          </>
        )}
      </main>
    </div>
  );
}

function Summary({ label, value }: { label: string; value: string }) {
  return <div className="rounded-2xl border border-[#e8ece7] bg-white p-5"><p className="text-sm text-gray-500">{label}</p><p className="mt-2 font-bold text-[#193b35]">{value}</p></div>;
}
