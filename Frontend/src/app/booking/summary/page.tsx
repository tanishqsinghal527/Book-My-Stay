"use client";

import Link from "next/link";
import { useMutation } from "@tanstack/react-query";
import { bookingApi } from "@/lib/api/booking";
import { getErrorMessage } from "@/lib/api/client";
import { enumLabel, formatCurrency } from "@/lib/utils";
import { RoleGuard } from "@/components/auth/role-guard";
import { EmptyState } from "@/components/common/state";
import { Badge } from "@/components/ui/badge";
import { Button } from "@/components/ui/button";
import { Card, CardContent, CardHeader, CardTitle } from "@/components/ui/card";
import { Input } from "@/components/ui/input";
import { Label } from "@/components/ui/label";
import { Separator } from "@/components/ui/separator";
import { useBookingStore } from "@/store/booking-store";
import { useAuthStore } from "@/store/auth-store";

export default function BookingSummaryPage() {
  const property = useBookingStore((state) => state.property);
  const rooms = useBookingStore((state) => state.rooms);
  const price = useBookingStore((state) => state.price);
  const setPrice = useBookingStore((state) => state.setPrice);
  const setReservation = useBookingStore((state) => state.setReservation);
  const user = useAuthStore((state) => state.user);
  const calculate = useMutation({
    mutationFn: () => bookingApi.calculate({ propertyId: property!.propertyId, rooms }),
    onSuccess: setPrice,
  });
  const reserve = useMutation({
    mutationFn: (formData: FormData) =>
      bookingApi.reserve({
        propertyId: property!.propertyId,
        rooms: rooms.map((room) => ({
          ...room,
          guestName: String(formData.get("guestName")),
          guestContactNumber: String(formData.get("guestContactNumber")),
          guestEmail: String(formData.get("guestEmail")),
        })),
      }),
    onSuccess: setReservation,
  });

  if (!property || !rooms.length) {
    return (
      <RoleGuard roles={["GUEST"]}>
        <div className="container py-8">
          <EmptyState title="No rooms selected" message="Choose rooms from a property details page before reviewing a booking." />
        </div>
      </RoleGuard>
    );
  }

  return (
    <RoleGuard roles={["GUEST"]}>
      <div className="container grid gap-6 py-8 lg:grid-cols-[1fr_380px]">
        <div>
          <h1 className="text-3xl font-bold">Booking summary</h1>
          <p className="mt-1 text-muted-foreground">{property.propertyName}, {property.address.city}</p>
          <div className="mt-6 space-y-4">
            {rooms.map((room) => (
              <Card key={room.roomId}>
                <CardContent className="p-4">
                  <div className="flex flex-wrap items-start justify-between gap-4">
                    <div>
                      <Badge>{enumLabel(room.roomType)}</Badge>
                      <h2 className="mt-3 font-semibold">{room.checkInDate} to {room.checkOutDate}</h2>
                      <p className="text-sm text-muted-foreground">
                        {room.noOfRooms} rooms · {room.noOfAdults} adults · {room.noOfChildren} children · {room.noOfInfants} infants
                      </p>
                    </div>
                    <p className="font-semibold">{formatCurrency(room.pricePerNight)} / night</p>
                  </div>
                </CardContent>
              </Card>
            ))}
          </div>
        </div>
        <Card className="h-fit">
          <CardHeader>
            <CardTitle>Reserve rooms</CardTitle>
          </CardHeader>
          <CardContent>
            <Button className="mb-4 w-full" variant="outline" onClick={() => calculate.mutate()} disabled={calculate.isPending}>
              Calculate price
            </Button>
            {calculate.error ? <p className="mb-3 text-sm text-destructive">{getErrorMessage(calculate.error)}</p> : null}
            {price ? (
              <div className="mb-5 space-y-2 text-sm">
                <div className="flex justify-between"><span>Accommodation</span><span>{formatCurrency(price.totalAccommodationCost)}</span></div>
                <div className="flex justify-between"><span>GST</span><span>{formatCurrency(price.totalGstAmount)}</span></div>
                <div className="flex justify-between"><span>Convenience fee</span><span>{formatCurrency(price.convenienceFee)}</span></div>
                <Separator />
                <div className="flex justify-between text-base font-bold"><span>Total payable</span><span>{formatCurrency(price.totalPayableAmount)}</span></div>
              </div>
            ) : null}
            <form action={(formData) => reserve.mutate(formData)} className="space-y-3">
              <div>
                <Label>Guest name</Label>
                <Input name="guestName" defaultValue={`${user?.firstName ?? ""} ${user?.lastName ?? ""}`.trim()} required />
              </div>
              <div>
                <Label>Guest email</Label>
                <Input name="guestEmail" type="email" defaultValue={user?.email ?? ""} required />
              </div>
              <div>
                <Label>Contact number</Label>
                <Input name="guestContactNumber" required />
              </div>
              {reserve.error ? <p className="text-sm text-destructive">{getErrorMessage(reserve.error)}</p> : null}
              {reserve.data ? (
                <Button asChild className="w-full">
                  <Link href="/payment">Continue to payment</Link>
                </Button>
              ) : (
                <Button type="submit" className="w-full" disabled={reserve.isPending}>
                  Reserve rooms
                </Button>
              )}
            </form>
          </CardContent>
        </Card>
      </div>
    </RoleGuard>
  );
}
