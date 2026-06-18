"use client";

import { Suspense } from "react";
import { useSearchParams } from "next/navigation";
import { useQuery } from "@tanstack/react-query";
import { catalogueApi } from "@/lib/api/catalogue";
import { getErrorMessage } from "@/lib/api/client";
import { SearchForm } from "@/components/properties/search-form";
import { PropertyCard } from "@/components/properties/property-card";
import { EmptyState, ErrorState, LoadingState } from "@/components/common/state";
import type { PropertyType, SearchPropertyDTO } from "@/types/backend";

export default function SearchPage() {
  return (
    <Suspense fallback={<LoadingState label="Preparing search" />}>
      <SearchPageContent />
    </Suspense>
  );
}

function SearchPageContent() {
  const params = useSearchParams();
  const payload: SearchPropertyDTO = {
    searchTerm: params.get("searchTerm") || undefined,
    city: params.get("city") || undefined,
    state: params.get("state") || undefined,
    propertyType: (params.get("propertyType") || undefined) as PropertyType | undefined,
    maxPricePerNight: params.get("maxPricePerNight") ? Number(params.get("maxPricePerNight")) : undefined,
    pageNumber: Number(params.get("pageNumber") ?? 0),
  };
  const hasFilters = Object.values(payload).some(Boolean);
  const query = useQuery({
    queryKey: ["properties", "search", payload],
    queryFn: () => (hasFilters ? catalogueApi.search(payload) : catalogueApi.feed()),
  });

  return (
    <div className="container py-8">
      <div className="mb-6">
        <h1 className="text-3xl font-bold">Search hotels</h1>
        <p className="mt-1 text-muted-foreground">Find verified properties and compare room-level options.</p>
      </div>
      <SearchForm />
      <div className="mt-8">
        {query.isLoading ? <LoadingState label="Searching hotels" /> : null}
        {query.error ? <ErrorState message={getErrorMessage(query.error)} onRetry={() => query.refetch()} /> : null}
        {query.data?.length === 0 ? <EmptyState title="No matching hotels" message="Try a broader city, state, or price range." /> : null}
        {query.data?.length ? (
          <div className="grid gap-5 md:grid-cols-2 lg:grid-cols-3">
            {query.data.map((property) => (
              <PropertyCard key={property.propertyId} property={property} />
            ))}
          </div>
        ) : null}
      </div>
    </div>
  );
}
