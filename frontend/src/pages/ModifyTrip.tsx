
import { useEffect, useState } from "react";
import { Link, useNavigate, useParams } from "react-router-dom";
import { ArrowLeft, Save } from "lucide-react";

const interestOptions = [
  "Adventure",
  "Food",
  "Sightseeing",
  "Relaxation",
  "Nature",
  "Shopping",
  "Nightlife",
  "Culture",
];

interface Trip {
  id: string;
  name: string;
  destination: string;
  startDate: string;
  endDate: string;
  budget: number;
  travelers: number;
  interests: string[];
  inviteCode: string;
}

export default function ModifyTrip() {
  const { tripId } = useParams();
  const navigate = useNavigate();

  const [trip, setTrip] = useState<Trip | null>(null);
  const [error, setError] = useState("");
  const [message, setMessage] = useState("");

  useEffect(() => {
    if (!tripId) return;

    try {
      const savedTrips: Trip[] = JSON.parse(
        localStorage.getItem("voyageTrips") || "[]"
      );

      const existingTrip = savedTrips.find(
        (item) => item.id === tripId
      );

      if (existingTrip) {
        setTrip({
          ...existingTrip,
          interests: existingTrip.interests || [],
        });
      } else {
        setError("Trip not found. Please return to your dashboard.");
      }
    } catch {
      setError("Unable to load trip details.");
    }
  }, [tripId]);

  const handleChange = (
    field: keyof Trip,
    value: string | number
  ) => {
    setTrip((previous) =>
      previous ? { ...previous, [field]: value } : previous
    );
  };

  const toggleInterest = (interest: string) => {
    setTrip((previous) => {
      if (!previous) return previous;

      const updatedInterests = previous.interests.includes(interest)
        ? previous.interests.filter((item) => item !== interest)
        : [...previous.interests, interest];

      return { ...previous, interests: updatedInterests };
    });
  };

  const handleSubmit = (e: React.FormEvent<HTMLFormElement>) => {
    e.preventDefault();

    if (!trip || !tripId) return;

    if (
      !trip.name.trim() ||
      !trip.destination.trim() ||
      !trip.startDate ||
      !trip.endDate ||
      Number(trip.budget) <= 0 ||
      Number(trip.travelers) <= 0
    ) {
      setMessage("Please enter valid trip details.");
      return;
    }

    if (trip.endDate < trip.startDate) {
      setMessage("End date cannot be before start date.");
      return;
    }

    try {
      const savedTrips: Trip[] = JSON.parse(
        localStorage.getItem("voyageTrips") || "[]"
      );

      const updatedTrips = savedTrips.map((item) =>
        item.id === tripId ? trip : item
      );

      localStorage.setItem("voyageTrips", JSON.stringify(updatedTrips));

      setMessage("Trip details updated successfully!");

      setTimeout(() => {
        navigate(`/trips/${tripId}`);
      }, 1000);
    } catch {
      setMessage("Unable to save trip details. Please try again.");
    }
  };

  if (error) {
    return (
      <div className="flex min-h-screen items-center justify-center bg-[#f8f8f3] px-4">
        <div className="rounded-2xl bg-white p-8 text-center shadow-sm">
          <h2 className="text-xl font-bold text-[#193b35]">
            Trip Not Found
          </h2>
          <p className="mt-2 text-sm text-gray-500">{error}</p>
          <Link
            to="/dashboard"
            className="mt-5 inline-block rounded-xl bg-[#174d42] px-5 py-3 text-sm font-semibold text-white"
          >
            Go to Dashboard
          </Link>
        </div>
      </div>
    );
  }

  if (!trip) {
    return (
      <div className="flex min-h-screen items-center justify-center bg-[#f8f8f3]">
        <p className="text-gray-500">Loading trip details...</p>
      </div>
    );
  }

  return (
    <div className="min-h-screen bg-[#f8f8f3] px-4 py-10">
      <div className="mx-auto max-w-3xl">
        <Link
          to={`/trips/${tripId}`}
          className="flex items-center gap-2 text-sm font-medium text-[#174d42] hover:underline"
        >
          <ArrowLeft size={17} />
          Back to Trip Workspace
        </Link>

        <div className="mb-8 mt-6">
          <h1 className="text-3xl font-bold text-[#193b35]">
            Modify Your Trip
          </h1>
          <p className="mt-3 text-gray-600">
            Update your trip details whenever your plans change.
          </p>
        </div>

        <form
          onSubmit={handleSubmit}
          className="space-y-6 rounded-2xl border border-gray-100 bg-white p-6 shadow-sm md:p-8"
        >
          <div>
            <label className="mb-2 block text-sm font-medium text-gray-700">
              Trip Name
            </label>
            <input
              value={trip.name}
              onChange={(e) => handleChange("name", e.target.value)}
              className="form-input"
              required
            />
          </div>

          <div>
            <label className="mb-2 block text-sm font-medium text-gray-700">
              Destination
            </label>
            <input
              value={trip.destination}
              onChange={(e) => handleChange("destination", e.target.value)}
              className="form-input"
              required
            />
          </div>

          <div className="grid gap-5 sm:grid-cols-2">
            <div>
              <label className="mb-2 block text-sm font-medium text-gray-700">
                Start Date
              </label>
              <input
                type="date"
                value={trip.startDate}
                onChange={(e) => handleChange("startDate", e.target.value)}
                className="form-input"
                required
              />
            </div>

            <div>
              <label className="mb-2 block text-sm font-medium text-gray-700">
                End Date
              </label>
              <input
                type="date"
                value={trip.endDate}
                onChange={(e) => handleChange("endDate", e.target.value)}
                className="form-input"
                required
              />
            </div>
          </div>

          <div className="grid gap-5 sm:grid-cols-2">
            <div>
              <label className="mb-2 block text-sm font-medium text-gray-700">
                Total Budget (₹)
              </label>
              <input
                type="number"
                min="1"
                value={trip.budget}
                onChange={(e) => handleChange("budget", Number(e.target.value))}
                className="form-input"
                required
              />
            </div>

            <div>
              <label className="mb-2 block text-sm font-medium text-gray-700">
                Number of Travelers
              </label>
              <input
                type="number"
                min="1"
                value={trip.travelers}
                onChange={(e) => handleChange("travelers", Number(e.target.value))}
                className="form-input"
                required
              />
            </div>
          </div>

          <div>
            <h2 className="mb-3 text-sm font-semibold text-[#193b35]">
              Trip Interests
            </h2>
            <div className="grid grid-cols-2 gap-3 sm:grid-cols-4">
              {interestOptions.map((interest) => {
                const selected = trip.interests.includes(interest);

                return (
                  <button
                    type="button"
                    key={interest}
                    onClick={() => toggleInterest(interest)}
                    className={`rounded-xl border px-3 py-3 text-sm transition ${
                      selected
                        ? "border-[#174d42] bg-[#e1eee7] font-semibold text-[#174d42]"
                        : "border-gray-200 text-gray-600 hover:border-[#75a995]"
                    }`}
                  >
                    {selected ? "✓ " : ""}
                    {interest}
                  </button>
                );
              })}
            </div>
          </div>

          {message && (
            <p className="rounded-lg bg-[#e1eee7] p-3 text-sm text-[#174d42]">
              {message}
            </p>
          )}

          <button
            type="submit"
            className="flex w-full items-center justify-center gap-2 rounded-xl bg-[#174d42] px-6 py-3 font-semibold text-white transition hover:bg-[#10372f]"
          >
            <Save size={18} />
            Save Changes
          </button>
        </form>
      </div>
    </div>
  );
}
