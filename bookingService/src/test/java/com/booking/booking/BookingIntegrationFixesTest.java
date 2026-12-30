package com.booking.booking;

import com.booking.booking.Controllers.AvailabilityController;
import com.booking.booking.DTO.RoomEventInterserviceDTO;
import com.booking.booking.Entities.AvailabilityEntity;
import com.booking.booking.Entities.RoomAvailabilityEntity;
import com.booking.booking.Enums.ActiveStatusEnums;
import com.booking.booking.Enums.VerificationStatusEnums;
import com.booking.booking.Exceptions.InvalidBookingException;
import com.booking.booking.Gateway.IPropertyGateway;
import com.booking.booking.Repositories.AvailabilityRepo;
import com.booking.booking.Repositories.RoomAvailabilityRepo;
import com.booking.booking.Services.AvailabilityService.AvailabilityService;
import com.booking.booking.Services.BookingService.IBookingModifyService;
import org.junit.jupiter.api.Test;
import org.springframework.web.bind.annotation.RequestBody;
import retrofit2.http.GET;

import java.lang.reflect.Method;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

class BookingIntegrationFixesTest {

    @Test
    void propertyGatewayUrlAndControllerRequestBodyAnnotationsAreCorrect() throws Exception {
        Method getProp = IPropertyGateway.class.getMethod("getPropertyById", UUID.class);
        assertEquals("/api/v1/catalogue/internal/properties/{propertyId}", getProp.getAnnotation(GET.class).value());

        Method patchStatus = AvailabilityController.class.getMethod("changeAvailabilityStatus", RoomEventInterserviceDTO.class);
        assertTrue(patchStatus.getParameters()[0].isAnnotationPresent(RequestBody.class));

        Method deleteRoom = AvailabilityController.class.getMethod("deleteRoomFromAvailability", RoomEventInterserviceDTO.class);
        assertTrue(deleteRoom.getParameters()[0].isAnnotationPresent(RequestBody.class));
    }

    @Test
    void reactivatingRoomDoesNotCreateDuplicateInventory() {
        AvailabilityRepo availRepo = mock(AvailabilityRepo.class);
        RoomAvailabilityRepo roomAvailRepo = mock(RoomAvailabilityRepo.class);
        IBookingModifyService modifyService = mock(IBookingModifyService.class);
        AvailabilityService service = new AvailabilityService(availRepo, roomAvailRepo, modifyService);

        UUID roomId = UUID.randomUUID();
        RoomAvailabilityEntity existing = RoomAvailabilityEntity.builder()
                .id(UUID.randomUUID())
                .roomId(roomId)
                .totalNoOfRooms(5)
                .activeStatus(ActiveStatusEnums.INACTIVE)
                .build();
        when(roomAvailRepo.findByRoomIdForUpdate(roomId)).thenReturn(Optional.of(existing));

        service.addRoomsForAvailability(RoomEventInterserviceDTO.builder()
                .roomId(roomId)
                .noOfRooms(5)
                .roomActiveStatus(ActiveStatusEnums.ACTIVE)
                .roomVerificationStatus(VerificationStatusEnums.VERIFIED)
                .build());

        assertEquals(ActiveStatusEnums.ACTIVE, existing.getActiveStatus());
        verify(roomAvailRepo).save(existing);
        verify(roomAvailRepo, never()).saveAndFlush(any());
    }

    @Test
    void stockUpdatePreservesExistingReservationsAndRejectsOverReduction() {
        AvailabilityRepo availRepo = mock(AvailabilityRepo.class);
        RoomAvailabilityRepo roomAvailRepo = mock(RoomAvailabilityRepo.class);
        IBookingModifyService modifyService = mock(IBookingModifyService.class);
        AvailabilityService service = new AvailabilityService(availRepo, roomAvailRepo, modifyService);

        UUID roomId = UUID.randomUUID();
        RoomAvailabilityEntity existing = RoomAvailabilityEntity.builder()
                .id(UUID.randomUUID())
                .roomId(roomId)
                .totalNoOfRooms(10)
                .activeStatus(ActiveStatusEnums.ACTIVE)
                .build();
        AvailabilityEntity day = AvailabilityEntity.builder()
                .roomId(roomId)
                .date(LocalDate.now().plusDays(1))
                .noOfRoomsLeft(3)
                .build();

        when(roomAvailRepo.findByRoomIdForUpdate(roomId)).thenReturn(Optional.of(existing));
        when(availRepo.findFutureByRoomIdForUpdate(eq(roomId), any(LocalDate.class))).thenReturn(List.of(day));

        service.changeAvailabilityStatus(RoomEventInterserviceDTO.builder()
                .roomId(roomId)
                .noOfRooms(8)
                .roomActiveStatus(ActiveStatusEnums.ACTIVE)
                .build());

        assertEquals(8, existing.getTotalNoOfRooms());
        assertEquals(1, day.getNoOfRoomsLeft());

        // Reducing below already-reserved count (7 reserved, trying stock=6) must fail
        assertThrows(InvalidBookingException.class, () -> service.changeAvailabilityStatus(
                RoomEventInterserviceDTO.builder()
                        .roomId(roomId)
                        .noOfRooms(6)
                        .roomActiveStatus(ActiveStatusEnums.ACTIVE)
                        .build()));
    }

    @Test
    void deleteRoomUsesRoomIdInsteadOfGeneratedPrimaryKey() {
        AvailabilityRepo availRepo = mock(AvailabilityRepo.class);
        RoomAvailabilityRepo roomAvailRepo = mock(RoomAvailabilityRepo.class);
        IBookingModifyService modifyService = mock(IBookingModifyService.class);
        AvailabilityService service = new AvailabilityService(availRepo, roomAvailRepo, modifyService);

        UUID roomId = UUID.randomUUID();
        when(roomAvailRepo.deleteByRoomId(roomId)).thenReturn(1);

        service.deleteRoomFromAvailability(RoomEventInterserviceDTO.builder().roomId(roomId).build());

        verify(modifyService).cancelBookingByRoomId(roomId);
        verify(availRepo).deleteFutureByRoomId(eq(roomId), any(LocalDate.class));
        verify(roomAvailRepo).deleteByRoomId(roomId);
        verify(roomAvailRepo, never()).deleteById(any());
    }
}
