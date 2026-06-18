"use client";

import { useMutation, useQuery, useQueryClient } from "@tanstack/react-query";
import { useRouter } from "next/navigation";
import { authApi } from "@/lib/api/auth";
import { useAuthStore } from "@/store/auth-store";

export function useProfile() {
  const token = useAuthStore((state) => state.token);
  const setProfile = useAuthStore((state) => state.setProfile);
  const logout = useAuthStore((state) => state.logout);
  return useQuery({
    queryKey: ["auth", "profile"],
    queryFn: async () => {
      const profile = await authApi.profile();
      setProfile(profile);
      return profile;
    },
    enabled: Boolean(token),
    retry: false,
    throwOnError: false,
    meta: { onError: logout },
  });
}

export function useLogin() {
  const router = useRouter();
  const setLogin = useAuthStore((state) => state.setLogin);
  const queryClient = useQueryClient();
  return useMutation({
    mutationFn: authApi.login,
    onSuccess: async (data) => {
      setLogin(data);
      await queryClient.invalidateQueries({ queryKey: ["auth"] });
      router.push("/");
    },
  });
}

export function useLogout() {
  const router = useRouter();
  const queryClient = useQueryClient();
  const logout = useAuthStore((state) => state.logout);
  return () => {
    logout();
    queryClient.clear();
    router.push("/login");
  };
}
