"use client";

import Link from "next/link";
import { useMutation, useQuery, useQueryClient } from "@tanstack/react-query";
import { Hotel, Mail, Shield, UserRound } from "lucide-react";
import { authApi } from "@/lib/api/auth";
import { catalogueApi } from "@/lib/api/catalogue";
import { getErrorMessage } from "@/lib/api/client";
import { enumLabel, initials } from "@/lib/utils";
import { RoleGuard } from "@/components/auth/role-guard";
import { EmptyState, ErrorState, LoadingState } from "@/components/common/state";
import { Badge } from "@/components/ui/badge";
import { Button } from "@/components/ui/button";
import { Card, CardContent, CardHeader, CardTitle } from "@/components/ui/card";
import { useAuthStore } from "@/store/auth-store";

export default function ProfilePage() {
  const queryClient = useQueryClient();
  const user = useAuthStore((state) => state.user);
  const isHost = user?.roles.includes("HOST") ?? false;
  const becomeHost = useMutation({
    mutationFn: authApi.becomeHost,
    onSuccess: () => queryClient.invalidateQueries({ queryKey: ["auth"] }),
  });
  const properties = useQuery({
    queryKey: ["profile", "host-properties"],
    queryFn: catalogueApi.hostProperties,
    enabled: isHost,
  });

  return (
    <RoleGuard roles={["GUEST", "HOST", "ADMIN"]}>
      <div className="container py-8">
        <div className="mb-6">
          <h1 className="text-3xl font-bold">My profile</h1>
          <p className="mt-1 text-muted-foreground">Your account details, roles, and host property shortcuts.</p>
        </div>
        <div className="grid gap-6 lg:grid-cols-[360px_1fr]">
          <Card className="h-fit">
            <CardContent className="p-6">
              <div className="flex items-center gap-4">
                <div className="flex h-16 w-16 items-center justify-center rounded-full bg-accent text-xl font-bold text-accent-foreground">
                  {initials(user?.firstName, user?.lastName, user?.email)}
                </div>
                <div>
                  <h2 className="text-xl font-semibold">{user?.firstName} {user?.lastName}</h2>
                  <p className="flex items-center gap-1 text-sm text-muted-foreground">
                    <Mail className="h-4 w-4" />
                    {user?.email}
                  </p>
                </div>
              </div>
              <div className="mt-5 flex flex-wrap gap-2">
                {user?.roles.map((role) => (
                  <Badge key={role} variant={role === "ADMIN" ? "secondary" : "outline"}>{role}</Badge>
                ))}
              </div>
              <div className="mt-6 grid gap-2">
                <Button asChild variant="outline">
                  <Link href="/dashboard/user">
                    <UserRound className="h-4 w-4" />
                    My stays
                  </Link>
                </Button>
                {isHost ? (
                  <Button asChild variant="outline">
                    <Link href="/dashboard/host">
                      <Hotel className="h-4 w-4" />
                      Host dashboard
                    </Link>
                  </Button>
                ) : (
                  <Button onClick={() => becomeHost.mutate()} disabled={becomeHost.isPending}>
                    <Hotel className="h-4 w-4" />
                    Become a host
                  </Button>
                )}
                {user?.roles.includes("ADMIN") ? (
                  <Button asChild variant="outline">
                    <Link href="/dashboard/admin">
                      <Shield className="h-4 w-4" />
                      Admin dashboard
                    </Link>
                  </Button>
                ) : null}
              </div>
              {becomeHost.error ? <p className="mt-3 text-sm text-destructive">{getErrorMessage(becomeHost.error)}</p> : null}
            </CardContent>
          </Card>
          <Card>
            <CardHeader>
              <CardTitle>My properties</CardTitle>
            </CardHeader>
            <CardContent>
              {!isHost ? (
                <EmptyState title="Host access not enabled" message="Become a host to create and manage hotel properties." />
              ) : properties.isLoading ? (
                <LoadingState label="Loading properties" />
              ) : properties.error ? (
                <ErrorState message={getErrorMessage(properties.error)} onRetry={() => properties.refetch()} />
              ) : properties.data?.length ? (
                <div className="space-y-3">
                  {properties.data.map((property) => (
                    <Link key={property.propertyId} href={`/host/properties/${property.propertyId}`} className="block rounded-lg border p-4 hover:bg-muted/60">
                      <div className="flex flex-wrap items-center justify-between gap-3">
                        <div>
                          <h3 className="font-semibold">{property.propertyName}</h3>
                          <p className="text-sm text-muted-foreground">{property.state} · {enumLabel(property.propertyType)}</p>
                        </div>
                        <div className="flex gap-2">
                          <Badge variant="outline">{enumLabel(property.propertyVerificationStatus)}</Badge>
                          <Badge variant={property.propertyStatus === "ACTIVE" ? "success" : "muted"}>{enumLabel(property.propertyStatus)}</Badge>
                        </div>
                      </div>
                    </Link>
                  ))}
                </div>
              ) : (
                <EmptyState title="No properties yet" message="Create your first hotel listing from the host dashboard." />
              )}
            </CardContent>
          </Card>
        </div>
      </div>
    </RoleGuard>
  );
}
