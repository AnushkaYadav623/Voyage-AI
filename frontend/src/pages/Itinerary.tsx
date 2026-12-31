
import { useEffect, useState } from "react";
import { useNavigate, useParams } from "react-router-dom";
import {
  ArrowLeft,
  CalendarDays,
  Clock,
  MapPin,
  Wallet,
  CheckCircle2,
  Circle,
  Sparkles,
} from "lucide-react";

const itineraryDays = [
  {
    day: 1,
    date: "Day 1",
    title: "Arrival & Beach Exploration",
    activities: [
      {
        id: "day1-1",
        time: "10:00 AM",
        title: "Arrival and Hotel Check-in",
        location: "North Goa",
        cost: 0,
        description: "Arrive, settle in and get ready for the trip.",
      },
      {
        id: "day1-2",
        time: "01:00 PM",
        title: "Lunch at a Local Cafe",
        location: "Anjuna",
        cost: 500,
        description: "Explore local Goan food and cafes.",
      },
      {
        id: "day1-3",
        time: "04:00 PM",
        title: "Beach Exploration",
        location: "Baga Beach",
        cost: 300,
        description: "Enjoy the beach and watch the sunset.",
      },
    ],
  },
  {
    day: 2,
    date: "Day 2",
    title: "Adventure & Sightseeing",
    activities: [
      {
        id: "day2-1",
        time: "09:00 AM",
        title: "Fort Aguada Visit",
        location: "Fort Aguada",
        cost: 200,
        description: "Explore the historic fort and scenic views.",
      },
      {
        id: "day2-2",
        time: "12:00 PM",
        title: "Water Sports",
        location: "Calangute Beach",
        cost: 1500,
        description: "Enjoy exciting water sports activities.",
      },
      {
        id: "day2-3",
        time: "06:00 PM",
        title: "Dinner Together",
        location: "Candolim",
        cost: 800,
        description: "Enjoy dinner with the group.",
      },
    ],
  },
  {
    day: 3,
    date: "Day 3",
    title: "Nature & Relaxation",
    activities: [
      {
        id: "day3-1",
        time: "09:00 AM",
        title: "Explore South Goa",
        location: "South Goa",
        cost: 500,
        description: "Travel south and explore peaceful surroundings.",
      },
      {
        id: "day3-2",
        time: "01:00 PM",
        title: "Visit Palolem Beach",
        location: "Palolem Beach",
        cost: 400,
        description: "Relax and enjoy the beautiful coastline.",
      },
      {
        id: "day3-3",
        time: "07:00 PM",
        title: "Group Dinner",
        location: "Palolem",
        cost: 700,
        description: "Enjoy a relaxing evening together.",
      },
    ],
  },
];

export default function Itinerary() {
  const { tripId } = useParams();
  const navigate = useNavigate();

  const [activeDay, setActiveDay] = useState(1);
  const [completedActivities, setCompletedActivities] = useState<string[]>([]);

  useEffect(() => {
    if (!tripId) return;

    const saved = localStorage.getItem(`voyageItinerary_${tripId}`);

    if (saved) {
      try {
        setCompletedActivities(JSON.parse(saved));
      } catch {
        setCompletedActivities([]);
      }
    }
  }, [tripId]);

  const toggleActivity = (activityId: string) => {
    setCompletedActivities((previous) => {
      const updated = previous.includes(activityId)
        ? previous.filter((id) => id !== activityId)
        : [...previous, activityId];

      if (tripId) {
        localStorage.setItem(
          `voyageItinerary_${tripId}`,
          JSON.stringify(updated)
        );
      }

      return updated;
    });
  };

  const currentDay = itineraryDays.find((day) => day.day === activeDay)!;

  const totalActivities = itineraryDays.reduce(
    (total, day) => total + day.activities.length,
    0
  );

  const completedCount = completedActivities.length;
  const progress = Math.round((completedCount / totalActivities) * 100);

  const estimatedCost = currentDay.activities.reduce(
    (total, activity) => total + activity.cost,
    0
  );

  return (
    <div className="min-h-screen bg-[#f8f8f3] px-4 py-10">
      <div className="mx-auto max-w-5xl">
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
              Your Travel Plan
            </span>
          </div>

          <h1 className="text-3xl font-bold text-[#193b35]">
            Trip Itinerary
          </h1>

          <p className="mt-3 text-gray-600">
            Explore your daily schedule and keep track of your activities.
          </p>
        </div>

        <div className="mb-8 rounded-2xl border border-gray-100 bg-white p-6 shadow-sm">
          <div className="mb-4 flex flex-wrap items-center justify-between gap-3">
            <div>
              <h2 className="font-bold text-[#193b35]">
                Your Trip Progress
              </h2>
              <p className="mt-1 text-sm text-gray-500">
                {completedCount} of {totalActivities} activities completed
              </p>
            </div>

            <span className="text-xl font-bold text-[#174d42]">
              {progress}%
            </span>
          </div>

          <div className="h-3 overflow-hidden rounded-full bg-gray-100">
            <div
              className="h-full rounded-full bg-[#174d42] transition-all"
              style={{ width: `${progress}%` }}
            />
          </div>
        </div>

        <div className="mb-6 grid grid-cols-3 gap-3">
          {itineraryDays.map((day) => (
            <button
              key={day.day}
              onClick={() => setActiveDay(day.day)}
              className={`rounded-xl border p-4 text-center transition ${
                activeDay === day.day
                  ? "border-[#174d42] bg-[#e1eee7] text-[#174d42]"
                  : "border-gray-200 bg-white text-gray-600 hover:border-[#75a995]"
              }`}
            >
              <CalendarDays size={20} className="mx-auto mb-2" />
              <span className="block text-sm font-semibold">
                {day.date}
              </span>
              <span className="mt-1 block text-xs">
                {day.activities.length} activities
              </span>
            </button>
          ))}
        </div>

        <div className="rounded-2xl border border-gray-100 bg-white p-6 shadow-sm md:p-8">
          <div className="mb-6 flex flex-wrap items-center justify-between gap-3">
            <div>
              <p className="text-sm font-medium text-[#75a995]">
                {currentDay.date}
              </p>
              <h2 className="mt-1 text-xl font-bold text-[#193b35]">
                {currentDay.title}
              </h2>
            </div>

            <div className="flex items-center gap-2 rounded-lg bg-[#e1eee7] px-3 py-2 text-sm font-medium text-[#174d42]">
              <Wallet size={16} />
              Est. ₹{estimatedCost.toLocaleString("en-IN")}
            </div>
          </div>

          <div className="space-y-5">
            {currentDay.activities.map((activity) => {
              const isCompleted = completedActivities.includes(activity.id);

              return (
                <div
                  key={activity.id}
                  className="flex gap-4 border-l-2 border-[#dce9df] pb-2 pl-5"
                >
                  <div className="-ml-[29px] mt-1 rounded-full bg-white text-[#174d42]">
                    {isCompleted ? (
                      <CheckCircle2 size={20} />
                    ) : (
                      <Circle size={20} />
                    )}
                  </div>

                  <div className="flex-1 rounded-xl border border-gray-100 p-4">
                    <div className="mb-2 flex flex-wrap items-center justify-between gap-2">
                      <span className="flex items-center gap-2 text-xs font-medium text-[#75a995]">
                        <Clock size={14} />
                        {activity.time}
                      </span>

                      <span className="text-sm font-semibold text-[#174d42]">
                        {activity.cost === 0
                          ? "Free"
                          : `₹${activity.cost.toLocaleString("en-IN")}`}
                      </span>
                    </div>

                    <h3
                      className={`font-semibold ${
                        isCompleted
                          ? "text-gray-400 line-through"
                          : "text-[#193b35]"
                      }`}
                    >
                      {activity.title}
                    </h3>

                    <p className="mt-2 text-sm text-gray-500">
                      {activity.description}
                    </p>

                    <p className="mt-3 flex items-center gap-2 text-xs text-gray-500">
                      <MapPin size={14} />
                      {activity.location}
                    </p>

                    <button
                      onClick={() => toggleActivity(activity.id)}
                      className="mt-4 text-sm font-semibold text-[#174d42] hover:underline"
                    >
                      {isCompleted
                        ? "Mark as incomplete"
                        : "Mark as completed"}
                    </button>
                  </div>
                </div>
              );
            })}
          </div>
        </div>

        <div className="mt-6 flex flex-wrap justify-between gap-3">
          <button
            disabled={activeDay === 1}
            onClick={() => setActiveDay((day) => day - 1)}
            className="rounded-xl border border-gray-200 bg-white px-5 py-3 text-sm font-semibold text-gray-600 disabled:cursor-not-allowed disabled:opacity-40"
          >
            Previous Day
          </button>

          <button
            disabled={activeDay === itineraryDays.length}
            onClick={() => setActiveDay((day) => day + 1)}
            className="rounded-xl bg-[#174d42] px-5 py-3 text-sm font-semibold text-white hover:bg-[#10372f] disabled:cursor-not-allowed disabled:opacity-40"
          >
            Next Day
          </button>
        </div>

        <p className="mt-5 text-center text-xs text-gray-500">
          Frontend demo: this is sample itinerary data. AI-generated
          itineraries will be integrated later.
        </p>
      </div>
    </div>
  );
}
