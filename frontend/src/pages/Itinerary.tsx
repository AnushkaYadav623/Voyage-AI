import { useCallback, useEffect, useMemo, useState, type FormEvent } from "react";
import { useNavigate, useParams } from "react-router-dom";
import {
  ArrowLeft,
  CalendarDays,
  Check,
  Clock,
  MapPin,
  Plus,
  Sparkles,
  Trash2,
  Wallet,
  X,
} from "lucide-react";
import api from "../services/api";
import { useAuth } from "../context/AuthContext";
import { useTripSyncListener } from "../hooks/useTripSocket";
import type {
  ItineraryProposal,
  ItineraryVersion,
  TravelComparison,
  TripMemberRecord,
} from "../types";

interface ApiResponse<T> {
  data: T;
}

type PageTab = "itinerary" | "compare";
type ProposalMode = "ADD" | "EDIT";

const TIME_SLOTS = ["MORNING", "AFTERNOON", "EVENING"] as const;

export default function Itinerary({ embeddedSection }: { embeddedSection?: PageTab }) {
  const { tripId } = useParams();
  const navigate = useNavigate();
  const { user } = useAuth();
  const [tab, setTab] = useState<PageTab>(embeddedSection ?? "itinerary");
  const visibleTab = embeddedSection ?? tab;
  const [itineraries, setItineraries] = useState<ItineraryVersion[]>([]);
  const [proposals, setProposals] = useState<ItineraryProposal[]>([]);
  const [members, setMembers] = useState<TripMemberRecord[]>([]);
  const [activeDay, setActiveDay] = useState(1);
  const [loading, setLoading] = useState(true);
  const [busy, setBusy] = useState(false);
  const [error, setError] = useState("");
  const [modalMode, setModalMode] = useState<ProposalMode | null>(null);
  const [editingActivityId, setEditingActivityId] = useState<number | null>(null);
  const [formDay, setFormDay] = useState(1);
  const [formTitle, setFormTitle] = useState("");
  const [formTimeSlot, setFormTimeSlot] = useState<(typeof TIME_SLOTS)[number]>("MORNING");
  const [formDescription, setFormDescription] = useState("");
  const [formLocation, setFormLocation] = useState("");
  const [formCost, setFormCost] = useState("");
  const [origin, setOrigin] = useState("");
  const [comparison, setComparison] = useState<TravelComparison | null>(null);
  const [comparisonLoading, setComparisonLoading] = useState(false);

  const refreshWorkspace = useCallback(async (id: string) => {
    const [itineraryResponse, proposalResponse, memberResponse] = await Promise.all([
      api.get<ApiResponse<ItineraryVersion[]>>(`/trips/${id}/itineraries`),
      api.get<ApiResponse<ItineraryProposal[]>>(`/trips/${id}/itinerary/proposals`),
      api.get<ApiResponse<TripMemberRecord[]>>(`/trips/${id}/members`),
    ]);
    setItineraries(itineraryResponse.data.data);
    setProposals(proposalResponse.data.data);
    setMembers(memberResponse.data.data);
  }, []);

  useEffect(() => {
    if (!tripId) return;
    let cancelled = false;
    Promise.all([
      api.get<ApiResponse<ItineraryVersion[]>>(`/trips/${tripId}/itineraries`),
      api.get<ApiResponse<ItineraryProposal[]>>(`/trips/${tripId}/itinerary/proposals`),
      api.get<ApiResponse<TripMemberRecord[]>>(`/trips/${tripId}/members`),
    ])
      .then(([itineraryResponse, proposalResponse, memberResponse]) => {
        if (cancelled) return;
        setItineraries(itineraryResponse.data.data);
        setProposals(proposalResponse.data.data);
        setMembers(memberResponse.data.data);
      })
      .catch(() => {
        if (!cancelled) setError("Unable to load the itinerary workspace.");
      })
      .finally(() => {
        if (!cancelled) setLoading(false);
      });
    return () => {
      cancelled = true;
    };
  }, [tripId]);

  const itinerary = useMemo(() => {
    return [...itineraries].sort((a, b) => {
      if (a.status === "ACTIVE" && b.status !== "ACTIVE") return -1;
      if (b.status === "ACTIVE" && a.status !== "ACTIVE") return 1;
      return b.version - a.version;
    })[0] ?? null;
  }, [itineraries]);

  const days = itinerary?.dayPlans ?? [];
  const currentDay = days.find((day) => day.dayNumber === activeDay) ?? days[0];
  const pendingProposals = proposals.filter((proposal) => proposal.status === "PENDING");
  const myMembership = members.find((member) => member.userId === user?.id);

  const submitProposal = async (event: FormEvent<HTMLFormElement>) => {
    event.preventDefault();
    if (!tripId || !modalMode) return;
    setError("");
    setBusy(true);
    try {
      await api.post(`/trips/${tripId}/itinerary/proposals`, {
        changes: [{
          changeType: modalMode,
          ...(editingActivityId ? { activityId: editingActivityId } : {}),
          dayNumber: formDay,
          timeSlot: formTimeSlot,
          title: formTitle.trim(),
          description: formDescription.trim() || null,
          location: formLocation.trim() || null,
          estimatedCost: formCost ? Number(formCost) : null,
        }],
      });
      closeModal();
      await refreshWorkspace(tripId);
    } catch {
      setError("Unable to submit the itinerary proposal.");
    } finally {
      setBusy(false);
    }
  };

  const closeModal = () => {
    setModalMode(null);
    setEditingActivityId(null);
    setFormTitle("");
    setFormDescription("");
    setFormLocation("");
    setFormCost("");
  };

  const openAddModal = (dayNumber: number) => {
    setFormDay(dayNumber);
    setModalMode("ADD");
  };

  const openEditModal = (activity: NonNullable<typeof currentDay>["activities"][number], dayNumber: number) => {
    setFormDay(dayNumber);
    setEditingActivityId(activity.id);
    setFormTitle(activity.title);
    setFormDescription(activity.description ?? "");
    setFormLocation(activity.location ?? "");
    setFormCost(activity.estimatedCost?.toString() ?? "");
    setFormTimeSlot(activity.timeSlot);
    setModalMode("EDIT");
  };

  const submitRemovalProposal = async (activityId: number) => {
    if (!tripId) return;
    setError("");
    setBusy(true);
    try {
      await api.post(`/trips/${tripId}/itinerary/proposals`, {
        changes: [{ changeType: "REMOVE", activityId }],
      });
      await refreshWorkspace(tripId);
    } catch {
      setError("Unable to propose removing this activity.");
    } finally {
      setBusy(false);
    }
  };

  const respondToProposal = async (proposalId: number, action: "approve" | "reject") => {
    if (!tripId) return;
    setError("");
    setBusy(true);
    try {
      await api.post(`/trips/${tripId}/itinerary/proposals/${proposalId}/${action}`);
      await refreshWorkspace(tripId);
    } catch {
      setError(`Unable to ${action} this proposal.`);
    } finally {
      setBusy(false);
    }
  };

  const generateItinerary = async () => {
    if (!tripId) return;
    setError("");
    setBusy(true);
    try {
      await api.post(`/trips/${tripId}/itineraries/generate`);
      await refreshWorkspace(tripId);
    } catch {
      setError("Unable to generate an itinerary for this trip.");
    } finally {
      setBusy(false);
    }
  };

  const fetchComparison = useCallback(async () => {
    if (!tripId) return;
    setError("");
    setComparisonLoading(true);
    try {
      const response = await api.get<ApiResponse<TravelComparison>>(
        `/trips/${tripId}/travel-comparisons`,
        { params: origin.trim() ? { origin: origin.trim() } : {} },
      );
      setComparison(response.data.data);
    } catch {
      setError("Unable to load travel comparisons. Please try again.");
    } finally {
      setComparisonLoading(false);
    }
  }, [origin, tripId]);

  const loadComparison = (event: FormEvent<HTMLFormElement>) => {
    event.preventDefault();
    void fetchComparison();
  };

  useTripSyncListener(tripId, (event) => {
    if (event.eventType === "ITINERARY_UPDATED" && tripId) {
      void refreshWorkspace(tripId).catch(() => setError("Unable to refresh the itinerary."));
    }
    if (event.eventType === "POLL_UPDATED" && visibleTab === "compare") {
      void fetchComparison();
    }
  });

  if (!tripId) return <PageMessage message="Trip ID is missing." />;
  if (loading) return <PageMessage message="Loading itinerary..." />;

  return (
    <div className={embeddedSection ? "" : "min-h-screen bg-[#f8f8f3] px-4 py-8 md:px-8"}>
      <main className={embeddedSection ? "w-full" : "mx-auto max-w-5xl"}>
        {!embeddedSection && (
          <button
            onClick={() => navigate(`/trips/${tripId}`)}
            className="mb-6 flex items-center gap-2 text-sm font-medium text-[#174d42] hover:underline"
          >
            <ArrowLeft size={17} />
            Back to Trip Workspace
          </button>
        )}

        {!embeddedSection && <header className="mb-7">
          <div className="mb-3 flex items-center gap-2 text-[#75a995]">
            <Sparkles size={19} />
            <span className="text-sm font-semibold uppercase tracking-wider">Group travel planning</span>
          </div>
          <h1 className="text-3xl font-bold text-[#193b35]">Itinerary & Travel Compare</h1>
          <p className="mt-2 text-gray-600">
            Collaborate on the schedule and compare estimated transport, hotels, and food.
          </p>
        </header>}

        {!embeddedSection && (
          <div className="mb-6 flex gap-2 border-b border-gray-200">
            <TabButton active={tab === "itinerary"} onClick={() => setTab("itinerary")}>Itinerary & approvals</TabButton>
            <TabButton active={tab === "compare"} onClick={() => setTab("compare")}>AI travel & price compare</TabButton>
          </div>
        )}

        {error && (
          <div role="alert" className="mb-5 flex items-center justify-between rounded-xl bg-red-50 p-3 text-sm text-red-700">
            {error}
            <button type="button" onClick={() => setError("")} aria-label="Dismiss error"><X size={16} /></button>
          </div>
        )}

        {visibleTab === "itinerary" ? (
          <>
            {pendingProposals.length > 0 && (
              <section className="mb-6 rounded-2xl border border-amber-200 bg-amber-50 p-5">
                <div className="flex flex-wrap items-center justify-between gap-2">
                  <div>
                    <h2 className="font-bold text-amber-900">Pending Group Approvals</h2>
                    <p className="mt-1 text-sm text-amber-800">
                      {pendingProposals.length} itinerary change{pendingProposals.length === 1 ? "" : "s"} awaiting member approval.
                    </p>
                  </div>
                  <span className="rounded-full bg-white px-3 py-1 text-sm font-semibold text-amber-900">
                    {pendingProposals.length} pending
                  </span>
                </div>
                <div className="mt-4 space-y-3">
                  {pendingProposals.map((proposal) => {
                    const alreadyApproved = myMembership
                      ? proposal.approvedMemberIds.includes(myMembership.id)
                      : false;
                    return (
                      <div key={proposal.id} className="rounded-xl border border-amber-100 bg-white p-4">
                        <div className="flex flex-wrap items-start justify-between gap-3">
                          <div>
                            <p className="font-semibold text-[#193b35]">
                              {proposal.changes.map(describeChange).join(" · ")}
                            </p>
                            <p className="mt-1 text-sm text-gray-500">
                              Proposed by {proposal.proposedByName} · {proposal.approvalCount}/{proposal.requiredApprovals} approvals
                            </p>
                          </div>
                          <div className="flex gap-2">
                            <button
                              type="button"
                              disabled={busy || !myMembership || alreadyApproved}
                              onClick={() => void respondToProposal(proposal.id, "approve")}
                              className="inline-flex items-center gap-1 rounded-lg bg-[#174d42] px-3 py-2 text-sm font-semibold text-white disabled:opacity-50"
                            >
                              <Check size={15} /> {alreadyApproved ? "Approved" : "Approve"}
                            </button>
                            <button
                              type="button"
                              disabled={busy}
                              onClick={() => void respondToProposal(proposal.id, "reject")}
                              className="rounded-lg border border-red-200 px-3 py-2 text-sm font-semibold text-red-700 disabled:opacity-50"
                            >
                              Reject
                            </button>
                          </div>
                        </div>
                      </div>
                    );
                  })}
                </div>
              </section>
            )}

            {!itinerary ? (
              <section className="rounded-2xl border border-gray-100 bg-white p-8 text-center shadow-sm">
                <CalendarDays className="mx-auto text-[#75a995]" size={38} />
                <h2 className="mt-4 text-xl font-bold text-[#193b35]">No itinerary yet</h2>
                <p className="mt-2 text-sm text-gray-500">Generate a first itinerary to start planning together.</p>
                <button
                  type="button"
                  disabled={busy}
                  onClick={() => void generateItinerary()}
                  className="mt-5 rounded-xl bg-[#174d42] px-5 py-3 text-sm font-semibold text-white disabled:opacity-60"
                >
                  {busy ? "Generating..." : "Generate Itinerary"}
                </button>
              </section>
            ) : (
              <>
                <div className="mb-6 flex flex-wrap items-center justify-between gap-3 rounded-2xl bg-white p-5 shadow-sm">
                  <div>
                    <h2 className="text-xl font-bold text-[#193b35]">{itinerary.destinationName ?? "Trip itinerary"}</h2>
                    <p className="mt-1 text-sm text-gray-500">
                      Version {itinerary.version} · {itinerary.status.toLowerCase()} · {itinerary.totalDays} days
                    </p>
                  </div>
                  <div className="flex items-center gap-2 rounded-lg bg-[#e1eee7] px-3 py-2 text-sm font-medium text-[#174d42]">
                    <Wallet size={16} /> Est. ₹{(itinerary.totalEstimatedCost ?? 0).toLocaleString("en-IN")}
                  </div>
                </div>

                {days.length > 0 && (
                  <div className="mb-6 grid grid-cols-2 gap-3 sm:grid-cols-3 md:grid-cols-4">
                    {days.map((day) => (
                      <button
                        key={day.dayNumber}
                        type="button"
                        onClick={() => setActiveDay(day.dayNumber)}
                        className={`rounded-xl border p-4 text-center transition ${currentDay?.dayNumber === day.dayNumber ? "border-[#174d42] bg-[#e1eee7] text-[#174d42]" : "border-gray-200 bg-white text-gray-600 hover:border-[#75a995]"}`}
                      >
                        <CalendarDays size={19} className="mx-auto mb-2" />
                        <span className="block text-sm font-semibold">Day {day.dayNumber}</span>
                        <span className="mt-1 block text-xs">{day.activities.length} activities</span>
                        {day.date && <span className="mt-1 block text-xs">{day.date}</span>}
                      </button>
                    ))}
                  </div>
                )}

                {currentDay && (
                  <section className="rounded-2xl border border-gray-100 bg-white p-6 shadow-sm md:p-8">
                    <div className="mb-6 flex flex-wrap items-center justify-between gap-3">
                      <div>
                        <p className="text-sm font-medium text-[#75a995]">Day {currentDay.dayNumber}</p>
                        <h2 className="mt-1 text-xl font-bold text-[#193b35]">{currentDay.date ?? "Planned activities"}</h2>
                      </div>
                      <button
                        type="button"
                        onClick={() => openAddModal(currentDay.dayNumber)}
                        className="inline-flex items-center gap-2 rounded-xl bg-[#174d42] px-4 py-2.5 text-sm font-semibold text-white"
                      >
                        <Plus size={17} /> Propose activity
                      </button>
                    </div>

                    {currentDay.activities.length ? (
                      <div className="space-y-4 border-l-2 border-[#dce9df] pl-5">
                        {currentDay.activities.map((activity) => (
                          <article key={activity.id} className="relative rounded-xl border border-gray-100 p-4">
                            <span className="absolute -left-[29px] top-5 h-4 w-4 rounded-full border-4 border-white bg-[#75a995]" />
                            <div className="mb-2 flex flex-wrap items-center justify-between gap-2">
                              <span className="flex items-center gap-2 text-xs font-semibold text-[#75a995]">
                                <Clock size={14} />
                                {activity.startTime ?? activity.timeSlot.toLowerCase()}
                                {activity.endTime ? ` – ${activity.endTime}` : ""}
                              </span>
                              <span className="text-sm font-semibold text-[#174d42]">
                                {activity.estimatedCost == null ? "Cost n/a" : `₹${activity.estimatedCost.toLocaleString("en-IN")}`}
                              </span>
                            </div>
                            <h3 className="font-semibold text-[#193b35]">{activity.title}</h3>
                            {activity.description && <p className="mt-2 text-sm text-gray-500">{activity.description}</p>}
                            {activity.location && (
                              <p className="mt-3 flex items-center gap-2 text-xs text-gray-500"><MapPin size={14} />{activity.location}</p>
                            )}
                            <div className="mt-4 flex flex-wrap gap-4">
                              <button
                                type="button"
                                disabled={busy}
                                onClick={() => openEditModal(activity, currentDay.dayNumber)}
                                className="text-sm font-semibold text-[#174d42] hover:underline"
                              >
                                Propose edit
                              </button>
                              <button
                                type="button"
                                disabled={busy}
                                onClick={() => void submitRemovalProposal(activity.id)}
                                className="inline-flex items-center gap-1 text-sm font-semibold text-red-600 hover:underline"
                              >
                                <Trash2 size={14} /> Propose removal
                              </button>
                            </div>
                          </article>
                        ))}
                      </div>
                    ) : (
                      <p className="rounded-xl bg-[#f6f8f5] p-5 text-sm text-gray-500">No activities planned for this day yet.</p>
                    )}
                  </section>
                )}
              </>
            )}
          </>
        ) : (
          <TravelCompare
            origin={origin}
            setOrigin={setOrigin}
            comparison={comparison}
            loading={comparisonLoading}
            onSubmit={loadComparison}
          />
        )}
      </main>

      {modalMode && (
        <div className="fixed inset-0 z-50 flex items-center justify-center bg-black/40 p-4">
          <section role="dialog" aria-modal="true" aria-labelledby="proposal-modal-title" className="w-full max-w-xl rounded-2xl bg-white p-6 shadow-xl">
            <div className="flex items-center justify-between">
              <h2 id="proposal-modal-title" className="text-xl font-bold text-[#193b35]">
                {modalMode === "ADD" ? "Propose an activity" : "Propose activity edit"}
              </h2>
              <button type="button" onClick={closeModal} aria-label="Close modal" className="rounded-lg p-2 text-gray-500 hover:bg-gray-100"><X size={18} /></button>
            </div>
            <form onSubmit={(event) => void submitProposal(event)} className="mt-5 space-y-4">
              <div className="grid gap-4 sm:grid-cols-2">
                <label className="text-sm font-medium text-gray-700">
                  Day number
                  <input type="number" min="1" max={itinerary?.totalDays ?? undefined} value={formDay} onChange={(event) => setFormDay(Number(event.target.value))} required className="form-input mt-2" />
                </label>
                <label className="text-sm font-medium text-gray-700">
                  Time of day
                  <select value={formTimeSlot} onChange={(event) => setFormTimeSlot(event.target.value as (typeof TIME_SLOTS)[number])} className="form-input mt-2">
                    {TIME_SLOTS.map((slot) => <option key={slot} value={slot}>{slot.toLowerCase()}</option>)}
                  </select>
                </label>
                <label className="text-sm font-medium text-gray-700 sm:col-span-2">
                  Activity
                  <input value={formTitle} onChange={(event) => setFormTitle(event.target.value)} required maxLength={255} className="form-input mt-2" placeholder="Activity name" />
                </label>
                <label className="text-sm font-medium text-gray-700 sm:col-span-2">
                  Description
                  <textarea value={formDescription} onChange={(event) => setFormDescription(event.target.value)} rows={2} className="form-input mt-2" />
                </label>
                <label className="text-sm font-medium text-gray-700">
                  Location
                  <input value={formLocation} onChange={(event) => setFormLocation(event.target.value)} className="form-input mt-2" />
                </label>
                <label className="text-sm font-medium text-gray-700">
                  Estimated cost (₹)
                  <input type="number" min="0" step="0.01" value={formCost} onChange={(event) => setFormCost(event.target.value)} className="form-input mt-2" />
                </label>
              </div>
              <div className="flex justify-end gap-3 pt-2">
                <button type="button" onClick={closeModal} className="rounded-xl border border-gray-200 px-4 py-2.5 text-sm font-semibold text-gray-600">Cancel</button>
                <button type="submit" disabled={busy} className="rounded-xl bg-[#174d42] px-5 py-2.5 text-sm font-semibold text-white disabled:opacity-60">
                  {busy ? "Submitting..." : "Submit for approval"}
                </button>
              </div>
            </form>
          </section>
        </div>
      )}
    </div>
  );
}

function TabButton({ active, onClick, children }: { active: boolean; onClick: () => void; children: string }) {
  return (
    <button
      type="button"
      onClick={onClick}
      className={`border-b-2 px-3 py-3 text-sm font-semibold ${active ? "border-[#174d42] text-[#174d42]" : "border-transparent text-gray-500 hover:text-[#174d42]"}`}
    >
      {children}
    </button>
  );
}

function TravelCompare({
  origin,
  setOrigin,
  comparison,
  loading,
  onSubmit,
}: {
  origin: string;
  setOrigin: (origin: string) => void;
  comparison: TravelComparison | null;
  loading: boolean;
  onSubmit: (event: FormEvent<HTMLFormElement>) => void;
}) {
  const money = (value: number) => `${comparison?.currency ?? "INR"} ${value.toLocaleString("en-IN")}`;
  return (
    <section>
      <div className="rounded-2xl border border-gray-100 bg-white p-6 shadow-sm">
        <h2 className="text-xl font-bold text-[#193b35]">Compare your travel options</h2>
        <p className="mt-1 text-sm text-gray-500">AI-generated estimates and search links; prices are not live quotes.</p>
        <form onSubmit={onSubmit} className="mt-5 flex flex-wrap gap-3">
          <label className="min-w-60 flex-1 text-sm font-medium text-gray-700">
            Starting city
            <input value={origin} onChange={(event) => setOrigin(event.target.value)} className="form-input mt-2" placeholder="e.g. Delhi" />
          </label>
          <button type="submit" disabled={loading} className="self-end rounded-xl bg-[#174d42] px-5 py-3 text-sm font-semibold text-white disabled:opacity-60">
            {loading ? "Comparing..." : "Compare options"}
          </button>
        </form>
      </div>

      {comparison && (
        <div className="mt-6 space-y-6">
          <section className="rounded-2xl border border-gray-100 bg-white p-6 shadow-sm">
            <h3 className="text-lg font-bold text-[#193b35]">
              {comparison.origin} to {comparison.destination}
            </h3>
            <div className="mt-4 grid gap-4 md:grid-cols-2">
              <PriceCard
                title="Flights"
                estimate={comparison.transport.flightEstimate}
                minimum={money(comparison.transport.flightEstimate.minimum)}
                maximum={money(comparison.transport.flightEstimate.maximum)}
                link={comparison.transport.searchUrls.googleFlights}
                linkLabel="Google Flights"
              />
              <PriceCard
                title="Buses"
                estimate={comparison.transport.busEstimate}
                minimum={money(comparison.transport.busEstimate.minimum)}
                maximum={money(comparison.transport.busEstimate.maximum)}
                link={comparison.transport.searchUrls.redbus}
                linkLabel="RedBus"
              />
            </div>
            <div className="mt-4 flex flex-wrap gap-3 text-sm">
              <a href={comparison.transport.searchUrls.googleFlights} target="_blank" rel="noreferrer" className="font-semibold text-[#174d42] underline">Google Flights search</a>
              <a href={comparison.transport.searchUrls.skyscanner} target="_blank" rel="noreferrer" className="font-semibold text-[#174d42] underline">Skyscanner search</a>
              <a href={comparison.transport.searchUrls.redbus} target="_blank" rel="noreferrer" className="font-semibold text-[#174d42] underline">RedBus search</a>
            </div>
          </section>

          <section className="rounded-2xl border border-gray-100 bg-white p-6 shadow-sm">
            <h3 className="text-lg font-bold text-[#193b35]">Hotel tiers · per night</h3>
            <div className="mt-4 grid gap-4 md:grid-cols-3">
              {comparison.hotelTiers.map((hotel) => (
                <article key={hotel.tier} className="rounded-xl bg-[#f6f8f5] p-4">
                  <h4 className="font-semibold capitalize text-[#193b35]">{hotel.tier}</h4>
                  <p className="mt-2 font-bold text-[#174d42]">{money(hotel.minimumPerNight)} – {money(hotel.maximumPerNight)}</p>
                  <p className="mt-2 text-sm text-gray-500">{hotel.description}</p>
                  <div className="mt-4 flex gap-3 text-sm font-semibold">
                    <a href={hotel.bookingUrl} target="_blank" rel="noreferrer" className="text-[#174d42] underline">Booking</a>
                    <a href={hotel.agodaUrl} target="_blank" rel="noreferrer" className="text-[#174d42] underline">Agoda</a>
                  </div>
                </article>
              ))}
            </div>
          </section>

          <section className="rounded-2xl border border-gray-100 bg-white p-6 shadow-sm">
            <h3 className="text-lg font-bold text-[#193b35]">Top food spots</h3>
            <div className="mt-4 grid gap-4 md:grid-cols-2">
              {comparison.topFoodSpots.map((spot) => (
                <article key={`${spot.name}-${spot.location}`} className="rounded-xl border border-gray-100 p-4">
                  <div className="flex items-start justify-between gap-3">
                    <div>
                      <h4 className="font-semibold text-[#193b35]">{spot.name}</h4>
                      <p className="mt-1 text-sm text-gray-500">{spot.cuisine} · {spot.location}</p>
                    </div>
                    <span className="text-sm font-bold text-[#174d42]">{money(spot.estimatedPricePerPerson)}/person</span>
                  </div>
                  <p className="mt-3 text-sm text-gray-600">{spot.whyRecommended}</p>
                </article>
              ))}
            </div>
          </section>

          <p className="text-xs text-gray-500">{comparison.disclaimer}</p>
          {comparison.assumptions.length > 0 && (
            <ul className="list-disc space-y-1 pl-5 text-xs text-gray-500">
              {comparison.assumptions.map((assumption) => <li key={assumption}>{assumption}</li>)}
            </ul>
          )}
        </div>
      )}
    </section>
  );
}

function PriceCard({
  title,
  estimate,
  minimum,
  maximum,
  link,
  linkLabel,
}: {
  title: string;
  estimate: TravelComparison["transport"]["flightEstimate"];
  minimum: string;
  maximum: string;
  link: string;
  linkLabel: string;
}) {
  return (
    <article className="rounded-xl bg-[#f6f8f5] p-4">
      <h4 className="font-semibold text-[#193b35]">{title}</h4>
      <p className="mt-2 text-lg font-bold text-[#174d42]">{minimum} – {maximum}</p>
      <p className="mt-1 text-xs text-gray-500">{estimate.basis} · {estimate.notes}</p>
      <a href={link} target="_blank" rel="noreferrer" className="mt-3 inline-block text-sm font-semibold text-[#174d42] underline">
        Search on {linkLabel}
      </a>
    </article>
  );
}

function describeChange(change: ItineraryProposal["changes"][number]) {
  const action = change.changeType.toLowerCase();
  const activity = change.title || "activity";
  return change.changeType === "REMOVE"
    ? `Remove ${activity}`
    : `${action === "add" ? "Add" : "Edit"} ${activity}${change.dayNumber ? ` (day ${change.dayNumber})` : ""}`;
}

function PageMessage({ message }: { message: string }) {
  return (
    <div className="flex min-h-screen items-center justify-center bg-[#f8f8f3]">
      <p className="text-gray-500">{message}</p>
    </div>
  );
}
