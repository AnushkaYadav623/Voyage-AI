
import { useState } from "react";
import { useNavigate, useParams } from "react-router-dom";
import {
  ArrowLeft,
  Sparkles,
  AlertTriangle,
  CheckCircle2,
  Lightbulb,
  Users,
} from "lucide-react";

const initialConflicts = [
  {
    id: 1,
    title: "Destination disagreement",
    category: "Destination",
    description:
      "Some members prefer North Goa for its nightlife, while others prefer South Goa for relaxation.",
    options: ["North Goa", "South Goa"],
    suggestion:
      "Consider splitting your stay between North and South Goa to experience both destinations.",
    compromise: "Stay in North Goa for 2 days and South Goa for 3 days.",
  },
  {
    id: 2,
    title: "Budget differences",
    category: "Budget",
    description:
      "Group members have different spending preferences for accommodation and activities.",
    options: ["Budget-friendly", "Premium experience"],
    suggestion:
      "Choose comfortable mid-range accommodation and let members select optional paid activities individually.",
    compromise: "Use a balanced shared budget with optional personal expenses.",
  },
  {
    id: 3,
    title: "Activity preferences",
    category: "Activities",
    description:
      "Some members want adventure activities while others prefer sightseeing and relaxation.",
    options: ["Adventure", "Relaxation"],
    suggestion:
      "Combine adventure activities with relaxed sightseeing days so everyone gets something they enjoy.",
    compromise: "Alternate adventure days with relaxed exploration days.",
  },
];

export default function Conflicts() {
  const { tripId } = useParams();
  const navigate = useNavigate();

  const [resolvedConflicts, setResolvedConflicts] = useState<number[]>([]);
  const [acceptedSuggestions, setAcceptedSuggestions] = useState<number[]>([]);

  const toggleResolved = (id: number) => {
    setResolvedConflicts((previous) =>
      previous.includes(id)
        ? previous.filter((item) => item !== id)
        : [...previous, id]
    );
  };

  const acceptSuggestion = (id: number) => {
    setAcceptedSuggestions((previous) =>
      previous.includes(id) ? previous : [...previous, id]
    );

    setResolvedConflicts((previous) =>
      previous.includes(id) ? previous : [...previous, id]
    );
  };

  const remainingConflicts = initialConflicts.length - resolvedConflicts.length;

  return (
    <div className="min-h-screen bg-[#f8f8f3] px-4 py-10">
      <div className="mx-auto max-w-5xl">
        <button
          onClick={() => navigate(`/trips/${tripId}`)}
          className="mb-6 flex items-center gap-2 text-sm font-medium text-[#174d42] hover:underline"
        >
          <ArrowLeft size={17} />
          Back to Trip Workspace
        </button>

        <div className="mb-8">
          <div className="mb-3 flex items-center gap-2 text-[#75a995]">
            <Sparkles size={20} />
            <span className="text-sm font-semibold uppercase tracking-wider">
              Smart Group Decisions
            </span>
          </div>

          <h1 className="text-3xl font-bold text-[#193b35]">
            Conflict Resolution
          </h1>

          <p className="mt-3 max-w-2xl text-gray-600">
            Find common ground when group members have different travel
            preferences. Explore suggested compromises and work toward
            a plan everyone can enjoy.
          </p>
        </div>

        <div className="mb-8 grid gap-4 sm:grid-cols-3">
          <div className="rounded-2xl border border-gray-100 bg-white p-5">
            <p className="text-sm text-gray-500">Total Conflicts</p>
            <h2 className="mt-2 text-3xl font-bold text-[#193b35]">
              {initialConflicts.length}
            </h2>
          </div>

          <div className="rounded-2xl border border-gray-100 bg-white p-5">
            <p className="text-sm text-gray-500">Resolved</p>
            <h2 className="mt-2 text-3xl font-bold text-[#174d42]">
              {resolvedConflicts.length}
            </h2>
          </div>

          <div className="rounded-2xl border border-gray-100 bg-white p-5">
            <p className="text-sm text-gray-500">Remaining</p>
            <h2 className="mt-2 text-3xl font-bold text-orange-600">
              {remainingConflicts}
            </h2>
          </div>
        </div>

        {remainingConflicts === 0 && (
          <div className="mb-6 flex items-start gap-3 rounded-xl border border-[#dce9df] bg-[#e1eee7] p-5">
            <CheckCircle2 className="mt-1 text-[#174d42]" />
            <div>
              <h2 className="font-semibold text-[#174d42]">
                All conflicts resolved!
              </h2>
              <p className="mt-1 text-sm text-[#42665a]">
                Your group has reviewed all the suggested compromises.
              </p>
            </div>
          </div>
        )}

        <div className="space-y-5">
          {initialConflicts.map((conflict) => {
            const isResolved = resolvedConflicts.includes(conflict.id);
            const isAccepted = acceptedSuggestions.includes(conflict.id);

            return (
              <div
                key={conflict.id}
                className="rounded-2xl border border-gray-100 bg-white p-6 shadow-sm md:p-7"
              >
                <div className="mb-4 flex flex-wrap items-center justify-between gap-3">
                  <div className="flex items-center gap-3">
                    <div className="rounded-xl bg-[#e1eee7] p-3 text-[#174d42]">
                      <AlertTriangle size={20} />
                    </div>
                    <div>
                      <h2 className="text-lg font-bold text-[#193b35]">
                        {conflict.title}
                      </h2>
                      <p className="text-xs text-gray-500">
                        {conflict.category}
                      </p>
                    </div>
                  </div>

                  <span
                    className={`rounded-full px-3 py-1 text-xs font-semibold ${
                      isResolved
                        ? "bg-[#e1eee7] text-[#174d42]"
                        : "bg-orange-50 text-orange-700"
                    }`}
                  >
                    {isResolved ? "Resolved" : "Needs attention"}
                  </span>
                </div>

                <p className="mb-4 text-sm leading-6 text-gray-600">
                  {conflict.description}
                </p>

                <div className="mb-5 flex flex-wrap gap-2">
                  {conflict.options.map((option) => (
                    <span
                      key={option}
                      className="rounded-lg bg-gray-100 px-3 py-2 text-sm text-gray-600"
                    >
                      {option}
                    </span>
                  ))}
                </div>

                <div className="rounded-xl border border-[#dce9df] bg-[#f5faf6] p-5">
                  <div className="mb-3 flex items-center gap-2">
                    <Lightbulb size={19} className="text-[#174d42]" />
                    <h3 className="font-semibold text-[#174d42]">
                      Suggested Compromise
                    </h3>
                  </div>

                  <p className="text-sm leading-6 text-gray-700">
                    {conflict.suggestion}
                  </p>

                  <div className="mt-4 rounded-lg bg-white p-4">
                    <p className="text-xs font-semibold uppercase tracking-wide text-gray-400">
                      Recommended solution
                    </p>
                    <p className="mt-2 text-sm font-medium text-[#193b35]">
                      {conflict.compromise}
                    </p>
                  </div>
                </div>

                <div className="mt-5 flex flex-wrap gap-3">
                  {!isResolved && (
                    <>
                      <button
                        onClick={() => acceptSuggestion(conflict.id)}
                        className="rounded-xl bg-[#174d42] px-5 py-3 text-sm font-semibold text-white transition hover:bg-[#10372f]"
                      >
                        Accept Suggestion
                      </button>

                      <button
                        onClick={() => toggleResolved(conflict.id)}
                        className="rounded-xl border border-gray-200 px-5 py-3 text-sm font-semibold text-gray-600 transition hover:bg-gray-50"
                      >
                        Mark as Resolved
                      </button>
                    </>
                  )}

                  {isResolved && (
                    <button
                      onClick={() => toggleResolved(conflict.id)}
                      className="rounded-xl border border-[#174d42] px-5 py-3 text-sm font-semibold text-[#174d42] hover:bg-[#e1eee7]"
                    >
                      Reopen Conflict
                    </button>
                  )}

                  {isAccepted && (
                    <span className="flex items-center gap-2 text-sm font-medium text-[#174d42]">
                      <CheckCircle2 size={17} />
                      Suggestion accepted
                    </span>
                  )}
                </div>
              </div>
            );
          })}
        </div>

        <div className="mt-8 rounded-2xl bg-[#174d42] p-6 text-white md:p-8">
          <div className="flex items-start gap-4">
            <Users size={25} className="mt-1 shrink-0" />
            <div>
              <h2 className="text-xl font-bold">
                Ready to finalize your trip?
              </h2>
              <p className="mt-2 text-sm text-white/75">
                Once your group has reviewed the compromises, move on to
                building your trip itinerary.
              </p>
              <button
                onClick={() => navigate(`/itinerary/${tripId}`)}
                className="mt-5 rounded-xl bg-white px-5 py-3 text-sm font-semibold text-[#174d42] transition hover:bg-[#e1eee7]"
              >
                Continue to Itinerary
              </button>
            </div>
          </div>
        </div>

        <p className="mt-5 text-center text-xs text-gray-500">
          Frontend demo: these are sample conflicts and suggestions.
          AI-powered conflict detection will be integrated later.
        </p>
      </div>
    </div>
  );
}
