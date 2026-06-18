"use client";

import Image from "next/image";
import { useMutation, useQuery } from "@tanstack/react-query";
import { useForm } from "react-hook-form";
import { CalendarDays, Users } from "lucide-react";
import { bookingApi } from "@/lib/api/booking";
import { getErrorMessage } from "@/lib/api/client";
import { enumLabel, formatCurrency } from "@/lib/utils";
import { Button } from "@/components/ui/button";
import { Badge } from "@/components/ui/badge";
import { Card, CardContent, CardHeader, CardTitle } from "@/components/ui/card";
import { Input } from "@/components/ui/input";
import { Label } from "@/components/ui/label";
import { useBookingStore } from "@/store/booking-store";
import type { RoomPriceCalculationReqDTO, UserDetailedPropertyDTO, UserRoomDTO } from "@/types/backend";

export function RoomSelectCard({ property, room }: { property: UserDetailedPropertyDTO; room: UserRoomDTO }) {
  const setProperty = useBookingStore((state) => state.setProperty);
  const upsertRoom = useBookingStore((state) => state.upsertRoom);
  const selected = useBookingStore((state) => state.rooms.find((item) => item.roomId === room.roomId));
  const { register, handleSubmit, watch } = useForm<RoomPriceCalculationReqDTO>({
    defaultValues: selected ?? {
      roomId: room.roomId,
      checkInDate: "",
      checkOutDate: "",
      noOfRooms: 1,
      noOfInfants: 0,
      noOfAdults: 1,
      noOfChildren: 0,
    },
  });
  const availability = useQuery({
    queryKey: ["availability", room.roomId],
    queryFn: () => bookingApi.availableDates(room.roomId),
  });
  const pricePreview = useMutation({
    mutationFn: (payload: RoomPriceCalculationReqDTO) => bookingApi.calculate({ propertyId: property.propertyId, rooms: [payload] }),
  });

  async function onSubmit(values: RoomPriceCalculationReqDTO) {
    setProperty(property);
    upsertRoom(room, {
      ...values,
      noOfRooms: Number(values.noOfRooms),
      noOfAdults: Number(values.noOfAdults),
      noOfChildren: Number(values.noOfChildren),
      noOfInfants: Number(values.noOfInfants),
    });
    pricePreview.mutate(values);
  }

  const adults = Number(watch("noOfAdults") || 0);
  const children = Number(watch("noOfChildren") || 0);

  return (
    <Card>
      <div className="grid gap-0 md:grid-cols-[240px_1fr]">
        <div className="relative min-h-56 bg-muted md:min-h-full">
          {room.roomThumbnailImageURL ? (
            <Image src={room.roomThumbnailImageURL} alt={enumLabel(room.roomType)} fill className="object-cover" sizes="240px" />
          ) : null}
        </div>
        <div>
          <CardHeader>
            <div className="flex flex-wrap items-start justify-between gap-3">
              <div>
                <CardTitle>{enumLabel(room.roomType)}</CardTitle>
                <p className="mt-2 flex flex-wrap gap-3 text-sm text-muted-foreground">
                  <span className="flex items-center gap-1">
                    <Users className="h-4 w-4" />
                    Up to {room.guests} guests
                  </span>
                  <span>{room.noOfBedrooms} bedrooms</span>
                  <span>{room.noOfBathrooms} baths</span>
                </p>
              </div>
              <div className="text-right">
                <p className="text-xl font-bold">{formatCurrency(room.pricePerNight)}</p>
                <p className="text-xs text-muted-foreground">per night</p>
              </div>
            </div>
          </CardHeader>
          <CardContent>
            <div className="mb-4 flex flex-wrap gap-2">
              <Badge variant={room.activeStatusEnums === "ACTIVE" ? "success" : "muted"}>{enumLabel(room.activeStatusEnums)}</Badge>
              <Badge variant="outline">{enumLabel(room.roomVerificationStatus)}</Badge>
              {room.isHourlyStayAvailable ? <Badge variant="secondary">Hourly stay {formatCurrency(room.pricePerHour)}/hr</Badge> : null}
              <Badge variant="muted">
                <CalendarDays className="mr-1 h-3 w-3" />
                {availability.data?.dates?.length ?? 0} available dates
              </Badge>
            </div>
            <p className="mb-4 text-sm text-muted-foreground">
              Check-in {property.checkInTime} · Check-out {property.checkOutTime}
            </p>
            <form onSubmit={handleSubmit(onSubmit)} className="grid gap-3 md:grid-cols-6">
              <div className="md:col-span-2">
                <Label>Check-in date</Label>
                <Input type="date" {...register("checkInDate", { required: true })} />
              </div>
              <div className="md:col-span-2">
                <Label>Check-out date</Label>
                <Input type="date" {...register("checkOutDate", { required: true })} />
              </div>
              <div>
                <Label>Rooms</Label>
                <Input type="number" min={1} {...register("noOfRooms", { valueAsNumber: true })} />
              </div>
              <div>
                <Label>Adults</Label>
                <Input type="number" min={1} max={room.guests} {...register("noOfAdults", { valueAsNumber: true })} />
              </div>
              <div>
                <Label>Children</Label>
                <Input type="number" min={0} {...register("noOfChildren", { valueAsNumber: true })} />
              </div>
              <div>
                <Label>Infants</Label>
                <Input type="number" min={0} {...register("noOfInfants", { valueAsNumber: true })} />
              </div>
              <div className="flex items-end md:col-span-3">
                <Button type="submit" disabled={adults + children > room.guests || room.activeStatusEnums !== "ACTIVE"}>
                  {selected ? "Update selection" : "Select room"}
                </Button>
              </div>
              <div className="flex items-end md:col-span-3">
                {pricePreview.data ? (
                  <p className="text-sm font-semibold">Estimated total: {formatCurrency(pricePreview.data.totalPayableAmount)}</p>
                ) : pricePreview.error ? (
                  <p className="text-sm text-destructive">{getErrorMessage(pricePreview.error)}</p>
                ) : null}
              </div>
            </form>
          </CardContent>
        </div>
      </div>
    </Card>
  );
}
