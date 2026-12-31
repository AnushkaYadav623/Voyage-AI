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
  name: string;
  votes: number;
}

export interface Poll {
  id: number;
  question: string;
  status: "OPEN" | "CLOSED";
  options: PollOption[];
  deadline: string;
}

export interface Expense {
  id: number;
  title: string;
  amount: number;
  paidBy: string;
  category: string;
}