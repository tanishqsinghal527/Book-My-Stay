"use client";

import Image from "next/image";
import { useQuery } from "@tanstack/react-query";
import { bookingApi } from "@/lib/api/booking";
import { getErrorMessage } from "@/lib/api/client";
import { enumLabel, formatCurrency } from "@/lib/utils";
import { EmptyState, ErrorState, LoadingState } from "@/components/common/state";
import { Badge } from "@/components/ui/badge";
import { Card, CardContent } from "@/components/ui/card";
import type { StayStatus } from "@/types/backend";

export function BookingList({ status = "UPCOMING", propertyId }: { status?: StayStatus; propertyId?: string }) {
  const bookings = useQuery({
    queryKey: ["bookings", propertyId ?? "my", status],
    queryFn: () => (propertyId ? bookingApi.propertyBookings(propertyId, status) : bookingApi.myBookings(status)),
  });

  if (bookings.isLoading) return <LoadingState label="Loading bookings" />;
  if (bookings.error) return <ErrorState message={getErrorMessage(bookings.error)} onRetry={() => bookings.refetch()} />;
  if (!bookings.data?.length) return <EmptyState title="No bookings found" message="Bookings matching this stay status will appear here." />;

  return (
    <div className="space-y-4">
      {bookings.data.map((booking) => (
        <Card key={`${booking.bookingId}-${booking.roomId}`}>
          <CardContent className="grid gap-4 p-4 md:grid-cols-[160px_1fr_auto]">
            <div className="relative aspect-video overflow-hidden rounded-md bg-muted md:aspect-square">
              {booking.roomThumbnailImage ? <Image src={booking.roomThumbnailImage} alt={booking.propertyName} fill className="object-cover" /> : null}
            </div>
            <div>
              <div className="flex flex-wrap gap-2">
                <Badge>{enumLabel(booking.roomType)}</Badge>
                <Badge variant="outline">{enumLabel(booking.stayStatus)}</Badge>
              </div>
              <h3 className="mt-3 font-semibold">{booking.propertyName}</h3>
              <p className="text-sm text-muted-foreground">{booking.city}, {booking.state}</p>
              <p className="mt-2 text-sm">
                {booking.checkInDate} {booking.checkInTime} to {booking.checkOutDate} {booking.checkOutTime}
              </p>
              <p className="mt-1 text-sm text-muted-foreground">
                {booking.noOfRooms} rooms · {booking.noOfAdults} adults · {booking.noOfChildren} children · {booking.noOfInfants} infants
              </p>
            </div>
            <div className="text-left md:text-right">
              <p className="text-lg font-bold">{formatCurrency(booking.totalPrice)}</p>
              <p className="text-xs text-muted-foreground">{booking.totalNights} nights</p>
              <p className="mt-3 text-sm">{booking.guestName}</p>
              <p className="text-xs text-muted-foreground">{booking.guestEmailId}</p>
            </div>
          </CardContent>
        </Card>
      ))}
    </div>
  );
}
