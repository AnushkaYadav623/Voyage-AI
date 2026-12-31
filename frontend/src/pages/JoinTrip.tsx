
import { useState } from "react";
import { Link, useNavigate } from "react-router-dom";
import {
  ArrowLeft,
  Users,
  Ticket,
  Plane,
  Sparkles,
  ArrowRight,
  ShieldCheck,
} from "lucide-react";

import Button from "../components/Button";
import api from "../services/api";

export default function JoinTrip() {
  const navigate = useNavigate();
  const [inviteCode, setInviteCode] = useState("");
  const [error, setError] = useState("");
  const [loading, setLoading] = useState(false);

  const handleSubmit = async (
    event: React.FormEvent<HTMLFormElement>
  ) => {
    event.preventDefault();
    setError("");

    const code = inviteCode.trim().toUpperCase();

    if (!code) {
      setError("Please enter an invitation code.");
      return;
    }

    setLoading(true);

    try {
      const response = await api.post("/trips/join", {
        invitationCode: code,
      });

      const joinedTrip = response.data.data;

      navigate(`/trips/${joinedTrip.id}`);
    } catch (err: unknown) {
      const message = (
        err as {
          response?: {
            data?: {
              message?: string;
            };
          };
        }
      ).response?.data?.message;

      setError(message || "Unable to join trip. Please check the invitation code.");
    } finally {
      setLoading(false);
    }
  };

  return (
    <div className="min-h-screen bg-[#f6f8f5] px-5 py-8 md:px-10">
      <div className="mx-auto max-w-5xl">

        <Link
          to="/dashboard"
          className="inline-flex items-center gap-2 text-sm font-semibold text-[#174d42] hover:text-emerald-700"
        >
          <ArrowLeft size={17} />
          Back to Dashboard
        </Link>

        <div className="mt-7 grid overflow-hidden rounded-[28px] bg-white shadow-sm lg:grid-cols-2">

          {/* Left section */}
          <div className="relative overflow-hidden bg-[#174d42] p-8 text-white md:p-12">
            <div className="absolute -right-16 -top-16 h-64 w-64 rounded-full border-[35px] border-white/5" />
            <div className="absolute -bottom-24 -left-16 h-64 w-64 rounded-full border-[30px] border-white/5" />

            <div className="relative z-10">
              <div className="flex h-14 w-14 items-center justify-center rounded-2xl bg-white/10">
                <Users size={27} />
              </div>

              <p className="mt-8 text-sm font-semibold tracking-widest text-emerald-100">
                TRAVEL IS BETTER TOGETHER
              </p>

              <h1 className="mt-4 text-3xl font-bold leading-tight md:text-4xl">
                Your friends are planning an adventure.
              </h1>

              <p className="mt-5 text-sm leading-7 text-emerald-100">
                Join their trip, share your preferences, vote on destinations,
                and help create a journey everyone will enjoy.
              </p>

              <div className="mt-10 space-y-5">
                <Feature
                  icon={<Users size={19} />}
                  title="Plan together"
                  description="Bring everyone into one shared trip."
                />
                <Feature
                  icon={<Sparkles size={19} />}
                  title="Discover together"
                  description="Explore recommendations for your group."
                />
                <Feature
                  icon={<ShieldCheck size={19} />}
                  title="Decide together"
                  description="Vote and find plans everyone likes."
                />
              </div>
            </div>

            <Plane className="absolute bottom-8 right-8 h-24 w-24 rotate-[-15deg] text-white/10" />
          </div>

          {/* Right section */}
          <div className="flex items-center p-7 md:p-12">
            <div className="w-full">
              <div className="flex h-12 w-12 items-center justify-center rounded-xl bg-[#e1eee7] text-[#174d42]">
                <Ticket size={23} />
              </div>

              <h2 className="mt-6 text-2xl font-bold text-[#193b35]">
                Join a trip
              </h2>

              <p className="mt-2 text-sm leading-6 text-gray-500">
                Enter the invitation code shared by your trip organizer
                to become part of their adventure.
              </p>

              <form onSubmit={handleSubmit} className="mt-8">
                <label
                  htmlFor="inviteCode"
                  className="mb-2 block text-sm font-semibold text-[#193b35]"
                >
                  Invitation Code
                </label>

                <input
                  id="inviteCode"
                  required
                  value={inviteCode}
                  onChange={(event) => {
                    setInviteCode(event.target.value.toUpperCase());
                    setError("");
                  }}
                  placeholder="e.g. TRIP2026"
                  className="form-input text-center text-lg font-bold tracking-[0.2em] uppercase"
                />

                {error && (
                  <p className="mt-3 rounded-xl bg-amber-50 p-3 text-sm text-amber-800">
                    {error}
                  </p>
                )}

                <div className="mt-6">
                  <Button>
                    {loading ? (
                      "Joining..."
                    ) : (
                      <>
                        Join Trip <ArrowRight size={17} className="ml-2 inline" />
                      </>
                    )}
                  </Button>
                </div>
              </form>

              <div className="mt-8 rounded-xl bg-[#f6f8f5] p-4">
                <p className="text-sm font-semibold text-[#193b35]">
                  Don't have an invitation code?
                </p>
                <p className="mt-1 text-sm text-gray-500">
                  Ask your friend who created the trip to share their code.
                </p>
              </div>

              <p className="mt-8 text-center text-sm text-gray-500">
                Want to plan your own adventure?{" "}
                <Link
                  to="/create-trip"
                  className="font-semibold text-[#174d42] hover:underline"
                >
                  Create a trip
                </Link>
              </p>
            </div>
          </div>

        </div>
      </div>
    </div>
  );
}

function Feature({
  icon,
  title,
  description,
}: {
  icon: React.ReactNode;
  title: string;
  description: string;
}) {
  return (
    <div className="flex items-start gap-4">
      <div className="flex h-10 w-10 shrink-0 items-center justify-center rounded-xl bg-white/10">
        {icon}
      </div>
      <div>
        <h3 className="font-semibold">{title}</h3>
        <p className="mt-1 text-sm text-emerald-100">{description}</p>
      </div>
    </div>
  );
}


