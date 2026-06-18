"use client";

import { useRouter, useSearchParams } from "next/navigation";
import { Search } from "lucide-react";
import { Button } from "@/components/ui/button";
import { Input } from "@/components/ui/input";
import { Select, SelectContent, SelectItem, SelectTrigger, SelectValue } from "@/components/ui/select";
import { propertyTypes } from "@/lib/constants";
import { enumLabel } from "@/lib/utils";

export function SearchForm({ compact = false }: { compact?: boolean }) {
  const router = useRouter();
  const params = useSearchParams();

  function submit(formData: FormData) {
    const next = new URLSearchParams();
    for (const [key, value] of formData.entries()) {
      if (String(value)) next.set(key, String(value));
    }
    router.push(`/search?${next.toString()}`);
  }

  return (
    <form action={submit} className={compact ? "grid gap-3 md:grid-cols-[1.5fr_1fr_1fr_auto]" : "grid gap-3 rounded-lg border bg-white p-4 shadow-sm md:grid-cols-[1.5fr_1fr_1fr_1fr_auto]"}>
      <Input name="searchTerm" defaultValue={params.get("searchTerm") ?? ""} placeholder="Hotel, locality, landmark" aria-label="Search term" />
      <Input name="city" defaultValue={params.get("city") ?? ""} placeholder="City" aria-label="City" />
      <Input name="state" defaultValue={params.get("state") ?? ""} placeholder="State" aria-label="State" />
      {!compact ? (
        <Select name="propertyType" defaultValue={params.get("propertyType") ?? undefined}>
          <SelectTrigger aria-label="Property type">
            <SelectValue placeholder="Hotel type" />
          </SelectTrigger>
          <SelectContent>
            {propertyTypes.map((type) => (
              <SelectItem value={type} key={type}>
                {enumLabel(type)}
              </SelectItem>
            ))}
          </SelectContent>
        </Select>
      ) : null}
      <Button type="submit">
        <Search className="h-4 w-4" />
        Search
      </Button>
    </form>
  );
}
