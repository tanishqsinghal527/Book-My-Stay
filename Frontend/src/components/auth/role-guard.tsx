"use client";

import Link from "next/link";
import { useEffect } from "react";
import { useRouter } from "next/navigation";
import { Button } from "@/components/ui/button";
import { Card, CardContent, CardHeader, CardTitle } from "@/components/ui/card";
import { useProfile } from "@/hooks/use-auth";
import { useAuthStore } from "@/store/auth-store";
import type { UserRole } from "@/types/backend";

export function RoleGuard({ roles, children }: { roles: UserRole[]; children: React.ReactNode }) {
  const router = useRouter();
  const token = useAuthStore((state) => state.token);
  const isExpired = useAuthStore((state) => state.isExpired);
  const user = useAuthStore((state) => state.user);
  useProfile();

  useEffect(() => {
    if (!token || isExpired()) router.push("/login");
  }, [isExpired, router, token]);

  if (!token) return null;
  const allowed = roles.some((role) => user?.roles.includes(role));
  if (!allowed) {
    return (
      <div className="container py-12">
        <Card>
          <CardHeader>
            <CardTitle>Access restricted</CardTitle>
          </CardHeader>
          <CardContent className="space-y-4">
            <p className="text-sm text-muted-foreground">This area is available for {roles.join(" or ")} accounts.</p>
            <Button asChild>
              <Link href="/">Back to hotels</Link>
            </Button>
          </CardContent>
        </Card>
      </div>
    );
  }
  return <>{children}</>;
}
