"use client";

import Link from "next/link";
import { CheckCircle2 } from "lucide-react";
import { RoleGuard } from "@/components/auth/role-guard";
import { Button } from "@/components/ui/button";
import { Card, CardContent } from "@/components/ui/card";
import { formatCurrency } from "@/lib/utils";
import { useBookingStore } from "@/store/booking-store";

export default function BookingConfirmationPage() {
  const reservation = useBookingStore((state) => state.reservation);
  const clear = useBookingStore((state) => state.clear);
  return (
    <RoleGuard roles={["GUEST"]}>
      <div className="container flex justify-center py-10">
        <Card className="w-full max-w-2xl">
          <CardContent className="p-8 text-center">
            <CheckCircle2 className="mx-auto h-12 w-12 text-emerald-600" />
            <h1 className="mt-4 text-3xl font-bold">Booking confirmed</h1>
            <p className="mt-2 text-muted-foreground">Your room reservation has been confirmed by Booking Service.</p>
            {reservation ? (
              <div className="mt-6 rounded-lg bg-muted p-4 text-left">
                <p><span className="font-semibold">Booking ID:</span> {reservation.bookingId}</p>
                <p><span className="font-semibold">Rooms:</span> {reservation.rooms.length}</p>
                <p><span className="font-semibold">Paid:</span> {formatCurrency(reservation.totalPayableAmount)}</p>
              </div>
            ) : null}
            <div className="mt-6 flex flex-wrap justify-center gap-3">
              <Button asChild onClick={clear}>
                <Link href="/dashboard/user">Go to my stays</Link>
              </Button>
              <Button asChild variant="outline">
                <Link href="/search">Book another stay</Link>
              </Button>
            </div>
          </CardContent>
        </Card>
      </div>
    </RoleGuard>
  );
}
