"use client";

import { Suspense, useMemo, useState } from "react";
import { useSearchParams } from "next/navigation";
import { useMutation, useQuery, useQueryClient } from "@tanstack/react-query";
import { zodResolver } from "@hookform/resolvers/zod";
import { useForm, type UseFormRegisterReturn } from "react-hook-form";
import { z } from "zod";
import { catalogueApi } from "@/lib/api/catalogue";
import { getErrorMessage } from "@/lib/api/client";
import { propertyTypes, roomTypes } from "@/lib/constants";
import { enumLabel } from "@/lib/utils";
import { RoleGuard } from "@/components/auth/role-guard";
import { FieldError } from "@/components/forms/field-error";
import { ImageUploader } from "@/components/uploads/image-uploader";
import { Badge } from "@/components/ui/badge";
import { Button } from "@/components/ui/button";
import { Card, CardContent, CardDescription, CardHeader, CardTitle } from "@/components/ui/card";
import { Checkbox } from "@/components/ui/checkbox";
import { Input } from "@/components/ui/input";
import { Label } from "@/components/ui/label";
import { Select, SelectContent, SelectItem, SelectTrigger, SelectValue } from "@/components/ui/select";
import type { PropertyImageReqDTO, PropertyType, RegistrationStep, RoomImageReqDTO, RoomType, UploadImageResDTO } from "@/types/backend";

const basicSchema = z.object({
  propertyName: z.string().min(5).max(100),
  propertyDescription: z.string().min(10),
  licenceNum: z.string().min(2),
  licenceExpiryDate: z.string().min(1),
  checkInTime: z.string().min(1),
  checkOutTime: z.string().min(1),
});
const addressSchema = z.object({
  address: z.string().min(2),
  landmark: z.string().min(2),
  state: z.string().min(2),
  pinCode: z.string().regex(/^[1-9][0-9]{5}$/),
  longitude: z.coerce.number(),
  latitude: z.coerce.number(),
  city: z.string().min(2),
});
const roomBasicSchema = z.object({
  roomDescription: z.string().min(5),
  noOfRooms: z.coerce.number().positive(),
  noOfBedrooms: z.coerce.number().positive(),
  noOfBathrooms: z.coerce.number().positive(),
});
const roomAccommodationSchema = z.object({
  maxAdults: z.coerce.number().positive(),
  maxChildren: z.coerce.number().min(0),
  maxInfants: z.coerce.number().min(0),
});
const roomPriceSchema = z.object({
  pricePerNight: z.coerce.number().positive(),
  hourlyStayAvailable: z.boolean(),
  pricePerHour: z.coerce.number().min(0),
});

type RoomPriceFormValues = z.infer<typeof roomPriceSchema>;
type WizardStep =
  | RegistrationStep
  | "ROOM_BASIC_DETAILS"
  | "ROOM_AMENITIES"
  | "ROOM_IMAGES"
  | "ROOM_PRICE"
  | "ROOM_ACCOMMODATION_DETAILS";

const stepLabels: Array<{ key: WizardStep; label: string }> = [
  { key: "TYPE", label: "Property type" },
  { key: "BASIC_DETAILS", label: "Basic details" },
  { key: "ADDRESS", label: "Address" },
  { key: "AMENITIES", label: "Property amenities" },
  { key: "IMAGES", label: "Property images" },
  { key: "ADD_NEW_ROOM", label: "Add room" },
  { key: "ROOM_BASIC_DETAILS", label: "Room details" },
  { key: "ROOM_ACCOMMODATION_DETAILS", label: "Room capacity" },
  { key: "ROOM_AMENITIES", label: "Room amenities" },
  { key: "ROOM_IMAGES", label: "Room images" },
  { key: "ROOM_PRICE", label: "Room prices" },
];

export default function PropertyCreationWizardPage() {
  return (
    <Suspense fallback={null}>
      <PropertyCreationWizardContent />
    </Suspense>
  );
}

function PropertyCreationWizardContent() {
  const params = useSearchParams();
  const queryClient = useQueryClient();
  const [propertyId, setPropertyId] = useState(params.get("propertyId") ?? "");
  const [roomId, setRoomId] = useState(params.get("roomId") ?? "");
  const [manualStep, setManualStep] = useState<WizardStep | null>(params.get("roomId") ? "ROOM_BASIC_DETAILS" : null);
  const [propertyImages, setPropertyImages] = useState<UploadImageResDTO[]>([]);
  const [licenceImage, setLicenceImage] = useState<UploadImageResDTO[]>([]);
  const [roomImages, setRoomImages] = useState<UploadImageResDTO[]>([]);
  const [propertyAmenityIds, setPropertyAmenityIds] = useState<string[]>([]);
  const [roomAmenityIds, setRoomAmenityIds] = useState<string[]>([]);

  const propertyAmenities = useQuery({ queryKey: ["amenities", "property"], queryFn: catalogueApi.propertyAmenities });
  const roomAmenities = useQuery({ queryKey: ["amenities", "room"], queryFn: catalogueApi.roomAmenities });
  const nextStep = useQuery({
    queryKey: ["registration", propertyId],
    queryFn: () => catalogueApi.nextRegistrationStep(propertyId),
    enabled: Boolean(propertyId) && !manualStep,
  });
  const currentStep: WizardStep = manualStep ?? nextStep.data ?? (propertyId ? "BASIC_DETAILS" : "TYPE");
  const stepIndex = Math.max(0, stepLabels.findIndex((step) => step.key === currentStep));

  const basicForm = useForm<z.infer<typeof basicSchema>>({ resolver: zodResolver(basicSchema) });
  const addressForm = useForm<z.infer<typeof addressSchema>>({ resolver: zodResolver(addressSchema) });
  const roomBasicForm = useForm<z.infer<typeof roomBasicSchema>>({ resolver: zodResolver(roomBasicSchema) });
  const roomAccommodationForm = useForm<z.infer<typeof roomAccommodationSchema>>({ resolver: zodResolver(roomAccommodationSchema) });
  const roomPriceForm = useForm<RoomPriceFormValues>({
    resolver: zodResolver(roomPriceSchema),
    defaultValues: { hourlyStayAvailable: false, pricePerHour: 0 },
  });

  const afterPropertyStep = async (next?: WizardStep) => {
    await queryClient.invalidateQueries({ queryKey: ["registration", propertyId] });
    setManualStep(next ?? null);
  };

  const createProperty = useMutation({
    mutationFn: (propertyType: PropertyType) => catalogueApi.createProperty(propertyType),
    onSuccess: (data) => {
      setPropertyId(data.propertyId);
      setManualStep("BASIC_DETAILS");
    },
  });
  const propertyBasic = useMutation({
    mutationFn: (payload: z.infer<typeof basicSchema>) => catalogueApi.addPropertyBasicDetails(propertyId, payload),
    onSuccess: () => afterPropertyStep("ADDRESS"),
  });
  const propertyAddress = useMutation({
    mutationFn: (payload: z.infer<typeof addressSchema>) => catalogueApi.addPropertyAddress(propertyId, payload),
    onSuccess: () => afterPropertyStep("AMENITIES"),
  });
  const propertyAmenity = useMutation({
    mutationFn: () => catalogueApi.addPropertyAmenities(propertyId, propertyAmenityIds),
    onSuccess: () => afterPropertyStep("IMAGES"),
  });
  const propertyImageMutation = useMutation({
    mutationFn: () =>
      catalogueApi.addPropertyImages(propertyId, {
        propertyImageReqDTOS: propertyImages.map(toPropertyImageReq),
        thumbnailImageURL: propertyImages[0]?.imageUrl,
        thumbnailImagePublicId: propertyImages[0]?.publicId,
        LicenceImageURL: licenceImage[0]?.imageUrl,
        LicenceImagePublicId: licenceImage[0]?.publicId,
      }),
    onSuccess: () => afterPropertyStep("ADD_NEW_ROOM"),
  });
  const createRoom = useMutation({
    mutationFn: (roomType: RoomType) => catalogueApi.createRoom(propertyId, roomType),
    onSuccess: (data) => {
      setRoomId(data.roomId);
      setManualStep("ROOM_BASIC_DETAILS");
    },
  });
  const roomBasic = useMutation({
    mutationFn: (payload: z.infer<typeof roomBasicSchema>) => catalogueApi.addRoomBasicDetails(propertyId, roomId, payload),
    onSuccess: () => setManualStep("ROOM_ACCOMMODATION_DETAILS"),
  });
  const roomAccommodation = useMutation({
    mutationFn: (payload: z.infer<typeof roomAccommodationSchema>) => catalogueApi.addRoomAccommodations(propertyId, roomId, payload),
    onSuccess: () => setManualStep("ROOM_AMENITIES"),
  });
  const roomAmenity = useMutation({
    mutationFn: () => catalogueApi.addRoomAmenities(propertyId, roomId, roomAmenityIds),
    onSuccess: () => setManualStep("ROOM_IMAGES"),
  });
  const roomImageMutation = useMutation({
    mutationFn: () =>
      catalogueApi.addRoomImages(propertyId, roomId, {
        roomImagesURL: roomImages.map(toRoomImageReq),
        roomThumbnailImageURL: roomImages[0]?.imageUrl,
        roomThumbnailImagePublicId: roomImages[0]?.publicId,
      }),
    onSuccess: () => setManualStep("ROOM_PRICE"),
  });
  const roomPrice = useMutation({
    mutationFn: (payload: RoomPriceFormValues) => catalogueApi.addRoomPrices(propertyId, roomId, payload),
    onSuccess: () => setManualStep("ALL_STEPS_COMPLETED"),
  });

  const activeMutation = useMemo(
    () =>
      [
        createProperty,
        propertyBasic,
        propertyAddress,
        propertyAmenity,
        propertyImageMutation,
        createRoom,
        roomBasic,
        roomAccommodation,
        roomAmenity,
        roomImageMutation,
        roomPrice,
      ].find((mutation) => mutation.error || mutation.data),
    [createProperty, propertyBasic, propertyAddress, propertyAmenity, propertyImageMutation, createRoom, roomBasic, roomAccommodation, roomAmenity, roomImageMutation, roomPrice],
  );

  return (
    <RoleGuard roles={["HOST"]}>
      <div className="container py-8">
        <div className="mb-6">
          <h1 className="text-3xl font-bold">Property registration</h1>
          <p className="mt-1 text-muted-foreground">Only the current backend registration step is shown. Continue registration links resume from this point.</p>
          <div className="mt-3 flex flex-wrap gap-2">
            {propertyId ? <Badge variant="outline">Property {propertyId}</Badge> : null}
            {roomId ? <Badge variant="outline">Room {roomId}</Badge> : null}
            <Badge>{enumLabel(currentStep)}</Badge>
          </div>
        </div>

        <div className="grid gap-6 lg:grid-cols-[280px_1fr]">
          <Card className="h-fit">
            <CardContent className="space-y-2 p-4">
              {stepLabels.map((step, index) => (
                <div
                  key={step.key}
                  className={`rounded-md border px-3 py-2 text-sm ${index === stepIndex ? "border-primary bg-accent font-semibold text-accent-foreground" : index < stepIndex ? "bg-muted text-muted-foreground" : "text-muted-foreground"}`}
                >
                  {index + 1}. {step.label}
                </div>
              ))}
            </CardContent>
          </Card>

          <WizardCard title={stepLabels[stepIndex]?.label ?? "Registration complete"} description="Complete this step to reveal the next one." error={activeMutation?.error} success={activeMutation?.data}>
            {currentStep === "TYPE" ? (
              <form action={(formData) => createProperty.mutate(String(formData.get("propertyType")) as PropertyType)} className="flex gap-3">
                <Select name="propertyType" defaultValue="HOTEL">
                  <SelectTrigger><SelectValue /></SelectTrigger>
                  <SelectContent>{propertyTypes.map((type) => <SelectItem key={type} value={type}>{enumLabel(type)}</SelectItem>)}</SelectContent>
                </Select>
                <Button type="submit" disabled={createProperty.isPending}>Start</Button>
              </form>
            ) : null}

            {currentStep === "BASIC_DETAILS" ? (
              <form onSubmit={basicForm.handleSubmit((values) => propertyBasic.mutate(values))} className="grid gap-3 sm:grid-cols-2">
                <TextField label="Property name" registration={basicForm.register("propertyName")} error={basicForm.formState.errors.propertyName?.message} />
                <TextField label="Licence number" registration={basicForm.register("licenceNum")} error={basicForm.formState.errors.licenceNum?.message} />
                <TextField label="Licence expiry" type="date" registration={basicForm.register("licenceExpiryDate")} error={basicForm.formState.errors.licenceExpiryDate?.message} />
                <TextField label="Check-in time" type="time" registration={basicForm.register("checkInTime")} error={basicForm.formState.errors.checkInTime?.message} />
                <TextField label="Check-out time" type="time" registration={basicForm.register("checkOutTime")} error={basicForm.formState.errors.checkOutTime?.message} />
                <div className="sm:col-span-2">
                  <Label>Description</Label>
                  <Input {...basicForm.register("propertyDescription")} />
                  <FieldError message={basicForm.formState.errors.propertyDescription?.message} />
                </div>
                <Button className="sm:col-span-2" disabled={!propertyId || propertyBasic.isPending}>Save and continue</Button>
              </form>
            ) : null}

            {currentStep === "ADDRESS" ? (
              <form onSubmit={addressForm.handleSubmit((values) => propertyAddress.mutate(values))} className="grid gap-3 sm:grid-cols-2">
                {(["address", "landmark", "city", "state", "pinCode", "longitude", "latitude"] as const).map((field) => (
                  <TextField key={field} label={enumLabel(field)} registration={addressForm.register(field)} error={addressForm.formState.errors[field]?.message} />
                ))}
                <Button className="sm:col-span-2" disabled={propertyAddress.isPending}>Save and continue</Button>
              </form>
            ) : null}

            {currentStep === "AMENITIES" ? (
              <>
                <AmenityPicker amenities={propertyAmenities.data?.amenities ?? []} selected={propertyAmenityIds} onChange={setPropertyAmenityIds} />
                <Button className="mt-4" disabled={propertyAmenityIds.length < 3 || propertyAmenity.isPending} onClick={() => propertyAmenity.mutate()}>
                  Save and continue
                </Button>
              </>
            ) : null}

            {currentStep === "IMAGES" ? (
              <>
                <ImageUploader label="Add property gallery images" min={3} value={propertyImages} onChange={setPropertyImages} />
                <div className="mt-4">
                  <ImageUploader label="Add licence image" min={1} value={licenceImage} onChange={setLicenceImage} />
                </div>
                <Button className="mt-4" disabled={propertyImages.length < 3 || !licenceImage.length || propertyImageMutation.isPending} onClick={() => propertyImageMutation.mutate()}>
                  Save image metadata and continue
                </Button>
              </>
            ) : null}

            {currentStep === "ADD_NEW_ROOM" || currentStep === "ALL_STEPS_COMPLETED" ? (
              <form action={(formData) => createRoom.mutate(String(formData.get("roomType")) as RoomType)} className="flex gap-3">
                <Select name="roomType" defaultValue="DELUXE">
                  <SelectTrigger><SelectValue /></SelectTrigger>
                  <SelectContent>{roomTypes.map((type) => <SelectItem key={type} value={type}>{enumLabel(type)}</SelectItem>)}</SelectContent>
                </Select>
                <Button type="submit" disabled={!propertyId || createRoom.isPending}>Create room</Button>
              </form>
            ) : null}

            {currentStep === "ROOM_BASIC_DETAILS" ? (
              <form onSubmit={roomBasicForm.handleSubmit((values) => roomBasic.mutate(values))} className="grid gap-3 sm:grid-cols-2">
                <TextField label="Description" registration={roomBasicForm.register("roomDescription")} error={roomBasicForm.formState.errors.roomDescription?.message} />
                <TextField label="Room stock" type="number" registration={roomBasicForm.register("noOfRooms")} error={roomBasicForm.formState.errors.noOfRooms?.message} />
                <TextField label="Bedrooms" type="number" registration={roomBasicForm.register("noOfBedrooms")} error={roomBasicForm.formState.errors.noOfBedrooms?.message} />
                <TextField label="Bathrooms" type="number" registration={roomBasicForm.register("noOfBathrooms")} error={roomBasicForm.formState.errors.noOfBathrooms?.message} />
                <Button className="sm:col-span-2" disabled={!roomId || roomBasic.isPending}>Save and continue</Button>
              </form>
            ) : null}

            {currentStep === "ROOM_ACCOMMODATION_DETAILS" ? (
              <form onSubmit={roomAccommodationForm.handleSubmit((values) => roomAccommodation.mutate(values))} className="grid gap-3 sm:grid-cols-3">
                <TextField label="Adults" type="number" registration={roomAccommodationForm.register("maxAdults")} error={roomAccommodationForm.formState.errors.maxAdults?.message} />
                <TextField label="Children" type="number" registration={roomAccommodationForm.register("maxChildren")} error={roomAccommodationForm.formState.errors.maxChildren?.message} />
                <TextField label="Infants" type="number" registration={roomAccommodationForm.register("maxInfants")} error={roomAccommodationForm.formState.errors.maxInfants?.message} />
                <Button className="sm:col-span-3" disabled={!roomId || roomAccommodation.isPending}>Save and continue</Button>
              </form>
            ) : null}

            {currentStep === "ROOM_AMENITIES" ? (
              <>
                <AmenityPicker amenities={roomAmenities.data?.amenities ?? []} selected={roomAmenityIds} onChange={setRoomAmenityIds} />
                <Button className="mt-4" disabled={!roomId || roomAmenityIds.length < 3 || roomAmenity.isPending} onClick={() => roomAmenity.mutate()}>
                  Save and continue
                </Button>
              </>
            ) : null}

            {currentStep === "ROOM_IMAGES" ? (
              <>
                <ImageUploader label="Add room gallery images" min={3} value={roomImages} onChange={setRoomImages} />
                <Button className="mt-4" disabled={!roomId || roomImages.length < 3 || roomImageMutation.isPending} onClick={() => roomImageMutation.mutate()}>
                  Save image metadata and continue
                </Button>
              </>
            ) : null}

            {currentStep === "ROOM_PRICE" || currentStep === "PRICE" ? (
              <form onSubmit={roomPriceForm.handleSubmit((values) => roomPrice.mutate(values))} className="grid gap-3 sm:grid-cols-2">
                <TextField label="Price per night" type="number" registration={roomPriceForm.register("pricePerNight")} error={roomPriceForm.formState.errors.pricePerNight?.message} />
                <TextField label="Price per hour" type="number" registration={roomPriceForm.register("pricePerHour")} error={roomPriceForm.formState.errors.pricePerHour?.message} />
                <label className="flex items-center gap-2 text-sm">
                  <Checkbox checked={roomPriceForm.watch("hourlyStayAvailable")} onCheckedChange={(checked) => roomPriceForm.setValue("hourlyStayAvailable", Boolean(checked))} />
                  Hourly stay available
                </label>
                <Button className="sm:col-span-2" disabled={!roomId || roomPrice.isPending}>Complete room registration</Button>
              </form>
            ) : null}
          </WizardCard>
        </div>
      </div>
    </RoleGuard>
  );
}

function WizardCard({ title, description, children, error, success }: { title: string; description: string; children: React.ReactNode; error?: unknown; success?: unknown }) {
  return (
    <Card>
      <CardHeader>
        <CardTitle>{title}</CardTitle>
        <CardDescription>{description}</CardDescription>
      </CardHeader>
      <CardContent>
        {children}
        {error ? <p className="mt-3 text-sm text-destructive">{getErrorMessage(error)}</p> : null}
        {success ? <p className="mt-3 text-sm text-emerald-700">{typeof success === "string" ? success : "Saved successfully"}</p> : null}
      </CardContent>
    </Card>
  );
}

function TextField({ label, type = "text", registration, error }: { label: string; type?: string; registration: UseFormRegisterReturn; error?: string }) {
  return (
    <div>
      <Label>{label}</Label>
      <Input type={type} {...registration} />
      <FieldError message={error} />
    </div>
  );
}

function AmenityPicker({ amenities, selected, onChange }: { amenities: { amenityId: string; amenityName: string }[]; selected: string[]; onChange: (ids: string[]) => void }) {
  if (!amenities.length) return <p className="text-sm text-muted-foreground">No amenities returned by Catalogue Service yet.</p>;
  return (
    <div className="grid gap-2 sm:grid-cols-2">
      {amenities.map((amenity) => (
        <label key={amenity.amenityId} className="flex items-center gap-2 rounded-md border p-2 text-sm">
          <Checkbox
            checked={selected.includes(amenity.amenityId)}
            onCheckedChange={(checked) => onChange(checked ? [...selected, amenity.amenityId] : selected.filter((id) => id !== amenity.amenityId))}
          />
          {amenity.amenityName}
        </label>
      ))}
    </div>
  );
}

function toPropertyImageReq(image: UploadImageResDTO): PropertyImageReqDTO {
  return { imageUrl: image.imageUrl, publicId: image.publicId };
}

function toRoomImageReq(image: UploadImageResDTO): RoomImageReqDTO {
  return { imageUrl: image.imageUrl, publicId: image.publicId };
}
