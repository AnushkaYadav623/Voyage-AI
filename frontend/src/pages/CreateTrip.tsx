import api from "../services/api";
import { useState } from "react";
import { Link, useNavigate } from "react-router-dom";
import {
  ArrowLeft,
  MapPin,
  CalendarDays,
  Wallet,
  Users,
  Sparkles,
  Mountain,
  Utensils,
  Camera,
  Waves,
} from "lucide-react";

import Button from "../components/Button";

const interests = [
  { name: "Adventure", icon: Mountain },
  { name: "Food", icon: Utensils },
  { name: "Sightseeing", icon: Camera },
  { name: "Relaxation", icon: Waves },
];

export default function CreateTrip() {
  const navigate = useNavigate();

  const [form, setForm] = useState({
    tripName: "",
    destination: "",
    startDate: "",
    endDate: "",
    budget: "",
    travelers: "2",
  });

  const [selectedInterests, setSelectedInterests] = useState<string[]>([]);
  const [error, setError] = useState("");

  const updateField = (field: string, value: string) => {
    setForm((previous) => ({ ...previous, [field]: value }));
  };

  const toggleInterest = (interest: string) => {
    setSelectedInterests((previous) =>
      previous.includes(interest)
        ? previous.filter((item) => item !== interest)
        : [...previous, interest]
    );
  };

  
  const handleSubmit = async (event: React.FormEvent<HTMLFormElement>) => {
    event.preventDefault();
    setError("");

    if (new Date(form.endDate) < new Date(form.startDate)) {
      setError("Return date must be after the departure date.");
      return;
    }

    if (Number(form.budget) <= 0 || Number(form.travelers) <= 0) {
      setError("Budget and number of travelers must be greater than zero.");
      return;
    }

    try {
      const description = [
        `Destination: ${form.destination}`,
        `Group budget: ₹${form.budget}`,
        `Travelers: ${form.travelers}`,
        `Interests: ${selectedInterests.join(", ")}`,
      ].join("\n");

      const response = await api.post("/trips", {
        name: form.tripName,
        description,
        startDate: form.startDate,
        endDate: form.endDate,
      });

      const createdTrip = response.data.data;

      // Temporary UI compatibility for the existing Trip Workspace.
      const tripData = {
        id: String(createdTrip.id),
        name: createdTrip.name,
        destination: form.destination,
        startDate: form.startDate,
        endDate: form.endDate,
        budget: Number(form.budget),
        travelers: Number(form.travelers),
        interests: selectedInterests,
        inviteCode: createdTrip.invitationCode,
      };

      const savedTrips = JSON.parse(
        localStorage.getItem("voyageTrips") || "[]"
      );

      localStorage.setItem(
        "voyageTrips",
        JSON.stringify([...savedTrips, tripData])
      );

      navigate(`/trips/${createdTrip.id}`);
    } catch (err: unknown) {
      const message = (
        err as {
          response?: { data?: { message?: string } };
        }
      ).response?.data?.message;

      setError(message || "Unable to create trip. Please try again.");
    }
  };


  return (
    <div className="min-h-screen bg-[#f6f8f5] px-5 py-8 md:px-10">
      <div className="mx-auto max-w-4xl">

        <Link
          to="/dashboard"
          className="inline-flex items-center gap-2 text-sm font-semibold text-[#174d42] hover:text-emerald-700"
        >
          <ArrowLeft size={17} />
          Back to Dashboard
        </Link>

        <div className="mt-7 rounded-[28px] bg-[#174d42] p-7 text-white shadow-lg md:p-10">
          <div className="mb-4 flex h-12 w-12 items-center justify-center rounded-xl bg-white/10">
            <Sparkles size={24} />
          </div>

          <p className="text-sm font-medium text-emerald-100">
            LET'S PLAN SOMETHING AMAZING
          </p>

          <h1 className="mt-3 text-3xl font-bold md:text-4xl">
            Create your next adventure
          </h1>

          <p className="mt-3 max-w-xl text-sm leading-6 text-emerald-100">
            Tell us a little about your trip. Voyage AI will help you and
            your friends plan a journey everyone will love.
          </p>
        </div>

        <form
          onSubmit={handleSubmit}
          className="mt-8 space-y-8 rounded-3xl border border-[#e8ece7] bg-white p-6 shadow-sm md:p-9"
        >

          {/* Basic information */}
          <section>
            <h2 className="text-xl font-bold text-[#193b35]">
              Trip Information
            </h2>
            <p className="mt-1 text-sm text-gray-500">
              Give your adventure a name and choose where to go.
            </p>

            <div className="mt-6 grid gap-5 md:grid-cols-2">
              <Field label="Trip Name">
                <input
                  required
                  value={form.tripName}
                  onChange={(e) => updateField("tripName", e.target.value)}
                  placeholder="e.g. Summer in Goa"
                  className="form-input"
                />
              </Field>

              <Field label="Destination">
                <div className="relative">
                  <MapPin className="absolute left-3 top-3.5 text-gray-400" size={18} />
                  <input
                    required
                    value={form.destination}
                    onChange={(e) => updateField("destination", e.target.value)}
                    placeholder="e.g. Goa, India"
                    className="form-input pl-10"
                  />
                </div>
              </Field>
            </div>
          </section>

          <div className="border-t border-gray-100" />

          {/* Dates */}
          <section>
            <h2 className="flex items-center gap-2 text-xl font-bold text-[#193b35]">
              <CalendarDays size={21} />
              Travel Dates
            </h2>
            <p className="mt-1 text-sm text-gray-500">
              When would you like to travel?
            </p>

            <div className="mt-6 grid gap-5 md:grid-cols-2">
              <Field label="Departure Date">
                <input
                  required
                  type="date"
                  min={new Date().toISOString().split("T")[0]}
                  value={form.startDate}
                  onChange={(e) => updateField("startDate", e.target.value)}
                  className="form-input"
                />
              </Field>

              <Field label="Return Date">
                <input
                  required
                  type="date"
                  min={form.startDate || new Date().toISOString().split("T")[0]}
                  value={form.endDate}
                  onChange={(e) => updateField("endDate", e.target.value)}
                  className="form-input"
                />
              </Field>
            </div>
          </section>

          <div className="border-t border-gray-100" />

          {/* Budget and group */}
          <section>
            <h2 className="text-xl font-bold text-[#193b35]">
              Budget & Group
            </h2>
            <p className="mt-1 text-sm text-gray-500">
              Set your estimated budget and group size.
            </p>

            <div className="mt-6 grid gap-5 md:grid-cols-2">
              <Field label="Total Group Budget (₹)">
                <div className="relative">
                  <Wallet className="absolute left-3 top-3.5 text-gray-400" size={18} />
                  <input
                    required
                    type="number"
                    min="1"
                    value={form.budget}
                    onChange={(e) => updateField("budget", e.target.value)}
                    placeholder="e.g. 50000"
                    className="form-input pl-10"
                  />
                </div>
              </Field>

              <Field label="Number of Travelers">
                <div className="relative">
                  <Users className="absolute left-3 top-3.5 text-gray-400" size={18} />
                  <input
                    required
                    type="number"
                    min="1"
                    value={form.travelers}
                    onChange={(e) => updateField("travelers", e.target.value)}
                    className="form-input pl-10"
                  />
                </div>
              </Field>
            </div>
          </section>

          <div className="border-t border-gray-100" />

          {/* Interests */}
          <section>
            <h2 className="text-xl font-bold text-[#193b35]">
              Travel Preferences
            </h2>
            <p className="mt-1 text-sm text-gray-500">
              Select the experiences your group enjoys.
            </p>

            <div className="mt-5 grid grid-cols-2 gap-3 md:grid-cols-4">
              {interests.map(({ name, icon: Icon }) => {
                const selected = selectedInterests.includes(name);

                return (
                  <button
                    key={name}
                    type="button"
                    onClick={() => toggleInterest(name)}
                    className={`flex flex-col items-center gap-3 rounded-2xl border p-5 text-sm font-semibold transition ${
                      selected
                        ? "border-[#174d42] bg-[#e1eee7] text-[#174d42]"
                        : "border-gray-200 text-gray-600 hover:border-[#75a995]"
                    }`}
                  >
                    <Icon size={24} />
                    {name}
                  </button>
                );
              })}
            </div>
          </section>

          {error && (
            <p className="rounded-xl bg-red-50 p-3 text-sm text-red-600">
              {error}
            </p>
          )}

          <div className="flex flex-col-reverse gap-3 border-t border-gray-100 pt-6 sm:flex-row sm:justify-end">
            <Link to="/dashboard">
              <Button variant="secondary">Cancel</Button>
            </Link>

            <Button>
              <Sparkles size={17} className="mr-2 inline" />
              Create Trip
            </Button>
          </div>

        </form>
      </div>
    </div>
  );
}

function Field({
  label,
  children,
}: {
  label: string;
  children: React.ReactNode;
}) {
  return (
    <label className="block">
      <span className="mb-2 block text-sm font-semibold text-[#193b35]">
        {label}
      </span>
      {children}
    </label>
  );
}
