
import axios from "axios";
import type { AxiosResponse } from "axios";

export interface ApiResponse<T> {
  success: boolean;
  message: string;
  data?: T;
}

export class ApiRequestError extends Error {
  readonly status?: number;

  constructor(
    message: string,
    status?: number,
    cause?: unknown
  ) {
    super(message, { cause });
    this.name = "ApiRequestError";
    this.status = status;
  }
}

const api = axios.create({
  baseURL: import.meta.env.VITE_API_BASE_URL || "/api",
  headers: {
    "Content-Type": "application/json",
  },
});

api.interceptors.request.use((config) => {
  const token = localStorage.getItem("token");

  if (token && token !== "undefined" && token !== "null") {
    config.headers.Authorization = `Bearer ${token}`;
  }

  return config;
});

export function unwrapApiResponse<T>(response: ApiResponse<T>): T {
  if (!response.success) {
    throw new ApiRequestError(response.message || "The request was not successful.");
  }

  if (!("data" in response)) {
    throw new ApiRequestError(response.message || "The server returned no data.");
  }

  if (response.data === undefined) {
    throw new ApiRequestError(response.message || "The server returned no data.");
  }

  return response.data;
}

export function getApiErrorMessage(error: unknown): string {
  if (axios.isAxiosError<{ message?: string }>(error)) {
    return error.response?.data?.message || error.message || "The server request failed.";
  }

  return error instanceof Error ? error.message : "The server request failed.";
}

export function getApiErrorStatus(error: unknown): number | undefined {
  if (axios.isAxiosError(error)) return error.response?.status;
  return error instanceof ApiRequestError ? error.status : undefined;
}

export function isNotFoundError(error: unknown): boolean {
  return getApiErrorStatus(error) === 404;
}

export async function requestData<T>(
  request: Promise<AxiosResponse<ApiResponse<T>>>
): Promise<T> {
  try {
    const response = await request;
    return unwrapApiResponse(response.data);
  } catch (error) {
    throw new ApiRequestError(
      getApiErrorMessage(error),
      getApiErrorStatus(error),
      error
    );
  }
}

export default api;
