import { useEffect, useState, type FormEvent } from "react";
import { Link, useParams } from "react-router-dom";
import api from "../services/api";
import { useAuth } from "../context/AuthContext";
import { useTripSyncListener } from "../hooks/useTripSocket";
import type { TripPreference } from "../types";

interface ApiResponse<T> {
  data: T;
}

interface PreferenceForm {
  budgetMin: string;
  budgetMax: string;
  availableStartDate: string;
  availableEndDate: string;
  preferredDestinations: string;
  activities: string[];
  interests: string[];
  foodPreferences: string;
  shoppingPreferences: string;
  needsAloneTime: boolean;
}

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

const emptyForm: PreferenceForm = {
  budgetMin: "",
  budgetMax: "",
  availableStartDate: "",
  availableEndDate: "",
  preferredDestinations: "",
  activities: [],
  interests: [],
  foodPreferences: "",
  shoppingPreferences: "",
  needsAloneTime: false,
};

function getErrorMessage(error: unknown): string {
  if (
    typeof error === "object" &&
    error !== null &&
    "response" in error &&
    typeof error.response === "object" &&
    error.response !== null &&
    "data" in error.response &&
    typeof error.response.data === "object" &&
    error.response.data !== null &&
    "message" in error.response.data &&
    typeof error.response.data.message === "string"
  ) {
    return error.response.data.message;
  }
  return "Unable to save or load preferences. Please try again.";
}

function preferenceToForm(preference?: TripPreference): PreferenceForm {
  if (!preference) return emptyForm;
  return {
    budgetMin: preference.budgetMin?.toString() ?? "",
    budgetMax: preference.budgetMax?.toString() ?? "",
    availableStartDate: preference.availableStartDate ?? "",
    availableEndDate: preference.availableEndDate ?? "",
    preferredDestinations: preference.preferredDestinations.join(", "),
    activities: preference.activities,
    interests: preference.interests,
    foodPreferences: preference.foodPreferences ?? "",
    shoppingPreferences: preference.shoppingPreferences ?? "",
    needsAloneTime: preference.needsAloneTime,
  };
}

export default function Preferences({ embedded = false }: { embedded?: boolean }) {
  const { tripId } = useParams();
  const { user } = useAuth();
  const [members, setMembers] = useState<TripPreference[]>([]);
  const [form, setForm] = useState<PreferenceForm>(emptyForm);
  const [loading, setLoading] = useState(true);
  const [saving, setSaving] = useState(false);
  const [message, setMessage] = useState("");
  const myPreference = members.find((preference) => preference.userId === user?.id);

  useEffect(() => {
    if (!tripId) return;
    let active = true;
    api
      .get<ApiResponse<TripPreference[]>>(`/trips/${tripId}/preferences`)
      .then((response) => {
        if (!active) return;
        setMembers(response.data.data);
        const mine = response.data.data.find((preference) => preference.userId === user?.id);
        setForm(preferenceToForm(mine));
      })
      .catch((error: unknown) => {
        if (active) setMessage(getErrorMessage(error));
      })
      .finally(() => {
        if (active) setLoading(false);
      });
    return () => {
      active = false;
    };
  }, [tripId, user?.id]);

  useTripSyncListener(tripId, (event) => {
    if (event.eventType !== "PREFERENCE_UPDATED" || !tripId) return;
    api
      .get<ApiResponse<TripPreference[]>>(`/trips/${tripId}/preferences`)
      .then((response) => setMembers(response.data.data))
      .catch((error: unknown) => setMessage(getErrorMessage(error)));
  });

  const togglePreference = (field: "activities" | "interests", value: string) => {
    setForm((previous) => ({
      ...previous,
      [field]: previous[field].includes(value)
        ? previous[field].filter((item) => item !== value)
        : [...previous[field], value],
    }));
  };

  const handleSubmit = async (event: FormEvent<HTMLFormElement>) => {
    event.preventDefault();
    if (!tripId) return;
    const minimum = form.budgetMin ? Number(form.budgetMin) : null;
    const maximum = form.budgetMax ? Number(form.budgetMax) : null;
    if (minimum !== null && maximum !== null && maximum < minimum) {
      setMessage("Maximum budget must be at least the minimum budget.");
      return;
    }
    if (
      form.availableStartDate &&
      form.availableEndDate &&
      form.availableEndDate < form.availableStartDate
    ) {
      setMessage("Availability end date must be on or after the start date.");
      return;
    }

    const payload = {
      budgetMin: minimum,
      budgetMax: maximum,
      availableStartDate: form.availableStartDate || null,
      availableEndDate: form.availableEndDate || null,
      preferredDestinations: form.preferredDestinations
        .split(",")
        .map((destination) => destination.trim())
        .filter(Boolean),
      activities: form.activities,
      interests: form.interests,
      foodPreferences: form.foodPreferences.trim(),
      shoppingPreferences: form.shoppingPreferences.trim(),
      needsAloneTime: form.needsAloneTime,
    };

    setSaving(true);
    setMessage("");
    try {
      const response = myPreference
        ? await api.put<ApiResponse<TripPreference>>(
            `/trips/${tripId}/preferences`,
            payload
          )
        : await api.post<ApiResponse<TripPreference>>(
            `/trips/${tripId}/preferences`,
            payload
          );
      const savedPreference = response.data.data;
      setMembers((previous) => [
        ...previous.filter((preference) => preference.userId !== savedPreference.userId),
        savedPreference,
      ]);
      setMessage("Your preferences have been saved.");
    } catch (error: unknown) {
      setMessage(getErrorMessage(error));
    } finally {
      setSaving(false);
    }
  };

  return (
    <div className={embedded ? "" : "min-h-screen bg-[#f8f8f3] px-4 py-10"}>
      <div className={embedded ? "w-full" : "mx-auto max-w-6xl"}>
        {!embedded && (
          <Link
            to={`/trips/${tripId}`}
            className="text-sm font-medium text-[#174d42] hover:underline"
          >
            ← Back to Trip Workspace
          </Link>
        )}

        <header className={`mb-8 ${embedded ? "mt-0" : "mt-6"}`}>
          <p className="text-sm font-semibold uppercase tracking-wider text-[#75a995]">
            Plan Together
          </p>
          <h1 className="mt-2 text-3xl font-bold text-[#193b35]">
            Trip Preferences
          </h1>
          <p className="mt-3 text-gray-600">
            Save your preferences and compare everyone&apos;s priorities side by side.
          </p>
        </header>

        {message && (
          <p role="status" className="mb-5 rounded-lg bg-[#e1eee7] p-3 text-sm text-[#174d42]">
            {message}
          </p>
        )}

        <form
          onSubmit={handleSubmit}
          className="mb-10 space-y-7 rounded-2xl border border-gray-100 bg-white p-6 shadow-sm md:p-8"
        >
          <h2 className="text-xl font-bold text-[#193b35]">Your preferences</h2>

          <section className="grid gap-4 sm:grid-cols-2">
            <label className="text-sm font-medium text-gray-600">
              Minimum budget (₹)
              <input
                type="number"
                min="0"
                value={form.budgetMin}
                onChange={(event) => setForm({ ...form, budgetMin: event.target.value })}
                className="form-input mt-2"
              />
            </label>
            <label className="text-sm font-medium text-gray-600">
              Maximum budget (₹)
              <input
                type="number"
                min="0"
                value={form.budgetMax}
                onChange={(event) => setForm({ ...form, budgetMax: event.target.value })}
                className="form-input mt-2"
              />
            </label>
            <label className="text-sm font-medium text-gray-600">
              Available from
              <input
                type="date"
                value={form.availableStartDate}
                onChange={(event) =>
                  setForm({ ...form, availableStartDate: event.target.value })
                }
                className="form-input mt-2"
              />
            </label>
            <label className="text-sm font-medium text-gray-600">
              Available through
              <input
                type="date"
                value={form.availableEndDate}
                onChange={(event) =>
                  setForm({ ...form, availableEndDate: event.target.value })
                }
                className="form-input mt-2"
              />
            </label>
          </section>

          <label className="block text-sm font-medium text-gray-600">
            Preferred destinations (comma separated)
            <input
              value={form.preferredDestinations}
              onChange={(event) =>
                setForm({ ...form, preferredDestinations: event.target.value })
              }
              placeholder="Goa, Jaipur, Manali"
              className="form-input mt-2"
            />
          </label>

          <section>
            <h3 className="mb-3 text-sm font-semibold text-gray-600">
              Interests
            </h3>
            <div className="mb-6 grid grid-cols-2 gap-3 sm:grid-cols-4">
              {interestOptions.map((interest) => {
                const selected = form.interests.includes(interest);
                return (
                  <button
                    key={interest}
                    type="button"
                    onClick={() => togglePreference("interests", interest)}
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
            <h3 className="mb-3 text-sm font-semibold text-gray-600">
              Activities you enjoy
            </h3>
            <div className="grid grid-cols-2 gap-3 sm:grid-cols-4">
              {activityOptions.map((activity) => {
                const selected = form.activities.includes(activity);
                return (
                  <button
                    key={activity}
                    type="button"
                    onClick={() => togglePreference("activities", activity)}
                    className={`rounded-xl border px-3 py-3 text-sm transition ${
                      selected
                        ? "border-[#174d42] bg-[#e1eee7] font-semibold text-[#174d42]"
                        : "border-gray-200 text-gray-600 hover:border-[#75a995]"
                    }`}
                  >
                    {selected ? "✓ " : ""}
                    {activity}
                  </button>
                );
              })}
            </div>
          </section>

          <section className="grid gap-4 sm:grid-cols-2">
            <label className="text-sm font-medium text-gray-600">
              Food preferences
              <textarea
                rows={3}
                value={form.foodPreferences}
                onChange={(event) =>
                  setForm({ ...form, foodPreferences: event.target.value })
                }
                placeholder="Vegetarian, local cuisine, ..."
                className="form-input mt-2 resize-y"
              />
            </label>
            <label className="text-sm font-medium text-gray-600">
              Shopping preferences
              <textarea
                rows={3}
                value={form.shoppingPreferences}
                onChange={(event) =>
                  setForm({ ...form, shoppingPreferences: event.target.value })
                }
                placeholder="Local markets, crafts, ..."
                className="form-input mt-2 resize-y"
              />
            </label>
          </section>

          <label className="flex items-start gap-3 text-sm text-gray-700">
            <input
              type="checkbox"
              checked={form.needsAloneTime}
              onChange={(event) =>
                setForm({ ...form, needsAloneTime: event.target.checked })
              }
              className="mt-1 accent-[#174d42]"
            />
            I would like some planned alone time during the trip.
          </label>

          <button
            type="submit"
            disabled={saving}
            className="w-full rounded-xl bg-[#174d42] px-6 py-3 font-semibold text-white transition hover:bg-[#10372f] disabled:opacity-60"
          >
            {saving ? "Saving..." : myPreference ? "Update My Preferences" : "Save My Preferences"}
          </button>
        </form>

        <section>
          <h2 className="mb-4 text-xl font-bold text-[#193b35]">
            Group preferences
          </h2>
          {loading ? (
            <p className="text-sm text-gray-500">Loading member preferences...</p>
          ) : members.length === 0 ? (
            <p className="rounded-xl bg-white p-5 text-sm text-gray-600">
              No preferences have been submitted yet.
            </p>
          ) : (
            <div className="grid gap-4 md:grid-cols-2 xl:grid-cols-3">
              {members.map((preference) => (
                <article
                  key={preference.id}
                  className="space-y-3 rounded-2xl border border-gray-100 bg-white p-5 shadow-sm"
                >
                  <h3 className="text-lg font-semibold text-[#174d42]">
                    {preference.userName}
                    {preference.userId === user?.id ? " (you)" : ""}
                  </h3>
                  <p className="text-sm text-gray-600">
                    Budget: {preference.budgetMin ?? "—"} – {preference.budgetMax ?? "—"}
                  </p>
                  <p className="text-sm text-gray-600">
                    Available: {preference.availableStartDate ?? "Flexible"} –{" "}
                    {preference.availableEndDate ?? "Flexible"}
                  </p>
                  <PreferenceList label="Destinations" values={preference.preferredDestinations} />
                  <PreferenceList label="Activities" values={preference.activities} />
                  <PreferenceList label="Interests" values={preference.interests} />
                  <p className="text-sm text-gray-600">
                    Food: {preference.foodPreferences || "No preference specified"}
                  </p>
                  <p className="text-sm text-gray-600">
                    Shopping: {preference.shoppingPreferences || "No preference specified"}
                  </p>
                  <p className="text-sm text-gray-600">
                    Alone time: {preference.needsAloneTime ? "Preferred" : "Not requested"}
                  </p>
                </article>
              ))}
            </div>
          )}
        </section>
      </div>
    </div>
  );
}

function PreferenceList({ label, values }: { label: string; values: string[] }) {
  return (
    <p className="text-sm text-gray-600">
      {label}: {values.length > 0 ? values.join(", ") : "None selected"}
    </p>
  );
}
