import { useCallback, useEffect, useRef, useState, type FormEvent, type KeyboardEvent } from "react";
import { Link, useParams, useSearchParams } from "react-router-dom";
import {
  CalendarDays,
  Check,
  Copy,
  Heart,
  MessageCircle,
  MessageCircleWarning,
  Plane,
  Receipt,
  Route,
  Settings,
  Sparkles,
  Users,
  Wallet,
  X,
} from "lucide-react";
import { useAuth } from "../context/AuthContext";
import { useTripSocket, useTripSyncListener } from "../hooks/useTripSocket";
import api, { getTripById } from "../services/api";
import type { ChatMessage, Trip, TripMemberRecord } from "../types";
import Preferences from "./Preferences";
import Conflicts from "./Conflicts";
import Itinerary from "./Itinerary";
import Expenses from "./Expenses";

interface ApiResponse<T> {
  data: T;
}

const tabs = [
  { id: "overview", label: "Overview & Preferences", icon: Heart },
  { id: "conflicts", label: "Conflicts & Polls", icon: MessageCircleWarning },
  { id: "itinerary", label: "Group Itinerary", icon: Route },
  { id: "compare", label: "AI Price Compare", icon: Sparkles },
  { id: "expenses", label: "Group Expenses", icon: Receipt },
] as const;

type WorkspaceTab = (typeof tabs)[number]["id"];

function isWorkspaceTab(value: string | null): value is WorkspaceTab {
  return tabs.some((tab) => tab.id === value);
}

export default function TripWorkspace() {
  const { tripId } = useParams();
  const { user } = useAuth();
  const [searchParams, setSearchParams] = useSearchParams();
  const [trip, setTrip] = useState<Trip | null>(null);
  const [members, setMembers] = useState<TripMemberRecord[]>([]);
  const [loadedTripId, setLoadedTripId] = useState<string | null>(null);
  const [error, setError] = useState("");
  const [copyStatus, setCopyStatus] = useState("");
  const [chatOpen, setChatOpen] = useState(true);
  const activeTab = isWorkspaceTab(searchParams.get("tab"))
    ? searchParams.get("tab") as WorkspaceTab
    : "overview";
  const chat = useTripSocket(tripId);

  const refreshTrip = useCallback(async (id: string) => {
    const [tripResponse, membersResponse] = await Promise.all([
      getTripById(id),
      api.get<ApiResponse<TripMemberRecord[]>>(`/trips/${id}/members`),
    ]);
    setTrip(tripResponse);
    setMembers(membersResponse.data.data);
  }, []);

  useEffect(() => {
    if (!tripId) return;
    let active = true;
    Promise.all([
      getTripById(tripId),
      api.get<ApiResponse<TripMemberRecord[]>>(`/trips/${tripId}/members`),
    ])
      .then(([tripResponse, membersResponse]) => {
        if (!active) return;
        setTrip(tripResponse);
        setMembers(membersResponse.data.data);
      })
      .catch(() => {
        if (active) setError("Unable to load this trip. Please try again.");
      })
      .finally(() => {
        if (active) setLoadedTripId(tripId);
      });
    return () => {
      active = false;
    };
  }, [tripId]);

  useTripSyncListener(tripId, () => {
    if (!tripId) return;
    void refreshTrip(tripId).catch(() => setError("Unable to refresh trip details."));
  });

  if (!tripId) {
    return (
      <WorkspaceMessage message="Trip ID is missing.">
        <Link to="/dashboard" className="mt-5 inline-block text-[#174d42]">Back to Dashboard</Link>
      </WorkspaceMessage>
    );
  }

  if (loadedTripId !== tripId) return <WorkspaceMessage message="Loading trip workspace..." />;
  if (!trip) {
    return (
      <WorkspaceMessage message={error || "This trip does not exist or you do not have access to it."}>
        <Link to="/dashboard" className="mt-5 inline-block text-[#174d42]">Back to Dashboard</Link>
      </WorkspaceMessage>
    );
  }

  const myMembership = members.find((member) => member.userId === user?.id);
  const isAdmin = myMembership?.role === "ADMIN";
  const copyInviteCode = async () => {
    setCopyStatus("");
    try {
      await navigator.clipboard.writeText(trip.invitationCode);
      setCopyStatus("Invite code copied.");
    } catch {
      setCopyStatus("Copy failed. Select the invite code to copy it manually.");
    }
  };
  const chooseTab = (tab: WorkspaceTab) => setSearchParams({ tab });
  const formatDate = (value: string | null) =>
    value
      ? new Date(`${value}T00:00:00`).toLocaleDateString("en-IN", {
          day: "numeric",
          month: "short",
          year: "numeric",
        })
      : "Not set";
  const datePill = trip.startDate || trip.endDate
    ? `${formatDate(trip.startDate)} – ${formatDate(trip.endDate)}`
    : "Dates not set";

  return (
    <div className="min-h-screen bg-[#f6f8f5] px-4 py-5 md:px-8">
      <main className="mx-auto max-w-[1500px]">
        <div className="mb-4 flex items-center justify-between gap-3">
          <Link to="/dashboard" className="text-sm font-semibold text-[#174d42] hover:underline">
            ← All trips
          </Link>
          <button
            type="button"
            onClick={() => setChatOpen((open) => !open)}
            className="inline-flex items-center gap-2 rounded-xl border border-[#dce8df] bg-white px-4 py-2 text-sm font-semibold text-[#174d42]"
            aria-expanded={chatOpen}
          >
            <MessageCircle size={17} />
            {chatOpen ? "Hide group chat" : "Group chat"}
          </button>
        </div>

        <header className="rounded-3xl bg-[#174d42] p-6 text-white shadow-lg md:p-8">
          <div className="flex flex-wrap items-start justify-between gap-5">
            <div className="min-w-0">
              <div className="flex items-center gap-2 text-xs font-semibold uppercase tracking-widest text-emerald-100">
                <Plane size={15} /> Trip command center
              </div>
              <h1 className="mt-3 text-3xl font-bold md:text-4xl">{trip.name}</h1>
              <p className="mt-2 flex items-center gap-2 text-sm text-emerald-100">
                <Users size={16} /> {members.length} group member{members.length === 1 ? "" : "s"}
              </p>
            </div>

            <div className="flex flex-wrap items-center gap-2">
              <span className="rounded-lg bg-white/10 px-3 py-2 text-sm font-semibold">
                Invite code: <span className="select-all font-mono tracking-widest">{trip.invitationCode}</span>
              </span>
              <button
                type="button"
                onClick={() => void copyInviteCode()}
                className="inline-flex items-center gap-2 rounded-lg bg-white px-3 py-2 text-sm font-semibold text-[#174d42] hover:bg-emerald-50"
              >
                {copyStatus === "Invite code copied." ? <Check size={16} /> : <Copy size={16} />}
                Copy
              </button>
              {isAdmin && (
                <Link
                  to={`/modify-trip/${tripId}`}
                  className="inline-flex items-center gap-2 rounded-lg border border-white/30 px-3 py-2 text-sm font-semibold text-white hover:bg-white/10"
                >
                  <Settings size={16} /> Modify trip
                </Link>
              )}
            </div>
          </div>

          {copyStatus && <p role="status" className="mt-3 text-xs text-emerald-100">{copyStatus}</p>}

          <div className="mt-6 grid gap-3 sm:grid-cols-3">
            <LockedPill icon={<Plane size={16} />} label="Locked-in destination" value={trip.destination || "Not set"} />
            <LockedPill icon={<CalendarDays size={16} />} label="Locked-in dates" value={datePill} />
            <LockedPill icon={<Wallet size={16} />} label="Group budget" value={trip.budget == null ? "Not set" : `₹${trip.budget.toLocaleString("en-IN")}`} />
          </div>

          <div className="mt-5">
            <p className="mb-2 text-xs font-semibold uppercase tracking-wide text-emerald-100">Members</p>
            <div className="flex flex-wrap gap-2">
              {members.map((member) => (
                <span key={member.id} className="rounded-full bg-white/10 px-3 py-1.5 text-sm text-white">
                  {member.userName}{member.userId === user?.id ? " (you)" : ""}
                  {member.role === "ADMIN" ? " · Admin" : ""}
                </span>
              ))}
            </div>
          </div>
        </header>

        <nav aria-label="Trip sections" className="mt-5 flex gap-2 overflow-x-auto rounded-2xl border border-[#e8ece7] bg-white p-2">
          {tabs.map(({ id, label, icon: Icon }) => (
            <button
              key={id}
              type="button"
              onClick={() => chooseTab(id)}
              aria-current={activeTab === id ? "page" : undefined}
              className={`inline-flex shrink-0 items-center gap-2 rounded-xl px-4 py-3 text-sm font-semibold transition ${
                activeTab === id ? "bg-[#174d42] text-white" : "text-gray-600 hover:bg-[#e1eee7] hover:text-[#174d42]"
              }`}
            >
              <Icon size={17} /> {label}
            </button>
          ))}
        </nav>

        {error && (
          <div role="alert" className="mt-4 flex items-center justify-between rounded-xl bg-red-50 p-3 text-sm text-red-700">
            {error}
            <button type="button" onClick={() => setError("")} aria-label="Dismiss error"><X size={16} /></button>
          </div>
        )}

        <div className={`mt-5 grid items-start gap-5 ${chatOpen ? "lg:grid-cols-[minmax(0,1fr)_350px]" : "grid-cols-1"}`}>
          <section className="min-w-0 rounded-2xl border border-[#e8ece7] bg-white p-4 shadow-sm md:p-6">
            {activeTab === "overview" && (
              <>
                <div className="mb-6 grid gap-4 sm:grid-cols-3">
                  <OverviewCard title="Trip duration" value={trip.startDate && trip.endDate ? `${Math.max(1, Math.round((new Date(`${trip.endDate}T00:00:00`).getTime() - new Date(`${trip.startDate}T00:00:00`).getTime()) / 86400000) + 1)} days` : "Not set"} />
                  <OverviewCard title="Group members" value={`${members.length} travelers`} />
                  <OverviewCard title="Trip status" value={trip.status.toLowerCase()} />
                </div>
                {trip.description && <p className="mb-6 rounded-xl bg-[#f6f8f5] p-4 text-sm leading-6 text-gray-600">{trip.description}</p>}
                <Preferences embedded />
              </>
            )}
            {activeTab === "conflicts" && <Conflicts embedded />}
            {activeTab === "itinerary" && <Itinerary embeddedSection="itinerary" />}
            {activeTab === "compare" && <Itinerary embeddedSection="compare" />}
            {activeTab === "expenses" && <Expenses embedded />}
          </section>

          {chatOpen && (
            <ChatPanel
              tripId={tripId}
              currentUserId={user?.id}
              messages={chat.messages}
              status={chat.connectionStatus}
              error={chat.error}
              sendMessage={chat.sendMessage}
              onClose={() => setChatOpen(false)}
            />
          )}
        </div>
      </main>
    </div>
  );
}

function LockedPill({ icon, label, value }: { icon: React.ReactNode; label: string; value: string }) {
  return (
    <div className="rounded-xl bg-white/10 px-4 py-3">
      <p className="flex items-center gap-2 text-xs text-emerald-100">{icon}{label}</p>
      <p className="mt-1 font-semibold text-white">{value}</p>
    </div>
  );
}

function OverviewCard({ title, value }: { title: string; value: string }) {
  return (
    <div className="rounded-xl bg-[#f6f8f5] p-4">
      <p className="text-xs font-medium uppercase tracking-wide text-gray-500">{title}</p>
      <p className="mt-2 text-lg font-bold capitalize text-[#193b35]">{value}</p>
    </div>
  );
}

function ChatPanel({
  tripId,
  currentUserId,
  messages,
  status,
  error,
  sendMessage,
  onClose,
}: {
  tripId: string;
  currentUserId?: number;
  messages: ChatMessage[];
  status: "connecting" | "connected" | "disconnected";
  error: string;
  sendMessage: (content: string) => Promise<ChatMessage>;
  onClose: () => void;
}) {
  const [draft, setDraft] = useState("");
  const [sendError, setSendError] = useState("");
  const [sending, setSending] = useState(false);
  const messageListRef = useRef<HTMLDivElement>(null);

  useEffect(() => {
    messageListRef.current?.scrollTo({ top: messageListRef.current.scrollHeight, behavior: "smooth" });
  }, [messages]);

  const submitMessage = async (event: FormEvent<HTMLFormElement>) => {
    event.preventDefault();
    const content = draft.trim();
    if (!content) return;
    setSending(true);
    setSendError("");
    try {
      await sendMessage(content);
      setDraft("");
    } catch {
      setSendError("Message could not be sent. Try again.");
    } finally {
      setSending(false);
    }
  };

  const handleKeyDown = (event: KeyboardEvent<HTMLTextAreaElement>) => {
    if (event.key === "Enter" && !event.shiftKey) {
      event.preventDefault();
      event.currentTarget.form?.requestSubmit();
    }
  };

  return (
    <aside className="flex max-h-[calc(100vh-2rem)] min-h-[480px] flex-col overflow-hidden rounded-2xl border border-[#e8ece7] bg-white shadow-sm lg:sticky lg:top-4">
      <header className="flex items-center justify-between border-b border-gray-100 p-4">
        <div>
          <h2 className="font-bold text-[#193b35]">Group Chat</h2>
          <p className="mt-1 flex items-center gap-1.5 text-xs text-gray-500">
            <span className={`h-2 w-2 rounded-full ${status === "connected" ? "bg-emerald-500" : "bg-gray-300"}`} />
            {status === "connected" ? "Live" : status === "connecting" ? "Connecting…" : "Offline"}
          </p>
        </div>
        <button type="button" onClick={onClose} aria-label="Collapse group chat" className="rounded-lg p-2 text-gray-500 hover:bg-gray-100"><X size={17} /></button>
      </header>

      {(error || sendError) && <p role="alert" className="border-b border-red-100 bg-red-50 px-4 py-2 text-xs text-red-700">{sendError || error}</p>}

      <div ref={messageListRef} className="flex-1 space-y-3 overflow-y-auto p-4" aria-live="polite">
        {messages.length === 0 ? (
          <p className="py-10 text-center text-sm text-gray-500">No messages yet. Start the group conversation.</p>
        ) : messages.map((message) => {
          const ownMessage = message.senderUserId === currentUserId;
          return (
            <article key={`${tripId}-${message.id}`} className={`flex ${ownMessage ? "justify-end" : "justify-start"}`}>
              <div className={`max-w-[88%] rounded-2xl px-3 py-2 ${ownMessage ? "bg-[#174d42] text-white" : "bg-[#f2f5f1] text-[#193b35]"}`}>
                {!ownMessage && <p className="mb-1 text-xs font-semibold">{message.senderName}</p>}
                <p className="whitespace-pre-wrap break-words text-sm">{message.content}</p>
                <time className={`mt-1 block text-right text-[10px] ${ownMessage ? "text-emerald-100" : "text-gray-400"}`}>
                  {new Date(message.sentAt).toLocaleTimeString([], { hour: "numeric", minute: "2-digit" })}
                </time>
              </div>
            </article>
          );
        })}
      </div>

      <form onSubmit={(event) => void submitMessage(event)} className="border-t border-gray-100 p-3">
        <textarea
          value={draft}
          onChange={(event) => setDraft(event.target.value)}
          onKeyDown={handleKeyDown}
          maxLength={2000}
          rows={2}
          aria-label="Write a group chat message"
          placeholder="Message the group…"
          className="form-input resize-none"
        />
        <div className="mt-2 flex items-center justify-between gap-3">
          <span className="text-[10px] text-gray-400">Enter to send · Shift+Enter for a new line</span>
          <button type="submit" disabled={sending || !draft.trim()} className="rounded-lg bg-[#174d42] px-3 py-2 text-xs font-semibold text-white disabled:opacity-50">
            {sending ? "Sending…" : "Send"}
          </button>
        </div>
      </form>
    </aside>
  );
}

function WorkspaceMessage({ message, children }: { message: string; children?: React.ReactNode }) {
  return (
    <div className="flex min-h-screen flex-col items-center justify-center bg-[#f6f8f5] px-5 text-center">
      <p className="text-gray-600">{message}</p>
      {children}
    </div>
  );
}
