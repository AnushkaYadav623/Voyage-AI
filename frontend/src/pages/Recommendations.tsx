import { useState } from "react";
import { useNavigate, useParams } from "react-router-dom";
import { ArrowLeft, MapPin, Sparkles, Wallet, Heart, Check } from "lucide-react";

const recommendations = [
  {
    name: "North Goa",
    location: "Goa, India",
    description:
      "Perfect for beaches, nightlife, water sports and exploring local cafes.",
    budget: "₹12,000 – ₹18,000",
    match: 96,
    tags: ["Beaches", "Nightlife", "Food"],
    activities: ["Baga Beach", "Water Sports", "Fort Aguada"],
  },
  {
    name: "South Goa",
    location: "Goa, India",
    description:
      "A peaceful destination with beautiful beaches, nature and relaxation.",
    budget: "₹10,000 – ₹16,000",
    match: 91,
    tags: ["Nature", "Relaxation", "Sightseeing"],
    activities: ["Palolem Beach", "Dudhsagar Falls", "Spice Plantation"],
  },
  {
    name: "Gokarna",
    location: "Karnataka, India",
    description:
      "A budget-friendly coastal destination with scenic beaches and trekking.",
    budget: "₹8,000 – ₹13,000",
    match: 87,
    tags: ["Adventure", "Nature", "Beaches"],
    activities: ["Om Beach", "Beach Trek", "Kudle Beach"],
  },
];

export default function Recommendations() {
  const { tripId } = useParams();
  const navigate = useNavigate();

  const [selectedDestination, setSelectedDestination] =
    useState("");

  const handleSelect = (name: string) => {
    setSelectedDestination(name);

    localStorage.setItem(
      `voyageSelectedDestination_${tripId}`,
      name
    );
  };

  return (
    <div className="min-h-screen bg-[#f8f8f3] px-4 py-10">
      <div className="mx-auto max-w-6xl">
        <button
          onClick={() => navigate(`/trips/${tripId}`)}
          className="mb-6 flex items-center gap-2 text-sm font-medium text-[#174d42] hover:underline"
        >
          <ArrowLeft size={17} />
          Back to Trip Workspace
        </button>

        <div className="mb-8">
          <div className="mb-3 flex items-center gap-2 text-[#75a995]">
            <Sparkles size={19} />
            <span className="text-sm font-semibold uppercase tracking-wider">
              Smart Travel Suggestions
            </span>
          </div>

          <h1 className="text-3xl font-bold text-[#193b35]">
            AI Recommendations
          </h1>

          <p className="mt-3 max-w-2xl text-gray-600">
            Explore destinations selected to match your group's travel
            interests, budget and preferences.
          </p>
        </div>

        <div className="mb-8 rounded-2xl border border-[#dce9df] bg-[#e1eee7] p-5">
          <div className="flex items-start gap-3">
            <Sparkles className="mt-1 shrink-0 text-[#174d42]" />
            <div>
              <h2 className="font-semibold text-[#174d42]">
                Recommendations are ready!
              </h2>
              <p className="mt-1 text-sm text-[#42665a]">
                These are sample suggestions for the frontend demo.
                Personalized AI recommendations will be connected later.
              </p>
            </div>
          </div>
        </div>

        <div className="grid gap-6 md:grid-cols-2 lg:grid-cols-3">
          {recommendations.map((destination) => {
            const isSelected =
              selectedDestination === destination.name;

            return (
              <div
                key={destination.name}
                className="overflow-hidden rounded-2xl border border-gray-100 bg-white shadow-sm transition hover:-translate-y-1 hover:shadow-md"
              >
                <div className="flex h-36 items-center justify-center bg-gradient-to-br from-[#174d42] to-[#75a995]">
                  <MapPin size={42} className="text-white" />
                </div>

                <div className="p-5">
                  <div className="mb-3 flex items-center justify-between gap-2">
                    <h2 className="text-xl font-bold text-[#193b35]">
                      {destination.name}
                    </h2>

                    <span className="rounded-full bg-[#e1eee7] px-3 py-1 text-xs font-bold text-[#174d42]">
                      {destination.match}% match
                    </span>
                  </div>

                  <p className="mb-3 flex items-center gap-2 text-sm text-gray-500">
                    <MapPin size={15} />
                    {destination.location}
                  </p>

                  <p className="mb-4 text-sm leading-6 text-gray-600">
                    {destination.description}
                  </p>

                  <div className="mb-4 flex items-center gap-2 text-sm font-medium text-[#174d42]">
                    <Wallet size={16} />
                    {destination.budget}
                  </div>

                  <div className="mb-4 flex flex-wrap gap-2">
                    {destination.tags.map((tag) => (
                      <span
                        key={tag}
                        className="rounded-full bg-gray-100 px-3 py-1 text-xs text-gray-600"
                      >
                        {tag}
                      </span>
                    ))}
                  </div>

                  <div className="mb-5">
                    <h3 className="mb-2 text-sm font-semibold text-[#193b35]">
                      Suggested Activities
                    </h3>

                    <ul className="space-y-2">
                      {destination.activities.map((activity) => (
                        <li
                          key={activity}
                          className="flex items-center gap-2 text-sm text-gray-600"
                        >
                          <Check size={15} className="text-[#75a995]" />
                          {activity}
                        </li>
                      ))}
                    </ul>
                  </div>

                  <button
                    onClick={() => handleSelect(destination.name)}
                    className={`flex w-full items-center justify-center gap-2 rounded-xl px-4 py-3 text-sm font-semibold transition ${
                      isSelected
                        ? "bg-[#e1eee7] text-[#174d42]"
                        : "bg-[#174d42] text-white hover:bg-[#10372f]"
                    }`}
                  >
                    {isSelected ? (
                      <>
                        <Heart size={16} />
                        Selected
                      </>
                    ) : (
                      "Select Destination"
                    )}
                  </button>
                </div>
              </div>
            );
          })}
        </div>

        {selectedDestination && (
          <div className="mt-8 rounded-2xl border border-[#dce9df] bg-white p-5">
            <p className="font-semibold text-[#174d42]">
              Selected destination: {selectedDestination}
            </p>
            <p className="mt-1 text-sm text-gray-500">
              Your selection has been saved locally for this trip.
            </p>
            <button
              onClick={() => navigate(`/voting/${tripId}`)}
              className="mt-4 rounded-xl bg-[#174d42] px-5 py-3 text-sm font-semibold text-white hover:bg-[#10372f]"
            >
              Continue to Voting
            </button>
          </div>
        )}
      </div>
    </div>
  );
}
