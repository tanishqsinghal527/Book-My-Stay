# Book-My-Stay — Comprehensive Bug Fix Report

All fixes were applied without changing any existing controller endpoint URLs, database names, local development ports, or credentials. No changes were committed or pushed.

---

## 1. `catalogueService`

| Area | Files | Root Cause | Implemented Solution | Test Result |
|---|---|---|---|---|
| Atomic Outbox Claiming & Separate Tx Bean | `OutboxStatusEnum.java`, `OutboxEventEntity.java`, `OutboxEventRepository.java`, `OutboxTransactionService.java`, `OutboxService.java` | Immediate `AFTER_COMMIT` dispatch and `@Scheduled` poller could publish the same event concurrently; `@Transactional(REQUIRES_NEW)` self-invocation was ignored by Spring AOP | Added `PROCESSING` status, `lockedAt`/`lockedBy`/`publishedAt`/`eventId`/`aggregateId`/`aggregateVersion`, polling indexes (`idx_outbox_status_next_attempt`, `idx_outbox_status_locked_at`, `idx_outbox_published_at`), atomic conditional `claimEvent` JPQL update, timeout recovery, separate `OutboxTransactionService` Spring bean, `retryFailedEvent`, and configurable retention cleanup (`outbox.retention.days`) | Passed (`outboxAtomicClaimPreventsDuplicateDispatch`) |
| Durable Cache & ES Retry AFTER_COMMIT | `PostCommitEventListener.java`, `OutboxService.java`, `AddPropertyKafkaConfig.java`, `KafkaConsumer.java` | Redis invalidation failures were swallowed; `AFTER_COMMIT` ES retry events ran without a guaranteed fresh transaction | Added `enqueueFreshRedisInvalidation` and `enqueueFreshSearchAndCacheSync` calling `OutboxTransactionService.enqueueFresh` (`REQUIRES_NEW`); added `invalidate-redis-topic` listener | Verified via build |
| Kafka Idempotency & Headers | `ProcessedEventEntity.java`, `ProcessedEventRepository.java`, `OutboxService.java`, `KafkaConsumer.java` | Duplicate/replayed Kafka messages could execute side effects multiple times | Added `x-event-id` and `x-aggregate-version` headers to `ProducerRecord`; persisted consumed event IDs in `processed_kafka_events` and skipped duplicates | Passed (`kafkaConsumerPropagatesFailuresAndProtectsReferencedImages`) |
| Stale Cache Write Protection (Versioning) | `PropertyEntity.java`, `RedisPropertyDetailedDTO.java`, `RedisMapper.java`, `RedisService.java` | Delayed cache population events could overwrite newer cached property data | Added `data_version` column on `property` (incremented on `@PreUpdate`) and `dataVersion` in `RedisPropertyDetailedDTO`; `RedisService.writeByPropertyId` skips writes when `incomingVersion < cachedVersion` | Passed (`propertyReadServiceResolvesRealHostDisplayNameAndRejectsStaleCacheWrite`) |
| Cancel vs Complete Registration Locking | `RegistrationStepStatusRepository.java`, `CancelRegistration.java`, `CancelRoomRegistration.java` | Cancellation checked status without locking all registration steps, allowing races with step completion | Added `findForUpdateByRegistrationId` (`PESSIMISTIC_WRITE`) and checked/updated locked steps atomically | Verified via build |
| Real Host Display Name | `IAuthGateway.java`, `AuthServiceGateway.java`, `PropertyReadService.java` | Property responses used placeholder `"hostName"` / `"hostname"` or `null` | Implemented `AuthServiceGateway` calling `GET /api/v1/internal/users/{userId}` on `authService` with `x-internal-service-key`; cached display names in Redis (`REDIS:HOST:NAME:<hostId>`, 6h TTL) to avoid N+1 HTTP calls | Passed (`propertyReadServiceResolvesRealHostDisplayNameAndRejectsStaleCacheWrite`) |
| Previously Hardened & Retained | `AddImagesStep`, `AddRoomImages`, `DeleteProperty`, `DeleteRoom`, `ImageCleanupService`, `FeedMapper`, `ElasticSearchMapper`, `ElasticSearchService`, `UserMapper`, `AmenityService`, `ActiveStatusService`, `RoomModifyService`, `GlobalExceptionHandler`, DTO validations | Retained-image diffing, orphan cleanup, eligibility filtering (positive price), feed regen, ES upsert, room stock sync, deterministic step order, cancelled-state handling, unique constraints, DTO validation, HTTP status codes | Verified and preserved; zero hourly stay fields remain | Passed (`CatalogueServiceFixesTest`) |

---

## 2. `bookingService`

| Area | Files | Root Cause | Implemented Solution | Test Result |
|---|---|---|---|---|
| Quantity-Based Reserve/Release & Primitive Comparisons | `AvailabilityRepo.java`, `CheckAvailabilityAndReserveStep.java`, `CancelBookingReservation.java`, `BookingService.java` | Inventory always decremented/incremented by `1` instead of requested `noOfRooms`; boxed `Long != Long` reference comparisons failed above `127` | Updated SQL to `no_of_rooms_left - :quantity WHERE no_of_rooms_left >= :quantity` and `+ :quantity`; passed `noOfRooms` through context; compared primitive `int` vs `long` | Passed (`reservesAndReleasesActualQuantityAndComparesOwnerUuidsByValue`) |
| Deadlock-Free Booking & Validations | `BookingService.java`, `PriceService.java`, `BookingResMapper.java` | No validation of past dates, `checkOut <= checkIn`, guest capacity, duplicate room IDs, or host ownership; Redis delay published inside DB tx | Added full date/quantity/capacity/duplicate/hostId validation; trusted `property.getHostId()`; reserved sorted by `roomId`; published delayed cancellation in `TransactionSynchronization.afterCommit`; populated `totalAccommodationCost` and `totalGstAmount` in `ReserveResDTO` | Verified via build |
| Monetary Rounding | `PriceUtil.java` | Floating-point drift in GST and totals | Rounded calculations to 2 decimal places using `BigDecimal.HALF_UP` | Passed (`reservesAndReleasesActualQuantityAndComparesOwnerUuidsByValue`) |
| Payment Locking, Idempotency & `UPCOMING` Transition | `PaymentService.java`, `BookingRepo.java` | No pessimistic lock raced with expiry cancellation; `proceedToPay` created duplicate orders and passed `double` paise; `confirmPayment` never updated `booking_rooms.stay_status` to `UPCOMING` | Added `BookingRepo.findByIdForUpdate` (`PESSIMISTIC_WRITE`); reused existing Razorpay order idempotently; passed `Math.round(amount * 100)`; guarded null `razorPayOrderId`; transitioned `booking_rooms.stay_status` to `UPCOMING` on confirmation | Verified via build |
| Ownership, Double-Cancel & Inventory Release | `BookingModifyingService.java`, `BookingReadService.java`, `BookingViewRepo.java` | Used `UUID != UUID` reference comparisons; `cancelRoom` did not release inventory; `getBookingByPropertyId` never verified host ownership | Replaced `!=` with `!Objects.equals(...)`; locked booking row; released actual `noOfRooms` on cancellation; enforced host ownership via `findByPropertyIdAndHostIdAndStayStatus`; validated pagination bounds | Passed (`reservesAndReleasesActualQuantityAndComparesOwnerUuidsByValue`) |
| Concurrent Inventory Creation & Initial Calendar | `AvailabilityEntity.java`, `RoomInventoryTxHelper.java`, `AvailabilityService.java` | Recovering after `DataIntegrityViolationException` in same transaction fails; no initial calendar seeded; no unique `(room_id, date)` constraint | Added unique constraint `uk_availability_room_date`; isolated insert and initial 11-day calendar seeding (`today`..`today+10`) inside `REQUIRES_NEW` helper `RoomInventoryTxHelper` | Passed (`BookingIntegrationFixesTest`) |
| Redis Delayed Cancellation Reliability | `ConsumeFromRedis.java`, `RedisConfig.java` | Removed Redis entry in `finally` even on transient DB errors; hardcoded `localhost:6379` | Removed entries only after success or permanent parse failure; kept entries for retry on transient errors; externalized Redis host/port | Verified via build |

---

## 3. `authService`

| Area | Files | Root Cause | Implemented Solution | Test Result |
|---|---|---|---|---|
| Email Uniqueness & Normalization | `UserEntity.java`, `RegisterService.java`, `UserService.java` | `email` lacked `unique = true`; mixed case/whitespace allowed duplicates; missing `@Transactional` | Added `unique = true` on `email`; normalized with `trim().toLowerCase()`; added `@Transactional` to mutating methods; threw `UsernameNotFoundException` in `loadUserByUsername` | Verified via build |
| JWT Security & Multi-Role Extraction | `JwtUtil.java`, `JwtAuthenticationFilter.java` | Hardcoded secret/expiry; raw JWT logged; unhandled JWT parse exceptions caused 500; `extractRole()` returned `list.get(0)` (stale `GUEST` after `becomeHost`) | Externalized `jwt.secret` and `jwt.expiration.ms` with local-dev defaults; removed raw token logging; caught `JwtException`/`UsernameNotFoundException` → `401`; extracted highest-privilege role (`ADMIN` > `HOST` > `GUEST`) and all roles list | Passed (`AuthSecurityFixesTest`) |
| Identity Header Spoofing & Internal Blocking | `UserHeaderFilter.java`, `Config.java` | Incoming `x-user-id`/`x-user-role` headers were not stripped; `/internal/` paths were reachable through gateway; `POST /api/v1/bookings/calculate` missing from `PUBLIC_PATHS`; double-slash typo `"/api/v1//roles/remove"` | Stripped all incoming identity headers on every request; blocked `/internal/` paths via gateway (`403` in filter, `denyAll()` in `Config`); added `/api/v1/bookings/calculate` to `PUBLIC_PATHS`; fixed `/api/v1/roles/remove` typo; fixed `/api/register` → `/api/v1/register` | Verified via build |
| Docker Gateway URLs & Host Lookup | `GatewayRouterConfig.java`, `AuthController.java`, `InternalUserSummaryDTO.java`, `IRegisterService.java`, `application.yml` | Hardcoded `localhost` route targets; no internal lookup endpoint for host display names | Externalized service URLs via `@Value`; added new internal endpoint `GET /api/v1/internal/users/{userId}` guarded by `x-internal-service-key` (no existing controller URL modified) | Verified via build |

---

## 4. `ImageService`

| Area | Files | Root Cause | Implemented Solution | Test Result |
|---|---|---|---|---|
| Upload Validation & Multipart Binding | `ImageController.java`, `ImageService.java`, `ImageEntity.java` | `@RequestBody` could not bind `MultipartFile`; no file type/size/required-field validation; no unique constraint on `publicId` | Changed upload parameter to `@ModelAttribute` (URL unchanged); validated non-empty file, MIME allow-list (`jpeg/png/webp/gif`), 10MB max, `uploadId`, `uploadType`; added `uk_image_public_id` constraint | Passed (`uploadRejectsUnsupportedContentTypeAndBlankUploadId`) |
| Safe Deletion & Consistency | `ImageService.java`, `GlobalExceptionHandler.java` | Deleted DB record regardless of Cloudinary destroy result; `NotFoundException` returned `400` | Verified Cloudinary returned `"ok"` or `"not found"` before deleting DB record; returned `503` on Cloudinary failures; mapped `NotFoundException` to `404` | Verified via build |
| Joint Metadata Validation | `ValidateService.java`, `ValidateImageReqDTO.java`, `IValidateService.java` | Validated URL and `publicId` independently | Verified `(publicId, imageUrl, uploadId, uploadType)` against stored `ImageEntity` before making external checks; reused `RestTemplate` | Passed (`rejectsMismatchedUrlOrUploadIdOrUploadType`) |

---

## 5. Infrastructure & Migrations
- [Docker-Compose.yml](file:///D:/Book%20My%20Stay/Docker-Compose.yml): Added complete service-to-service URLs, `INTERNAL_SERVICE_KEY`, `host.docker.internal` DB URL defaults, Kafka/Redis/Elasticsearch env vars, fixed `communication-channel` and `./ImageService`.
- [V1__hardening_constraints_and_outbox.sql](file:///D:/Book%20My%20Stay/migrations/V1__hardening_constraints_and_outbox.sql): Safe non-destructive migration script with duplicate-check queries for `userDb`, `catalogueDb`, `bookingDb`, and `imageDb`.

---

## 6. Build & Test Verification
- `authService`: `.\gradlew.bat test --offline` — **`BUILD SUCCESSFUL`**
- `catalogueService`: `.\gradlew.bat test --offline` — **`BUILD SUCCESSFUL`**
- `bookingService`: `.\gradlew.bat test --offline` — **`BUILD SUCCESSFUL`**
- `ImageService`: `.\gradlew.bat test --offline` — **`BUILD SUCCESSFUL`**

---

## 7. Remaining Limitations (Require Live Infrastructure or Follow-Up)
1. **End-to-end integration tests** against live MySQL, Kafka, Redis, Elasticsearch, Cloudinary, and Razorpay were not run in this environment (unit/validation tests passed offline).
2. **Distributed stock rejection compensation (Booking → Catalogue)**: `bookingService` now strictly rejects over-reductions and rolls back cleanly without corrupting reservations; a reverse Kafka event (`stock-update-rejected-topic`) to revert `catalogueService`'s `RoomEntity.noOfRooms` asynchronously is recommended as a follow-up if stock edits must be fully async rather than pre-checked synchronously.
3. **DB-backed expired reservation recovery** when Redis restarts completely without persistence: `BookingRepo.findByBookingStatusAndCreatedAtBefore` is ready; consider adding a `reservedUntil` (`Instant`) column to `BookingEntity` for exact 10-minute MySQL fallback scanning.
4. **Local DB duplicate check**: Before applying `V1__hardening_constraints_and_outbox.sql` to existing databases, run the commented duplicate-check `SELECT` queries first.
