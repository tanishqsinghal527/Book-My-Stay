"use client";

import Image from "next/image";
import Link from "next/link";
import { useParams } from "next/navigation";
import { useQuery } from "@tanstack/react-query";
import { ShoppingBag, Star } from "lucide-react";
import { catalogueApi } from "@/lib/api/catalogue";
import { getErrorMessage } from "@/lib/api/client";
import { enumLabel } from "@/lib/utils";
import { Button } from "@/components/ui/button";
import { Badge } from "@/components/ui/badge";
import { EmptyState, ErrorState, LoadingState } from "@/components/common/state";
import { RoomSelectCard } from "@/components/booking/room-select-card";
import { useBookingStore } from "@/store/booking-store";

export default function PropertyDetailsPage() {
  const { propertyId } = useParams<{ propertyId: string }>();
  const selectedCount = useBookingStore((state) => state.rooms.length);
  const property = useQuery({
    queryKey: ["properties", propertyId],
    queryFn: () => catalogueApi.publicProperty(propertyId),
  });

  if (property.isLoading) return <LoadingState label="Loading property details" />;
  if (property.error) return <div className="container py-8"><ErrorState message={getErrorMessage(property.error)} onRetry={() => property.refetch()} /></div>;
  if (!property.data) return null;

  const images = property.data.propertyImagesURL?.length ? property.data.propertyImagesURL : [property.data.rooms?.[0]?.roomThumbnailImageURL].filter(Boolean);

  return (
    <div>
      <section className="page-band">
        <div className="container py-8">
          <div className="grid gap-4 lg:grid-cols-[1.2fr_0.8fr]">
            <div>
              <div className="mb-3 flex flex-wrap gap-2">
                <Badge>{enumLabel(property.data.propertyType)}</Badge>
                <Badge variant={property.data.propertyStatus === "ACTIVE" ? "success" : "muted"}>{enumLabel(property.data.propertyStatus)}</Badge>
                <Badge variant="outline">{enumLabel(property.data.propertyVerificationStatus)}</Badge>
              </div>
              <h1 className="text-3xl font-bold md:text-5xl">{property.data.propertyName}</h1>
              <p className="mt-3 text-muted-foreground">
                {property.data.address.city}, {property.data.address.state} · Hosted by {property.data.hostName}
              </p>
              <p className="mt-4 max-w-3xl">{property.data.propertyDescription}</p>
              <div className="mt-4 flex flex-wrap gap-2">
                {property.data.propertyAmenities?.map((amenity) => (
                  <Badge key={amenity} variant="outline">{amenity}</Badge>
                ))}
              </div>
            </div>
            <div className="grid grid-cols-2 gap-3">
              {images.slice(0, 4).map((image, index) => (
                <div key={`${image}-${index}`} className="relative aspect-video overflow-hidden rounded-lg bg-muted">
                  <Image src={image} alt={`${property.data.propertyName} image ${index + 1}`} fill className="object-cover" />
                </div>
              ))}
            </div>
          </div>
          <div className="mt-6 flex flex-wrap items-center justify-between gap-4 rounded-lg border bg-white p-4">
            <div className="flex items-center gap-4">
              <span className="flex items-center gap-1 font-semibold">
                <Star className="h-4 w-4 fill-secondary text-secondary" />
                {property.data.avgRating || "New"}
              </span>
              <span className="text-sm text-muted-foreground">Default check-in {property.data.checkInTime}, check-out {property.data.checkOutTime}</span>
            </div>
            <Button asChild disabled={!selectedCount}>
              <Link href="/booking/summary">
                <ShoppingBag className="h-4 w-4" />
                Review {selectedCount} selected room{selectedCount === 1 ? "" : "s"}
              </Link>
            </Button>
          </div>
        </div>
      </section>
      <section className="container py-8">
        <div className="mb-5">
          <h2 className="text-2xl font-bold">Choose your rooms</h2>
          <p className="text-sm text-muted-foreground">Each room can have its own dates, guest counts, and room quantity.</p>
        </div>
        {property.data.rooms?.length ? (
          <div className="space-y-5">
            {property.data.rooms.map((room) => (
              <RoomSelectCard key={room.roomId} property={property.data} room={room} />
            ))}
          </div>
        ) : (
          <EmptyState title="No rooms published" message="This property does not have active rooms available for booking yet." />
        )}
      </section>
    </div>
  );
}
