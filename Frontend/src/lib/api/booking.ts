import { api } from "@/lib/api/client";
import type {
  AvailabilityResDTO,
  BookingReadDTO,
  ConfirmPaymentReqDTO,
  CreatePaymentOrderResDTO,
  PriceCalculationReqDTO,
  PriceCalculationResDTO,
  ReserveReqDTO,
  ReserveResDTO,
  StayStatus,
} from "@/types/backend";

export const bookingApi = {
  availableDates: async (roomId: string) => {
    const { data } = await api.get<AvailabilityResDTO>(`/api/v1/bookings/availability/room/${roomId}/available-dates`);
    return data;
  },
  unavailableDates: async (roomId: string) => {
    const { data } = await api.get<AvailabilityResDTO>(`/api/v1/bookings/availability/room/${roomId}/unavailable-dates`);
    return data;
  },
  calculate: async (payload: PriceCalculationReqDTO) => {
    const { data } = await api.get<PriceCalculationResDTO>("/api/v1/bookings/calculate", { data: payload });
    return data;
  },
  reserve: async (payload: ReserveReqDTO) => {
    const { data } = await api.post<ReserveResDTO>("/api/v1/bookings", payload);
    return data;
  },
  myBookings: async (stayStatus: StayStatus, pageSize = 20, pageNum = 0) => {
    const { data } = await api.get<BookingReadDTO[]>("/api/v1/bookings/my", { params: { stayStatus, pageSize, pageNum } });
    return data;
  },
  propertyBookings: async (propertyId: string, stayStatus: StayStatus, pageSize = 20, pageNum = 0) => {
    const { data } = await api.get<BookingReadDTO[]>(`/api/v1/bookings/properties/${propertyId}`, { params: { stayStatus, pageSize, pageNum } });
    return data;
  },
  cancelRoomByGuest: async (bookingId: string, roomId: string) => {
    const { data } = await api.patch<string>(`/api/v1/bookings/${bookingId}/rooms/${roomId}/cancel`);
    return data;
  },
  cancelRoomByHost: async (bookingId: string, roomId: string) => {
    const { data } = await api.patch<string>(`/api/v1/bookings/${bookingId}/rooms/${roomId}/cancel/host`);
    return data;
  },
  checkIn: async (bookingId: string, roomId: string) => {
    const { data } = await api.patch<string>(`/api/v1/bookings/${bookingId}/rooms/${roomId}/check-in`);
    return data;
  },
  checkOut: async (bookingId: string, roomId: string) => {
    const { data } = await api.patch<string>(`/api/v1/bookings/${bookingId}/rooms/${roomId}/check-out`);
    return data;
  },
  initiatePayment: async (bookingId: string) => {
    const { data } = await api.post<CreatePaymentOrderResDTO>(`/api/v1/bookings/${bookingId}/payments/initiate`);
    return data;
  },
  confirmPayment: async (bookingId: string, payload: ConfirmPaymentReqDTO) => {
    const { data } = await api.patch<string>(`/api/v1/bookings/${bookingId}/payments/confirm`, payload);
    return data;
  },
};
