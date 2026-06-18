"use client";

import Link from "next/link";
import Image from "next/image";
import { useMutation, useQuery, useQueryClient } from "@tanstack/react-query";
import { Eye, Plus, Power, RotateCw } from "lucide-react";
import { authApi } from "@/lib/api/auth";
import { catalogueApi } from "@/lib/api/catalogue";
import { getErrorMessage } from "@/lib/api/client";
import { enumLabel } from "@/lib/utils";
import { RoleGuard } from "@/components/auth/role-guard";
import { EmptyState, ErrorState, LoadingState } from "@/components/common/state";
import { Badge } from "@/components/ui/badge";
import { Button } from "@/components/ui/button";
import { Card, CardContent } from "@/components/ui/card";
import { useAuthStore } from "@/store/auth-store";

export default function HostDashboardPage() {
  const queryClient = useQueryClient();
  const user = useAuthStore((state) => state.user);
  const isHost = user?.roles.includes("HOST");
  const becomeHost = useMutation({
    mutationFn: authApi.becomeHost,
    onSuccess: () => queryClient.invalidateQueries({ queryKey: ["auth"] }),
  });
  const properties = useQuery({ queryKey: ["host", "properties"], queryFn: catalogueApi.hostProperties, enabled: isHost });
  const propertyList = properties.data ?? [];
  const activeCount = propertyList.filter((property) => property.propertyStatus === "ACTIVE").length;
  const incompleteCount = propertyList.filter((property) => property.propertyRegistrationStatus !== "COMPLETED").length;
  const avgRating = propertyList.length ? propertyList.reduce((sum, property) => sum + (property.avgRating || 0), 0) / propertyList.length : 0;

  return (
    <RoleGuard roles={["GUEST", "HOST"]}>
      <div className="container py-8">
        <div className="mb-6 flex flex-wrap items-center justify-between gap-4">
          <div>
            <h1 className="w-fit rounded-lg border-2 border-foreground bg-rose-100 px-5 py-2 text-sm font-extrabold uppercase tracking-normal">
              Host dashboard
            </h1>
            <p className="mt-2 text-muted-foreground">Manage hotel listings, rooms, verification, and bookings.</p>
          </div>
          {isHost ? (
            <Button asChild>
              <Link href="/host/properties/new">
                <Plus className="h-4 w-4" />
                Add property
              </Link>
            </Button>
          ) : (
            <Button onClick={() => becomeHost.mutate()} disabled={becomeHost.isPending}>
              Become a host
            </Button>
          )}
        </div>

        {becomeHost.data ? <p className="mb-4 rounded-md border border-emerald-200 bg-emerald-50 px-3 py-2 text-sm text-emerald-800">{becomeHost.data}</p> : null}

        {!isHost ? (
          <Card>
            <CardContent className="p-6">
              <p className="text-sm text-muted-foreground">Your account currently has guest access. Use "Become a host" to request HOST role through the backend.</p>
              {becomeHost.error ? <p className="mt-3 text-sm text-destructive">{getErrorMessage(becomeHost.error)}</p> : null}
            </CardContent>
          </Card>
        ) : null}

        {isHost ? (
          <div className="mb-6 grid gap-4 sm:grid-cols-2 xl:grid-cols-4">
            <StatCard label="Total properties" value={propertyList.length} />
            <StatCard label="Active listings" value={activeCount} />
            <StatCard label="Incomplete registrations" value={incompleteCount} />
            <StatCard label="Average rating" value={avgRating ? avgRating.toFixed(1) : "New"} />
          </div>
        ) : null}

        {properties.isLoading ? <LoadingState label="Loading your properties" /> : null}
        {properties.error ? <ErrorState message={getErrorMessage(properties.error)} onRetry={() => properties.refetch()} /> : null}
        {properties.data?.length === 0 ? <EmptyState title="No properties yet" message="Create your first hotel property and then add rooms to it." /> : null}

        {properties.data?.length ? (
          <div className="grid gap-5 md:grid-cols-2">
            {properties.data.map((property) => (
              <Card key={property.propertyId} className="overflow-hidden border-0 shadow-md">
                <CardContent className="p-4">
                  <div className="mb-4 flex items-start justify-between gap-4">
                    <div className="relative h-16 w-20 overflow-hidden rounded-md bg-muted">
                      {property.thumbnailImageURL ? <Image src={property.thumbnailImageURL} alt={property.propertyName} fill className="object-cover" /> : null}
                    </div>
                    <Badge
                      className={property.propertyRegistrationStatus === "COMPLETED" ? "bg-emerald-100 text-emerald-800" : "bg-rose-100 text-rose-800"}
                      variant="outline"
                    >
                      Registration: {enumLabel(property.propertyRegistrationStatus)}
                    </Badge>
                  </div>
                  <h2 className="text-lg font-bold">{property.propertyName}</h2>
                  <p className="line-clamp-2 text-sm text-muted-foreground">{property.propertyDescription}</p>
                  <div className="mt-4 flex flex-wrap gap-2">
                    <Badge variant={property.propertyStatus === "ACTIVE" ? "success" : "muted"}>{enumLabel(property.propertyStatus)}</Badge>
                    <Badge variant="outline">Type: {enumLabel(property.propertyType)}</Badge>
                    <Badge variant="outline">Rating: {property.avgRating || "New"}</Badge>
                    <Badge variant="outline">Licence: {property.licenceNum}</Badge>
                    <Badge variant="outline">{enumLabel(property.propertyVerificationStatus)}</Badge>
                  </div>
                  <div className="mt-4 flex flex-wrap gap-2">
                    <Button asChild size="sm">
                      <Link href={`/host/properties/${property.propertyId}`}>
                        <Eye className="h-4 w-4" />
                        View
                      </Link>
                    </Button>
                    {property.propertyRegistrationStatus !== "COMPLETED" ? (
                      <Button asChild size="sm" variant="secondary">
                        <Link href={`/host/properties/new?propertyId=${property.propertyId}`}>
                          <RotateCw className="h-4 w-4" />
                          Complete registration
                        </Link>
                      </Button>
                    ) : null}
                    <Button size="sm" variant="outline" disabled>
                      <Power className="h-4 w-4" />
                      {property.propertyStatus === "ACTIVE" ? "Deactivate" : "Activate"}
                    </Button>
                  </div>
                </CardContent>
              </Card>
            ))}
          </div>
        ) : null}
      </div>
    </RoleGuard>
  );
}

function StatCard({ label, value }: { label: string; value: string | number }) {
  return (
    <Card className="border-0 shadow-md">
      <CardContent className="p-4">
        <p className="text-sm text-muted-foreground">{label}</p>
        <p className="mt-1 text-2xl font-bold">{value}</p>
      </CardContent>
    </Card>
  );
}
