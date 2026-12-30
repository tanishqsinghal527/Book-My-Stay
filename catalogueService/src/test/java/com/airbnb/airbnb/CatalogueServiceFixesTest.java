package com.airbnb.airbnb;

import com.airbnb.airbnb.Configuration.AddPropertyKafkaConfig;
import com.airbnb.airbnb.Consumer.KafkaConsumer;
import com.airbnb.airbnb.DTO.AddAmenitiesReqDTO;
import com.airbnb.airbnb.DTO.KafkaEvent.BookingServiceKafkaEvent;
import com.airbnb.airbnb.DTO.PropertyDTOS.AddAddressReqDTO;
import com.airbnb.airbnb.DTO.PropertyDTOS.AddPropertyImagesReqDTO;
import com.airbnb.airbnb.DTO.PropertyDTOS.PropertyImageReqDTO;
import com.airbnb.airbnb.DTO.RedisDTOS.RedisFeedDTO;
import com.airbnb.airbnb.DTO.RoomDTOS.AddRoomAccommodationDetailsReqDTO;
import com.airbnb.airbnb.DTO.RoomDTOS.AddRoomBasicDetailsReqDTO;
import com.airbnb.airbnb.DTO.RoomDTOS.AddRoomImagesReqDTO;
import com.airbnb.airbnb.DTO.RoomDTOS.AddRoomPriceReqDTO;
import com.airbnb.airbnb.DTO.RoomDTOS.RoomImageReqDTO;
import com.airbnb.airbnb.DTO.InterserviceCommunicationDTOS.ValidateImageResDTO;
import com.airbnb.airbnb.Entities.*;
import com.airbnb.airbnb.Enums.*;
import com.airbnb.airbnb.Events.OutboxService;
import com.airbnb.airbnb.Events.PropertyCacheSyncEvent;
import com.airbnb.airbnb.Exceptions.Exception.*;
import com.airbnb.airbnb.Gateway.AuthServiceGateway;
import com.airbnb.airbnb.Gateway.IBookingGateway;
import com.airbnb.airbnb.Gateway.IBookingServiceGateway;
import com.airbnb.airbnb.Gateway.IImageGateway;
import com.airbnb.airbnb.Gateway.IImageServiceGateway;
import com.airbnb.airbnb.Mappers.ElasticSearchMapper;
import com.airbnb.airbnb.Mappers.FeedMapper;
import com.airbnb.airbnb.Mappers.InterserviceMapper;
import com.airbnb.airbnb.Mappers.UserMapper;
import com.airbnb.airbnb.Repository.ReadRepositories.IRedisReadRepository;
import com.airbnb.airbnb.Repository.ReadRepositories.IRedisWriteRepository;
import com.airbnb.airbnb.Repository.WriteRepositories.AmenityRepository;
import com.airbnb.airbnb.Repository.WriteRepositories.OutboxEventRepository;
import com.airbnb.airbnb.Repository.WriteRepositories.ProcessedEventRepository;
import com.airbnb.airbnb.Repository.WriteRepositories.PropertyRepository;
import com.airbnb.airbnb.Repository.WriteRepositories.RegistrationStepStatusRepository;
import com.airbnb.airbnb.Repository.WriteRepositories.RoomRepository;
import com.airbnb.airbnb.Services.Final.AmenityService.AmenityService;
import com.airbnb.airbnb.Services.Final.ElasticSearchService.ElasticSearchService;
import com.airbnb.airbnb.Services.Final.ElasticSearchService.IElasticSearchService;
import com.airbnb.airbnb.Services.Final.ImageCleanupService;
import com.airbnb.airbnb.Services.Final.PropertyService.AddPropertySteps.AddImagesStep;
import com.airbnb.airbnb.Services.Final.PropertyService.AddPropertySteps.CancelRegistration;
import com.airbnb.airbnb.Services.Final.PropertyService.AddPropertySteps.DeleteProperty;
import com.airbnb.airbnb.Services.Final.PropertyService.AddPropertySteps.PropertyCheckStep;
import com.airbnb.airbnb.Services.Final.PropertyService.PropertyReadService;
import com.airbnb.airbnb.Services.Final.RedisService.IRedisService;
import com.airbnb.airbnb.Services.Final.RedisService.RedisService;
import com.airbnb.airbnb.Services.Final.RegistrationStepStatusService.IRegistrationStepStatusService;
import com.airbnb.airbnb.Services.Final.RegistrationStepStatusService.RegistrationStepStatusService;
import com.airbnb.airbnb.Services.Final.RoomService.RoomModifyService;
import com.airbnb.airbnb.Services.Final.RoomService.RoomReadService;
import com.airbnb.airbnb.Services.Final.RoomService.Steps.*;
import com.airbnb.airbnb.Services.Final.VerificationAndActiveStatusService.ActiveStatusService;
import com.airbnb.airbnb.Services.Final.VerificationAndActiveStatusService.IVerificationService;
import com.airbnb.airbnb.Util.PropertyUtil;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.elasticsearch.core.ElasticsearchOperations;
import retrofit2.http.DELETE;
import retrofit2.http.HTTP;
import retrofit2.http.POST;
import retrofit2.http.PATCH;

import java.lang.reflect.Method;
import java.util.*;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class CatalogueServiceFixesTest {

    private final Validator validator = Validation.buildDefaultValidatorFactory().getValidator();

    @Test
    void retrofitUrlsMatchControllerMappings() throws Exception {
        Method deleteRoom = IBookingGateway.class.getMethod("deleteRoomFromAvailability", BookingServiceKafkaEvent.class);
        HTTP deleteHttp = deleteRoom.getAnnotation(HTTP.class);
        assertNotNull(deleteHttp);
        assertEquals("DELETE", deleteHttp.method());
        assertEquals("/api/v1/bookings/internal/availability/rooms/", deleteHttp.path());
        assertTrue(deleteHttp.hasBody());

        Method addRoom = IBookingGateway.class.getMethod("addRoomsForAvailability", BookingServiceKafkaEvent.class);
        assertEquals("/api/v1/bookings/internal/availability/rooms", addRoom.getAnnotation(POST.class).value());

        Method patchStatus = IBookingGateway.class.getMethod("changeAvailabilityStatus", BookingServiceKafkaEvent.class);
        assertEquals("/api/v1/bookings/internal/availability/rooms/status", patchStatus.getAnnotation(PATCH.class).value());

        Method deleteImage = IImageGateway.class.getMethod("deleteImage", String.class);
        assertEquals("/api/v1/images/delete", deleteImage.getAnnotation(DELETE.class).value());

        Method validateImage = IImageGateway.class.getMethod("validateImageAndPublicId",
                com.airbnb.airbnb.DTO.InterserviceCommunicationDTOS.ValidateImageReqDTO.class);
        assertEquals("/api/v1/images/internal/validate", validateImage.getAnnotation(POST.class).value());
    }

    @Test
    void cancelledRegistrationThrowsConflictInsteadOfAllStepsCompleted() {
        RegistrationStepStatusRepository repo = mock(RegistrationStepStatusRepository.class);
        RegistrationStepStatusService service = new RegistrationStepStatusService(repo);
        UUID regId = UUID.randomUUID();
        RegistrationStepStatusEntity cancelled = RegistrationStepStatusEntity.builder()
                .registrationId(regId)
                .registrationType(RegistrationTypeEnums.PROPERTY)
                .registrationStep(RegistrationStepEnums.TYPE)
                .registrationStepStatusEnum(RegistrationStepStatusEnums.CANCELLED)
                .build();
        when(repo.findByRegistrationId(regId)).thenReturn(List.of(cancelled));

        assertThrows(ConflictException.class, () -> service.getNextRegistrationStep(regId));
    }

    @Test
    void pendingStepsAreSelectedDeterministicallyByConfigOrder() {
        RegistrationStepStatusRepository repo = mock(RegistrationStepStatusRepository.class);
        RegistrationStepStatusService service = new RegistrationStepStatusService(repo);
        UUID regId = UUID.randomUUID();
        RegistrationStepStatusEntity images = RegistrationStepStatusEntity.builder()
                .registrationId(regId)
                .registrationType(RegistrationTypeEnums.PROPERTY)
                .registrationStep(RegistrationStepEnums.IMAGES)
                .registrationStepStatusEnum(RegistrationStepStatusEnums.NOT_STARTED)
                .build();
        RegistrationStepStatusEntity address = RegistrationStepStatusEntity.builder()
                .registrationId(regId)
                .registrationType(RegistrationTypeEnums.PROPERTY)
                .registrationStep(RegistrationStepEnums.ADDRESS)
                .registrationStepStatusEnum(RegistrationStepStatusEnums.NOT_STARTED)
                .build();
        when(repo.findByRegistrationId(regId)).thenReturn(List.of(images, address));

        assertEquals(RegistrationStepEnums.ADDRESS, service.getNextRegistrationStep(regId));
    }

    @Test
    void propertyCheckStepRejectsCancelledAndInProgress() {
        RegistrationStepStatusRepository repo = mock(RegistrationStepStatusRepository.class);
        PropertyCheckStep step = new PropertyCheckStep(repo);
        UUID propertyId = UUID.randomUUID();
        UUID hostId = UUID.randomUUID();

        HashMap<String, Object> ctx = new HashMap<>();
        ctx.put("currStepName", RegistrationStepEnums.TYPE);
        ctx.put("propertyId", propertyId);
        ctx.put("hostId", hostId);

        when(repo.findForUpdateByRegistrationTypeAndRegistrationIdAndRegistrationStepAndClassifierId(
                RegistrationTypeEnums.PROPERTY, propertyId, RegistrationStepEnums.TYPE, hostId))
                .thenReturn(Optional.of(RegistrationStepStatusEntity.builder()
                        .registrationStepStatusEnum(RegistrationStepStatusEnums.IN_PROGRESS)
                        .build()));
        assertThrows(ConflictException.class, () -> step.execute(ctx));

        when(repo.findForUpdateByRegistrationTypeAndRegistrationIdAndRegistrationStepAndClassifierId(
                RegistrationTypeEnums.PROPERTY, propertyId, RegistrationStepEnums.TYPE, hostId))
                .thenReturn(Optional.of(RegistrationStepStatusEntity.builder()
                        .registrationStepStatusEnum(RegistrationStepStatusEnums.CANCELLED)
                        .build()));
        assertThrows(ConflictException.class, () -> step.execute(ctx));
    }

    @Test
    void addNewRoomStepRejectsDuplicateRoomTypeWithConflict() {
        RoomRepository roomRepo = mock(RoomRepository.class);
        PropertyRepository propRepo = mock(PropertyRepository.class);
        AddNewRoomStep step = new AddNewRoomStep(roomRepo, propRepo);

        UUID propertyId = UUID.randomUUID();
        UUID hostId = UUID.randomUUID();
        PropertyEntity prop = PropertyEntity.builder().id(propertyId).hostId(hostId).build();
        when(propRepo.findById(propertyId)).thenReturn(Optional.of(prop));
        when(roomRepo.findByRoomTypeAndPropertyId(RoomTypeEnums.LUXURY, propertyId))
                .thenReturn(Optional.of(RoomEntity.builder().id(UUID.randomUUID()).build()));

        HashMap<String, Object> ctx = new HashMap<>();
        ctx.put("propertyId", propertyId);
        ctx.put("hostId", hostId);
        ctx.put("roomType", RoomTypeEnums.LUXURY);

        assertThrows(ConflictException.class, () -> step.execute(ctx));
    }

    @Test
    void modifyingPropertyImagesDeletesOnlyRemovedPublicIds() {
        PropertyRepository propRepo = mock(PropertyRepository.class);
        OutboxService outbox = mock(OutboxService.class);
        IImageServiceGateway imageGateway = mock(IImageServiceGateway.class);
        ImageCleanupService cleanupService = new ImageCleanupService(propRepo, mock(RoomRepository.class));
        AddImagesStep step = new AddImagesStep(propRepo, outbox, imageGateway, cleanupService);

        UUID propertyId = UUID.randomUUID();
        UUID hostId = UUID.randomUUID();
        PropertyEntity prop = PropertyEntity.builder()
                .id(propertyId)
                .hostId(hostId)
                .thumbnailImagePublicId("thumb-old")
                .licenceImagePublicId("lic-keep")
                .propertyImagesURL(new ArrayList<>(List.of(
                        PropertyImageEntity.builder().publicId("img-A").propertyImageUrl("url-A").build(),
                        PropertyImageEntity.builder().publicId("img-B").propertyImageUrl("url-B").build(),
                        PropertyImageEntity.builder().publicId("img-C").propertyImageUrl("url-C").build()
                )))
                .build();

        when(propRepo.findById(propertyId)).thenReturn(Optional.of(prop));
        when(imageGateway.validateImageAndPublicId(anyString(), anyString(), eq(propertyId.toString()), eq("PROPERTY")))
                .thenReturn(ValidateImageResDTO.builder().isExist(true).message("ok").build());

        HashMap<String, Object> ctx = new HashMap<>();
        ctx.put("propertyId", propertyId);
        ctx.put("hostId", hostId);
        ctx.put("thumbnailImageURL", "thumb-new-url");
        ctx.put("thumbnailImagePublicId", "thumb-new");
        ctx.put("licenceImageURL", "lic-keep-url");
        ctx.put("licenceImagePublicId", "lic-keep");
        ctx.put("propertyImagesURL", List.of(
                PropertyImageReqDTO.builder().publicId("img-A").imageUrl("url-A").build(),
                PropertyImageReqDTO.builder().publicId("img-B").imageUrl("url-B").build(),
                PropertyImageReqDTO.builder().publicId("img-D").imageUrl("url-D").build()
        ));

        step.execute(ctx);

        verify(outbox).enqueueImageDeletion("img-C");
        verify(outbox).enqueueImageDeletion("thumb-old");
        verify(outbox, never()).enqueueImageDeletion("img-A");
        verify(outbox, never()).enqueueImageDeletion("img-B");
        verify(outbox, never()).enqueueImageDeletion("lic-keep");
        prop.getPropertyImagesURL().forEach(img -> assertSame(prop, img.getProperty()));
    }

    @Test
    void deletePropertyEnqueuesRoomImagesAndPublishesCacheDelete() {
        PropertyRepository propRepo = mock(PropertyRepository.class);
        IRegistrationStepStatusService regService = mock(IRegistrationStepStatusService.class);
        OutboxService outbox = mock(OutboxService.class);
        ImageCleanupService cleanupService = new ImageCleanupService(propRepo, mock(RoomRepository.class));
        DeleteProperty step = new DeleteProperty(propRepo, regService, outbox, cleanupService);

        UUID propertyId = UUID.randomUUID();
        UUID hostId = UUID.randomUUID();
        RoomEntity room = RoomEntity.builder()
                .id(UUID.randomUUID())
                .roomThumbnailImagePublicId("room-thumb")
                .roomImagesURL(List.of(RoomImageEntity.builder().publicId("room-img-1").build()))
                .build();
        PropertyEntity prop = PropertyEntity.builder()
                .id(propertyId)
                .hostId(hostId)
                .thumbnailImagePublicId("prop-thumb")
                .licenceImagePublicId("prop-lic")
                .propertyImagesURL(List.of(PropertyImageEntity.builder().publicId("prop-img-1").build()))
                .rooms(List.of(room))
                .build();

        when(propRepo.findById(propertyId)).thenReturn(Optional.of(prop));
        when(regService.getRegistrationStatusEnums(propertyId)).thenReturn(RegistrationStatusEnums.COMPLETED);

        HashMap<String, Object> ctx = new HashMap<>();
        ctx.put("propertyId", propertyId);
        ctx.put("hostId", hostId);

        assertTrue(step.execute(ctx));

        verify(outbox).enqueueImageDeletion("prop-thumb");
        verify(outbox).enqueueImageDeletion("prop-lic");
        verify(outbox).enqueueImageDeletion("prop-img-1");
        verify(outbox).enqueueImageDeletion("room-thumb");
        verify(outbox).enqueueImageDeletion("room-img-1");
        verify(outbox).enqueueBookingEvent(eq(AddPropertyKafkaConfig.DELETE_ROOM_FROM_AVAILABILITY_TOPIC), any());
        verify(outbox).enqueueDurableCacheAndSearchSync(eq(propertyId), eq(true), any());
    }

    @Test
    void inactivePropertyCannotBeCachedByDelayedEvent() {
        IRedisReadRepository readRepo = mock(IRedisReadRepository.class);
        IRedisWriteRepository writeRepo = mock(IRedisWriteRepository.class);
        PropertyRepository propRepo = mock(PropertyRepository.class);
        RedisService service = new RedisService(readRepo, writeRepo, propRepo,
                new com.airbnb.airbnb.Mappers.RedisMapper(), new FeedMapper());

        UUID propId = UUID.randomUUID();
        PropertyEntity inactive = PropertyEntity.builder()
                .id(propId)
                .propertyStatus(ActiveStatusEnums.INACTIVE)
                .propertyVerificationStatus(VerificationStatusEnums.VERIFIED)
                .build();
        when(propRepo.findById(propId)).thenReturn(Optional.of(inactive));

        service.writeByPropertyId(propId);

        verify(writeRepo).deletePropertyById(propId);
        verify(writeRepo, never()).writePropertyDetailedDTO(any());
    }

    @Test
    void feedRegeneratesOnCacheMissAndSkipsPropertiesWithoutEligibleRooms() {
        IRedisReadRepository readRepo = mock(IRedisReadRepository.class);
        IRedisWriteRepository writeRepo = mock(IRedisWriteRepository.class);
        PropertyRepository propRepo = mock(PropertyRepository.class);
        RedisService service = new RedisService(readRepo, writeRepo, propRepo,
                new com.airbnb.airbnb.Mappers.RedisMapper(), new FeedMapper());

        PropertyEntity noEligibleRoom = PropertyEntity.builder()
                .id(UUID.randomUUID())
                .propertyName("No Rooms")
                .propertyStatus(ActiveStatusEnums.ACTIVE)
                .propertyVerificationStatus(VerificationStatusEnums.VERIFIED)
                .rooms(List.of())
                .build();
        PropertyEntity eligible = PropertyEntity.builder()
                .id(UUID.randomUUID())
                .propertyName("Grand Hotel")
                .propertyStatus(ActiveStatusEnums.ACTIVE)
                .propertyVerificationStatus(VerificationStatusEnums.VERIFIED)
                .rooms(List.of(RoomEntity.builder()
                        .pricePerNight(2500.0)
                        .activeStatusEnums(ActiveStatusEnums.ACTIVE)
                        .roomVerificationStatus(VerificationStatusEnums.VERIFIED)
                        .build()))
                .build();
        when(readRepo.getFeed()).thenReturn(null);
        when(propRepo.findTopRatedVerifiedActiveProperties(PageRequest.of(0, 20)))
                .thenReturn(List.of(noEligibleRoom, eligible));

        List<RedisFeedDTO> feed = service.getFeed();
        assertEquals(1, feed.size());
        assertEquals("Grand Hotel", feed.get(0).getPropertyName());
        assertEquals(2500.0, feed.get(0).getPricePerNight());
        verify(writeRepo).saveFeedIfGenerationMatches(eq(feed), anyLong());
    }

    @Test
    void propertiesWithoutEligibleRoomsHaveNoZeroPriceInMappers() {
        PropertyEntity prop = PropertyEntity.builder()
                .id(UUID.randomUUID())
                .propertyStatus(ActiveStatusEnums.ACTIVE)
                .propertyVerificationStatus(VerificationStatusEnums.VERIFIED)
                .rooms(List.of(RoomEntity.builder()
                        .pricePerNight(1000.0)
                        .activeStatusEnums(ActiveStatusEnums.INACTIVE)
                        .roomVerificationStatus(VerificationStatusEnums.VERIFIED)
                        .build()))
                .build();

        assertNull(new FeedMapper().toRedisFeedDTO(prop));
        assertNull(new ElasticSearchMapper().toElasticSearchDocument(prop));
        assertNull(new UserMapper().toUserPropertyDTO(prop));
    }

    @Test
    void amenityDeletionPublishesSyncEventForPropertyAndRoomAmenities() {
        AmenityRepository amenityRepo = mock(AmenityRepository.class);
        PropertyRepository propRepo = mock(PropertyRepository.class);
        OutboxService outbox = mock(OutboxService.class);
        AmenityService service = new AmenityService(amenityRepo, propRepo, outbox);

        UUID amenityId = UUID.randomUUID();
        UUID prop1Id = UUID.randomUUID();
        UUID prop2Id = UUID.randomUUID();
        PropertyEntity prop1 = PropertyEntity.builder().id(prop1Id).dataVersion(1L).build();
        PropertyEntity prop2 = PropertyEntity.builder().id(prop2Id).dataVersion(2L).build();
        AmenityEntity amenity = AmenityEntity.builder()
                .id(amenityId)
                .propertyAmenities(List.of(PropertyAmenitiesEntity.builder().property(prop1).build()))
                .roomAmenities(List.of(RoomAmenitiesEntity.builder()
                        .room(RoomEntity.builder().property(prop2).build()).build()))
                .build();
        when(amenityRepo.findById(amenityId)).thenReturn(Optional.of(amenity));
        when(propRepo.findByIdForUpdate(prop1Id)).thenReturn(Optional.of(prop1));
        when(propRepo.findByIdForUpdate(prop2Id)).thenReturn(Optional.of(prop2));

        service.deleteAmenity(amenityId);

        verify(amenityRepo).delete(amenity);
        verify(outbox).enqueueDurableCacheAndSearchSync(prop1Id, true, 2L);
        verify(outbox).enqueueDurableCacheAndSearchSync(prop2Id, true, 3L);
    }

    @Test
    void kafkaConsumerPropagatesFailuresAndProtectsReferencedImages() {
        IRedisService redisService = mock(IRedisService.class);
        IBookingServiceGateway bookingGateway = mock(IBookingServiceGateway.class);
        IImageServiceGateway imageGateway = mock(IImageServiceGateway.class);
        ImageCleanupService cleanupService = mock(ImageCleanupService.class);
        IElasticSearchService esService = mock(IElasticSearchService.class);
        ProcessedEventRepository processedRepo = mock(ProcessedEventRepository.class);
        RoomModifyService roomModifyService = mock(RoomModifyService.class);
        KafkaConsumer consumer = new KafkaConsumer(redisService, new ObjectMapper(), bookingGateway,
                imageGateway, cleanupService, esService, processedRepo, roomModifyService);

        when(cleanupService.isPublicIdStillReferenced("kept-img")).thenReturn(true);
        consumer.deleteImagesConsumeEvent("kept-img");
        verify(imageGateway, never()).deleteImageByPublicId("kept-img");

        when(cleanupService.isPublicIdStillReferenced("unused-img")).thenReturn(false);
        doThrow(new DownstreamServiceException("down")).when(imageGateway).deleteImageByPublicId("unused-img");
        assertThrows(DownstreamServiceException.class, () -> consumer.deleteImagesConsumeEvent("unused-img"));

        assertThrows(NonRetryableEventException.class, () -> consumer.deleteFromAvailabilityConsumeEvent("{bad-json"));

        // Duplicate x-event-id is skipped idempotently
        UUID dupEventId = UUID.randomUUID();
        when(processedRepo.existsById(dupEventId)).thenReturn(true);
        consumer.deleteImagesConsumeEvent("unused-img", dupEventId.toString());
        verify(imageGateway, times(1)).deleteImageByPublicId("unused-img");

        // Rejected stock reduction calls revertRejectedStockChange ONLY for STOCK_CONFLICT: (B05)
        UUID roomId = UUID.randomUUID();
        String payload = "{\"roomId\":\"" + roomId + "\",\"noOfRooms\":4,\"roomVersion\":2}";
        doThrow(new ConflictException("STOCK_CONFLICT: below reserved")).when(bookingGateway).changeAvailabilityStatus(any());
        consumer.changeAvailabilityStatusConsumeEvent(payload, UUID.randomUUID().toString());
        verify(roomModifyService).revertRejectedStockChange(eq(roomId), eq(2L), contains("STOCK_CONFLICT:"));

        // Unrelated 409 conflict must NOT revert stock (B05)
        doThrow(new ConflictException("unrelated lock conflict")).when(bookingGateway).changeAvailabilityStatus(any());
        assertThrows(ConflictException.class, () -> consumer.changeAvailabilityStatusConsumeEvent(payload, UUID.randomUUID().toString()));
        verify(roomModifyService, times(1)).revertRejectedStockChange(any(), any(), any());

        // invalidateRedis forwards x-aggregate-version header (C06)
        UUID propId = UUID.randomUUID();
        consumer.invalidateRedisConsumeEvent(propId + ":true", UUID.randomUUID().toString(), "9");
        verify(redisService).deletePropertyById(propId, 9L);
    }

    @Test
    void activeStatusServiceDeactivatesRoomsAndPublishesAfterCommitEvents() {
        PropertyRepository propRepo = mock(PropertyRepository.class);
        RoomRepository roomRepo = mock(RoomRepository.class);
        OutboxService outbox = mock(OutboxService.class);
        ActiveStatusService service = new ActiveStatusService(propRepo, roomRepo, outbox);

        UUID propId = UUID.randomUUID();
        UUID hostId = UUID.randomUUID();
        RoomEntity activeRoom = RoomEntity.builder()
                .id(UUID.randomUUID())
                .activeStatusEnums(ActiveStatusEnums.ACTIVE)
                .roomVerificationStatus(VerificationStatusEnums.VERIFIED)
                .noOfRooms(5)
                .build();
        PropertyEntity prop = PropertyEntity.builder()
                .id(propId)
                .hostId(hostId)
                .propertyStatus(ActiveStatusEnums.ACTIVE)
                .propertyVerificationStatus(VerificationStatusEnums.VERIFIED)
                .rooms(List.of(activeRoom))
                .build();
        when(propRepo.findByIdForUpdate(propId)).thenReturn(Optional.of(prop));

        service.updatePropertyStatus(hostId, propId, ActiveStatusEnums.INACTIVE);

        verify(roomRepo).updateRoomStatusToInactiveByPropertyId(propId);
        verify(outbox).enqueueBookingEvent(eq(AddPropertyKafkaConfig.CHANGE_AVAILABILITY_STATUS_FROM_AVAILABILITY_TOPIC), any());
        verify(outbox).enqueueDurableCacheAndSearchSync(eq(propId), eq(true), any());

        // Activating unverified property throws InvalidException instead of HTTP 200 string
        prop.setPropertyVerificationStatus(VerificationStatusEnums.PENDING);
        assertThrows(InvalidException.class, () -> service.updatePropertyStatus(hostId, propId, ActiveStatusEnums.ACTIVE));
    }

    @Test
    void roomStockUpdateEnqueuesInventoryEventAndFeedRefreshOnPriceUpdate() {
        RoomRepository roomRepo = mock(RoomRepository.class);
        PropertyRepository propRepo = mock(PropertyRepository.class);
        OutboxService outbox = mock(OutboxService.class);
        IRoomSteps basicStep = mock(IRoomSteps.class);
        IRoomSteps priceStep = mock(IRoomSteps.class);

        HashMap<RoomStepsEnums, IRoomSteps> steps = new HashMap<>();
        steps.put(RoomStepsEnums.ADD_ROOM_BASIC_DETAILS, basicStep);
        steps.put(RoomStepsEnums.ADD_ROOM_PRICES, priceStep);

        RoomModifyService service = new RoomModifyService(steps, mock(IVerificationService.class), roomRepo, propRepo, outbox);

        UUID roomId = UUID.randomUUID();
        UUID propId = UUID.randomUUID();
        UUID hostId = UUID.randomUUID();
        PropertyEntity prop = PropertyEntity.builder().id(propId).hostId(hostId).build();
        RoomEntity before = RoomEntity.builder().id(roomId).property(prop).noOfRooms(10)
                .confirmedStock(10).roomVersion(0L)
                .activeStatusEnums(ActiveStatusEnums.ACTIVE).roomVerificationStatus(VerificationStatusEnums.VERIFIED).build();
        when(roomRepo.findByIdForUpdate(roomId)).thenReturn(Optional.of(before));
        when(roomRepo.findById(roomId)).thenReturn(Optional.of(before));
        when(propRepo.findByIdForUpdate(propId)).thenReturn(Optional.of(prop));
        doAnswer(inv -> {
            HashMap<String, Object> ctx = inv.getArgument(0);
            before.setNoOfRooms((Integer) ctx.get("noOfRooms"));
            return "ok";
        }).when(basicStep).execute(any());

        // 10 -> 5 -> 4 before replies: confirmedStock MUST stay 10! (B05)
        service.modifyRoomBasicDetails(hostId, roomId, AddRoomBasicDetailsReqDTO.builder()
                .roomDescription("Edit1").noOfRooms(5).noOfBedrooms(2).noOfBathrooms(2).build());
        assertEquals(10, before.getConfirmedStock());
        assertEquals(5, before.getRequestedStock());
        assertEquals(1L, before.getPendingStockVersion());

        service.modifyRoomBasicDetails(hostId, roomId, AddRoomBasicDetailsReqDTO.builder()
                .roomDescription("Edit2").noOfRooms(4).noOfBedrooms(2).noOfBathrooms(2).build());
        assertEquals(10, before.getConfirmedStock());
        assertEquals(4, before.getRequestedStock());
        assertEquals(2L, before.getPendingStockVersion());

        // Stale rejection for v1 (5) is ignored; rejection for v2 (4) restores 10 (NEVER 5!) (B05)
        service.revertRejectedStockChange(roomId, 1L, "STOCK_CONFLICT: stale");
        assertEquals(4, before.getNoOfRooms());
        service.revertRejectedStockChange(roomId, 2L, "STOCK_CONFLICT: sold out");
        assertEquals(10, before.getNoOfRooms());
        assertEquals("REJECTED", before.getStockSyncStatus());

        service.modifyRoomPrices(hostId, roomId, AddRoomPriceReqDTO.builder().pricePerNight(3000.0).build());
        verify(outbox, atLeastOnce()).enqueueDurableCacheAndSearchSync(eq(propId), eq(true), any());
    }

    @Test
    void negativePaginationIsRejected() {
        ElasticSearchService service = new ElasticSearchService(
                mock(com.airbnb.airbnb.Repository.ElasticSearchRepository.class),
                mock(PropertyRepository.class),
                new ElasticSearchMapper(),
                mock(ElasticsearchOperations.class));

        com.airbnb.airbnb.DTO.SearchPropertyDTO dto = com.airbnb.airbnb.DTO.SearchPropertyDTO.builder()
                .pageNumber(-1)
                .build();
        assertThrows(IllegalArgumentException.class, () -> service.searchProperty(dto));
    }

    @Test
    void dtoValidationRejectsInvalidCoordinatesBlankPublicIdsAndAllowsZeroChildren() {
        AddAddressReqDTO badAddress = AddAddressReqDTO.builder()
                .address("123 Main St")
                .landmark("Near Park")
                .state("Delhi")
                .city("   ")
                .pinCode("110001")
                .latitude(95.0)
                .longitude(200.0)
                .build();
        assertFalse(validator.validate(badAddress).isEmpty());

        AddRoomAccommodationDetailsReqDTO zeroKids = AddRoomAccommodationDetailsReqDTO.builder()
                .maxAdults(2).maxChildren(0).maxInfants(0).build();
        assertTrue(validator.validate(zeroKids).isEmpty());

        AddRoomImagesReqDTO badRoomImages = AddRoomImagesReqDTO.builder()
                .roomImagesURL(List.of(
                        RoomImageReqDTO.builder().imageUrl("u1").publicId(" ").build(),
                        RoomImageReqDTO.builder().imageUrl("u2").publicId("p2").build(),
                        RoomImageReqDTO.builder().imageUrl("u3").publicId("p3").build()
                ))
                .roomThumbnailImageURL("t")
                .roomThumbnailImagePublicId("")
                .build();
        assertFalse(validator.validate(badRoomImages).isEmpty());

        AddPropertyImagesReqDTO badPropImages = AddPropertyImagesReqDTO.builder()
                .propertyImageReqDTOS(List.of(
                        PropertyImageReqDTO.builder().imageUrl("u1").publicId("p1").build(),
                        PropertyImageReqDTO.builder().imageUrl("u2").publicId("p2").build(),
                        PropertyImageReqDTO.builder().imageUrl("u3").publicId("p3").build()
                ))
                .thumbnailImageURL("t")
                .thumbnailImagePublicId("")
                .LicenceImageURL("l")
                .LicenceImagePublicId("")
                .build();
        assertFalse(validator.validate(badPropImages).isEmpty());

        AddAmenitiesReqDTO nullAmenity = AddAmenitiesReqDTO.builder()
                .amenityIds(Arrays.asList(UUID.randomUUID(), null, UUID.randomUUID()))
                .build();
        assertFalse(validator.validate(nullAmenity).isEmpty());

        PropertyUtil util = new PropertyUtil();
        UUID dupId = UUID.randomUUID();
        assertThrows(InvalidException.class, () -> util.checkAmenity(
                List.of(),
                List.of(dupId, dupId, UUID.randomUUID()),
                AmenityTypeEnums.ROOM_AMENITY));
    }

    @Test
    void propertyReadServiceResolvesRealHostDisplayNameAndRejectsStaleCacheWrite() {
        PropertyRepository propRepo = mock(PropertyRepository.class);
        IRedisService redisService = mock(IRedisService.class);
        AuthServiceGateway authGateway = mock(AuthServiceGateway.class);
        PropertyReadService service = new PropertyReadService(propRepo, redisService,
                new com.airbnb.airbnb.Mappers.HostMapper(),
                mock(ElasticSearchService.class),
                new UserMapper(),
                mock(IRegistrationStepStatusService.class),
                mock(com.airbnb.airbnb.Producers.KafkaProducer.class),
                new InterserviceMapper(),
                authGateway);

        UUID propId = UUID.randomUUID();
        UUID hostId = UUID.randomUUID();
        PropertyEntity prop = PropertyEntity.builder()
                .id(propId)
                .hostId(hostId)
                .propertyStatus(ActiveStatusEnums.ACTIVE)
                .propertyVerificationStatus(VerificationStatusEnums.VERIFIED)
                .propertyAmenities(List.of())
                .propertyImagesURL(List.of())
                .rooms(List.of(RoomEntity.builder()
                        .id(UUID.randomUUID())
                        .activeStatusEnums(ActiveStatusEnums.ACTIVE)
                        .roomVerificationStatus(VerificationStatusEnums.VERIFIED)
                        .pricePerNight(1200.0)
                        .roomAmenities(List.of())
                        .roomImagesURL(List.of())
                        .build()))
                .build();
        when(redisService.getPropertyById(propId)).thenReturn(null);
        when(propRepo.findById(propId)).thenReturn(Optional.of(prop));
        when(authGateway.getHostDisplayName(hostId)).thenReturn("Aarav Sharma");

        var res = service.getPropertyByIdForUser(propId);
        assertEquals("Aarav Sharma", res.getHostName());

        // Stale cache write (older version) must not overwrite newer version
        IRedisReadRepository readRepo = mock(IRedisReadRepository.class);
        IRedisWriteRepository writeRepo = mock(IRedisWriteRepository.class);
        RedisService rs = new RedisService(readRepo, writeRepo, propRepo,
                new com.airbnb.airbnb.Mappers.RedisMapper(), new FeedMapper());
        prop.setDataVersion(1L);
        prop.setRooms(List.of(RoomEntity.builder()
                .activeStatusEnums(ActiveStatusEnums.ACTIVE)
                .roomVerificationStatus(VerificationStatusEnums.VERIFIED)
                .pricePerNight(1200.0)
                .roomAmenities(List.of())
                .roomImagesURL(List.of())
                .build()));
        when(readRepo.findPropertyById(propId)).thenReturn(
                com.airbnb.airbnb.DTO.RedisDTOS.RedisPropertyDetailedDTO.builder()
                        .propertyId(propId)
                        .dataVersion(5L)
                        .build());

        rs.writeByPropertyId(propId);
        verify(writeRepo, never()).writePropertyDetailedDTO(any());
    }

    @Test
    void outboxAtomicClaimPreventsDuplicateDispatch() {
        OutboxEventRepository repo = mock(OutboxEventRepository.class);
        com.airbnb.airbnb.Events.OutboxTransactionService txService =
                new com.airbnb.airbnb.Events.OutboxTransactionService(repo);
        UUID eventId = UUID.randomUUID();
        when(repo.claimEvent(eq(eventId), anyString(), any(UUID.class), any(), any())).thenReturn(0);
        assertTrue(txService.claimForProcessing(eventId, "worker-1",
                java.time.Instant.now(), java.time.Instant.now().minusSeconds(60)).isEmpty());
        // Stale claim token callback must be ignored without overwriting
        when(repo.markPublishedIfClaimMatches(eq(eventId), any(UUID.class), any())).thenReturn(0);
        assertFalse(txService.markPublished(eventId, UUID.randomUUID()));
    }

    @Test
    void roomReadRejectsRoomUnderInactiveParentAndMixedRegStatusFavorsCancelled() {
        RoomRepository roomRepo = mock(RoomRepository.class);
        RoomReadService roomReadService = new RoomReadService(roomRepo, new UserMapper(), new com.airbnb.airbnb.Mappers.HostMapper());
        UUID roomId = UUID.randomUUID();
        RoomEntity room = RoomEntity.builder()
                .id(roomId)
                .property(PropertyEntity.builder()
                        .propertyStatus(ActiveStatusEnums.INACTIVE)
                        .propertyVerificationStatus(VerificationStatusEnums.VERIFIED)
                        .build())
                .activeStatusEnums(ActiveStatusEnums.ACTIVE)
                .roomVerificationStatus(VerificationStatusEnums.VERIFIED)
                .pricePerNight(2000.0)
                .build();
        when(roomRepo.findById(roomId)).thenReturn(Optional.of(room));
        assertThrows(InvalidException.class, () -> roomReadService.getRoomDetailsByIdUserDTO(roomId));

        RegistrationStepStatusRepository stepRepo = mock(RegistrationStepStatusRepository.class);
        RegistrationStepStatusService regService = new RegistrationStepStatusService(stepRepo);
        UUID regId = UUID.randomUUID();
        when(stepRepo.findByRegistrationIdIn(any())).thenReturn(List.of(
                RegistrationStepStatusEntity.builder().registrationId(regId)
                        .registrationStepStatusEnum(RegistrationStepStatusEnums.IN_PROGRESS).build(),
                RegistrationStepStatusEntity.builder().registrationId(regId)
                        .registrationStepStatusEnum(RegistrationStepStatusEnums.CANCELLED).build()));
        assertEquals(RegistrationStatusEnums.CANCELLED, regService.getRegistrationStatusesByIds(List.of(regId)).get(regId));
    }

    @Test
    void internalPropertyLookupThrowsNotFoundWhenMissing() {
        PropertyRepository propRepo = mock(PropertyRepository.class);
        PropertyReadService service = new PropertyReadService(propRepo, mock(IRedisService.class),
                new com.airbnb.airbnb.Mappers.HostMapper(), mock(ElasticSearchService.class),
                new UserMapper(), mock(IRegistrationStepStatusService.class),
                mock(com.airbnb.airbnb.Producers.KafkaProducer.class),
                new InterserviceMapper(), mock(AuthServiceGateway.class));
        UUID missing = UUID.randomUUID();
        when(propRepo.findById(missing)).thenReturn(Optional.empty());
        assertThrows(NotFoundException.class, () -> service.getPropertyByIdForInterserviceCommunication(missing));
    }

    @Test
    void mixedPriceDetailMappersExcludeZeroPriceRoomsAndTruncatedRegIsNotComplete() {
        RoomEntity validRoom = RoomEntity.builder().id(UUID.randomUUID())
                .activeStatusEnums(ActiveStatusEnums.ACTIVE).roomVerificationStatus(VerificationStatusEnums.VERIFIED)
                .pricePerNight(2000.0).roomAmenities(List.of()).roomImagesURL(List.of()).build();
        RoomEntity zeroRoom = RoomEntity.builder().id(UUID.randomUUID())
                .activeStatusEnums(ActiveStatusEnums.ACTIVE).roomVerificationStatus(VerificationStatusEnums.VERIFIED)
                .pricePerNight(0.0).roomAmenities(List.of()).roomImagesURL(List.of()).build();
        PropertyEntity prop = PropertyEntity.builder().id(UUID.randomUUID())
                .propertyStatus(ActiveStatusEnums.ACTIVE).propertyVerificationStatus(VerificationStatusEnums.VERIFIED)
                .propertyAmenities(List.of()).propertyImagesURL(List.of())
                .rooms(List.of(validRoom, zeroRoom)).build();

        // C07: zero-price sibling excluded on BOTH RedisMapper and UserMapper detail paths
        var redisDto = new com.airbnb.airbnb.Mappers.RedisMapper().toRedisPropertyDetailedDTO(prop);
        assertEquals(1, redisDto.getRooms().size());
        assertEquals(1, new UserMapper().toUserDetailedPropertyDTO(prop, "Host").getRooms().size());
        assertEquals(1, new UserMapper().toUserDetailedPropertyDTO(redisDto, "Host").getRooms().size());

        // C09: truncated registration missing terminal step IMAGES must NOT be COMPLETED
        RegistrationStepStatusRepository stepRepo = mock(RegistrationStepStatusRepository.class);
        RegistrationStepStatusService regService = new RegistrationStepStatusService(stepRepo);
        UUID regId = UUID.randomUUID();
        when(stepRepo.findByRegistrationId(regId)).thenReturn(List.of(
                RegistrationStepStatusEntity.builder().registrationId(regId)
                        .registrationType(RegistrationTypeEnums.PROPERTY)
                        .registrationStep(RegistrationStepEnums.TYPE)
                        .registrationStepStatusEnum(RegistrationStepStatusEnums.COMPLETED).build()));
        assertEquals(RegistrationStatusEnums.NOT_COMPLETED, regService.getRegistrationStatusEnums(regId));
        assertThrows(ConflictException.class, () -> regService.getNextRegistrationStep(regId));
    }

    @Test
    void fullyCompletedPropertyAndRoomRegistrationsUsingPersistedStepsOnlyReturnCompleted() {
        RegistrationStepStatusRepository stepRepo = mock(RegistrationStepStatusRepository.class);
        RegistrationStepStatusService regService = new RegistrationStepStatusService(stepRepo);

        UUID propRegId = UUID.randomUUID();
        List<RegistrationStepStatusEntity> propSteps = List.of(
                RegistrationStepEnums.TYPE,
                RegistrationStepEnums.BASIC_DETAILS,
                RegistrationStepEnums.ADDRESS,
                RegistrationStepEnums.AMENITIES,
                RegistrationStepEnums.IMAGES
        ).stream().<RegistrationStepStatusEntity>map(step -> RegistrationStepStatusEntity.builder()
                .registrationId(propRegId)
                .registrationType(RegistrationTypeEnums.PROPERTY)
                .registrationStep(step)
                .registrationStepStatusEnum(RegistrationStepStatusEnums.COMPLETED)
                .build()).toList();
        when(stepRepo.findByRegistrationId(propRegId)).thenReturn(propSteps);

        assertEquals(RegistrationStatusEnums.COMPLETED, regService.getRegistrationStatusEnums(propRegId));
        assertEquals(RegistrationStepEnums.ALL_STEPS_COMPLETED, regService.getNextRegistrationStep(propRegId));

        UUID roomRegId = UUID.randomUUID();
        List<RegistrationStepStatusEntity> roomSteps = List.of(
                RegistrationStepEnums.TYPE,
                RegistrationStepEnums.BASIC_DETAILS,
                RegistrationStepEnums.ACCOMMODATION_DETAILS,
                RegistrationStepEnums.AMENITIES,
                RegistrationStepEnums.IMAGES,
                RegistrationStepEnums.PRICE
        ).stream().<RegistrationStepStatusEntity>map(step -> RegistrationStepStatusEntity.builder()
                .registrationId(roomRegId)
                .registrationType(RegistrationTypeEnums.ROOM)
                .registrationStep(step)
                .registrationStepStatusEnum(RegistrationStepStatusEnums.COMPLETED)
                .build()).toList();
        when(stepRepo.findByRegistrationId(roomRegId)).thenReturn(roomSteps);

        assertEquals(RegistrationStatusEnums.COMPLETED, regService.getRegistrationStatusEnums(roomRegId));
        assertEquals(RegistrationStepEnums.ALL_STEPS_COMPLETED, regService.getNextRegistrationStep(roomRegId));

        // Batch lookup agrees for both completed registrations
        List<RegistrationStepStatusEntity> combined = new ArrayList<>();
        combined.addAll(propSteps);
        combined.addAll(roomSteps);
        when(stepRepo.findByRegistrationIdIn(List.of(propRegId, roomRegId))).thenReturn(combined);
        Map<UUID, RegistrationStatusEnums> batch = regService.getRegistrationStatusesByIds(List.of(propRegId, roomRegId));
        assertEquals(RegistrationStatusEnums.COMPLETED, batch.get(propRegId));
        assertEquals(RegistrationStatusEnums.COMPLETED, batch.get(roomRegId));
    }

    @Test
    void roomRegistrationMissingPriceAndCancelledPropertyRegistrationAreNotCompleted() {
        RegistrationStepStatusRepository stepRepo = mock(RegistrationStepStatusRepository.class);
        RegistrationStepStatusService regService = new RegistrationStepStatusService(stepRepo);

        UUID incompleteRoomId = UUID.randomUUID();
        List<RegistrationStepStatusEntity> missingPrice = List.of(
                RegistrationStepEnums.TYPE,
                RegistrationStepEnums.BASIC_DETAILS,
                RegistrationStepEnums.ACCOMMODATION_DETAILS,
                RegistrationStepEnums.AMENITIES,
                RegistrationStepEnums.IMAGES
        ).stream().<RegistrationStepStatusEntity>map(step -> RegistrationStepStatusEntity.builder()
                .registrationId(incompleteRoomId)
                .registrationType(RegistrationTypeEnums.ROOM)
                .registrationStep(step)
                .registrationStepStatusEnum(RegistrationStepStatusEnums.COMPLETED)
                .build()).toList();
        when(stepRepo.findByRegistrationId(incompleteRoomId)).thenReturn(missingPrice);
        assertEquals(RegistrationStatusEnums.NOT_COMPLETED, regService.getRegistrationStatusEnums(incompleteRoomId));
        assertThrows(ConflictException.class, () -> regService.getNextRegistrationStep(incompleteRoomId));

        UUID cancelledPropId = UUID.randomUUID();
        List<RegistrationStepStatusEntity> cancelledSteps = List.of(
                RegistrationStepStatusEntity.builder()
                        .registrationId(cancelledPropId)
                        .registrationType(RegistrationTypeEnums.PROPERTY)
                        .registrationStep(RegistrationStepEnums.TYPE)
                        .registrationStepStatusEnum(RegistrationStepStatusEnums.COMPLETED)
                        .build(),
                RegistrationStepStatusEntity.builder()
                        .registrationId(cancelledPropId)
                        .registrationType(RegistrationTypeEnums.PROPERTY)
                        .registrationStep(RegistrationStepEnums.BASIC_DETAILS)
                        .registrationStepStatusEnum(RegistrationStepStatusEnums.CANCELLED)
                        .build());
        when(stepRepo.findByRegistrationId(cancelledPropId)).thenReturn(cancelledSteps);
        assertEquals(RegistrationStatusEnums.CANCELLED, regService.getRegistrationStatusEnums(cancelledPropId));
        assertThrows(ConflictException.class, () -> regService.getNextRegistrationStep(cancelledPropId));
    }

    @Test
    void searchPropertyBatchesRedisAndDatabaseLookupsAndPreservesOrder() {
        PropertyRepository propRepo = mock(PropertyRepository.class);
        IRedisService redisService = mock(IRedisService.class);
        ElasticSearchService esService = mock(ElasticSearchService.class);
        PropertyReadService service = new PropertyReadService(propRepo, redisService,
                new com.airbnb.airbnb.Mappers.HostMapper(), esService,
                new UserMapper(), mock(IRegistrationStepStatusService.class),
                mock(com.airbnb.airbnb.Producers.KafkaProducer.class),
                new InterserviceMapper(), mock(AuthServiceGateway.class));

        UUID id1 = UUID.randomUUID();
        UUID id2 = UUID.randomUUID();
        when(esService.searchProperty(any())).thenReturn(List.of(id1, id2));
        when(redisService.getPropertiesByIds(List.of(id1, id2))).thenReturn(Map.of(
                id2, com.airbnb.airbnb.DTO.RedisDTOS.RedisPropertyDetailedDTO.builder()
                        .propertyId(id2).propertyName("Second")
                        .propertyStatus(ActiveStatusEnums.ACTIVE)
                        .propertyVerificationStatus(VerificationStatusEnums.VERIFIED)
                        .rooms(List.of(com.airbnb.airbnb.DTO.RedisDTOS.RedisDetailedRoomDTO.builder()
                                .activeStatusEnums(ActiveStatusEnums.ACTIVE)
                                .roomVerificationStatus(VerificationStatusEnums.VERIFIED)
                                .pricePerNight(1500.0).build()))
                        .build()));
        when(propRepo.findAllById(List.of(id1))).thenReturn(List.of(
                PropertyEntity.builder().id(id1).propertyName("First")
                        .propertyStatus(ActiveStatusEnums.ACTIVE)
                        .propertyVerificationStatus(VerificationStatusEnums.VERIFIED)
                        .rooms(List.of(RoomEntity.builder().activeStatusEnums(ActiveStatusEnums.ACTIVE)
                                .roomVerificationStatus(VerificationStatusEnums.VERIFIED)
                                .pricePerNight(1200.0).build()))
                        .build()));

        var results = service.searchProperty(com.airbnb.airbnb.DTO.SearchPropertyDTO.builder().build());
        assertEquals(2, results.size());
        assertEquals(id1, results.get(0).getPropertyId());
        assertEquals(id2, results.get(1).getPropertyId());
        verify(redisService, times(1)).getPropertiesByIds(anyList());
        verify(propRepo, times(1)).findAllById(anyList());
    }
}
