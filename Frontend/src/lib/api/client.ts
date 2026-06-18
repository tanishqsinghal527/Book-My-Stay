import axios, { AxiosError, type InternalAxiosRequestConfig } from "axios";
import { API_BASE_URL, IMAGE_API_BASE_URL } from "@/lib/constants";
import { useAuthStore } from "@/store/auth-store";

function attachAuth(config: InternalAxiosRequestConfig) {
  const token = useAuthStore.getState().token;
  if (token) {
    config.headers.Authorization = `Bearer ${token}`;
  }
  return config;
}

function handleAuthFailure(error: AxiosError) {
  if (error.response?.status === 401) {
    useAuthStore.getState().logout();
  }
  return Promise.reject(error);
}

export const api = axios.create({
  baseURL: API_BASE_URL,
  headers: { "Content-Type": "application/json" },
});

export const imageApi = axios.create({
  baseURL: IMAGE_API_BASE_URL,
});

api.interceptors.request.use(attachAuth);
imageApi.interceptors.request.use(attachAuth);
api.interceptors.response.use((response) => response, handleAuthFailure);
imageApi.interceptors.response.use((response) => response, handleAuthFailure);

export function getErrorMessage(error: unknown) {
  if (axios.isAxiosError(error)) {
    const data = error.response?.data;
    if (typeof data === "string") return data;
    if (data && typeof data === "object" && "message" in data) return String(data.message);
    return error.message;
  }
  if (error instanceof Error) return error.message;
  return "Something went wrong";
}
