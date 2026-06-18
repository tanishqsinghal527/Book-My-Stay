"use client";

import Link from "next/link";
import { useMutation, useQueryClient } from "@tanstack/react-query";
import { BedDouble, ChevronDown, Hotel, LayoutDashboard, LogOut, Shield, UserRound } from "lucide-react";
import { authApi } from "@/lib/api/auth";
import { Button } from "@/components/ui/button";
import { Badge } from "@/components/ui/badge";
import { useLogout, useProfile } from "@/hooks/use-auth";
import { initials } from "@/lib/utils";
import { useAuthStore } from "@/store/auth-store";

export function SiteHeader() {
  const queryClient = useQueryClient();
  const user = useAuthStore((state) => state.user);
  const token = useAuthStore((state) => state.token);
  const logout = useLogout();
  const becomeHost = useMutation({
    mutationFn: authApi.becomeHost,
    onSuccess: () => queryClient.invalidateQueries({ queryKey: ["auth"] }),
  });
  useProfile();

  return (
    <header className="sticky top-0 z-40 border-b bg-white/95 backdrop-blur">
      <div className="container flex h-16 items-center justify-between gap-4">
        <Link href="/" className="flex items-center gap-2 font-bold text-primary">
          <BedDouble className="h-6 w-6" />
          <span>BookMyStay</span>
        </Link>
        <nav className="hidden items-center gap-2 md:flex">
          <Button asChild variant="ghost">
            <Link href="/search">Hotels</Link>
          </Button>
          {user?.roles.includes("GUEST") ? (
            <Button asChild variant="ghost">
              <Link href="/dashboard/user">My stays</Link>
            </Button>
          ) : null}
          {user?.roles.includes("HOST") ? (
            <Button asChild variant="ghost">
              <Link href="/dashboard/host">Host</Link>
            </Button>
          ) : null}
          {user?.roles.includes("ADMIN") ? (
            <Button asChild variant="ghost">
              <Link href="/dashboard/admin">Admin</Link>
            </Button>
          ) : null}
        </nav>
        <div className="flex items-center gap-2">
          {token && user ? (
            <div className="group relative">
              <Badge variant="muted" className="hidden sm:inline-flex">
                {user.roles.join(" / ")}
              </Badge>
              <Button asChild variant="ghost" className="ml-2 h-10 gap-2 rounded-full px-2" aria-label="Open profile">
                <Link href="/profile">
                  <span className="flex h-9 w-9 items-center justify-center rounded-full bg-accent text-sm font-bold text-accent-foreground">
                    {initials(user.firstName, user.lastName, user.email)}
                  </span>
                  <ChevronDown className="h-4 w-4 text-muted-foreground" />
                </Link>
              </Button>
              <div className="invisible absolute right-0 top-12 z-50 w-72 rounded-lg border bg-white p-2 opacity-0 shadow-lg transition group-hover:visible group-hover:opacity-100 group-focus-within:visible group-focus-within:opacity-100">
                <div className="px-3 py-2">
                  <p className="font-semibold">{user.firstName} {user.lastName}</p>
                  <p className="truncate text-sm text-muted-foreground">{user.email}</p>
                </div>
                <MenuLink href="/profile" icon={<UserRound className="h-4 w-4" />}>My profile</MenuLink>
                <MenuLink href="/dashboard/user" icon={<LayoutDashboard className="h-4 w-4" />}>My stays</MenuLink>
                {user.roles.includes("HOST") ? (
                  <MenuLink href="/dashboard/host" icon={<Hotel className="h-4 w-4" />}>Host dashboard</MenuLink>
                ) : (
                  <button
                    className="flex w-full items-center gap-2 rounded-md px-3 py-2 text-left text-sm hover:bg-muted disabled:opacity-60"
                    onClick={() => becomeHost.mutate()}
                    disabled={becomeHost.isPending}
                  >
                    <Hotel className="h-4 w-4" />
                    Become a host
                  </button>
                )}
                {user.roles.includes("ADMIN") ? (
                  <MenuLink href="/dashboard/admin" icon={<Shield className="h-4 w-4" />}>Admin dashboard</MenuLink>
                ) : null}
                <button className="flex w-full items-center gap-2 rounded-md px-3 py-2 text-left text-sm text-destructive hover:bg-muted" onClick={logout}>
                  <LogOut className="h-4 w-4" />
                  Logout
                </button>
              </div>
            </div>
          ) : (
            <>
              <Button asChild variant="ghost" size="sm">
                <Link href="/login">
                  <UserRound className="h-4 w-4" />
                  Login
                </Link>
              </Button>
              <Button asChild size="sm">
                <Link href="/register">Register</Link>
              </Button>
            </>
          )}
        </div>
      </div>
      <div className="border-t md:hidden">
        <div className="container flex h-11 items-center gap-2 overflow-x-auto">
          <Button asChild variant="ghost" size="sm">
            <Link href="/search">Hotels</Link>
          </Button>
          <Button asChild variant="ghost" size="sm">
            <Link href="/dashboard/user">
              <LayoutDashboard className="h-4 w-4" />
              User
            </Link>
          </Button>
          <Button asChild variant="ghost" size="sm">
            <Link href="/dashboard/host">Host</Link>
          </Button>
          <Button asChild variant="ghost" size="sm">
            <Link href="/dashboard/admin">
              <Shield className="h-4 w-4" />
              Admin
            </Link>
          </Button>
        </div>
      </div>
    </header>
  );
}

function MenuLink({ href, icon, children }: { href: string; icon: React.ReactNode; children: React.ReactNode }) {
  return (
    <Link href={href} className="flex items-center gap-2 rounded-md px-3 py-2 text-sm hover:bg-muted">
      {icon}
      {children}
    </Link>
  );
}
