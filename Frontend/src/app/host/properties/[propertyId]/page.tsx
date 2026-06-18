"use client";

import Image from "next/image";
import Link from "next/link";
import { useParams } from "next/navigation";
import { useMutation, useQuery, useQueryClient } from "@tanstack/react-query";
import { Plus, Power } from "lucide-react";
import { catalogueApi } from "@/lib/api/catalogue";
import { getErrorMessage } from "@/lib/api/client";
import { enumLabel, formatCurrency } from "@/lib/utils";
import { RoleGuard } from "@/components/auth/role-guard";
import { BookingList } from "@/components/bookings/booking-list";
import { EmptyState, ErrorState, LoadingState } from "@/components/common/state";
import { Badge } from "@/components/ui/badge";
import { Button } from "@/components/ui/button";
import { Card, CardContent, CardHeader, CardTitle } from "@/components/ui/card";
import { Separator } from "@/components/ui/separator";

export default function HostPropertyManagementPage() {
  const { propertyId } = useParams<{ propertyId: string }>();
  const queryClient = useQueryClient();
  const property = useQuery({
    queryKey: ["host", "property", propertyId],
    queryFn: () => catalogueApi.hostProperty(propertyId),
  });
  const statusMutation = useMutation({
    mutationFn: (status: "ACTIVE" | "INACTIVE") => catalogueApi.updatePropertyStatus(propertyId, status),
    onSuccess: () => queryClient.invalidateQueries({ queryKey: ["host", "property", propertyId] }),
  });

  return (
    <RoleGuard roles={["HOST"]}>
      <div className="container py-8">
        {property.isLoading ? <LoadingState label="Loading property" /> : null}
        {property.error ? <ErrorState message={getErrorMessage(property.error)} onRetry={() => property.refetch()} /> : null}
        {property.data ? (
          <>
            <div className="mb-6 flex flex-wrap items-start justify-between gap-4">
              <div>
                <div className="mb-3 flex flex-wrap gap-2">
                  <Badge>{enumLabel(property.data.propertyType)}</Badge>
                  <Badge variant="outline">{enumLabel(property.data.propertyVerificationStatus)}</Badge>
                  <Badge variant={property.data.propertyStatus === "ACTIVE" ? "success" : "muted"}>{enumLabel(property.data.propertyStatus)}</Badge>
                </div>
                <h1 className="text-3xl font-bold">{property.data.propertyName}</h1>
                <p className="mt-1 text-muted-foreground">{property.data.address?.city}, {property.data.address?.state}</p>
              </div>
              <div className="flex flex-wrap gap-2">
                <Button
                  variant="outline"
                  onClick={() => statusMutation.mutate(property.data.propertyStatus === "ACTIVE" ? "INACTIVE" : "ACTIVE")}
                  disabled={statusMutation.isPending}
                >
                  <Power className="h-4 w-4" />
                  Mark {property.data.propertyStatus === "ACTIVE" ? "inactive" : "active"}
                </Button>
                <Button asChild>
                  <Link href={`/host/properties/new?propertyId=${propertyId}`}>
                    <Plus className="h-4 w-4" />
                    Continue setup
                  </Link>
                </Button>
              </div>
            </div>
            {statusMutation.error ? <p className="mb-4 text-sm text-destructive">{getErrorMessage(statusMutation.error)}</p> : null}
            <div className="grid gap-6 lg:grid-cols-[1fr_360px]">
              <div className="space-y-5">
                <Card>
                  <CardHeader>
                    <CardTitle>Rooms</CardTitle>
                  </CardHeader>
                  <CardContent>
                    {property.data.rooms?.length ? (
                      <div className="space-y-4">
                        {property.data.rooms.map((room) => (
                          <div key={room.roomId} className="grid gap-4 rounded-lg border p-3 sm:grid-cols-[120px_1fr_auto]">
                            <div className="relative aspect-video overflow-hidden rounded-md bg-muted sm:aspect-square">
                              {room.roomThumbnailImage ? <Image src={room.roomThumbnailImage} alt={enumLabel(room.roomType)} fill className="object-cover" /> : null}
                            </div>
                            <div>
                              <div className="flex flex-wrap gap-2">
                                <Badge>{enumLabel(room.roomType)}</Badge>
                                <Badge variant="outline">{enumLabel(room.roomVerificationStatus)}</Badge>
                                <Badge variant={room.activeStatusEnums === "ACTIVE" ? "success" : "muted"}>{enumLabel(room.activeStatusEnums)}</Badge>
                              </div>
                              <p className="mt-2 line-clamp-2 text-sm text-muted-foreground">{room.roomDescription}</p>
                              <p className="mt-2 text-sm font-semibold">{formatCurrency(room.pricePerNight)} / night</p>
                            </div>
                            <Button asChild variant="outline" size="sm">
                              <Link href={`/host/properties/new?propertyId=${propertyId}&roomId=${room.roomId}`}>Edit setup</Link>
                            </Button>
                          </div>
                        ))}
                      </div>
                    ) : (
                      <EmptyState title="No rooms configured" message="Add room types, pricing, capacity, amenities, and images for this property." />
                    )}
                  </CardContent>
                </Card>
                <Card>
                  <CardHeader>
                    <CardTitle>Recent property bookings</CardTitle>
                  </CardHeader>
                  <CardContent>
                    <BookingList propertyId={propertyId} status="UPCOMING" />
                  </CardContent>
                </Card>
              </div>
              <Card className="h-fit">
                <CardHeader>
                  <CardTitle>Listing details</CardTitle>
                </CardHeader>
                <CardContent className="space-y-3 text-sm">
                  <p>{property.data.propertyDescription}</p>
                  <Separator />
                  <div className="flex justify-between"><span>Licence</span><span className="font-medium">{property.data.licenceNum}</span></div>
                  <div className="flex justify-between"><span>Expires</span><span className="font-medium">{property.data.licenceExpiryDate}</span></div>
                  <div className="flex justify-between"><span>Check-in</span><span className="font-medium">{property.data.checkInTime}</span></div>
                  <div className="flex justify-between"><span>Check-out</span><span className="font-medium">{property.data.checkOutTime}</span></div>
                  <Separator />
                  <div className="flex flex-wrap gap-2">
                    {property.data.propertyAmenities?.map((amenity) => <Badge key={amenity.amenityId} variant="outline">{amenity.amenityName}</Badge>)}
                  </div>
                </CardContent>
              </Card>
            </div>
          </>
        ) : null}
      </div>
    </RoleGuard>
  );
}
