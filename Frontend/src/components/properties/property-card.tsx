import Image from "next/image";
import Link from "next/link";
import { MapPin, Star } from "lucide-react";
import { Badge } from "@/components/ui/badge";
import { Button } from "@/components/ui/button";
import { Card, CardContent } from "@/components/ui/card";
import { enumLabel, formatCurrency } from "@/lib/utils";
import type { RedisFeedDTO, UserPropertyDTO } from "@/types/backend";

export function PropertyCard({ property }: { property: RedisFeedDTO | UserPropertyDTO }) {
  return (
    <Card className="overflow-hidden">
      <div className="relative aspect-[4/3] bg-muted">
        {property.thumbnailImageURL ? (
          <Image src={property.thumbnailImageURL} alt={property.propertyName} fill className="object-cover" sizes="(max-width: 768px) 100vw, 33vw" />
        ) : null}
        <Badge className="absolute left-3 top-3" variant={property.propertyStatus === "ACTIVE" ? "success" : "muted"}>
          {enumLabel(property.propertyStatus)}
        </Badge>
      </div>
      <CardContent className="space-y-3 p-4">
        <div>
          <div className="flex items-start justify-between gap-3">
            <h3 className="line-clamp-2 font-semibold">{property.propertyName}</h3>
            <span className="flex shrink-0 items-center gap-1 text-sm">
              <Star className="h-4 w-4 fill-secondary text-secondary" />
              {property.avgRating || "New"}
            </span>
          </div>
          <p className="mt-1 flex items-center gap-1 text-sm text-muted-foreground">
            <MapPin className="h-4 w-4" />
            {property.city}, {property.state}
          </p>
        </div>
        <div className="flex items-end justify-between gap-3">
          <div>
            <Badge variant="outline">{enumLabel(property.propertyType)}</Badge>
            <p className="mt-2 text-sm text-muted-foreground">
              From <span className="font-semibold text-foreground">{formatCurrency(property.pricePerNight)}</span> / night
            </p>
          </div>
          <Button asChild size="sm">
            <Link href={`/properties/${property.propertyId}`}>View rooms</Link>
          </Button>
        </div>
      </CardContent>
    </Card>
  );
}
