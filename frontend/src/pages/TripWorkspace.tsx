
import { useEffect, useState } from "react";
import { Link, useParams } from "react-router-dom";
import {
  ArrowLeft,
  ArrowRight,
  CalendarDays,
  MapPin,
  Users,
  Wallet,
  Copy,
  Sparkles,
  Settings,
  Heart,
  Vote,
  Route,
  Receipt,
  MessageCircleWarning,
  Plane,
  UserPlus,
} from "lucide-react";
import { getTripById } from "../services/api";
import type { Trip } from "../types";

const planningModules = [
  {
    title: "Trip Preferences",
    description: "Share your budget and travel interests.",
    icon: Heart,
    path: "preferences",
    status: "Start planning",
  },
  {
    title: "AI Recommendations",
    description: "Explore destinations and activities suggested by AI.",
    icon: Sparkles,
    path: "recommendations",
    status: "Explore ideas",
  },
  {
    title: "Group Voting",
    description: "Vote together and choose what everyone prefers.",
    icon: Vote,
    path: "voting",
    status: "Cast your vote",
  },
  {
    title: "Conflict Resolution",
    description: "Find compromises when opinions differ.",
    icon: MessageCircleWarning,
    path: "conflicts",
    status: "View conflicts",
  },
  {
    title: "Trip Itinerary",
    description: "Organize your activities into a day-wise plan.",
    icon: Route,
    path: "itinerary",
    status: "View itinerary",
  },
  {
    title: "Group Expenses",
    description: "Track and split expenses with your friends.",
    icon: Receipt,
    path: "expenses",
    status: "Manage expenses",
  },
];

export default function TripWorkspace() {
  const { tripId } = useParams();
  const [trip, setTrip] = useState<Trip | null>(null);
  const [loadedTripId, setLoadedTripId] = useState<string | null>(null);
  const [error, setError] = useState("");

  useEffect(() => {
    if (!tripId) return;

    let active = true;
    getTripById(tripId)
      .then((tripDetails) => {
        if (active) {
          setTrip(tripDetails);
          setError("");
        }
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

  if (!tripId) {
    return (
      <div className="min-h-screen bg-[#f6f8f5] p-10 text-center">
        <p className="text-gray-500">Trip ID is missing.</p>
        <Link to="/dashboard" className="mt-5 inline-block text-[#174d42]">
          Back to Dashboard
        </Link>
      </div>
    );
  }

  const loading = loadedTripId !== tripId;

  if (loading) {
    return (
      <div className="flex min-h-screen items-center justify-center bg-[#f6f8f5]">
        <p className="text-gray-500">Loading trip details...</p>
      </div>
    );
  }

  if (error || !trip) {
    return (
      <div className="min-h-screen bg-[#f6f8f5] p-10 text-center">
        <h1 className="text-2xl font-bold text-[#193b35]">
          {error ? "Unable to load trip" : "Trip not found"}
        </h1>
        <p className="mt-3 text-gray-500">
          {error || "This trip does not exist or you do not have access to it."}
        </p>
        <Link to="/dashboard" className="mt-5 inline-block text-[#174d42]">
          Back to Dashboard
        </Link>
      </div>
    );
}

  const copyInviteCode = async () => {
    try {
      await navigator.clipboard.writeText(trip.invitationCode);
      alert("Invitation code copied!");
    } catch {
      alert("Unable to copy. Please copy the code manually.");
    }
  };

  const formatDate = (date: string | null) =>
    date
      ? new Date(`${date}T00:00:00`).toLocaleDateString("en-IN", {
          day: "numeric",
          month: "short",
          year: "numeric",
        })
      : "Not set";

  const tripDuration =
    trip.startDate && trip.endDate
      ? `${Math.max(
          1,
          Math.round(
            (new Date(`${trip.endDate}T00:00:00`).getTime() -
              new Date(`${trip.startDate}T00:00:00`).getTime()) /
              86400000
          ) + 1
        )} Days`
      : "Not set";

  return (
    <div className="min-h-screen bg-[#f6f8f5] px-5 py-8 md:px-10">
      <main className="mx-auto max-w-7xl">

        <Link
          to="/dashboard"
          className="inline-flex items-center gap-2 text-sm font-semibold text-[#174d42] hover:text-emerald-700"
        >
          <ArrowLeft size={17} />
          Back to Dashboard
        </Link>

        {/* Trip header */}
        <section className="relative mt-7 overflow-hidden rounded-[28px] bg-[#174d42] p-7 text-white shadow-lg md:p-10">
          <div className="absolute -right-12 -top-20 h-72 w-72 rounded-full border-[35px] border-white/5" />

          <div className="relative z-10">
            <div className="inline-flex items-center gap-2 rounded-full bg-white/10 px-4 py-2 text-xs font-semibold text-emerald-100">
              <Plane size={14} />
              YOUR GROUP ADVENTURE
            </div>

            <h1 className="mt-5 text-3xl font-bold md:text-4xl">
              {trip.name}
            </h1>

            <p className="mt-3 flex items-center gap-2 text-sm text-emerald-100">
              <MapPin size={17} />
              {trip.destination || "Destination not set"}
            </p>

            <div className="mt-7 flex flex-wrap items-center gap-3">
              <div className="rounded-xl bg-white/10 px-4 py-3">
                <p className="text-xs text-emerald-100">Travel dates</p>
                <p className="mt-1 text-sm font-semibold">
                  {formatDate(trip.startDate)} – {formatDate(trip.endDate)}
                </p>
              </div>

              <div className="rounded-xl bg-white/10 px-4 py-3">
                <p className="text-xs text-emerald-100">Group budget</p>
                <p className="mt-1 text-sm font-semibold">
                  {trip.budget == null
                    ? "Not set"
                    : `₹${trip.budget.toLocaleString("en-IN")}`}
                </p>
              </div>

              <div className="rounded-xl bg-white/10 px-4 py-3">
                <p className="text-xs text-emerald-100">Travelers</p>
                <p className="mt-1 text-sm font-semibold">
                  {trip.groupSize ?? trip.memberCount} members
                </p>
              </div>

              <Link
                to={`/modify-trip/${tripId}`}
                className="inline-flex items-center gap-2 rounded-xl bg-white px-5 py-3 text-sm font-semibold text-[#174d42] transition hover:bg-emerald-50"
              >
                <Settings size={17} className="text-[#174d42]" />
                <span className="!text-[#174d42]">Modify Trip</span>
              </Link>
            </div>
          </div>

          <Plane className="absolute bottom-8 right-10 hidden h-28 w-28 rotate-[-15deg] text-white/10 md:block" />
        </section>

        {/* Overview */}
        <section className="mt-9 grid gap-5 md:grid-cols-3">
          <OverviewCard
            icon={<CalendarDays size={21} />}
            title="Trip Duration"
            value={tripDuration}
            description="Your planned adventure"
          />
          <OverviewCard
            icon={<Users size={21} />}
            title="Group Members"
            value={`${trip.groupSize ?? trip.memberCount} Travelers`}
            description="Planning together"
          />
          <OverviewCard
            icon={<Wallet size={21} />}
            title="Total Budget"
            value={
              trip.budget == null
                ? "Not set"
                : `₹${trip.budget.toLocaleString("en-IN")}`
            }
            description="Estimated group budget"
          />
        </section>

        {/* Invitation */}
        <section className="mt-9 flex flex-col justify-between gap-5 rounded-2xl border border-[#dce8df] bg-white p-6 md:flex-row md:items-center">
          <div>
            <div className="flex items-center gap-2 font-bold text-[#193b35]">
              <UserPlus size={20} />
              Invite your friends
            </div>
            <p className="mt-2 text-sm text-gray-500">
              Share this invitation code so your friends can join the trip.
            </p>
          </div>

          <div className="flex items-center gap-3">
            <div className="rounded-xl border border-dashed border-[#75a995] bg-[#f6f8f5] px-5 py-3 font-bold tracking-widest text-[#174d42]">
              {trip.invitationCode}
            </div>
            <button
              type="button"
              onClick={copyInviteCode}
              className="flex items-center gap-2 rounded-xl bg-[#174d42] px-4 py-3 text-sm font-semibold text-white transition hover:bg-[#10372f]"
            >
              <Copy size={16} />
              Copy
            </button>
          </div>
        </section>

        {/* Planning progress */}
        <section className="mt-10">
          <h2 className="text-xl font-bold text-[#193b35]">
            Trip Planning
          </h2>
          <p className="mt-1 text-sm text-gray-500">
            Everything your group needs to organize the perfect trip.
          </p>

          <div className="mt-5 rounded-2xl border border-[#e8ece7] bg-white p-6">
            <div className="flex items-center justify-between gap-3">
              <div>
                <h3 className="font-bold text-[#193b35]">
                  Your planning journey
                </h3>
                <p className="mt-1 text-sm text-gray-500">
                  Start completing the steps below.
                </p>
              </div>
              <Sparkles className="text-[#75a995]" size={23} />
            </div>

            <div className="mt-5 h-2 overflow-hidden rounded-full bg-[#e8ece7]">
              <div className="h-full w-0 rounded-full bg-[#174d42]" />
            </div>
            <p className="mt-2 text-xs text-gray-500">
              0% completed · Sample planning progress
            </p>
          </div>
        </section>

        {/* Modules */}
        <section className="mt-10 pb-12">
          <h2 className="text-xl font-bold text-[#193b35]">
            Trip Management
          </h2>
          <p className="mt-1 text-sm text-gray-500">
            Manage every part of your group adventure from here.
          </p>

          <div className="mt-5 grid gap-5 sm:grid-cols-2 lg:grid-cols-3">
            {planningModules.map((module) => {
              const Icon = module.icon;

              return (
                <Link
                  key={module.path}
                  to={`/${module.path}/${tripId}`}
                  className="group rounded-2xl border border-[#e8ece7] bg-white p-6 shadow-sm transition hover:-translate-y-1 hover:shadow-md"
                >
                  <div className="flex h-12 w-12 items-center justify-center rounded-xl bg-[#e1eee7] text-[#174d42] transition group-hover:bg-[#174d42] group-hover:text-white">
                    <Icon size={23} />
                  </div>

                  <h3 className="mt-5 font-bold text-[#193b35]">
                    {module.title}
                  </h3>

                  <p className="mt-2 min-h-10 text-sm leading-6 text-gray-500">
                    {module.description}
                  </p>

                  <span className="mt-5 inline-flex items-center gap-2 text-sm font-semibold text-[#174d42]">
                    {module.status}
                    <ArrowRight size={16} />
                  </span>
                </Link>
              );
            })}
          </div>
        </section>

      </main>
    </div>
  );
}

function OverviewCard({
  icon,
  title,
  value,
  description,
}: {
  icon: React.ReactNode;
  title: string;
  value: string;
  description: string;
}) {
  return (
    <div className="rounded-2xl border border-[#e8ece7] bg-white p-5 shadow-sm">
      <div className="flex h-11 w-11 items-center justify-center rounded-xl bg-[#e1eee7] text-[#174d42]">
        {icon}
      </div>
      <p className="mt-4 text-sm text-gray-500">{title}</p>
      <h3 className="mt-1 text-xl font-bold text-[#193b35]">{value}</h3>
      <p className="mt-1 text-xs text-gray-400">{description}</p>
    </div>
  );
}
