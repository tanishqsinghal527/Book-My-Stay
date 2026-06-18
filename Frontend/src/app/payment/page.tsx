"use client";

import Link from "next/link";
import { useMutation } from "@tanstack/react-query";
import { bookingApi } from "@/lib/api/booking";
import { getErrorMessage } from "@/lib/api/client";
import { formatCurrency } from "@/lib/utils";
import { RoleGuard } from "@/components/auth/role-guard";
import { EmptyState } from "@/components/common/state";
import { Button } from "@/components/ui/button";
import { Card, CardContent, CardHeader, CardTitle } from "@/components/ui/card";
import { Input } from "@/components/ui/input";
import { Label } from "@/components/ui/label";
import { useBookingStore } from "@/store/booking-store";

export default function PaymentPage() {
  const reservation = useBookingStore((state) => state.reservation);
  const initiate = useMutation({ mutationFn: () => bookingApi.initiatePayment(reservation!.bookingId) });
  const confirm = useMutation({
    mutationFn: (formData: FormData) =>
      bookingApi.confirmPayment(reservation!.bookingId, {
        razorpayPaymentId: String(formData.get("razorpayPaymentId")),
        razorpayOrderId: String(formData.get("razorpayOrderId")),
        razorpaySignature: String(formData.get("razorpaySignature")),
      }),
  });

  if (!reservation) {
    return (
      <RoleGuard roles={["GUEST"]}>
        <div className="container py-8">
          <EmptyState title="No reservation found" message="Reserve selected rooms before continuing to payment." />
        </div>
      </RoleGuard>
    );
  }

  return (
    <RoleGuard roles={["GUEST"]}>
      <div className="container flex justify-center py-8">
        <Card className="w-full max-w-xl">
          <CardHeader>
            <CardTitle>Payment</CardTitle>
          </CardHeader>
          <CardContent className="space-y-5">
            <div className="rounded-lg bg-muted p-4">
              <p className="text-sm text-muted-foreground">Booking ID</p>
              <p className="font-mono text-sm">{reservation.bookingId}</p>
              <p className="mt-3 text-2xl font-bold">{formatCurrency(reservation.totalPayableAmount)}</p>
            </div>
            <Button className="w-full" onClick={() => initiate.mutate()} disabled={initiate.isPending}>
              Initiate Razorpay order
            </Button>
            {initiate.error ? <p className="text-sm text-destructive">{getErrorMessage(initiate.error)}</p> : null}
            {initiate.data ? (
              <div className="rounded-lg border p-4 text-sm">
                <p><span className="font-semibold">Order:</span> {initiate.data.razorPayOrderId}</p>
                <p><span className="font-semibold">Currency:</span> {initiate.data.currency}</p>
              </div>
            ) : null}
            <form action={(formData) => confirm.mutate(formData)} className="space-y-3">
              <div>
                <Label>Razorpay payment ID</Label>
                <Input name="razorpayPaymentId" required />
              </div>
              <div>
                <Label>Razorpay order ID</Label>
                <Input name="razorpayOrderId" defaultValue={initiate.data?.razorPayOrderId ?? ""} required />
              </div>
              <div>
                <Label>Razorpay signature</Label>
                <Input name="razorpaySignature" required />
              </div>
              {confirm.error ? <p className="text-sm text-destructive">{getErrorMessage(confirm.error)}</p> : null}
              {confirm.data ? (
                <Button asChild className="w-full">
                  <Link href="/booking/confirmation">View confirmation</Link>
                </Button>
              ) : (
                <Button type="submit" className="w-full" disabled={confirm.isPending}>
                  Confirm payment
                </Button>
              )}
            </form>
          </CardContent>
        </Card>
      </div>
    </RoleGuard>
  );
}
