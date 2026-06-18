"use client";

import { useState } from "react";
import { stayStatuses } from "@/lib/constants";
import { enumLabel } from "@/lib/utils";
import { RoleGuard } from "@/components/auth/role-guard";
import { BookingList } from "@/components/bookings/booking-list";
import { Button } from "@/components/ui/button";
import type { StayStatus } from "@/types/backend";

export default function UserDashboardPage() {
  const [status, setStatus] = useState<StayStatus>("UPCOMING");
  return (
    <RoleGuard roles={["GUEST", "HOST"]}>
      <div className="container py-8">
        <h1 className="text-3xl font-bold">My stays</h1>
        <p className="mt-1 text-muted-foreground">Your reserved, upcoming, ongoing, completed, and cancelled room bookings.</p>
        <div className="my-6 flex gap-2 overflow-x-auto">
          {stayStatuses.map((item) => (
            <Button key={item} variant={status === item ? "default" : "outline"} size="sm" onClick={() => setStatus(item)}>
              {enumLabel(item)}
            </Button>
          ))}
        </div>
        <BookingList status={status} />
      </div>
    </RoleGuard>
  );
}
