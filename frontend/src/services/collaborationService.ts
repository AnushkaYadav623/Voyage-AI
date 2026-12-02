import api, {
  requestData,
  type ApiResponse,
} from "./api";
import type { Expense, Poll, TripNotification } from "../types";

export interface CreatePollRequest {
  question: string;
  pollType: Poll["pollType"];
  options: string[];
}

export interface CreateExpenseRequest {
  description: string;
  amount: number;
  category: string;
  expenseDate: string;
  splitType: "EQUAL" | "CUSTOM";
}

export const getPolls = (tripId: number) =>
  requestData(api.get<ApiResponse<Poll[]>>(`/trips/${tripId}/polls`));

export const getPoll = (tripId: number, pollId: number) =>
  requestData(api.get<ApiResponse<Poll>>(`/trips/${tripId}/polls/${pollId}`));

export const createPoll = (tripId: number, request: CreatePollRequest) =>
  requestData(api.post<ApiResponse<Poll>>(`/trips/${tripId}/polls`, request));

export const castVote = (tripId: number, pollId: number, optionId: number) =>
  requestData(api.post<ApiResponse<Poll>>(
    `/trips/${tripId}/polls/${pollId}/votes`,
    { optionId }
  ));

export const closePoll = (tripId: number, pollId: number) =>
  requestData(api.patch<ApiResponse<Poll>>(`/trips/${tripId}/polls/${pollId}/close`));

export const getExpenses = (tripId: number) =>
  requestData(api.get<ApiResponse<Expense[]>>(`/trips/${tripId}/expenses`));

export const getExpense = (tripId: number, expenseId: number) =>
  requestData(api.get<ApiResponse<Expense>>(`/trips/${tripId}/expenses/${expenseId}`));

export const createExpense = (tripId: number, request: CreateExpenseRequest) =>
  requestData(api.post<ApiResponse<Expense>>(`/trips/${tripId}/expenses`, request));

export const settleExpenseShare = (tripId: number, expenseId: number) =>
  requestData(api.patch<ApiResponse<Expense>>(
    `/trips/${tripId}/expenses/${expenseId}/settle`
  ));

export const getNotifications = (unreadOnly = false) =>
  requestData(api.get<ApiResponse<TripNotification[]>>("/notifications", {
    params: { unreadOnly },
  }));

export const getUnreadNotificationCount = async () => {
  const result = await requestData(api.get<ApiResponse<{ count: number }>>(
    "/notifications/unread-count"
  ));
  return result.count;
};

export const markNotificationRead = (notificationId: number) =>
  requestData(api.patch<ApiResponse<TripNotification>>(
    `/notifications/${notificationId}/read`
  ));

export const markAllNotificationsRead = () =>
  requestData(api.patch<ApiResponse<{ updated: number }>>("/notifications/read-all"));
