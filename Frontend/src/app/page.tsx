"use client";

import Link from "next/link";
import { Suspense } from "react";
import { useQuery } from "@tanstack/react-query";
import { ArrowRight, BedDouble, Building2, CalendarCheck, MapPin, type LucideIcon } from "lucide-react";
import { catalogueApi } from "@/lib/api/catalogue";
import { getErrorMessage } from "@/lib/api/client";
import { Button } from "@/components/ui/button";
import { SearchForm } from "@/components/properties/search-form";
import { PropertyCard } from "@/components/properties/property-card";
import { EmptyState, ErrorState, LoadingState } from "@/components/common/state";

export default function HomePage() {
  const feed = useQuery({ queryKey: ["properties", "feed"], queryFn: catalogueApi.feed });

  return (
    <>
      <section className="page-band">
        <div className="container grid gap-8 py-10 lg:grid-cols-[1.1fr_0.9fr] lg:py-14">
          <div className="flex flex-col justify-center">
            <div className="mb-4 inline-flex w-fit items-center gap-2 rounded-full bg-accent px-3 py-1 text-sm font-medium text-accent-foreground">
              <BedDouble className="h-4 w-4" />
              Room-first hotel reservations
            </div>
            <h1 className="max-w-3xl text-4xl font-bold tracking-normal md:text-6xl">BookMyStay</h1>
            <p className="mt-4 max-w-2xl text-lg text-muted-foreground">
              Compare hotels, inspect room-level amenities and pricing, then reserve exactly the rooms your trip needs.
            </p>
            <div className="mt-8">
              <Suspense fallback={null}>
                <SearchForm />
              </Suspense>
            </div>
          </div>
          <div className="grid content-end gap-4 sm:grid-cols-3 lg:grid-cols-1">
            {([
              ["Hotels by city", "Search verified stays by city, state, landmark, or hotel name.", MapPin],
              ["Room-level choices", "Select multiple room types with separate dates and guest counts.", Building2],
              ["Reserved checkout", "Reserve rooms first, then complete payment and confirmation.", CalendarCheck],
            ] satisfies Array<[string, string, LucideIcon]>).map(([title, body, Icon]) => (
              <div key={String(title)} className="rounded-lg border bg-white p-4 shadow-sm">
                <Icon className="mb-3 h-5 w-5 text-primary" />
                <h2 className="font-semibold">{title}</h2>
                <p className="mt-1 text-sm text-muted-foreground">{body}</p>
              </div>
            ))}
          </div>
        </div>
      </section>
      <section className="container py-10">
        <div className="mb-6 flex items-center justify-between gap-4">
          <div>
            <h2 className="text-2xl font-bold">Available hotel stays</h2>
            <p className="text-sm text-muted-foreground">Live feed from Catalogue Service.</p>
          </div>
          <Button asChild variant="outline">
            <Link href="/search">
              View all
              <ArrowRight className="h-4 w-4" />
            </Link>
          </Button>
        </div>
        {feed.isLoading ? <LoadingState label="Loading hotels" /> : null}
        {feed.error ? <ErrorState message={getErrorMessage(feed.error)} onRetry={() => feed.refetch()} /> : null}
        {feed.data?.length === 0 ? <EmptyState title="No hotels yet" message="Once hosts publish verified properties, they will appear here." /> : null}
        {feed.data?.length ? (
          <div className="grid gap-5 md:grid-cols-2 lg:grid-cols-3">
            {feed.data.map((property) => (
              <PropertyCard key={property.propertyId} property={property} />
            ))}
          </div>
        ) : null}
      </section>
    </>
  );
}
