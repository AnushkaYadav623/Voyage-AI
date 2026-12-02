import { useEffect, useState } from "react";
import { Link, useParams } from "react-router-dom";
import { ArrowLeft, CheckCircle2, Plus, Vote } from "lucide-react";
import { closePoll, castVote, createPoll, getPolls } from "../services/collaborationService";
import { getApiErrorMessage } from "../services/api";
import type { Poll } from "../types";

const pollTypes: Poll["pollType"][] = ["DESTINATION", "ACTIVITY", "ACCOMMODATION", "DATE", "GENERAL"];

export default function Voting() {
  const { tripId } = useParams();
  const id = Number(tripId);
  const [polls, setPolls] = useState<Poll[]>([]);
  const [question, setQuestion] = useState("");
  const [type, setType] = useState<Poll["pollType"]>("DESTINATION");
  const [optionsText, setOptionsText] = useState("");
  const [loading, setLoading] = useState(true);
  const [saving, setSaving] = useState(false);
  const [votingPollId, setVotingPollId] = useState<number | null>(null);
  const [error, setError] = useState("");
  const [message, setMessage] = useState("");

  useEffect(() => {
    let active = true;
    getPolls(id)
      .then((data) => { if (active) setPolls(data); })
      .catch((requestError: unknown) => { if (active) setError(getApiErrorMessage(requestError)); })
      .finally(() => { if (active) setLoading(false); });
    return () => { active = false; };
  }, [id]);

  const handleCreate = async (event: React.FormEvent<HTMLFormElement>) => {
    event.preventDefault();
    setError("");
    setMessage("");
    const options = optionsText.split(/\r?\n/).map((option) => option.trim()).filter(Boolean);
    if (options.length < 2) {
      setError("Add at least two poll options, one per line.");
      return;
    }
    setSaving(true);
    try {
      const created = await createPoll(id, { question: question.trim(), pollType: type, options });
      setPolls((current) => [created, ...current]);
      setQuestion("");
      setOptionsText("");
      setMessage("Poll created and shared with trip members.");
    } catch (requestError: unknown) {
      setError(getApiErrorMessage(requestError));
    } finally {
      setSaving(false);
    }
  };

  const vote = async (poll: Poll, optionId: number) => {
    setError("");
    setVotingPollId(poll.id);
    try {
      const updated = await castVote(id, poll.id, optionId);
      setPolls((current) => current.map((item) => item.id === updated.id ? updated : item));
      try {
        setPolls(await getPolls(id));
      } catch (requestError: unknown) {
        setError(`Your vote was recorded, but the latest results could not be refreshed. ${getApiErrorMessage(requestError)}`);
      }
    } catch (requestError: unknown) {
      setError(getApiErrorMessage(requestError));
    } finally {
      setVotingPollId(null);
    }
  };

  const finishPoll = async (pollId: number) => {
    setError("");
    try {
      const updated = await closePoll(id, pollId);
      setPolls((current) => current.map((item) => item.id === updated.id ? updated : item));
    } catch (requestError: unknown) {
      setError(getApiErrorMessage(requestError));
    }
  };

  return (
    <div className="app-page px-4 py-10">
      <main className="mx-auto max-w-4xl">
        <Link to={`/trips/${tripId}`} className="mb-6 inline-flex items-center gap-2 text-sm font-medium text-[#174d42]"><ArrowLeft size={17} />Back to Trip Workspace</Link>
        <header className="page-heading mb-8"><div className="page-kicker"><Vote size={18} /><span>Decide Together</span></div><h1 className="page-title">Group Voting</h1><p className="page-description">Create shared polls and cast or change your vote.</p></header>
        {error && <p role="alert" className="mb-5 rounded-xl bg-red-50 p-4 text-sm text-red-700">{error}</p>}
        {message && <p role="status" className="mb-5 rounded-xl bg-[#e1eee7] p-4 text-sm text-[#174d42]">{message}</p>}
        <form onSubmit={handleCreate} className="surface-card mb-8 space-y-4 rounded-2xl p-5 md:p-6">
          <div className="flex items-center gap-2"><Plus size={19} className="text-[#174d42]" /><h2 className="font-bold text-[#193b35]">Create a poll</h2></div>
          <label className="block"><span className="mb-2 block text-sm font-semibold text-gray-700">Question</span><input required maxLength={300} value={question} onChange={(event) => setQuestion(event.target.value)} placeholder="Where should we go?" className="form-input" /></label>
          <div className="grid gap-4 sm:grid-cols-2">
            <label className="block"><span className="mb-2 block text-sm font-semibold text-gray-700">Poll type</span><select value={type} onChange={(event) => setType(event.target.value as Poll["pollType"])} className="form-input">{pollTypes.map((option) => <option key={option} value={option}>{formatType(option)}</option>)}</select></label>
            <label className="block"><span className="mb-2 block text-sm font-semibold text-gray-700">Options (one per line)</span><textarea required value={optionsText} onChange={(event) => setOptionsText(event.target.value)} rows={3} placeholder={"Goa\nManali"} className="form-input resize-y" /></label>
          </div>
          <button type="submit" disabled={saving} className="rounded-xl bg-[#174d42] px-5 py-3 text-sm font-semibold text-white disabled:opacity-60">{saving ? "Creating…" : "Create shared poll"}</button>
        </form>

        <section className="space-y-5">
          {loading ? <div className="state-panel" role="status">Loading polls…</div> : polls.length === 0 ? <div className="state-panel"><Vote size={28} className="mx-auto text-[#75a995]" /><h2 className="mt-4 font-bold text-[#193b35]">No polls yet</h2><p className="mt-2 text-sm text-gray-500">Create a poll to start a shared group decision.</p></div> : polls.map((poll) => {
            const totalVotes = poll.options.reduce((total, option) => total + option.voteCount, 0);
            return (
              <article key={poll.id} className="surface-card rounded-2xl p-5 md:p-7">
                <div className="flex flex-wrap items-start justify-between gap-3"><div><p className="flex flex-wrap items-center gap-2 text-xs font-semibold uppercase tracking-wide text-[#75a995]"><span>{formatType(poll.pollType)}</span><span className={`status-pill ${poll.status === "OPEN" ? "status-pill-open" : "status-pill-closed"}`}>{poll.status}</span></p><h2 className="mt-3 text-xl font-bold text-[#193b35]">{poll.question}</h2><p className="mt-1 text-xs text-gray-500">Created by {poll.createdByName} · {totalVotes} vote{totalVotes === 1 ? "" : "s"}</p></div>
                  {poll.status === "OPEN" && <button type="button" onClick={() => finishPoll(poll.id)} className="rounded-lg border border-gray-200 px-3 py-2 text-xs font-semibold text-gray-600 hover:bg-gray-50">Close poll</button>}
                </div>
                <div className="mt-5 space-y-3">
                  {poll.options.map((option) => {
                    const selected = poll.selectedOptionId === option.id;
                    const percent = totalVotes ? Math.round((option.voteCount / totalVotes) * 100) : 0;
                    return (
                      <div key={option.id}>
                        <button type="button" disabled={poll.status !== "OPEN" || votingPollId === poll.id} onClick={() => vote(poll, option.id)} className={`flex w-full items-center justify-between gap-4 rounded-xl border p-4 text-left transition ${selected ? "border-[#174d42] bg-[#e1eee7]" : "border-gray-200 hover:border-[#75a995]"} disabled:cursor-default`}>
                          <span className="flex items-center gap-2 font-medium text-[#193b35]">{selected && <CheckCircle2 size={17} className="text-[#174d42]" />}{option.optionText}</span>
                          <span className="shrink-0 text-sm font-semibold text-[#174d42]">{votingPollId === poll.id ? "Updating…" : `${option.voteCount} · ${percent}%`}</span>
                        </button>
                        <div className="mt-1 h-1.5 overflow-hidden rounded-full bg-gray-100"><div className="h-full rounded-full bg-[#75a995] transition-all" style={{ width: `${percent}%` }} /></div>
                        {option.voters.length > 0 && (
                          <div className="mt-3 flex flex-wrap items-center gap-2" aria-label={`Voters for ${option.optionText}`}>
                            <span className="text-[11px] font-semibold text-gray-500">Voted by</span>
                            {option.voters.map((voter) => (
                              <span key={voter.userId} className="voter-chip">
                                <span className="voter-chip-avatar" aria-hidden="true">{getInitials(voter.name)}</span>{voter.name}
                              </span>
                            ))}
                          </div>
                        )}
                      </div>
                    );
                  })}
                </div>
                {poll.deadline && <p className="mt-4 text-xs text-gray-500">Closes {new Date(poll.deadline).toLocaleString()}</p>}
              </article>
            );
          })}
        </section>
      </main>
    </div>
  );
}

function formatType(type: string) {
  return type.toLowerCase().replace(/_/g, " ").replace(/^\w/, (letter) => letter.toUpperCase());
}

function getInitials(name: string) {
  return name.split(/\s+/).filter(Boolean).slice(0, 2).map((part) => part[0]).join("").toUpperCase();
}
