import { useState } from "react";
import { CalendarDays, Clock3, MapPin, Wallet } from "lucide-react";
import type { ItineraryDay } from "../types";

export default function ItineraryTimeline({ days }: { days: ItineraryDay[] }) {
  const [selectedDay, setSelectedDay] = useState(0);
  const dayIndex = Math.min(selectedDay, days.length - 1);
  const day = days[dayIndex];

  if (!day) {
    return (
      <div className="rounded-2xl border border-dashed border-[#cbd9d0] bg-white p-10 text-center text-gray-500">
        No day-by-day activities are available yet.
      </div>
    );
  }

  return (
    <section className="rounded-2xl border border-[#e8ece7] bg-white p-5 shadow-sm md:p-7">
      <div className="mb-5 flex flex-wrap gap-2" role="tablist" aria-label="Itinerary days">
        {days.map((item, index) => (
          <button
            key={`${item.dayNumber}-${item.date}`}
            type="button"
            role="tab"
            aria-selected={dayIndex === index}
            onClick={() => setSelectedDay(index)}
            className={`rounded-xl border px-4 py-3 text-left transition ${
              dayIndex === index
                ? "border-[#174d42] bg-[#e1eee7] text-[#174d42]"
                : "border-gray-200 text-gray-600 hover:border-[#75a995]"
            }`}
          >
            <span className="flex items-center gap-2 text-sm font-semibold">
              <CalendarDays size={16} /> Day {item.dayNumber}
            </span>
            <span className="mt-1 block text-xs">{item.date}</span>
          </button>
        ))}
      </div>

      <div className="space-y-4">
        {day.activities.length === 0 ? (
          <p className="rounded-xl bg-[#f6f8f5] p-5 text-sm text-gray-500">
            No activities scheduled for this day.
          </p>
        ) : day.activities.map((activity, index) => (
          <article key={activity.id} className="relative flex gap-4">
            <div className="flex w-20 shrink-0 flex-col items-center">
              <span className="rounded-full bg-[#174d42] px-2.5 py-1 text-xs font-semibold text-white">
                {activity.timeSlot || activity.startTime || "Anytime"}
              </span>
              {index < day.activities.length - 1 && (
                <span className="mt-2 h-full min-h-8 w-px bg-[#dce9df]" />
              )}
            </div>
            <div className="mb-2 min-w-0 flex-1 rounded-xl border border-gray-100 p-4">
              <h3 className="font-bold text-[#193b35]">{activity.title}</h3>
              {activity.description && (
                <p className="mt-2 text-sm leading-6 text-gray-600">{activity.description}</p>
              )}
              <div className="mt-3 flex flex-wrap gap-x-5 gap-y-2 text-xs text-gray-500">
                {activity.location && (
                  <span className="inline-flex items-center gap-1">
                    <MapPin size={14} /> {activity.location}
                  </span>
                )}
                {activity.endTime && (
                  <span className="inline-flex items-center gap-1">
                    <Clock3 size={14} /> Ends {activity.endTime}
                  </span>
                )}
                {activity.estimatedCost != null && (
                  <span className="inline-flex items-center gap-1">
                    <Wallet size={14} /> ₹{activity.estimatedCost.toLocaleString("en-IN")}
                  </span>
                )}
              </div>
              {(activity.foodSuggestion || activity.transportSuggestion || activity.notes) && (
                <p className="mt-3 rounded-lg bg-[#f6f8f5] p-3 text-xs leading-5 text-gray-600">
                  {[activity.foodSuggestion, activity.transportSuggestion, activity.notes]
                    .filter(Boolean)
                    .join(" · ")}
                </p>
              )}
            </div>
          </article>
        ))}
      </div>
    </section>
  );
}
