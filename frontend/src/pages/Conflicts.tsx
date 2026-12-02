import { useState } from "react";
import { Link, useParams } from "react-router-dom";
import { AlertTriangle, ArrowLeft, Lightbulb, Sparkles, Users } from "lucide-react";
import { getApiErrorMessage } from "../services/api";
import { analyzeConflicts } from "../services/aiService";
import type { ConflictAnalysis } from "../types";

export default function Conflicts() {
  const { tripId } = useParams();
  const id = Number(tripId);
  const [analysis, setAnalysis] = useState<ConflictAnalysis | null>(null);
  const [loading, setLoading] = useState(false);
  const [error, setError] = useState("");

  const analyze = async () => {
    setLoading(true);
    setError("");
    try {
      setAnalysis(await analyzeConflicts(id));
    } catch (requestError: unknown) {
      setError(getApiErrorMessage(requestError));
    } finally {
      setLoading(false);
    }
  };

  return (
    <div className="min-h-screen bg-[#f8f8f3] px-4 py-10">
      <main className="mx-auto max-w-5xl">
        <Link to={`/trips/${tripId}`} className="mb-6 inline-flex items-center gap-2 text-sm font-medium text-[#174d42]"><ArrowLeft size={17} />Back to Trip Workspace</Link>
        <header className="mb-7 flex flex-wrap items-end justify-between gap-4"><div><div className="mb-3 flex items-center gap-2 text-[#75a995]"><Sparkles size={20} /><span className="text-sm font-semibold uppercase tracking-wider">Smart Group Decisions</span></div><h1 className="text-3xl font-bold text-[#193b35]">Conflict Resolution</h1><p className="mt-3 max-w-2xl text-gray-600">Ask the AI service to analyze submitted group preferences and suggest compromises.</p></div><button type="button" disabled={loading} onClick={analyze} className="rounded-xl bg-[#174d42] px-5 py-3 text-sm font-semibold text-white disabled:opacity-60">{loading ? "Analyzing…" : analysis ? "Refresh analysis" : "Analyze group preferences"}</button></header>
        {error && <p role="alert" className="mb-5 rounded-xl bg-red-50 p-4 text-sm text-red-700">{error}</p>}
        {!analysis && !loading && <div className="state-panel"><Sparkles size={30} className="mx-auto text-[#75a995]" /><h2 className="mt-4 font-bold text-[#193b35]">Conflict analysis is ready when you are</h2><p className="mx-auto mt-2 max-w-md text-sm text-gray-500">Run an analysis to get current conflicts and suggested compromises from the backend.</p></div>}
        {analysis && (
          <>
            <section className="mb-7 grid gap-4 sm:grid-cols-2"><Summary label="Conflicts found" value={analysis.conflicts.length} /><Summary label="Compromises suggested" value={analysis.suggestedCompromises.length} /></section>
            {analysis.conflicts.length === 0 ? <div className="state-panel mb-6"><Users size={28} className="mx-auto text-[#75a995]" /><h2 className="mt-3 font-bold text-[#193b35]">No conflicts detected</h2><p className="mt-2 text-sm text-gray-500">The latest group preferences have no significant conflicts.</p></div> : <section className="space-y-5">
              {analysis.conflicts.map((conflict, index) => {
                const compromise = analysis.suggestedCompromises.find((item) => item.conflictType.toLowerCase() === conflict.type.toLowerCase());
                return <article key={`${conflict.type}-${index}`} className="rounded-2xl border border-gray-100 bg-white p-6 shadow-sm md:p-7">
                  <div className="mb-4 flex flex-wrap items-center justify-between gap-3"><div className="flex items-center gap-3"><div className="rounded-xl bg-amber-50 p-3 text-amber-700"><AlertTriangle size={20} /></div><div><h2 className="text-lg font-bold text-[#193b35]">{formatType(conflict.type)} conflict</h2><p className="text-xs text-gray-500">Severity: {conflict.severity}</p></div></div><span className="rounded-full bg-amber-50 px-3 py-1 text-xs font-semibold text-amber-800">{formatType(conflict.severity)}</span></div>
                  <p className="text-sm leading-6 text-gray-600">{conflict.description}</p>
                  {conflict.involvedMembers.length > 0 && <p className="mt-3 text-xs text-gray-500">Involved: {conflict.involvedMembers.join(", ")}</p>}
                  {compromise && <div className="mt-5 rounded-xl border border-[#dce9df] bg-[#f5faf6] p-5"><div className="mb-3 flex items-center gap-2"><Lightbulb size={19} className="text-[#174d42]" /><h3 className="font-semibold text-[#174d42]">Suggested compromise</h3></div><p className="text-sm leading-6 text-gray-700">{compromise.suggestion}</p>{compromise.reasoning && <p className="mt-3 text-sm text-gray-500">{compromise.reasoning}</p>}{compromise.alternativeOption && <p className="mt-3 rounded-lg bg-white p-3 text-sm text-gray-600"><span className="font-semibold">Alternative: </span>{compromise.alternativeOption}</p>}</div>}
                </article>;
              })}
            </section>}
            {analysis.suggestedCompromises.length > 0 && <section className="mt-8 rounded-2xl bg-[#174d42] p-6 text-white md:p-8"><div className="flex items-start gap-4"><Users size={25} className="mt-1 shrink-0" /><div><h2 className="text-xl font-bold">Move forward together</h2><p className="mt-2 text-sm text-white/75">Discuss these AI suggestions with your group, then continue planning.</p><Link to={`/itinerary/${tripId}`} className="mt-5 inline-block rounded-xl bg-white px-5 py-3 text-sm font-semibold text-[#174d42]">Continue to Itinerary</Link></div></div></section>}
          </>
        )}
      </main>
    </div>
  );
}

function formatType(value: string) {
  return value.toLowerCase().replace(/_/g, " ").replace(/^\w/, (letter) => letter.toUpperCase());
}

function Summary({ label, value }: { label: string; value: number }) {
  return <div className="rounded-2xl border border-gray-100 bg-white p-5"><p className="text-sm text-gray-500">{label}</p><p className="mt-2 text-3xl font-bold text-[#193b35]">{value}</p></div>;
}
