import { Link } from "react-router-dom";
import { getTripMetadata } from "../services/tripService";
import type { Trip } from "../types";

export default function TripCard({ trip }: { trip: Trip }) {
  const metadata = getTripMetadata(trip.description || "");

  return (
    <div className="rounded-2xl border bg-white p-5 shadow-sm">
      <div className="flex items-start justify-between">
        <h3 className="text-lg font-bold">{trip.name}</h3>

        <span className="rounded-full bg-[#e1eee7] px-3 py-1 text-xs font-medium text-[#174d42]">
          {trip.status.toLowerCase()}
        </span>
      </div>

      <p className="mt-3 text-sm text-gray-500">
        📍 {metadata.destination || "Destination to be decided"}
      </p>

      <p className="mt-2 text-sm text-gray-500">
        📅 {trip.startDate} – {trip.endDate}
      </p>

      <p className="mt-2 text-sm text-gray-500">
        👥 {trip.memberCount} members{metadata.budget ? ` · ₹${metadata.budget.toLocaleString("en-IN")} budget` : ""}
      </p>

      <Link
        to={`/trips/${trip.id}`}
        className="mt-5 inline-block font-semibold text-[#174d42]"
      >
        Open Workspace →
      </Link>
    </div>
  );
}