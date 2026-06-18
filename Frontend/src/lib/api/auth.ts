import { api } from "@/lib/api/client";
import type { GetUserProfileResDTO, LoginReqDTO, LoginResDTO, RegisterUserReqDTO, RegisterUserResDTO, UserRole } from "@/types/backend";

export const authApi = {
  register: async (payload: RegisterUserReqDTO) => {
    const { data } = await api.post<RegisterUserResDTO>("/api/v1/register", payload);
    return data;
  },
  login: async (payload: LoginReqDTO) => {
    const { data } = await api.post<LoginResDTO>("/api/v1/login", payload);
    return data;
  },
  profile: async () => {
    const { data } = await api.get<GetUserProfileResDTO>("/api/v1/profile");
    return data;
  },
  becomeHost: async () => {
    const { data } = await api.patch<string>("/api/v1/becomeHost");
    return data;
  },
  assignRole: async (email: string, role: UserRole) => {
    const { data } = await api.patch<string>("/api/v1/roles/assign", undefined, { params: { email, role } });
    return data;
  },
  removeRole: async (email: string, role: UserRole) => {
    const { data } = await api.patch<string>("/api/v1/roles/remove", undefined, { params: { email, role } });
    return data;
  },
};
