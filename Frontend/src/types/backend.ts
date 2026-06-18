export type UserRole = "ADMIN" | "GUEST" | "HOST";
export type PropertyType = "FLAT" | "HOTEL" | "VILLA" | "BUNGLOW";
export type RoomType = "LUXURY" | "DELUXE" | "SWEET_ROOM" | "PREMIUM";
export type ActiveStatus = "ACTIVE" | "INACTIVE";
export type VerificationStatus = "PENDING" | "VERIFIED" | "NOT_VERIFIED";
export type RegistrationStatus = "COMPLETED" | "NOT_COMPLETED" | "CANCELLED";
export type StayStatus = "ONGOING" | "UPCOMING" | "COMPLETED" | "CANCELLED" | "RESERVED_CANCELLED" | "RESERVED";
export type RegistrationStep =
  | "TYPE"
  | "BASIC_DETAILS"
  | "ADDRESS"
  | "AMENITIES"
  | "IMAGES"
  | "PRICE"
  | "ACCOMMODATION_DETAILS"
  | "ALL_STEPS_COMPLETED"
  | "ADD_NEW_PROPERTY"
  | "ADD_NEW_ROOM";

export interface LoginReqDTO {
  email: string;
  password: string;
}

export interface LoginResDTO {
  email: string;
  token: string;
}

export interface RegisterUserReqDTO {
  firstName: string;
  lastName: string;
  email: string;
  password: string;
}

export interface RegisterUserResDTO {
  message: string;
}

export interface GetUserProfileResDTO {
  firstName: string;
  lastName: string;
  email: string;
  roles: UserRole[];
}

export interface AmenityResDTO {
  amenityId: string;
  amenityName: string;
}

export interface GetAllAmenitiesResDTO {
  amenities: AmenityResDTO[];
}

export interface UploadImageResDTO {
  imageUrl: string;
  publicId: string;
}

export interface PropertyImageReqDTO {
  imageUrl: string;
  publicId: string;
}

export interface RoomImageReqDTO {
  imageUrl: string;
  publicId: string;
}

export interface SearchPropertyDTO {
  propertyType?: PropertyType;
  state?: string;
  city?: string;
  maxPricePerNight?: number;
  searchTerm?: string;
  pageNumber: number;
}

export interface UserPropertyDTO {
  propertyId: string;
  propertyType: PropertyType;
  propertyName: string;
  propertyVerificationStatus: VerificationStatus;
  thumbnailImageURL: string;
  avgRating: number;
  state: string;
  city: string;
  pricePerNight: number;
  pricePerHour?: number;
  propertyStatus: ActiveStatus;
}

export interface RedisFeedDTO extends Omit<UserPropertyDTO, "pricePerHour"> {}

export interface UserAddressResDTO {
  address: string;
  landmark: string;
  state: string;
  pinCode: string;
  longitude: number;
  latitude: number;
  city: string;
}

export interface UserRoomDTO {
  roomId: string;
  roomType: RoomType;
  guests: number;
  noOfBedrooms: number;
  noOfBathrooms: number;
  pricePerNight: number;
  isHourlyStayAvailable: boolean;
  pricePerHour: number;
  roomThumbnailImageURL: string;
  roomVerificationStatus: VerificationStatus;
  activeStatusEnums: ActiveStatus;
}

export interface UserDetailedRoomDTO {
  roomId: string;
  roomType: RoomType;
  maxAdults: number;
  maxChildren: number;
  maxInfants: number;
  noOfBedrooms: number;
  noOfBathrooms: number;
  roomDescription: string;
  pricePerNight: number;
  isHourlyStayAvailable: boolean;
  pricePerHour: number;
  roomImagesURL: string[];
  roomVerificationStatus: VerificationStatus;
  roomAmenities: string[];
  activeStatusEnums: ActiveStatus;
}

export interface UserDetailedPropertyDTO {
  propertyId: string;
  hostName: string;
  propertyType: PropertyType;
  propertyName: string;
  propertyDescription: string;
  checkInTime: string;
  checkOutTime: string;
  propertyVerificationStatus: VerificationStatus;
  propertyImagesURL: string[];
  avgRating: number;
  propertyAmenities: string[];
  rooms: UserRoomDTO[];
  address: UserAddressResDTO;
  propertyStatus: ActiveStatus;
}

export interface HostAmenityResDTO {
  amenityId: string;
  amenityName: string;
}

export interface HostPropertyDashboardResDTO {
  propertyId: string;
  propertyName: string;
  propertyDescription: string;
  propertyType: PropertyType;
  licenceNum: string;
  propertyVerificationStatus: VerificationStatus;
  thumbnailImageURL: string;
  avgRating: number;
  state: string;
  propertyStatus: ActiveStatus;
  propertyRegistrationStatus: RegistrationStatus;
}

export interface HostRoomDashboardResDTO {
  roomId: string;
  roomThumbnailImage: string;
  roomType: RoomType;
  roomDescription: string;
  roomVerificationStatus: VerificationStatus;
  pricePerNight: number;
  pricePerHour: number;
  registrationStepStatusEnums: string;
  activeStatusEnums: ActiveStatus;
  roomRegistrationStatus: RegistrationStatus;
}

export interface HostPropertyDetailedDashboardResDTO {
  propertyId: string;
  propertyType: PropertyType;
  propertyName: string;
  licenceNum: string;
  licenceExpiryDate: string;
  propertyDescription: string;
  checkInTime: string;
  checkOutTime: string;
  propertyVerificationStatus: VerificationStatus;
  propertyImagesURL: string[];
  thumbnailImageURL: string;
  licenceImageUrl: string;
  avgRating: number;
  propertyStatus: ActiveStatus;
  propertyAmenities: HostAmenityResDTO[];
  rooms: HostRoomDashboardResDTO[];
  address: UserAddressResDTO;
}

export interface AddPropertyResDTO {
  hostId: string;
  propertyId: string;
}

export interface AddRoomResDTO {
  hostId: string;
  propertyId: string;
  roomId: string;
  message: string;
}

export interface AvailabilityResDTO {
  dates: string[];
}

export interface RoomPriceCalculationReqDTO {
  roomId: string;
  checkInDate: string;
  checkOutDate: string;
  noOfRooms: number;
  noOfInfants: number;
  noOfAdults: number;
  noOfChildren: number;
}

export interface PriceCalculationReqDTO {
  propertyId: string;
  rooms: RoomPriceCalculationReqDTO[];
}

export interface PriceDTO {
  roomId: string;
  roomType: RoomType;
  noOfRooms: number;
  totalNights: number;
  pricePerNight: number;
  accommodationCost: number;
  gstPercentage: number;
  gstAmount: number;
  roomTotalAmount: number;
}

export interface PriceCalculationResDTO {
  priceDetails: PriceDTO[];
  totalAccommodationCost: number;
  convenienceFee: number;
  totalGstAmount: number;
  totalPayableAmount: number;
}

export interface ReserveRoomReqDTO extends RoomPriceCalculationReqDTO {
  guestName: string;
  guestContactNumber: string;
  guestEmail: string;
}

export interface ReserveReqDTO {
  hostId?: string;
  propertyId: string;
  rooms: ReserveRoomReqDTO[];
}

export interface ReserveRoomResDTO extends ReserveRoomReqDTO {
  roomType: RoomType;
}

export interface ReserveResDTO {
  bookingId: string;
  propertyId: string;
  rooms: ReserveRoomResDTO[];
  price: PriceDTO[];
  totalGstAmount: number;
  totalAccommodationCost: number;
  convenienceFee: number;
  totalPayableAmount: number;
}

export interface BookingReadDTO {
  bookingId: string;
  roomId: string;
  propertyName: string;
  state: string;
  city: string;
  roomThumbnailImage: string;
  roomType: RoomType;
  checkInDate: string;
  checkOutDate: string;
  checkInTime: string;
  checkOutTime: string;
  noOfRooms: number;
  noOfInfants: number;
  noOfAdults: number;
  noOfChildren: number;
  totalNights: number;
  pricePerNight: number;
  totalAccommodationAmount: number;
  gstPercentage: number;
  gstAmount: number;
  totalPrice: number;
  stayStatus: StayStatus;
  guestName: string;
  guestContactNumber: string;
  guestEmailId: string;
}

export interface CreatePaymentOrderResDTO {
  bookingId: string;
  razorPayOrderId: string;
  totalPayableAmount: number;
  currency: string;
}

export interface ConfirmPaymentReqDTO {
  razorpayPaymentId: string;
  razorpayOrderId: string;
  razorpaySignature: string;
}
