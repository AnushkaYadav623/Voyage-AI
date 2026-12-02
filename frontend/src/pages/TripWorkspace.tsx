import { useEffect, useState } from "react";
import { Link, useParams } from "react-router-dom";
import {
  ArrowLeft, ArrowRight, CalendarDays, Copy, Heart, MapPin, MessageCircleWarning,
  Plane, Receipt, Route, Settings, Sparkles, UserPlus, Users, Vote, Wallet,
} from "lucide-react";
import MemberAvatars from "../components/MemberAvatars";
import TripMap from "../components/TripMap";
import { getApiErrorMessage } from "../services/api";
import { generateInvitation, getTrip, getTripMembers, getTripMetadata } from "../services/tripService";
import type { Member, Trip, TripMetadata } from "../types";

const modules = [
  { title: "Trip Preferences", description: "Share your budget and travel interests.", icon: Heart, path: "preferences", action: "Set preferences" },
  { title: "AI Recommendations", description: "Explore AI-generated destinations.", icon: Sparkles, path: "recommendations", action: "Explore ideas" },
  { title: "Group Voting", description: "Create polls and decide together.", icon: Vote, path: "voting", action: "Open polls" },
  { title: "Conflict Resolution", description: "Analyze differences and compare compromises.", icon: MessageCircleWarning, path: "conflicts", action: "Analyze conflicts" },
  { title: "Trip Itinerary", description: "Generate and explore a day-wise plan.", icon: Route, path: "itinerary", action: "View itinerary" },
  { title: "Group Expenses", description: "Track shared costs and settle your share.", icon: Receipt, path: "expenses", action: "Manage expenses" },
];

export default function TripWorkspace() {
  const { tripId } = useParams();
  const id = Number(tripId);
  const [trip, setTrip] = useState<Trip | null>(null);
  const [members, setMembers] = useState<Member[]>([]);
  const [metadata, setMetadata] = useState<TripMetadata | null>(null);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState("");
  const [invitationCode, setInvitationCode] = useState("");
  const [feedback, setFeedback] = useState("");
  const [inviteLoading, setInviteLoading] = useState(false);

  useEffect(() => {
    let active = true;
    const request = Number.isInteger(id) && id > 0
      ? Promise.all([getTrip(id), getTripMembers(id)])
      : Promise.reject(new Error("Invalid trip identifier."));
    request
      .then(([tripData, memberData]) => {
        if (!active) return;
        setTrip(tripData);
        setMembers(memberData);
        setMetadata(getTripMetadata(tripData.description || ""));
        setInvitationCode(tripData.invitationCode || "");
      })
      .catch((requestError: unknown) => {
        if (active) setError(getApiErrorMessage(requestError));
      })
      .finally(() => {
        if (active) setLoading(false);
      });
    return () => { active = false; };
  }, [id]);

  const createInvite = async () => {
    setInviteLoading(true);
    setFeedback("");
    try {
      const result = await generateInvitation(id);
      setInvitationCode(result.invitationCode);
      setFeedback("Invitation code ready to share.");
    } catch (requestError: unknown) {
      setFeedback(getApiErrorMessage(requestError));
    } finally {
      setInviteLoading(false);
    }
  };

  const copyInvite = async () => {
    try {
      await navigator.clipboard.writeText(invitationCode);
      setFeedback("Invitation code copied.");
    } catch {
      setFeedback("Clipboard access failed. Select and copy the code manually.");
    }
  };

  if (loading) return <div className="state-panel min-h-screen" role="status">Loading trip workspace…</div>;
  if (error || !trip || !metadata) {
    return <div className="state-panel min-h-screen" role="alert"><h1 className="text-xl font-bold">Unable to open trip</h1><p className="mt-2 text-sm text-gray-600">{error || "Trip details were not returned."}</p><Link to="/dashboard" className="mt-5 inline-block font-semibold text-[#174d42]">Back to Dashboard</Link></div>;
  }

  const dateLabel = trip.startDate && trip.endDate
    ? `${formatDate(trip.startDate)} – ${formatDate(trip.endDate)}`
    : "Dates to be planned";

  return (
    <div className="app-page px-5 py-8 md:px-10">
      <main className="mx-auto max-w-7xl">
        <Link to="/dashboard" className="inline-flex items-center gap-2 text-sm font-semibold text-[#174d42]"><ArrowLeft size={17} />Back to Dashboard</Link>
        <section className="relative mt-7 overflow-hidden rounded-[28px] bg-[#174d42] p-7 text-white shadow-lg md:p-10">
          <div className="absolute -right-12 -top-20 h-72 w-72 rounded-full border-[35px] border-white/5" />
          <div className="relative z-10">
            <div className="flex flex-wrap items-center justify-between gap-4">
              <div className="inline-flex items-center gap-2 rounded-full bg-white/10 px-4 py-2 text-xs font-semibold text-emerald-100"><Plane size={14} />YOUR GROUP ADVENTURE</div>
              <Link to={`/modify-trip/${id}`} className="workspace-edit-button"><Settings size={17} />Modify Trip</Link>
            </div>
            <h1 className="mt-5 text-3xl font-bold md:text-4xl">{trip.name}</h1>
            <p className="mt-3 flex items-center gap-2 text-sm text-emerald-100"><MapPin size={17} />{metadata.destination || "Destination to be decided"}</p>
            <div className="mt-7 flex flex-wrap items-center gap-3">
              <InfoCard label="Travel dates" value={dateLabel} />
              <InfoCard label="Group budget" value={metadata.budget ? `₹${metadata.budget.toLocaleString("en-IN")}` : "Not set"} />
              <InfoCard label="Members" value={`${trip.memberCount} active`} />
              <span className="rounded-xl border border-white/15 bg-white/5 px-4 py-3 text-xs font-semibold text-emerald-100">{formatStatus(trip.status)}</span>
            </div>
          </div>
          <Plane className="absolute bottom-8 right-10 hidden h-28 w-28 rotate-[-15deg] text-white/10 md:block" />
        </section>

        <section className="mt-8 grid gap-5 lg:grid-cols-[1.2fr_0.8fr]">
          <TripMap location={metadata.destination} />
          <div className="rounded-2xl border border-[#e8ece7] bg-white p-6 shadow-sm">
            <div className="flex items-start justify-between gap-4">
              <div><h2 className="font-bold text-[#193b35]">Your travel group</h2><p className="mt-1 text-sm text-gray-500">{members.length} member{members.length === 1 ? "" : "s"} in this workspace</p></div>
              <Users className="text-[#75a995]" />
            </div>
            <div className="mt-5"><MemberAvatars members={members} /></div>
            <div className="mt-6 border-t border-gray-100 pt-5">
              <div className="flex items-center gap-2 font-bold text-[#193b35]"><UserPlus size={18} />Invite friends</div>
              <p className="mt-2 text-sm text-gray-500">Share a trip invitation code with your group.</p>
              <div className="mt-4 flex flex-wrap gap-2">
                {invitationCode ? <><code className="rounded-lg border border-dashed border-[#75a995] bg-[#f6f8f5] px-4 py-2 font-bold tracking-widest text-[#174d42]">{invitationCode}</code><button type="button" onClick={copyInvite} className="inline-flex items-center gap-2 rounded-lg bg-[#174d42] px-4 py-2 text-sm font-semibold text-white"><Copy size={15} />Copy</button></> : <button type="button" onClick={createInvite} disabled={inviteLoading} className="rounded-lg bg-[#174d42] px-4 py-2 text-sm font-semibold text-white disabled:opacity-60">{inviteLoading ? "Creating…" : "Generate invite code"}</button>}
              </div>
              {feedback && <p role="status" className="mt-3 text-sm text-gray-600">{feedback}</p>}
            </div>
          </div>
        </section>

        <section className="mt-9 grid gap-4 sm:grid-cols-3">
          <Overview icon={<CalendarDays size={20} />} title="Trip dates" value={dateLabel} />
          <Overview icon={<Users size={20} />} title="Group members" value={`${members.length} members`} />
          <Overview icon={<Wallet size={20} />} title="Estimated group budget" value={metadata.budget ? `₹${metadata.budget.toLocaleString("en-IN")}` : "Not set"} />
        </section>

        <section className="mt-10 pb-12">
          <div className="mb-5"><h2 className="text-xl font-bold text-[#193b35]">Plan this trip together</h2><p className="mt-1 text-sm text-gray-500">Live planning tools connected to your trip workspace.</p></div>
          <div className="grid gap-5 sm:grid-cols-2 lg:grid-cols-3">
            {modules.map(({ title, description, icon: Icon, path, action }) => (
              <Link key={path} to={`/${path}/${id}`} className="group rounded-2xl border border-[#e8ece7] bg-white p-6 shadow-sm transition hover:-translate-y-1 hover:shadow-md">
                <div className="flex h-12 w-12 items-center justify-center rounded-xl bg-[#e1eee7] text-[#174d42] group-hover:bg-[#174d42] group-hover:text-white"><Icon size={23} /></div>
                <h3 className="mt-5 font-bold text-[#193b35]">{title}</h3><p className="mt-2 min-h-10 text-sm leading-6 text-gray-500">{description}</p>
                <span className="mt-5 inline-flex items-center gap-2 text-sm font-semibold text-[#174d42]">{action}<ArrowRight size={16} /></span>
              </Link>
            ))}
          </div>
        </section>
      </main>
    </div>
  );
}

function formatDate(value: string) {
  return new Date(`${value}T00:00:00`).toLocaleDateString("en-IN", { day: "numeric", month: "short", year: "numeric" });
}

function formatStatus(value: string) {
  return value.toLowerCase().replace(/_/g, " ").replace(/^\w/, (letter) => letter.toUpperCase());
}

function InfoCard({ label, value }: { label: string; value: string }) {
  return <div className="rounded-xl bg-white/10 px-4 py-3"><p className="text-xs text-emerald-100">{label}</p><p className="mt-1 text-sm font-semibold">{value}</p></div>;
}

function Overview({ icon, title, value }: { icon: React.ReactNode; title: string; value: string }) {
  return <div className="rounded-2xl border border-[#e8ece7] bg-white p-5 shadow-sm"><div className="flex h-11 w-11 items-center justify-center rounded-xl bg-[#e1eee7] text-[#174d42]">{icon}</div><p className="mt-4 text-sm text-gray-500">{title}</p><h3 className="mt-1 font-bold text-[#193b35]">{value}</h3></div>;
}
