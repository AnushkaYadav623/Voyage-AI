import { useEffect, useState } from "react";
import { Link } from "react-router-dom";
import {
  ArrowRight,
  Bell,
  Compass,
  LogIn,
  MapPin,
  Plane,
  Plus,
  Sparkles,
  Users,
} from "lucide-react";
import Button from "../components/Button";
import TripCard from "../components/TripCard";
import { useAuth } from "../context/useAuth";
import { getApiErrorMessage } from "../services/api";
import { getTrips } from "../services/tripService";
import type { Trip } from "../types";

export default function Dashboard() {
  const { user } = useAuth();
  const [trips, setTrips] = useState<Trip[]>([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState("");

  useEffect(() => {
    let active = true;
    getTrips()
      .then((data) => {
        if (active) setTrips(data);
      })
      .catch((requestError: unknown) => {
        if (active) setError(getApiErrorMessage(requestError));
      })
      .finally(() => {
        if (active) setLoading(false);
      });

    return () => {
      active = false;
    };
  }, []);

  return (
    <div className="app-page">
      <main className="mx-auto max-w-7xl px-5 py-8 md:px-10">
        <section className="relative overflow-hidden rounded-[28px] bg-[#174d42] px-7 py-10 text-white shadow-lg md:px-12 md:py-14">
          <div className="pointer-events-none absolute -right-16 -top-24 h-72 w-72 rounded-full border-[35px] border-white/5" />
          <div className="pointer-events-none absolute -bottom-32 right-36 h-64 w-64 rounded-full border-[30px] border-white/5" />
          <div className="relative z-10 max-w-2xl">
            <div className="mb-5 inline-flex items-center gap-2 rounded-full bg-white/10 px-4 py-2 text-sm text-emerald-100">
              <Sparkles size={15} /> Your next adventure starts here
            </div>
            <h1 className="text-3xl font-bold leading-tight md:text-5xl">
              Welcome back, {user?.name?.split(" ")[0] || "Traveler"}!
            </h1>
            <p className="mt-4 max-w-lg text-sm leading-7 text-emerald-100 md:text-base">
              Bring your friends together, discover destinations, and plan a journey everyone can enjoy.
            </p>
            <div className="mt-8 flex flex-wrap gap-3">
              <Link to="/create-trip">
                <Button><Plus size={17} className="mr-2 inline" />Create a Trip</Button>
              </Link>
              <Link to="/join-trip">
                <Button variant="secondary"><LogIn size={17} className="mr-2 inline" />Join a Trip</Button>
              </Link>
            </div>
          </div>
          <Plane className="absolute bottom-9 right-12 hidden h-32 w-32 rotate-[-15deg] text-white/10 md:block" />
        </section>

        <nav className="dashboard-nav mt-6" aria-label="Dashboard shortcuts">
          <a href="#my-trips" className="dashboard-nav-link"><Compass size={16} />My Trips</a>
          <Link to="/join-trip" className="dashboard-nav-link"><Users size={16} />Browse Trips</Link>
          <Link to="/notifications" className="dashboard-nav-link"><Bell size={16} />Notifications</Link>
        </nav>

        <section className="mt-9 grid gap-4 sm:grid-cols-2 lg:grid-cols-3">
          <StatCard icon={<Compass size={21} />} label="Your trips" value={loading ? "…" : String(trips.length)} />
          <StatCard icon={<Users size={21} />} label="Planning together" value="Shared workspaces" />
          <StatCard icon={<MapPin size={21} />} label="Discover" value="AI-powered ideas" />
        </section>

        <section className="mt-12">
          <h2 className="text-xl font-bold text-[#193b35]">Quick Actions</h2>
          <p className="mt-1 text-sm text-gray-500">Everything you need to plan your next journey.</p>
          <div className="mt-5 grid gap-4 md:grid-cols-2">
            <QuickAction icon={<Plus size={22} />} title="Create a new trip" description="Start planning an adventure with your friends." link="/create-trip" action="Create trip" />
            <QuickAction icon={<LogIn size={22} />} title="Join a group trip" description="Have an invitation code? Join your group." link="/join-trip" action="Join trip" />
            <QuickAction icon={<Bell size={22} />} title="Notifications" description="Stay up to date with trip activity." link="/notifications" action="View notifications" />
            <QuickAction icon={<Users size={22} />} title="Browse trips" description="Join a shared workspace with an invitation code." link="/join-trip" action="Join a trip" />
          </div>
        </section>

        <section id="my-trips" className="mt-12 scroll-mt-28 pb-12">
          <div className="flex flex-wrap items-center justify-between gap-3">
            <div>
              <h2 className="text-xl font-bold text-[#193b35]">My Trips</h2>
              <p className="mt-1 text-sm text-gray-500">Your trips from the shared Voyage AI workspace.</p>
            </div>
            <Link to="/create-trip" className="inline-flex items-center gap-2 text-sm font-semibold text-[#174d42]">
              Plan a trip <ArrowRight size={16} />
            </Link>
          </div>

          {loading ? (
            <div className="state-panel mt-6" role="status">Loading your trips…</div>
          ) : error ? (
            <div className="state-panel mt-6" role="alert">
              <p className="font-semibold text-red-700">Could not load trips</p>
              <p className="mt-2 text-sm text-gray-600">{error}</p>
              <button type="button" onClick={() => window.location.reload()} className="mt-4 rounded-lg bg-[#174d42] px-4 py-2 text-sm font-semibold text-white">
                Try again
              </button>
            </div>
          ) : trips.length === 0 ? (
            <div className="state-panel mt-6">
              <Plane size={28} className="mx-auto text-[#75a995]" />
              <h3 className="mt-4 text-lg font-bold text-[#193b35]">No trips planned yet</h3>
              <p className="mt-2 text-sm text-gray-500">Create a trip or join your friends to start planning together.</p>
              <Link to="/create-trip" className="mt-5 inline-block"><Button><Plus size={16} className="mr-2 inline" />Plan your first trip</Button></Link>
            </div>
          ) : (
            <div className="mt-6 grid gap-6 md:grid-cols-2 lg:grid-cols-3">
              {trips.map((trip) => <TripCard key={trip.id} trip={trip} />)}
            </div>
          )}
        </section>
      </main>
    </div>
  );
}

function StatCard({ icon, label, value }: { icon: React.ReactNode; label: string; value: string }) {
  return (
    <div className="flex items-center gap-4 rounded-2xl border border-[#e8ece7] bg-white p-5 shadow-sm">
      <div className="flex h-12 w-12 shrink-0 items-center justify-center rounded-xl bg-[#e1eee7] text-[#174d42]">{icon}</div>
      <div><p className="text-sm text-gray-500">{label}</p><p className="mt-1 font-bold text-[#193b35]">{value}</p></div>
    </div>
  );
}

function QuickAction({ icon, title, description, link, action }: { icon: React.ReactNode; title: string; description: string; link: string; action: string }) {
  return (
    <Link to={link} className="group flex items-center justify-between gap-4 rounded-2xl border border-[#e8ece7] bg-white p-5 shadow-sm transition hover:-translate-y-1 hover:shadow-md md:p-6">
      <div className="flex items-center gap-4">
        <div className="flex h-12 w-12 shrink-0 items-center justify-center rounded-xl bg-[#e1eee7] text-[#174d42] transition group-hover:bg-[#174d42] group-hover:text-white">{icon}</div>
        <div><h3 className="font-bold text-[#193b35]">{title}</h3><p className="mt-1 text-sm leading-5 text-gray-500">{description}</p><span className="mt-3 inline-flex items-center gap-1 text-sm font-semibold text-[#174d42]">{action} <ArrowRight size={15} /></span></div>
      </div>
    </Link>
  );
}
