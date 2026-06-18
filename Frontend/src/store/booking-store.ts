"use client";

import { create } from "zustand";
import { persist } from "zustand/middleware";
import type { PriceCalculationResDTO, ReserveResDTO, RoomPriceCalculationReqDTO, UserDetailedPropertyDTO, UserRoomDTO } from "@/types/backend";

export type SelectedRoom = RoomPriceCalculationReqDTO & {
  roomType: string;
  pricePerNight: number;
  roomThumbnailImageURL?: string;
};

type BookingState = {
  property: Pick<UserDetailedPropertyDTO, "propertyId" | "propertyName" | "hostName" | "address" | "checkInTime" | "checkOutTime"> | null;
  rooms: SelectedRoom[];
  price: PriceCalculationResDTO | null;
  reservation: ReserveResDTO | null;
  setProperty: (property: UserDetailedPropertyDTO) => void;
  upsertRoom: (room: UserRoomDTO, values: RoomPriceCalculationReqDTO) => void;
  removeRoom: (roomId: string) => void;
  setPrice: (price: PriceCalculationResDTO | null) => void;
  setReservation: (reservation: ReserveResDTO | null) => void;
  clear: () => void;
};

export const useBookingStore = create<BookingState>()(
  persist(
    (set, get) => ({
      property: null,
      rooms: [],
      price: null,
      reservation: null,
      setProperty: (property) =>
        set({
          property: {
            propertyId: property.propertyId,
            propertyName: property.propertyName,
            hostName: property.hostName,
            address: property.address,
            checkInTime: property.checkInTime,
            checkOutTime: property.checkOutTime,
          },
        }),
      upsertRoom: (room, values) => {
        const selected: SelectedRoom = {
          ...values,
          roomType: room.roomType,
          pricePerNight: room.pricePerNight,
          roomThumbnailImageURL: room.roomThumbnailImageURL,
        };
        set({ rooms: [...get().rooms.filter((item) => item.roomId !== room.roomId), selected], price: null, reservation: null });
      },
      removeRoom: (roomId) => set({ rooms: get().rooms.filter((room) => room.roomId !== roomId), price: null, reservation: null }),
      setPrice: (price) => set({ price }),
      setReservation: (reservation) => set({ reservation }),
      clear: () => set({ property: null, rooms: [], price: null, reservation: null }),
    }),
    { name: "bookmystay-booking" },
  ),
);
