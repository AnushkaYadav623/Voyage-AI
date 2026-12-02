export interface User {
  id: number;
  name: string;
  email: string;
  profileImageUrl?: string | null;
  statusTag?: string | null;
  createdAt?: string;
}

export interface Trip {
  id: number;
  name: string;
  description: string;
  startDate: string;
  endDate: string;
  status: string;
  invitationCode?: string | null;
  createdById: number;
  createdByName: string;
  memberCount: number;
  createdAt: string;
}

export interface Member {
  id: number;
  userId: number;
  userName: string;
  userEmail: string;
  role: string;
  joinedAt: string;
}

export interface TripMetadata {
  destination: string;
  budget: number | null;
  travelers: number | null;
  interests: string[];
}

export interface Destination {
  id: number;
  tripId: number;
  name: string;
  country: string;
  description: string;
  estimatedCostPerPerson: number | null;
  budgetCompatibility: string;
  interestCompatibility: string;
  accommodationSuggestions: string;
  attractionSuggestions: string;
  foodSuggestions: string;
  transportationSuggestions: string;
  recommendationReason: string;
  aiConfidenceScore: number | null;
  isSelected: boolean;
  createdAt: string;
}

export interface PreferenceRequest {
  minBudget: number;
  maxBudget: number;
  travelPace: "RELAXED" | "BALANCED" | "PACKED" | null;
  dateRanges: Array<{ startDate: string; endDate: string }>;
  destinations: string[];
  interests: string[];
  foodPreferences: string;
  accommodationPreferences: string;
  transportationPreferences: string;
}

export interface Preference extends PreferenceRequest {
  id: number;
  userId: number;
  userName: string;
  createdAt: string;
  updatedAt: string;
}

export interface PollOption {
  id: number;
  optionText: string;
  voteCount: number;
  voters: Array<{ userId: number; name: string }>;
}

export interface Poll {
  id: number;
  tripId: number;
  createdById: number;
  createdByName: string;
  question: string;
  pollType: "DESTINATION" | "ACTIVITY" | "ACCOMMODATION" | "DATE" | "GENERAL";
  status: "OPEN" | "CLOSED";
  deadline: string | null;
  createdAt: string;
  selectedOptionId: number | null;
  options: PollOption[];
}

export interface Expense {
  id: number;
  tripId: number;
  paidById: number;
  paidByName: string;
  description: string;
  amount: number;
  category: string;
  expenseDate: string | null;
  splitType: "EQUAL" | "CUSTOM";
  createdAt: string;
  splits: ExpenseSplit[];
}

export interface ExpenseSplit {
  id: number;
  userId: number;
  userName: string;
  shareAmount: number;
  isSettled: boolean;
}

export interface Itinerary {
  id: number;
  tripId: number;
  version: number;
  status: string;
  totalEstimatedCost: number | null;
  totalDays: number;
  destinationName: string;
  modificationNotes: string | null;
  generatedBy: string;
  dayPlans: ItineraryDay[];
  createdAt: string;
  updatedAt: string;
}

export interface ItineraryDay {
  dayNumber: number;
  date: string;
  activities: ItineraryActivity[];
}

export interface ItineraryActivity {
  id: number;
  timeSlot: string;
  title: string;
  description: string;
  location: string;
  estimatedCost: number | null;
  startTime: string | null;
  endTime: string | null;
  foodSuggestion: string | null;
  transportSuggestion: string | null;
  notes: string | null;
}

export interface ItineraryModifyRequest {
  modificationType?: string;
  newBudgetPerPerson?: number;
  newStartDate?: string;
  newEndDate?: string;
  newTotalDays?: number;
  newDestination?: string;
  addActivities?: string[];
  removeActivities?: string[];
  lockedActivityIds?: string[];
  additionalNotes?: string;
}

export interface ConflictAnalysis {
  tripId: number;
  analysisId: number | null;
  conflicts: Array<{
    type: string;
    description: string;
    severity: string;
    involvedMembers: string[];
  }>;
  suggestedCompromises: Array<{
    conflictType: string;
    suggestion: string;
    reasoning: string;
    alternativeOption: string;
  }>;
  generalRecommendations: string[];
  disclaimer: string | null;
  generatedAt: string | null;
}

export interface TripNotification {
  id: number;
  tripId: number | null;
  message: string;
  notificationType: string;
  isRead: boolean;
  actionUrl: string | null;
  createdAt: string;
}