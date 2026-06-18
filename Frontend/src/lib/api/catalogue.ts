import { api } from "@/lib/api/client";
import type {
  AddPropertyResDTO,
  AddRoomResDTO,
  ActiveStatus,
  GetAllAmenitiesResDTO,
  HostPropertyDashboardResDTO,
  HostPropertyDetailedDashboardResDTO,
  PropertyImageReqDTO,
  PropertyType,
  RedisFeedDTO,
  RegistrationStep,
  RoomImageReqDTO,
  RoomType,
  SearchPropertyDTO,
  UserDetailedPropertyDTO,
  UserDetailedRoomDTO,
  UserPropertyDTO,
  VerificationStatus,
} from "@/types/backend";

export const catalogueApi = {
  feed: async () => {
    const { data } = await api.get<RedisFeedDTO[]>("/api/v1/catalogue/public/properties/feed");
    return data;
  },
  search: async (payload: SearchPropertyDTO) => {
    const { data } = await api.get<UserPropertyDTO[]>("/api/v1/catalogue/public/properties/search", { data: payload });
    return data;
  },
  publicProperty: async (propertyId: string) => {
    const { data } = await api.get<UserDetailedPropertyDTO>(`/api/v1/catalogue/public/properties/${propertyId}`);
    return data;
  },
  publicRoom: async (roomId: string) => {
    const { data } = await api.get<UserDetailedRoomDTO>(`/api/v1/catalogue/public/rooms/${roomId}`);
    return data;
  },
  hostProperties: async () => {
    const { data } = await api.get<HostPropertyDashboardResDTO[]>("/api/v1/catalogue/properties");
    return data;
  },
  hostProperty: async (propertyId: string) => {
    const { data } = await api.get<HostPropertyDetailedDashboardResDTO>(`/api/v1/catalogue/properties/${propertyId}`);
    return data;
  },
  nextRegistrationStep: async (registrationId: string) => {
    const { data } = await api.get<RegistrationStep>(`/api/v1/catalogue/registration/${registrationId}`);
    return data;
  },
  propertyAmenities: async () => {
    const { data } = await api.get<GetAllAmenitiesResDTO>("/api/v1/catalogue/amenities/property");
    return data;
  },
  roomAmenities: async () => {
    const { data } = await api.get<GetAllAmenitiesResDTO>("/api/v1/catalogue/amenities/room");
    return data;
  },
  createProperty: async (propertyType: PropertyType) => {
    const { data } = await api.post<AddPropertyResDTO>("/api/v1/catalogue/properties", { propertyType });
    return data;
  },
  addPropertyBasicDetails: async (propertyId: string, payload: unknown) => {
    const { data } = await api.post<string>(`/api/v1/catalogue/properties/${propertyId}/basic-details`, payload);
    return data;
  },
  addPropertyAddress: async (propertyId: string, payload: unknown) => {
    const { data } = await api.post<string>(`/api/v1/catalogue/properties/${propertyId}/address`, payload);
    return data;
  },
  addPropertyAmenities: async (propertyId: string, amenityIds: string[]) => {
    const { data } = await api.post<string>(`/api/v1/catalogue/properties/${propertyId}/amenities`, { amenityIds });
    return data;
  },
  addPropertyImages: async (
    propertyId: string,
    payload: {
      propertyImageReqDTOS: PropertyImageReqDTO[];
      thumbnailImageURL: string;
      thumbnailImagePublicId?: string;
      LicenceImageURL: string;
      LicenceImagePublicId?: string;
    },
  ) => {
    const { data } = await api.post<string>(`/api/v1/catalogue/properties/${propertyId}/images`, payload);
    return data;
  },
  createRoom: async (propertyId: string, roomType: RoomType) => {
    const { data } = await api.post<AddRoomResDTO>(`/api/v1/catalogue/properties/${propertyId}/rooms`, { roomType });
    return data;
  },
  addRoomBasicDetails: async (propertyId: string, roomId: string, payload: unknown) => {
    const { data } = await api.post<string>(`/api/v1/catalogue/properties/${propertyId}/rooms/${roomId}/basic-details`, payload);
    return data;
  },
  addRoomAccommodations: async (propertyId: string, roomId: string, payload: unknown) => {
    const { data } = await api.post<string>(`/api/v1/catalogue/properties/${propertyId}/rooms/${roomId}/accommodations`, payload);
    return data;
  },
  addRoomAmenities: async (propertyId: string, roomId: string, amenityIds: string[]) => {
    const { data } = await api.post<string>(`/api/v1/catalogue/properties/${propertyId}/rooms/${roomId}/amenities`, { amenityIds });
    return data;
  },
  addRoomImages: async (
    propertyId: string,
    roomId: string,
    payload: { roomImagesURL: RoomImageReqDTO[]; roomThumbnailImageURL: string; roomThumbnailImagePublicId?: string },
  ) => {
    const { data } = await api.post<string>(`/api/v1/catalogue/properties/${propertyId}/rooms/${roomId}/images`, payload);
    return data;
  },
  addRoomPrices: async (propertyId: string, roomId: string, payload: unknown) => {
    const { data } = await api.post<string>(`/api/v1/catalogue/properties/${propertyId}/rooms/${roomId}/prices`, payload);
    return data;
  },
  updatePropertyStatus: async (propertyId: string, status: ActiveStatus) => {
    const { data } = await api.patch<string>(`/api/v1/catalogue/properties/${propertyId}/status`, undefined, { params: { status } });
    return data;
  },
  changePropertyVerification: async (propertyId: string, status: VerificationStatus) => {
    const { data } = await api.patch<string>(`/api/v1/catalogue/properties/${propertyId}/verification-status`, undefined, { params: { status } });
    return data;
  },
  changeRoomVerification: async (roomId: string, verificationStatus: VerificationStatus) => {
    const { data } = await api.patch<string>(`/api/v1/catalogue/rooms/${roomId}/verification-status`, undefined, { params: { verificationStatus } });
    return data;
  },
};
