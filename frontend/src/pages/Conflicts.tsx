import { useCallback, useEffect, useState, type FormEvent, type ReactNode } from "react";
import { useNavigate, useParams } from "react-router-dom";
import {
  AlertTriangle,
  ArrowLeft,
  CheckCircle2,
  Plus,
  Sparkles,
  Vote,
  X,
} from "lucide-react";
import api from "../services/api";
import type { Poll, TripConflict } from "../types";
import { useTripSyncListener } from "../hooks/useTripSocket";

interface ApiResponse<T> {
  data: T;
}

interface AiAnalysis {
  conflicts: Array<{ type: string; description: string; severity?: string }>;
  suggestedCompromises: Array<{
    conflictType: string;
    suggestion: string;
    reasoning: string;
    alternativeOption: string;
  }>;
}

type ConflictType = TripConflict["type"];
type PollType = Poll["pollType"];

const conflictTypes: ConflictType[] = ["BUDGET", "LOCATION", "DATES", "ACTIVITY"];
const pollTypes: PollType[] = ["DESTINATION", "BUDGET", "DATE", "ACTIVITY", "GENERAL"];

function getErrorMessage(error: unknown): string {
  if (
    typeof error === "object" &&
    error !== null &&
    "response" in error &&
    typeof error.response === "object" &&
    error.response !== null &&
    "data" in error.response &&
    typeof error.response.data === "object" &&
    error.response.data !== null &&
    "message" in error.response.data &&
    typeof error.response.data.message === "string"
  ) {
    return error.response.data.message;
  }
  return "Something went wrong. Please try again.";
}

function readable(value: string) {
  return value.charAt(0) + value.slice(1).toLowerCase();
}

export default function Conflicts({ embedded = false }: { embedded?: boolean }) {
  const { tripId } = useParams();
  const navigate = useNavigate();
  const [conflicts, setConflicts] = useState<TripConflict[]>([]);
  const [polls, setPolls] = useState<Poll[]>([]);
  const [loading, setLoading] = useState(true);
  const [busy, setBusy] = useState(false);
  const [message, setMessage] = useState("");
  const [showConflictModal, setShowConflictModal] = useState(false);
  const [showPollModal, setShowPollModal] = useState(false);
  const [conflictType, setConflictType] = useState<ConflictType>("BUDGET");
  const [conflictDescription, setConflictDescription] = useState("");
  const [pollType, setPollType] = useState<PollType>("DESTINATION");
  const [pollQuestion, setPollQuestion] = useState("");
  const [pollOptionsText, setPollOptionsText] = useState("");
  const [pollDeadline, setPollDeadline] = useState("");
  const [pollConflictId, setPollConflictId] = useState("");
  const [analysis, setAnalysis] = useState<AiAnalysis | null>(null);

  const loadBoard = useCallback(async () => {
    if (!tripId) return false;
    try {
      const [conflictResponse, pollResponse] = await Promise.all([
        api.get<ApiResponse<TripConflict[]>>(`/trips/${tripId}/conflicts`),
        api.get<ApiResponse<Poll[]>>(`/trips/${tripId}/polls`),
      ]);
      setConflicts(conflictResponse.data.data);
      setPolls(pollResponse.data.data);
      return true;
    } catch (error: unknown) {
      setMessage(getErrorMessage(error));
      return false;
    } finally {
      setLoading(false);
    }
  }, [tripId]);

  useEffect(() => {
    const initialRefresh = window.setTimeout(() => void loadBoard(), 0);
    return () => window.clearTimeout(initialRefresh);
  }, [loadBoard]);

  useTripSyncListener(tripId, (event) => {
    if (event.eventType === "CONFLICT_UPDATED" || event.eventType === "POLL_UPDATED") {
      void loadBoard();
    }
  });

  const analyzeConflicts = async () => {
    if (!tripId) return;
    setBusy(true);
    setMessage("");
    try {
      const response = await api.post<ApiResponse<AiAnalysis>>(
        `/trips/${tripId}/conflicts/analyze`
      );
      setAnalysis(response.data.data);
      await loadBoard();
      if (response.data.data.conflicts.length === 0) {
        setMessage("No differences were detected in the submitted member preferences.");
      }
    } catch (error: unknown) {
      setMessage(getErrorMessage(error));
    } finally {
      setBusy(false);
    }
  };

  const submitConflict = async (event: FormEvent<HTMLFormElement>) => {
    event.preventDefault();
    if (!tripId) return;
    setBusy(true);
    setMessage("");
    try {
      await api.post(`/trips/${tripId}/conflicts`, {
        type: conflictType,
        description: conflictDescription.trim(),
      });
      setConflictDescription("");
      setShowConflictModal(false);
      if (await loadBoard()) setMessage("Conflict raised for the group.");
    } catch (error: unknown) {
      setMessage(getErrorMessage(error));
    } finally {
      setBusy(false);
    }
  };

  const submitPoll = async (event: FormEvent<HTMLFormElement>) => {
    event.preventDefault();
    if (!tripId) return;
    const options = pollOptionsText
      .split("\n")
      .map((option) => option.trim())
      .filter(Boolean);
    if (options.length < 2) {
      setMessage("Enter at least two poll options, one per line.");
      return;
    }
    setBusy(true);
    setMessage("");
    try {
      await api.post(`/trips/${tripId}/polls`, {
        question: pollQuestion.trim(),
        pollType,
        options,
        deadline: pollDeadline || null,
        conflictId: pollConflictId ? Number(pollConflictId) : null,
      });
      setPollQuestion("");
      setPollOptionsText("");
      setPollDeadline("");
      setPollConflictId("");
      setShowPollModal(false);
      if (await loadBoard()) setMessage("Poll created. Members can vote now.");
    } catch (error: unknown) {
      setMessage(getErrorMessage(error));
    } finally {
      setBusy(false);
    }
  };

  const castVote = async (pollId: number, optionId: number) => {
    setBusy(true);
    setMessage("");
    try {
      await api.post(`/polls/${pollId}/votes`, { optionId });
      await loadBoard();
    } catch (error: unknown) {
      setMessage(getErrorMessage(error));
    } finally {
      setBusy(false);
    }
  };

  const closePoll = async (pollId: number) => {
    setBusy(true);
    setMessage("");
    try {
      await api.post(`/polls/${pollId}/close`);
      if (await loadBoard()) {
        setMessage("Poll closed. The winning destination, budget, or dates were applied when applicable.");
      }
    } catch (error: unknown) {
      setMessage(getErrorMessage(error));
    } finally {
      setBusy(false);
    }
  };

  const openConflicts = conflicts.filter((conflict) => conflict.status === "OPEN").length;

  return (
    <div className={embedded ? "" : "min-h-screen bg-[#f8f8f3] px-4 py-10"}>
      <div className={embedded ? "w-full" : "mx-auto max-w-5xl"}>
        {!embedded && (
          <button
            onClick={() => navigate(`/trips/${tripId}`)}
            className="mb-6 flex items-center gap-2 text-sm font-medium text-[#174d42] hover:underline"
          >
            <ArrowLeft size={17} />
            Back to Trip Workspace
          </button>
        )}

        <header className="mb-8">
          <div className="mb-3 flex items-center gap-2 text-[#75a995]">
            <Sparkles size={20} />
            <span className="text-sm font-semibold uppercase tracking-wider">
              Smart Group Decisions
            </span>
          </div>
          <h1 className="text-3xl font-bold text-[#193b35]">Conflicts &amp; Polls</h1>
          <p className="mt-3 max-w-2xl text-gray-600">
            Raise disagreements, compare options, and let every trip member vote. Closing a poll
            applies its winning destination, budget, or dates to the trip.
          </p>
        </header>

        {message && (
          <div role="status" className="mb-5 flex items-start justify-between gap-3 rounded-xl bg-[#e1eee7] p-4 text-sm text-[#174d42]">
            <span>{message}</span>
            <button type="button" onClick={() => setMessage("")} aria-label="Dismiss message">
              <X size={16} />
            </button>
          </div>
        )}

        <div className="mb-7 grid gap-4 sm:grid-cols-3">
          <SummaryCard title="Open conflicts" value={openConflicts} />
          <SummaryCard title="Total conflicts" value={conflicts.length} />
          <SummaryCard title="Polls" value={polls.length} />
        </div>

        <div className="mb-8 flex flex-wrap gap-3">
          <button
            type="button"
            onClick={() => setShowConflictModal(true)}
            className="flex items-center gap-2 rounded-xl bg-[#174d42] px-5 py-3 text-sm font-semibold text-white hover:bg-[#10372f]"
          >
            <Plus size={17} /> Raise Conflict
          </button>
          <button
            type="button"
            onClick={() => setShowPollModal(true)}
            className="flex items-center gap-2 rounded-xl border border-[#174d42] bg-white px-5 py-3 text-sm font-semibold text-[#174d42] hover:bg-[#e1eee7]"
          >
            <Vote size={17} /> Create Poll
          </button>
          <button
            type="button"
            disabled={busy}
            onClick={() => void analyzeConflicts()}
            className="flex items-center gap-2 rounded-xl border border-gray-200 bg-white px-5 py-3 text-sm font-semibold text-gray-700 hover:bg-gray-50 disabled:opacity-60"
          >
            <Sparkles size={17} /> {busy ? "Analyzing..." : "Detect with AI"}
          </button>
        </div>

        {analysis?.suggestedCompromises.length ? (
          <section className="mb-8 rounded-2xl border border-[#dce9df] bg-[#f5faf6] p-5">
            <h2 className="mb-4 flex items-center gap-2 font-bold text-[#174d42]">
              <Sparkles size={18} /> AI compromise suggestions
            </h2>
            <div className="space-y-4">
              {analysis.suggestedCompromises.map((suggestion, index) => (
                <article key={`${suggestion.conflictType}-${index}`} className="rounded-xl bg-white p-4">
                  <p className="text-xs font-semibold uppercase tracking-wide text-[#75a995]">
                    {readable(suggestion.conflictType)}
                  </p>
                  <p className="mt-1 text-sm font-semibold text-[#193b35]">{suggestion.suggestion}</p>
                  <p className="mt-2 text-sm text-gray-600">{suggestion.reasoning}</p>
                </article>
              ))}
            </div>
          </section>
        ) : null}

        <section className="mb-10">
          <h2 className="mb-4 flex items-center gap-2 text-xl font-bold text-[#193b35]">
            <AlertTriangle size={20} /> Conflicts
          </h2>
          {loading ? (
            <p className="text-sm text-gray-500">Loading conflicts...</p>
          ) : conflicts.length === 0 ? (
            <EmptyState text="No conflicts yet. Raise one or ask AI to compare member preferences." />
          ) : (
            <div className="space-y-4">
              {conflicts.map((conflict) => (
                <article key={conflict.id} className="rounded-2xl border border-gray-100 bg-white p-5 shadow-sm">
                  <div className="mb-3 flex flex-wrap items-center justify-between gap-3">
                    <div>
                      <h3 className="font-bold text-[#193b35]">{readable(conflict.type)} conflict</h3>
                      <p className="mt-1 text-xs text-gray-500">
                        Raised by {conflict.createdByName}
                        {conflict.aiDetected ? " · AI detected" : ""}
                      </p>
                    </div>
                    <span className={`rounded-full px-3 py-1 text-xs font-semibold ${
                      conflict.status === "RESOLVED"
                        ? "bg-[#e1eee7] text-[#174d42]"
                        : "bg-orange-50 text-orange-700"
                    }`}>
                      {readable(conflict.status)}
                    </span>
                  </div>
                  <p className="text-sm leading-6 text-gray-600">{conflict.description}</p>
                  {conflict.suggestedSolution && (
                    <p className="mt-3 rounded-lg bg-[#f5faf6] p-3 text-sm text-[#42665a]">
                      Suggested compromise: {conflict.suggestedSolution}
                    </p>
                  )}
                  {conflict.status === "OPEN" && (
                    <button
                      type="button"
                      onClick={() => {
                        setPollConflictId(String(conflict.id));
                        setShowPollModal(true);
                      }}
                      className="mt-4 text-sm font-semibold text-[#174d42] hover:underline"
                    >
                      Create a poll for this conflict
                    </button>
                  )}
                </article>
              ))}
            </div>
          )}
        </section>

        <section>
          <h2 className="mb-4 flex items-center gap-2 text-xl font-bold text-[#193b35]">
            <Vote size={20} /> Polls
          </h2>
          {loading ? (
            <p className="text-sm text-gray-500">Loading polls...</p>
          ) : polls.length === 0 ? (
            <EmptyState text="No polls yet. Create a poll linked to a conflict or start a standalone group vote." />
          ) : (
            <div className="space-y-5">
              {polls.map((poll) => (
                <article key={poll.id} className="rounded-2xl border border-gray-100 bg-white p-5 shadow-sm">
                  <div className="mb-4 flex flex-wrap items-start justify-between gap-3">
                    <div>
                      <h3 className="text-lg font-bold text-[#193b35]">{poll.question}</h3>
                      <p className="mt-1 text-xs text-gray-500">
                        {readable(poll.pollType)} · Created by {poll.createdByName}
                        {poll.deadline ? ` · Closes ${new Date(poll.deadline).toLocaleString()}` : ""}
                      </p>
                    </div>
                    <span className={`rounded-full px-3 py-1 text-xs font-semibold ${
                      poll.status === "OPEN"
                        ? "bg-emerald-50 text-emerald-700"
                        : "bg-gray-100 text-gray-600"
                    }`}>
                      {readable(poll.status)}
                    </span>
                  </div>

                  <div className="space-y-3">
                    {poll.options.map((option) => {
                      const selected = poll.myVoteOptionId === option.id;
                      return (
                        <button
                          key={option.id}
                          type="button"
                          disabled={poll.status === "CLOSED" || busy}
                          onClick={() => void castVote(poll.id, option.id)}
                          className={`block w-full rounded-xl border p-3 text-left transition ${
                            selected ? "border-[#174d42] bg-[#f5faf6]" : "border-gray-200"
                          } ${poll.status === "OPEN" ? "hover:border-[#75a995]" : "cursor-default"}`}
                        >
                          <div className="mb-2 flex items-center justify-between gap-3 text-sm">
                            <span className="font-medium text-gray-700">
                              {selected && <CheckCircle2 size={15} className="mr-1 inline text-[#174d42]" />}
                              {option.optionText}
                            </span>
                            <span className="shrink-0 text-xs text-gray-500">
                              {option.voteCount} vote{option.voteCount === 1 ? "" : "s"} · {Math.round(option.votePercentage)}%
                            </span>
                          </div>
                          <div className="h-2 overflow-hidden rounded-full bg-gray-100">
                            <div
                              className="h-full rounded-full bg-[#75a995] transition-all"
                              style={{ width: `${option.votePercentage}%` }}
                            />
                          </div>
                        </button>
                      );
                    })}
                  </div>
                  {poll.status === "OPEN" && (
                    <button
                      type="button"
                      disabled={busy}
                      onClick={() => void closePoll(poll.id)}
                      className="mt-4 rounded-lg border border-gray-200 px-4 py-2 text-sm font-semibold text-gray-600 hover:bg-gray-50 disabled:opacity-60"
                    >
                      Close poll
                    </button>
                  )}
                </article>
              ))}
            </div>
          )}
          <p className="mt-3 text-xs text-gray-500">Vote totals update live for connected trip members.</p>
        </section>
      </div>

      {showConflictModal && (
        <Modal title="Raise a conflict" onClose={() => setShowConflictModal(false)}>
          <form onSubmit={submitConflict} className="space-y-4">
            <label className="block text-sm font-medium text-gray-700">
              Conflict category
              <select
                value={conflictType}
                onChange={(event) => setConflictType(event.target.value as ConflictType)}
                className="form-input mt-2"
              >
                {conflictTypes.map((type) => (
                  <option key={type} value={type}>{readable(type)}</option>
                ))}
              </select>
            </label>
            <label className="block text-sm font-medium text-gray-700">
              What do members disagree about?
              <textarea
                required
                maxLength={4000}
                rows={4}
                value={conflictDescription}
                onChange={(event) => setConflictDescription(event.target.value)}
                className="form-input mt-2 resize-y"
              />
            </label>
            <ModalActions onCancel={() => setShowConflictModal(false)} busy={busy} />
          </form>
        </Modal>
      )}

      {showPollModal && (
        <Modal title="Create a poll" onClose={() => setShowPollModal(false)}>
          <form onSubmit={submitPoll} className="space-y-4">
            <label className="block text-sm font-medium text-gray-700">
              Question
              <input
                required
                maxLength={300}
                value={pollQuestion}
                onChange={(event) => setPollQuestion(event.target.value)}
                className="form-input mt-2"
                placeholder="Where should we stay?"
              />
            </label>
            <label className="block text-sm font-medium text-gray-700">
              Decision type
              <select
                value={pollType}
                onChange={(event) => setPollType(event.target.value as PollType)}
                className="form-input mt-2"
              >
                {pollTypes.map((type) => (
                  <option key={type} value={type}>{readable(type)}</option>
                ))}
              </select>
            </label>
            <label className="block text-sm font-medium text-gray-700">
              Link to a conflict (optional)
              <select
                value={pollConflictId}
                onChange={(event) => setPollConflictId(event.target.value)}
                className="form-input mt-2"
              >
                <option value="">Standalone poll</option>
                {conflicts
                  .filter((conflict) => conflict.status === "OPEN")
                  .map((conflict) => (
                    <option key={conflict.id} value={conflict.id}>
                      {readable(conflict.type)}: {conflict.description.slice(0, 80)}
                    </option>
                  ))}
              </select>
            </label>
            <label className="block text-sm font-medium text-gray-700">
              Options (one per line)
              <textarea
                required
                rows={4}
                value={pollOptionsText}
                onChange={(event) => setPollOptionsText(event.target.value)}
                className="form-input mt-2 resize-y"
                placeholder={"Option one\nOption two"}
              />
            </label>
            {pollType === "DATE" && (
              <p className="text-xs text-gray-500">
                Use YYYY-MM-DD to YYYY-MM-DD for each date option so the winning dates can update the trip.
              </p>
            )}
            {pollType === "BUDGET" && (
              <p className="text-xs text-gray-500">
                Use positive numeric budget options (for example, 25000).
              </p>
            )}
            <label className="block text-sm font-medium text-gray-700">
              Optional deadline
              <input
                type="datetime-local"
                value={pollDeadline}
                onChange={(event) => setPollDeadline(event.target.value)}
                className="form-input mt-2"
              />
            </label>
            <ModalActions onCancel={() => setShowPollModal(false)} busy={busy} />
          </form>
        </Modal>
      )}
    </div>
  );
}

function SummaryCard({ title, value }: { title: string; value: number }) {
  return (
    <div className="rounded-2xl border border-gray-100 bg-white p-5">
      <p className="text-sm text-gray-500">{title}</p>
      <p className="mt-2 text-3xl font-bold text-[#193b35]">{value}</p>
    </div>
  );
}

function EmptyState({ text }: { text: string }) {
  return <p className="rounded-xl border border-dashed border-gray-300 bg-white p-6 text-sm text-gray-600">{text}</p>;
}

function Modal({
  title,
  onClose,
  children,
}: {
  title: string;
  onClose: () => void;
  children: ReactNode;
}) {
  return (
    <div className="fixed inset-0 z-50 flex items-center justify-center bg-black/40 p-4">
      <div className="max-h-[90vh] w-full max-w-lg overflow-y-auto rounded-2xl bg-white p-6 shadow-xl">
        <div className="mb-5 flex items-center justify-between">
          <h2 className="text-xl font-bold text-[#193b35]">{title}</h2>
          <button type="button" onClick={onClose} aria-label="Close modal" className="text-gray-500 hover:text-gray-800">
            <X size={20} />
          </button>
        </div>
        {children}
      </div>
    </div>
  );
}

function ModalActions({ onCancel, busy }: { onCancel: () => void; busy: boolean }) {
  return (
    <div className="flex justify-end gap-3 pt-2">
      <button type="button" onClick={onCancel} className="rounded-lg border border-gray-200 px-4 py-2 text-sm text-gray-600">
        Cancel
      </button>
      <button
        type="submit"
        disabled={busy}
        className="rounded-lg bg-[#174d42] px-5 py-2 text-sm font-semibold text-white disabled:opacity-60"
      >
        {busy ? "Saving..." : "Create"}
      </button>
    </div>
  );
}
