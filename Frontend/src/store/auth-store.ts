"use client";

import { jwtDecode } from "jwt-decode";
import { create } from "zustand";
import { persist } from "zustand/middleware";
import type { GetUserProfileResDTO, LoginResDTO, UserRole } from "@/types/backend";

type JwtClaims = {
  userId?: string;
  email?: string;
  roles?: UserRole[];
  firstName?: string;
  lastName?: string;
  exp?: number;
};

type AuthState = {
  token: string | null;
  user: GetUserProfileResDTO | null;
  userId: string | null;
  expiresAt: number | null;
  setLogin: (login: LoginResDTO) => void;
  setProfile: (profile: GetUserProfileResDTO) => void;
  logout: () => void;
  hasRole: (role: UserRole) => boolean;
  isExpired: () => boolean;
};

export const useAuthStore = create<AuthState>()(
  persist(
    (set, get) => ({
      token: null,
      user: null,
      userId: null,
      expiresAt: null,
      setLogin: (login) => {
        const claims = jwtDecode<JwtClaims>(login.token);
        set({
          token: login.token,
          userId: claims.userId ?? null,
          expiresAt: claims.exp ? claims.exp * 1000 : null,
          user: {
            email: claims.email ?? login.email,
            firstName: claims.firstName ?? "",
            lastName: claims.lastName ?? "",
            roles: claims.roles ?? [],
          },
        });
      },
      setProfile: (profile) => set({ user: profile }),
      logout: () => set({ token: null, user: null, userId: null, expiresAt: null }),
      hasRole: (role) => get().user?.roles?.includes(role) ?? false,
      isExpired: () => {
        const expiresAt = get().expiresAt;
        return Boolean(expiresAt && Date.now() > expiresAt - 30_000);
      },
    }),
    { name: "bookmystay-auth" },
  ),
);
