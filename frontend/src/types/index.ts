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
  title: string;
  amount: number;
  paidBy: string;
  category: string;
}