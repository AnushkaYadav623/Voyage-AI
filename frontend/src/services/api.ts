
import axios from "axios";
import type { Trip } from "../types";

const api = axios.create({
  baseURL: import.meta.env.VITE_API_BASE_URL,
  headers: {
    "Content-Type": "application/json",
  },
});

// Attach authentication token
api.interceptors.request.use((config) => {
  const token = localStorage.getItem("token");

  if (token && token !== "undefined") {
    config.headers.Authorization = `Bearer ${token}`;
  }

  return config;
});

// Handle API errors without automatically deleting login data
api.interceptors.response.use(
  (response) => response,
  (error) => {
    return Promise.reject(error);
  }
);

export default api;

interface ApiResponse<T> {
  data: T;
}

export async function getTripById(tripId: string): Promise<Trip> {
  const response = await api.get<ApiResponse<Trip>>(`/trips/${tripId}`);
  return response.data.data;
}
