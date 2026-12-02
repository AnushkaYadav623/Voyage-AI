import api, { requestData, type ApiResponse } from "./api";
import type { User } from "../types";

export interface UpdateProfileRequest {
  name: string;
  profileImageUrl: string | null;
  statusTag: string | null;
}

export const getMyProfile = () =>
  requestData(api.get<ApiResponse<User>>("/users/me"));

export const updateMyProfile = (request: UpdateProfileRequest) =>
  requestData(api.put<ApiResponse<User>>("/users/profile", request));
