export const API_BASE_URL = process.env.NEXT_PUBLIC_API_BASE_URL ?? "http://localhost:8080";
export const IMAGE_API_BASE_URL = process.env.NEXT_PUBLIC_IMAGE_API_BASE_URL ?? "http://localhost:8083";

export const propertyTypes = ["HOTEL", "FLAT", "VILLA", "BUNGLOW"] as const;
export const roomTypes = ["LUXURY", "DELUXE", "SWEET_ROOM", "PREMIUM"] as const;
export const stayStatuses = ["UPCOMING", "ONGOING", "COMPLETED", "CANCELLED", "RESERVED", "RESERVED_CANCELLED"] as const;
export const activeStatuses = ["ACTIVE", "INACTIVE"] as const;
export const verificationStatuses = ["PENDING", "VERIFIED", "NOT_VERIFIED"] as const;
