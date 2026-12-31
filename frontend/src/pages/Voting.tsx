
import { useEffect, useState } from "react";
import { useNavigate, useParams } from "react-router-dom";
import { ArrowLeft, CheckCircle2, Vote } from "lucide-react";

const destinations = [
  {
    name: "North Goa",
    description: "Beaches, water sports, cafes and nightlife.",
  },
  {
    name: "South Goa",
    description: "Peaceful beaches, nature and relaxation.",
  },
  {
    name: "Gokarna",
    description: "Scenic beaches, trekking and adventure.",
  },
];

const activities = [
  "Water Sports",
  "Beach Trekking",
  "Sightseeing",
  "Local Food Tour",
  "Shopping",
  "Camping",
];

export default function Voting() {
  const { tripId } = useParams();
  const navigate = useNavigate();

  const [selectedDestination, setSelectedDestination] = useState("");
  const [selectedActivities, setSelectedActivities] = useState<string[]>([]);
  const [hasVoted, setHasVoted] = useState(false);

  useEffect(() => {
    if (!tripId) return;

    const savedVote = localStorage.getItem(`voyageVote_${tripId}`);

    if (savedVote) {
      const vote = JSON.parse(savedVote);
      setSelectedDestination(vote.destination || "");
      setSelectedActivities(vote.activities || []);
      setHasVoted(true);
    } else {
      const recommendation = localStorage.getItem(
        `voyageSelectedDestination_${tripId}`
      );

      if (recommendation) {
        setSelectedDestination(recommendation);
      }
    }
  }, [tripId]);

  const toggleActivity = (activity: string) => {
    setSelectedActivities((previous) =>
      previous.includes(activity)
        ? previous.filter((item) => item !== activity)
        : [...previous, activity]
    );
  };

  const handleVote = () => {
    if (!selectedDestination) {
      alert("Please select your preferred destination.");
      return;
    }

    if (!tripId) return;

    const vote = {
      destination: selectedDestination,
      activities: selectedActivities,
      submittedAt: new Date().toISOString(),
    };

    localStorage.setItem(
      `voyageVote_${tripId}`,
      JSON.stringify(vote)
    );

    setHasVoted(true);
  };

  const handleChangeVote = () => {
    setHasVoted(false);
  };

  return (
    <div className="min-h-screen bg-[#f8f8f3] px-4 py-10">
      <div className="mx-auto max-w-4xl">
        <button
          onClick={() => navigate(`/trips/${tripId}`)}
          className="mb-6 flex items-center gap-2 text-sm font-medium text-[#174d42] hover:underline"
        >
          <ArrowLeft size={17} />
          Back to Trip Workspace
        </button>

        <div className="mb-8">
          <div className="mb-3 flex items-center gap-2 text-[#75a995]">
            <Vote size={20} />
            <span className="text-sm font-semibold uppercase tracking-wider">
              Decide Together
            </span>
          </div>

          <h1 className="text-3xl font-bold text-[#193b35]">
            Group Voting
          </h1>

          <p className="mt-3 text-gray-600">
            Share your choices and help your group decide the perfect trip.
          </p>
        </div>

        {hasVoted && (
          <div className="mb-6 flex items-start gap-3 rounded-xl border border-[#dce9df] bg-[#e1eee7] p-4">
            <CheckCircle2 className="mt-0.5 text-[#174d42]" />
            <div>
              <h2 className="font-semibold text-[#174d42]">
                Your vote has been saved!
              </h2>
              <p className="mt-1 text-sm text-[#42665a]">
                You can change your choices before the group finalizes its plan.
              </p>
            </div>
          </div>
        )}

        <div className="space-y-8 rounded-2xl border border-gray-100 bg-white p-6 shadow-sm md:p-8">
          <section>
            <div className="mb-4">
              <h2 className="text-xl font-bold text-[#193b35]">
                1. Choose Your Destination
              </h2>
              <p className="mt-1 text-sm text-gray-500">
                Select the destination you would most like to visit.
              </p>
            </div>

            <div className="space-y-3">
              {destinations.map((destination) => {
                const selected =
                  selectedDestination === destination.name;

                return (
                  <button
                    type="button"
                    key={destination.name}
                    disabled={hasVoted}
                    onClick={() =>
                      setSelectedDestination(destination.name)
                    }
                    className={`flex w-full items-center justify-between rounded-xl border p-4 text-left transition ${
                      selected
                        ? "border-[#174d42] bg-[#e1eee7]"
                        : "border-gray-200 hover:border-[#75a995]"
                    } ${hasVoted ? "cursor-not-allowed" : ""}`}
                  >
                    <div>
                      <h3 className="font-semibold text-[#193b35]">
                        {destination.name}
                      </h3>
                      <p className="mt-1 text-sm text-gray-500">
                        {destination.description}
                      </p>
                    </div>

                    <span
                      className={`ml-3 flex h-5 w-5 shrink-0 items-center justify-center rounded-full border ${
                        selected
                          ? "border-[#174d42] bg-[#174d42] text-white"
                          : "border-gray-300"
                      }`}
                    >
                      {selected && <CheckCircle2 size={15} />}
                    </span>
                  </button>
                );
              })}
            </div>
          </section>

          <div className="border-t border-gray-100" />

          <section>
            <div className="mb-4">
              <h2 className="text-xl font-bold text-[#193b35]">
                2. Choose Your Activities
              </h2>
              <p className="mt-1 text-sm text-gray-500">
                Select all the activities you want to include.
              </p>
            </div>

            <div className="grid grid-cols-2 gap-3 sm:grid-cols-3">
              {activities.map((activity) => {
                const selected = selectedActivities.includes(activity);

                return (
                  <button
                    type="button"
                    key={activity}
                    disabled={hasVoted}
                    onClick={() => toggleActivity(activity)}
                    className={`rounded-xl border px-3 py-4 text-sm font-medium transition ${
                      selected
                        ? "border-[#174d42] bg-[#e1eee7] text-[#174d42]"
                        : "border-gray-200 text-gray-600 hover:border-[#75a995]"
                    } ${hasVoted ? "cursor-not-allowed" : ""}`}
                  >
                    {selected ? "✓ " : ""}
                    {activity}
                  </button>
                );
              })}
            </div>
          </section>

          <div className="border-t border-gray-100" />

          {hasVoted ? (
            <button
              type="button"
              onClick={handleChangeVote}
              className="w-full rounded-xl border border-[#174d42] px-6 py-3 font-semibold text-[#174d42] transition hover:bg-[#e1eee7]"
            >
              Change My Vote
            </button>
          ) : (
            <button
              type="button"
              onClick={handleVote}
              className="w-full rounded-xl bg-[#174d42] px-6 py-3 font-semibold text-white transition hover:bg-[#10372f]"
            >
              Submit My Vote
            </button>
          )}
        </div>

        <p className="mt-5 text-center text-xs text-gray-500">
          Frontend demo: votes are stored locally in this browser.
          Group-wide voting will be enabled after backend integration.
        </p>
      </div>
    </div>
  );
}
