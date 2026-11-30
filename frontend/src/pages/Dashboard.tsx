import { useEffect, useState } from "react";
import { Link } from "react-router-dom";
import {
  Plus,
  LogIn,
  MapPin,
  CalendarDays,
  Users,
  Compass,
  ArrowRight,
  Sparkles,
  Plane,
  Bell,
  UserRound,
} from "lucide-react";

import api from "../services/api";
import type { Trip } from "../types";
import TripCard from "../components/TripCard";
import Button from "../components/Button";
import { useAuth } from "../context/AuthContext";

const sampleTrips: Trip[] = [];

export default function Dashboard() {
  const { user } = useAuth();

  const [trips, setTrips] = useState<Trip[]>([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState("");

  useEffect(() => {
    const localTrips = JSON.parse(
      localStorage.getItem("voyageTrips") || "[]"
    );

    api.get("/trips/my-trips")
      .then((response) => {
        const data = response.data?.data ?? response.data;
        setTrips(Array.isArray(data) ? data : localTrips);
      })
      .catch(() => {
        setTrips(localTrips);
      })
      .finally(() => setLoading(false));
  }, []);

  return (
    <div className="min-h-screen bg-[#f6f8f5]">
      <main className="mx-auto max-w-7xl px-5 py-8 md:px-10">

        {/* Welcome section */}
        <section className="relative overflow-hidden rounded-[28px] bg-[#174d42] px-7 py-10 text-white shadow-lg md:px-12 md:py-14">
          <div className="pointer-events-none absolute -right-16 -top-24 h-72 w-72 rounded-full border-[35px] border-white/5" />
          <div className="pointer-events-none absolute -bottom-32 right-36 h-64 w-64 rounded-full border-[30px] border-white/5" />

          <div className="relative z-10 max-w-2xl">
            <div className="mb-5 inline-flex items-center gap-2 rounded-full bg-white/10 px-4 py-2 text-sm text-emerald-100">
              <Sparkles size={15} />
              Your next adventure starts here
            </div>

            <h1 className="text-3xl font-bold leading-tight md:text-5xl">
              Welcome back, {user?.name?.split(" ")[0] || "Traveler"}!
            </h1>

            <p className="mt-4 max-w-lg text-sm leading-7 text-emerald-100 md:text-base">
              Bring your friends together, discover amazing destinations,
              and create unforgettable journeys with Voyage AI.
            </p>

            <div className="mt-8 flex flex-wrap gap-3">
              <Link to="/create-trip">
                <Button>
                  <Plus size={17} className="mr-2 inline" />
                  Create a Trip
                </Button>
              </Link>

              <Link to="/join-trip">
                <Button variant="secondary">
                  <LogIn size={17} className="mr-2 inline" />
                  Join a Trip
                </Button>
              </Link>
            </div>
          </div>

          <Plane className="absolute bottom-9 right-12 hidden h-32 w-32 rotate-[-15deg] text-white/10 md:block" />
        </section>

        {/* Statistics */}
        <section className="mt-9 grid gap-4 sm:grid-cols-2 lg:grid-cols-3">
          <StatCard
            icon={<Compass size={21} />}
            label="Total Trips"
            value={loading ? "..." : String(trips.length)}
          />
          <StatCard
            icon={<Users size={21} />}
            label="Travel Together"
            value="Group planning"
          />
          <StatCard
            icon={<MapPin size={21} />}
            label="Discover"
            value="New destinations"
          />
        </section>

        {/* Quick actions */}
        <section className="mt-12">
          <h2 className="text-xl font-bold text-[#193b35]">
            Quick Actions
          </h2>
          <p className="mt-1 text-sm text-gray-500">
            Everything you need to plan your next journey.
          </p>

          <div className="mt-5 grid gap-4 md:grid-cols-2">
            <QuickAction
              icon={<Plus size={22} />}
              title="Create a new trip"
              description="Start planning an adventure with your friends."
              link="/create-trip"
              action="Create trip"
            />

            <QuickAction
              icon={<LogIn size={22} />}
              title="Join a group trip"
              description="Have an invitation code? Join your group."
              link="/join-trip"
              action="Join trip"
            />

            <QuickAction
              icon={<Bell size={22} />}
              title="Notifications"
              description="Stay updated with your trip activities and group updates."
              link="/notifications"
              action="View notifications"
            />

            <QuickAction
              icon={<UserRound size={22} />}
              title="My Profile"
              description="View and update your personal information and account."
              link="/profile"
              action="View profile"
            />
          </div>
        </section>

        {/* My Trips */}
        <section className="mt-12 pb-12">
          <div className="flex flex-wrap items-center justify-between gap-3">
            <div>
              <h2 className="text-xl font-bold text-[#193b35]">
                My Trips
              </h2>
              <p className="mt-1 text-sm text-gray-500">
                All your planned adventures in one place.
              </p>
            </div>

            <Link
              to="/create-trip"
              className="inline-flex items-center gap-2 text-sm font-semibold text-[#174d42] hover:text-emerald-700"
            >
              Plan a trip <ArrowRight size={16} />
            </Link>
          </div>

          {loading ? (
            <div className="mt-6 rounded-2xl bg-white p-10 text-center text-gray-500">
              Loading your trips...
            </div>
          ) : error ? (
            <p className="mt-5 rounded-xl border border-amber-200 bg-amber-50 p-4 text-sm text-amber-800">
              {error}
            </p>
          ) : trips.length === 0 ? (
            <div className="mt-6 rounded-2xl border border-dashed border-[#cbd9d0] bg-white px-6 py-14 text-center">
              <div className="mx-auto flex h-14 w-14 items-center justify-center rounded-2xl bg-[#e1eee7] text-[#174d42]">
                <Plane size={26} />
              </div>
              <h3 className="mt-5 text-lg font-bold text-[#193b35]">
                No trips planned yet!
              </h3>
              <p className="mx-auto mt-2 max-w-sm text-sm leading-6 text-gray-500">
                Your next great adventure is waiting. Create a trip or join
                your friends to get started.
              </p>
              <Link to="/create-trip" className="mt-6 inline-block">
                <Button>
                  <Plus size={16} className="mr-2 inline" />
                  Plan your first trip
                </Button>
              </Link>
            </div>
          ) : (
            <div className="mt-6 grid gap-6 md:grid-cols-2 lg:grid-cols-3">
              {trips.map((trip) => (
                <TripCard key={trip.id} trip={trip} />
              ))}
            </div>
          )}
        </section>

      </main>
    </div>
  );
}

function StatCard({
  icon,
  label,
  value,
}: {
  icon: React.ReactNode;
  label: string;
  value: string;
}) {
  return (
    <div className="flex items-center gap-4 rounded-2xl border border-[#e8ece7] bg-white p-5 shadow-sm">
      <div className="flex h-12 w-12 shrink-0 items-center justify-center rounded-xl bg-[#e1eee7] text-[#174d42]">
        {icon}
      </div>
      <div>
        <p className="text-sm text-gray-500">{label}</p>
        <p className="mt-1 font-bold text-[#193b35]">{value}</p>
      </div>
    </div>
  );
}

function QuickAction({
  icon,
  title,
  description,
  link,
  action,
}: {
  icon: React.ReactNode;
  title: string;
  description: string;
  link: string;
  action: string;
}) {
  return (
    <Link
      to={link}
      className="group flex items-center justify-between gap-4 rounded-2xl border border-[#e8ece7] bg-white p-5 shadow-sm transition hover:-translate-y-1 hover:shadow-md md:p-6"
    >
      <div className="flex items-center gap-4">
        <div className="flex h-12 w-12 shrink-0 items-center justify-center rounded-xl bg-[#e1eee7] text-[#174d42] transition group-hover:bg-[#174d42] group-hover:text-white">
          {icon}
        </div>
        <div>
          <h3 className="font-bold text-[#193b35]">{title}</h3>
          <p className="mt-1 text-sm leading-5 text-gray-500">
            {description}
          </p>
          <span className="mt-3 inline-flex items-center gap-1 text-sm font-semibold text-[#174d42]">
            {action} <ArrowRight size={15} />
          </span>
        </div>
      </div>
    </Link>
  );
}
