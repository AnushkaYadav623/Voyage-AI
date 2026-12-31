export interface User {
  id: number;
  name: string;
  email: string;
  profileImageUrl?: string | null;
}

export interface Trip {
  id: number;
  name: string;
  destination: string | null;
  budget: number | null;
  groupSize: number | null;
  interests: string[];
  startDate: string | null;
  endDate: string | null;
  description: string | null;
  memberCount: number;
  status: "PLANNING" | "ACTIVE" | "COMPLETED" | "CANCELLED";
  invitationCode: string;
}

export interface Member {
  id: number;
  name: string;
  role: "ADMIN" | "MEMBER";
  preferencesSubmitted: boolean;
}

export interface Destination {
  id: number;
  name: string;
  description: string;
  estimatedCost: number;
  bestTime: string;
  imageUrl: string;
  reason: string;
}

export interface PollOption {
  id: number;
  optionText: string;
  voteCount: number;
  votePercentage: number;
}

export interface Poll {
  id: number;
  tripId: number;
  conflictId: number | null;
  question: string;
  pollType: "DESTINATION" | "BUDGET" | "ACTIVITY" | "ACCOMMODATION" | "DATE" | "GENERAL";
  status: "OPEN" | "CLOSED";
  options: PollOption[];
  deadline: string | null;
  createdByName: string;
  myVoteOptionId: number | null;
}

export interface TripPreference {
  id: number;
  userId: number;
  userName: string;
  budgetMin: number | null;
  budgetMax: number | null;
  availableStartDate: string | null;
  availableEndDate: string | null;
  preferredDestinations: string[];
  activities: string[];
  foodPreferences: string | null;
  shoppingPreferences: string | null;
  needsAloneTime: boolean;
  interests: string[];
}

export interface TripConflict {
  id: number;
  tripId: number;
  type: "BUDGET" | "LOCATION" | "DATES" | "ACTIVITY";
  description: string;
  status: "OPEN" | "RESOLVED";
  aiDetected: boolean;
  suggestedSolution: string | null;
  createdByName: string;
  createdAt: string;
}

export interface Expense {
  id: number;
  description: string;
  amount: number;
  paidByUserId: number;
  paidByName: string;
  category: string;
  expenseDate: string | null;
  splits: ExpenseSplit[];
}

export interface ExpenseSplit {
  userId: number;
  userName: string;
  shareAmount: number;
}

export interface ExpenseMemberBalance {
  userId: number;
  userName: string;
  totalPaid: number;
  totalOwed: number;
  netBalance: number;
}

export interface ExpenseSettlement {
  fromUserId: number;
  fromMember: string;
  toUserId: number;
  toMember: string;
  amount: number;
}

export interface ExpenseOverview {
  tripId: number;
  totalExpenses: number;
  expenses: Expense[];
  memberBalances: ExpenseMemberBalance[];
  settlements: ExpenseSettlement[];
}

export interface TripMemberRecord {
  id: number;
  userId: number;
  userName: string;
  userEmail?: string;
  role: "ADMIN" | "MEMBER";
  joinedAt?: string;
}

export interface ChatMessage {
  id: number;
  tripId: number;
  senderUserId: number;
  senderName: string;
  content: string;
  sentAt: string;
}

export interface TripSyncEvent {
  tripId: number;
  eventType: "CONFLICT_UPDATED" | "POLL_UPDATED" | "ITINERARY_UPDATED" | "PREFERENCE_UPDATED";
  entityId: number | null;
  occurredAt: string;
}

export interface ItineraryActivity {
  id: number;
  timeSlot: "MORNING" | "AFTERNOON" | "EVENING";
  title: string;
  description: string | null;
  location: string | null;
  estimatedCost: number | null;
  startTime: string | null;
  endTime: string | null;
  foodSuggestion: string | null;
  transportSuggestion: string | null;
  notes: string | null;
}

export interface ItineraryDay {
  dayNumber: number;
  date: string | null;
  activities: ItineraryActivity[];
}

export interface ItineraryVersion {
  id: number;
  tripId: number;
  version: number;
  status: "DRAFT" | "ACTIVE" | "MODIFIED" | "ARCHIVED";
  totalEstimatedCost: number | null;
  totalDays: number;
  destinationName: string | null;
  dayPlans: ItineraryDay[];
}

export interface ItineraryProposalChange {
  changeType: "ADD" | "REMOVE" | "EDIT";
  activityId: number | null;
  dayNumber: number | null;
  title: string | null;
  timeSlot: ItineraryActivity["timeSlot"] | null;
}

export interface ItineraryProposal {
  id: number;
  itineraryId: number;
  itineraryVersion: number;
  proposedByUserId: number;
  proposedByName: string;
  status: "PENDING" | "APPROVED" | "REJECTED";
  approvedMemberIds: number[];
  approvalCount: number;
  requiredApprovals: number;
  changes: ItineraryProposalChange[];
  createdAt: string;
}

export interface TravelComparison {
  requestId: string;
  tripId: number;
  origin: string;
  destination: string;
  currency: string;
  transport: {
    flightEstimate: { minimum: number; maximum: number; basis: string; notes: string };
    busEstimate: { minimum: number; maximum: number; basis: string; notes: string };
    searchUrls: {
      googleFlights: string;
      skyscanner: string;
      redbus: string;
    };
  };
  hotelTiers: Array<{
    tier: string;
    minimumPerNight: number;
    maximumPerNight: number;
    description: string;
    bookingUrl: string;
    agodaUrl: string;
  }>;
  topFoodSpots: Array<{
    name: string;
    cuisine: string;
    location: string;
    estimatedPricePerPerson: number;
    whyRecommended: string;
  }>;
  assumptions: string[];
  disclaimer: string;
}