
import { useState } from "react";
import { Link, useNavigate, useParams } from "react-router-dom";

const interestOptions = [
  "Adventure",
  "Food",
  "Sightseeing",
  "Nature",
  "Shopping",
  "Nightlife",
  "Relaxation",
  "Culture",
];

const activityOptions = [
  "Trekking",
  "Beaches",
  "Museums",
  "Local Food",
  "Photography",
  "Water Sports",
  "Shopping",
  "Camping",
];

export default function Preferences() {
  const { tripId } = useParams();
  const navigate = useNavigate();

  const [budget, setBudget] = useState("");
  const [travelStyle, setTravelStyle] = useState("Balanced");
  const [interests, setInterests] = useState<string[]>([]);
  const [activities, setActivities] = useState<string[]>([]);
  const [notes, setNotes] = useState("");
  const [message, setMessage] = useState("");

  const toggleOption = (
    option: string,
    selected: string[],
    setter: (value: string[]) => void
  ) => {
    setter(
      selected.includes(option)
        ? selected.filter((item) => item !== option)
        : [...selected, option]
    );
  };

  const handleSubmit = (e: React.FormEvent<HTMLFormElement>) => {
    e.preventDefault();

    if (!budget || Number(budget) <= 0) {
      setMessage("Please enter a valid budget.");
      return;
    }

    if (interests.length === 0) {
      setMessage("Please select at least one interest.");
      return;
    }

    const savedPreferences = JSON.parse(
      localStorage.getItem("voyagePreferences") || "[]"
    );

    const preference = {
      tripId,
      budget: Number(budget),
      travelStyle,
      interests,
      activities,
      notes,
      submittedAt: new Date().toISOString(),
    };

    const updatedPreferences = [
      ...savedPreferences.filter(
        (item: { tripId: string }) => item.tripId !== tripId
      ),
      preference,
    ];

    localStorage.setItem(
      "voyagePreferences",
      JSON.stringify(updatedPreferences)
    );

    setMessage("Your preferences have been saved successfully!");

    setTimeout(() => {
      navigate(`/trips/${tripId}`);
    }, 1000);
  };

  return (
    <div className="min-h-screen bg-[#f8f8f3] px-4 py-10">
      <div className="mx-auto max-w-3xl">
        <Link
          to={`/trips/${tripId}`}
          className="text-sm font-medium text-[#174d42] hover:underline"
        >
          ← Back to Trip Workspace
        </Link>

        <div className="mb-8 mt-6">
          <p className="text-sm font-semibold uppercase tracking-wider text-[#75a995]">
            Plan Together
          </p>
          <h1 className="mt-2 text-3xl font-bold text-[#193b35]">
            Your Travel Preferences
          </h1>
          <p className="mt-3 text-gray-600">
            Tell us what you enjoy so we can plan a trip that suits you.
          </p>
        </div>

        <form
          onSubmit={handleSubmit}
          className="space-y-8 rounded-2xl border border-gray-100 bg-white p-6 shadow-sm md:p-8"
        >
          <section>
            <h2 className="mb-3 text-lg font-semibold text-[#193b35]">
              Your Budget
            </h2>
            <label className="mb-2 block text-sm text-gray-600">
              How much are you willing to spend? (₹)
            </label>
            <input
              type="number"
              min="1"
              value={budget}
              onChange={(e) => setBudget(e.target.value)}
              placeholder="Enter your total budget"
              className="form-input"
              required
            />
          </section>

          <section>
            <h2 className="mb-3 text-lg font-semibold text-[#193b35]">
              Travel Style
            </h2>
            <div className="grid grid-cols-1 gap-3 sm:grid-cols-3">
              {["Budget", "Balanced", "Luxury"].map((style) => (
                <button
                  key={style}
                  type="button"
                  onClick={() => setTravelStyle(style)}
                  className={`rounded-xl border px-4 py-3 text-sm font-medium transition ${
                    travelStyle === style
                      ? "border-[#174d42] bg-[#e1eee7] text-[#174d42]"
                      : "border-gray-200 text-gray-600 hover:border-[#75a995]"
                  }`}
                >
                  {style}
                </button>
              ))}
            </div>
          </section>

          <section>
            <h2 className="mb-2 text-lg font-semibold text-[#193b35]">
              Your Interests
            </h2>
            <p className="mb-4 text-sm text-gray-500">
              Select everything you enjoy.
            </p>
            <div className="grid grid-cols-2 gap-3 sm:grid-cols-4">
              {interestOptions.map((interest) => (
                <button
                  key={interest}
                  type="button"
                  onClick={() =>
                    toggleOption(interest, interests, setInterests)
                  }
                  className={`rounded-xl border px-3 py-3 text-sm transition ${
                    interests.includes(interest)
                      ? "border-[#174d42] bg-[#e1eee7] font-semibold text-[#174d42]"
                      : "border-gray-200 text-gray-600 hover:border-[#75a995]"
                  }`}
                >
                  {interests.includes(interest) ? "✓ " : ""}
                  {interest}
                </button>
              ))}
            </div>
          </section>

          <section>
            <h2 className="mb-2 text-lg font-semibold text-[#193b35]">
              Preferred Activities
            </h2>
            <div className="grid grid-cols-2 gap-3 sm:grid-cols-4">
              {activityOptions.map((activity) => (
                <button
                  key={activity}
                  type="button"
                  onClick={() =>
                    toggleOption(activity, activities, setActivities)
                  }
                  className={`rounded-xl border px-3 py-3 text-sm transition ${
                    activities.includes(activity)
                      ? "border-[#174d42] bg-[#e1eee7] font-semibold text-[#174d42]"
                      : "border-gray-200 text-gray-600 hover:border-[#75a995]"
                  }`}
                >
                  {activities.includes(activity) ? "✓ " : ""}
                  {activity}
                </button>
              ))}
            </div>
          </section>

          <section>
            <h2 className="mb-2 text-lg font-semibold text-[#193b35]">
              Additional Preferences
            </h2>
            <textarea
              value={notes}
              onChange={(e) => setNotes(e.target.value)}
              rows={4}
              placeholder="Anything else we should know about your trip?"
              className="form-input resize-none"
            />
          </section>

          {message && (
            <p className="rounded-lg bg-[#e1eee7] p-3 text-sm text-[#174d42]">
              {message}
            </p>
          )}

          <button
            type="submit"
            className="w-full rounded-xl bg-[#174d42] px-6 py-3 font-semibold text-white transition hover:bg-[#10372f]"
          >
            Save My Preferences
          </button>
        </form>
      </div>
    </div>
  );
}
