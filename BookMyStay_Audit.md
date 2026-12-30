# Book My Stay | Consolidated repair and test plan

[Reviewed commit b321ffe](https://github.com/tanishqsinghal527/Book-My-Stay/commit/b321ffe0381d26fc572594fbf71c3eb2396f9f5a) · 34 tracked items · 4 services and deployment

## How to use this file

Use each ID once. Verify it against the checkout before editing. The links point to the reviewed revision. If the branch moved, find the corresponding method. P1 covers inventory, payment, recovery and migration correctness. P2 covers API consistency, deployment and other reliability. A **Defect** is visible in code. A **Risk** needs a test of a timing, input or deployment condition. A **Gap** describes missing functionality or infrastructure. **Policy** needs a business decision. A risk is not a reproduced production failure.

**Evidence limits.** Static inspection of the GitHub snapshot. Its BUG_FIX_REPORT.md records local passes. The four wrapper commands in this independent review stopped before compilation because Gradle distributions were unavailable. The snapshot has 26 test methods. No independent runtime pass is claimed. The list is a baseline, not proof that no other defects exist.

## Implementation order and constraints

1. Record the baseline commit and test output. Compare every existing controller mapping before and after. Keep paths, methods and trailing slashes fixed. Preserve the registration pipeline, nightly-only model, local ports and database names. Correct callers. Do not expose credentials, overwrite user changes or run destructive data cleanup.
2. Plan D01 and B13 schema work before changes that depend on it. Use disposable MySQL schemas. Implement B01–B11 and C01–C06 in related groups. Keep room quantity updates, registration locking, image retention checks, real host lookup and the existing atomic outbox claim. Test those working paths again.
3. Address remaining B, C, A, I and D items. For ambiguous refund, late stay and eligibility rules, document the current contract and isolate any unresolved decision. Do not invent fees or initiate real transactions.
4. For every ID record status, file and method, change, test name and result. Distinguish reproduced, fixed and verified, implemented but unverified, already resolved, blocked and decision needed. A passing mock alone does not verify MySQL locking, Kafka delivery or cross-service contracts.
5. Run all four Gradle suites and builds. Use disposable MySQL, Kafka, Redis and Elasticsearch, fake payment and image providers, deterministic clocks and concurrency barriers. Test real serialized requests through gateway and receiving controllers. Verify counts, money, availability and state after restart, retry, duplicates and partial failures. Add CI for repeatability. Capture commands and failures honestly. Recheck the final diff against every ID before claiming closure.

## What to preserve

The snapshot already passes requested quantity into guarded daily updates, compares primitive row counts, has booking row locks, validates image metadata jointly, uses outbox claims and separate transaction beans, handles cancelled registration steps and resolves host names. Test these as regression cases. In particular, reserve four rooms across multiple nights, fail one night, verify a full rollback, then reserve successfully and cancel twice. The final available quantity must equal the original quantity on every date.

## Booking and payment

### B01 · Unpaid holds can last indefinitely

**P1 · Defect**  [BookingService.java L153](https://github.com/tanishqsinghal527/Book-My-Stay/blob/b321ffe0381d26fc572594fbf71c3eb2396f9f5a/bookingService/src/main/java/com/booking/booking/Services/BookingService/BookingService.java#L153) · [PaymentService.java L42](https://github.com/tanishqsinghal527/Book-My-Stay/blob/b321ffe0381d26fc572594fbf71c3eb2396f9f5a/bookingService/src/main/java/com/booking/booking/Services/BookingService/PaymentService.java#L42) · [PublishToRedis.java L25](https://github.com/tanishqsinghal527/Book-My-Stay/blob/b321ffe0381d26fc572594fbf71c3eb2396f9f5a/bookingService/src/main/java/com/booking/booking/Services/Publisher/PublishToRedis.java#L25)

Redis publication failure is logged after commit. Losing the sorted set also loses timers. Payment only checks status.

**Recommended change**  Store reservedUntil in UTC in the reservation transaction. Scan overdue holds in batches under the booking lock. Check expiry during initiation and confirmation. Reconcile late provider payments.

**Acceptance test**  Disable Redis at commit, advance past 10 minutes, restore it. Inventory returns once and an expired hold cannot be confirmed.

### B02 · Cancellation only logs the refund

**P1 · Gap**  [BookingModifyingService.java L117](https://github.com/tanishqsinghal527/Book-My-Stay/blob/b321ffe0381d26fc572594fbf71c3eb2396f9f5a/bookingService/src/main/java/com/booking/booking/Services/BookingService/BookingModifyingService.java#L117) · [PaymentService.java L83](https://github.com/tanishqsinghal527/Book-My-Stay/blob/b321ffe0381d26fc572594fbf71c3eb2396f9f5a/bookingService/src/main/java/com/booking/booking/Services/BookingService/PaymentService.java#L83)

Paid room cancellation computes an amount but records no refund obligation and sends no refund request.

**Recommended change**  If refunds are owed, persist the agreed amount, payment reference and unique operation in the cancellation transaction. Dispatch with provider reconciliation and expose pending, succeeded and failed outcomes. Confirm the fee policy before changing it.

**Acceptance test**  Cancel two rooms separately. Retry one and simulate a timeout. Check one refund per eligible item, capped at the captured total.

### B03 · Room deletion misses unpaid holds

**P1 · Defect**  [AvailabilityService.java L127](https://github.com/tanishqsinghal527/Book-My-Stay/blob/b321ffe0381d26fc572594fbf71c3eb2396f9f5a/bookingService/src/main/java/com/booking/booking/Services/AvailabilityService/AvailabilityService.java#L127) · [BookingModifyingService.java L140](https://github.com/tanishqsinghal527/Book-My-Stay/blob/b321ffe0381d26fc572594fbf71c3eb2396f9f5a/bookingService/src/main/java/com/booking/booking/Services/BookingService/BookingModifyingService.java#L140) · [BookingRoomsRepo.java L26](https://github.com/tanishqsinghal527/Book-My-Stay/blob/b321ffe0381d26fc572594fbf71c3eb2396f9f5a/bookingService/src/main/java/com/booking/booking/Repositories/BookingRoomsRepo.java#L26) · [PaymentService.java L113](https://github.com/tanishqsinghal527/Book-My-Stay/blob/b321ffe0381d26fc572594fbf71c3eb2396f9f5a/bookingService/src/main/java/com/booking/booking/Services/BookingService/PaymentService.java#L113)

Deletion looks up UPCOMING only and deletes inventory. Confirmation then promotes every booking row, including rows referencing deleted rooms.

**Recommended change**  Serialize deletion and payment with the same lock order. Reject or defer removal with active stays. Resolve affected holds atomically, invalidate payment eligibility and reconcile any payment already received.

**Acceptance test**  Reserve A and B, remove A and confirm concurrently. No confirmed stay may reference deleted inventory. Release B exactly once if the whole hold is cancelled.

### B04 · Bulk cancellation races with guest cancellation or check-in

**P1 · Risk**  [BookingModifyingService.java L93](https://github.com/tanishqsinghal527/Book-My-Stay/blob/b321ffe0381d26fc572594fbf71c3eb2396f9f5a/bookingService/src/main/java/com/booking/booking/Services/BookingService/BookingModifyingService.java#L93) · [BookingModifyingService.java L140](https://github.com/tanishqsinghal527/Book-My-Stay/blob/b321ffe0381d26fc572594fbf71c3eb2396f9f5a/bookingService/src/main/java/com/booking/booking/Services/BookingService/BookingModifyingService.java#L140) · [AvailabilityRepo.java L40](https://github.com/tanishqsinghal527/Book-My-Stay/blob/b321ffe0381d26fc572594fbf71c3eb2396f9f5a/bookingService/src/main/java/com/booking/booking/Repositories/AvailabilityRepo.java#L40)

Host and guest paths lock the booking. Deletion calls cancelRoom directly on a previously read list. Release blindly adds quantity.

**Recommended change**  Use a conditional transition from UPCOMING or the same booking lock, reload the row and perform release/refund once. Check updated rows and inventory bounds.

**Acceptance test**  Race deletion, check-in and guest cancellation with barriers. Only one legal transition wins.

### B05 · Rejected stock reductions leave two stock totals

**P1 · Defect**  [RoomModifyService.java L58](https://github.com/tanishqsinghal527/Book-My-Stay/blob/b321ffe0381d26fc572594fbf71c3eb2396f9f5a/catalogueService/src/main/java/com/airbnb/airbnb/Services/Final/RoomService/RoomModifyService.java#L58) · [AvailabilityService.java L71](https://github.com/tanishqsinghal527/Book-My-Stay/blob/b321ffe0381d26fc572594fbf71c3eb2396f9f5a/bookingService/src/main/java/com/booking/booking/Services/AvailabilityService/AvailabilityService.java#L71) · [BookingServiceGateway.java L46](https://github.com/tanishqsinghal527/Book-My-Stay/blob/b321ffe0381d26fc572594fbf71c3eb2396f9f5a/catalogueService/src/main/java/com/airbnb/airbnb/Gateway/BookingServiceGateway.java#L46)

Catalogue commits new stock first. Booking rejects reductions below sold units and the client treats the 4xx as permanent. No result restores Catalogue.

**Recommended change**  Persist pending change, request ID and revision. Let Booking validate and apply under lock. Confirm or reject back to Catalogue durably. Reconcile lost acknowledgements. Include inactive rooms with future bookings.

**Acceptance test**  With 10 total and 8 sold, request 5. Both services retain 10 and the host sees rejection. Then accept 9 and verify 1 left.

### B06 · External payment and local state can diverge

**P1 · Risk**  [PaymentService.java L41](https://github.com/tanishqsinghal527/Book-My-Stay/blob/b321ffe0381d26fc572594fbf71c3eb2396f9f5a/bookingService/src/main/java/com/booking/booking/Services/BookingService/PaymentService.java#L41) · [PaymentService.java L82](https://github.com/tanishqsinghal527/Book-My-Stay/blob/b321ffe0381d26fc572594fbf71c3eb2396f9f5a/bookingService/src/main/java/com/booking/booking/Services/BookingService/PaymentService.java#L82) · [CancelBookingReservation.java L34](https://github.com/tanishqsinghal527/Book-My-Stay/blob/b321ffe0381d26fc572594fbf71c3eb2396f9f5a/bookingService/src/main/java/com/booking/booking/Services/BookingService/BookingSteps/CancelBookingReservation.java#L34)

The provider call is inside a database transaction. A remote success followed by local failure can lose the order ID. Confirmation only checks local order and signature. A late paid callback can hit a cancelled hold.

**Recommended change**  Persist a unique payment attempt before contacting the provider. Reconcile uncertain outcomes and validate final paid state, amount, currency and order with trusted provider data. Handle duplicate and late notifications without reviving expired inventory.

**Acceptance test**  Use a fake provider. Simulate lost response, duplicate callback, payment after expiry and wrong amount. Verify one terminal outcome and reconciliation.

### B07 · A retried create request can reserve twice

**P1 · Risk**  [BookingService.java L46](https://github.com/tanishqsinghal527/Book-My-Stay/blob/b321ffe0381d26fc572594fbf71c3eb2396f9f5a/bookingService/src/main/java/com/booking/booking/Services/BookingService/BookingService.java#L46) · [BookingController.java L29](https://github.com/tanishqsinghal527/Book-My-Stay/blob/b321ffe0381d26fc572594fbf71c3eb2396f9f5a/bookingService/src/main/java/com/booking/booking/Controllers/BookingController.java#L29)

Duplicate room validation applies inside one request. A retry after a lost response can create another booking.

**Recommended change**  Accept a stable client operation ID scoped to guest with a unique constraint and request fingerprint. Return the previous result on replay, conflict on different payload.

**Acceptance test**  Send the same operation concurrently and after a timeout. Assert one booking and one inventory deduction.

### B08 · Inventory insert recovery can roll back or block

**P1 · Risk**  [AvailabilityService.java L159](https://github.com/tanishqsinghal527/Book-My-Stay/blob/b321ffe0381d26fc572594fbf71c3eb2396f9f5a/bookingService/src/main/java/com/booking/booking/Services/AvailabilityService/AvailabilityService.java#L159) · [RoomInventoryTxHelper.java L24](https://github.com/tanishqsinghal527/Book-My-Stay/blob/b321ffe0381d26fc572594fbf71c3eb2396f9f5a/bookingService/src/main/java/com/booking/booking/Services/AvailabilityService/RoomInventoryTxHelper.java#L24)

A locking lookup in the outer transaction precedes a separate insert transaction. Catching a flush constraint failure inside that transaction may leave it rollback-only. The outer lock can also block the inner insert under some MySQL isolation settings.

**Recommended change**  Use an atomic upsert or retry the entire failed transaction from outside it. Distinguish duplicate keys from unrelated integrity errors. Avoid suspending a transaction holding a conflicting lock.

**Acceptance test**  Under actual MySQL isolation, concurrently deliver two first activations. Assert one master, full calendar and no unhandled rollback or lock timeout.

### B09 · Master inventory can exist without its calendar

**P1 · Defect**  [AvailabilityService.java L159](https://github.com/tanishqsinghal527/Book-My-Stay/blob/b321ffe0381d26fc572594fbf71c3eb2396f9f5a/bookingService/src/main/java/com/booking/booking/Services/AvailabilityService/AvailabilityService.java#L159) · [RoomInventoryTxHelper.java L39](https://github.com/tanishqsinghal527/Book-My-Stay/blob/b321ffe0381d26fc572594fbf71c3eb2396f9f5a/bookingService/src/main/java/com/booking/booking/Services/AvailabilityService/RoomInventoryTxHelper.java#L39) · [AvailabilityService.java L33](https://github.com/tanishqsinghal527/Book-My-Stay/blob/b321ffe0381d26fc572594fbf71c3eb2396f9f5a/bookingService/src/main/java/com/booking/booking/Services/AvailabilityService/AvailabilityService.java#L33)

The master commits separately. Existing-room paths return before seeding. A crash, days inactive or a missed daily run leaves gaps. The scheduler fills only day +10.

**Recommended change**  Ensure the whole configured window on create, retry, reactivation and scheduled repair. Insert only missing dates atomically with a unique room/date key. Never reset sold dates.

**Acceptance test**  Fail after master commit, retry, then reactivate after 5 days. Check today through day +10 once each and unchanged sold units.

### B10 · Reservation can race deactivation

**P1 · Risk**  [AvailabilityRepo.java L33](https://github.com/tanishqsinghal527/Book-My-Stay/blob/b321ffe0381d26fc572594fbf71c3eb2396f9f5a/bookingService/src/main/java/com/booking/booking/Repositories/AvailabilityRepo.java#L33) · [BookingService.java L50](https://github.com/tanishqsinghal527/Book-My-Stay/blob/b321ffe0381d26fc572594fbf71c3eb2396f9f5a/bookingService/src/main/java/com/booking/booking/Services/BookingService/BookingService.java#L50) · [AvailabilityService.java L100](https://github.com/tanishqsinghal527/Book-My-Stay/blob/b321ffe0381d26fc572594fbf71c3eb2396f9f5a/bookingService/src/main/java/com/booking/booking/Services/AvailabilityService/AvailabilityService.java#L100)

Booking checks Catalogue before reserving. The daily update checks quantity only and does not validate the local inventory master status.

**Recommended change**  Serialize reservations against inventory updates, check active state under the master lock, and define acknowledgement semantics for in-flight deactivation. Keep ordering deterministic.

**Acceptance test**  Pause after property lookup. Apply local deactivation, then resume. No new hold should be created.

### B11 · Release mismatches can commit silently

**P1 · Defect**  [CancelBookingReservation.java L49](https://github.com/tanishqsinghal527/Book-My-Stay/blob/b321ffe0381d26fc572594fbf71c3eb2396f9f5a/bookingService/src/main/java/com/booking/booking/Services/BookingService/BookingSteps/CancelBookingReservation.java#L49) · [BookingModifyingService.java L130](https://github.com/tanishqsinghal527/Book-My-Stay/blob/b321ffe0381d26fc572594fbf71c3eb2396f9f5a/bookingService/src/main/java/com/booking/booking/Services/BookingService/BookingModifyingService.java#L130)

Missing dates are logged or ignored while booking state is saved. Invalid stored quantities are skipped.

**Recommended change**  Validate expected dates and quantities. On unexpected mismatch roll back or persist a repair task. Explicitly distinguish intentional room retirement from corrupt inventory.

**Acceptance test**  Remove one test date from a multi-night hold. No silent partial release or duplicate credit on retry.

### B12 · Pricing and creation disagree on malformed requests

**P2 · Defect**  [PriceService.java L23](https://github.com/tanishqsinghal527/Book-My-Stay/blob/b321ffe0381d26fc572594fbf71c3eb2396f9f5a/bookingService/src/main/java/com/booking/booking/Services/PriceService.java#L23) · [BookingService.java L55](https://github.com/tanishqsinghal527/Book-My-Stay/blob/b321ffe0381d26fc572594fbf71c3eb2396f9f5a/bookingService/src/main/java/com/booking/booking/Services/BookingService/BookingService.java#L55) · [PriceController.java L17](https://github.com/tanishqsinghal527/Book-My-Stay/blob/b321ffe0381d26fc572594fbf71c3eb2396f9f5a/bookingService/src/main/java/com/booking/booking/Controllers/PriceController.java#L17)

Quote accepts repeated room IDs that creation rejects. Null room lists or elements can be dereferenced. Guest capacity arithmetic uses int multiplication.

**Recommended change**  Share structural and capacity validation before lookups. Reject null, empty, duplicate or excessive quantities and use safe arithmetic. Preserve quote versus reservation semantics.

**Acceptance test**  Both APIs return controlled 4xx for null elements, invalid dates, duplicate IDs and oversized counts.

### B13 · Booking history lacks a reproducible view definition

**P2 · Gap**  [BookingViewEntity.java L22](https://github.com/tanishqsinghal527/Book-My-Stay/blob/b321ffe0381d26fc572594fbf71c3eb2396f9f5a/bookingService/src/main/java/com/booking/booking/Entities/BookingViewEntity.java#L22) · [BookingReadService.java L37](https://github.com/tanishqsinghal527/Book-My-Stay/blob/b321ffe0381d26fc572594fbf71c3eb2396f9f5a/bookingService/src/main/java/com/booking/booking/Services/BookingService/BookingReadService.java#L37) · [BookingRoomsEntity.java L36](https://github.com/tanishqsinghal527/Book-My-Stay/blob/b321ffe0381d26fc572594fbf71c3eb2396f9f5a/bookingService/src/main/java/com/booking/booking/Entities/BookingRoomsEntity.java#L36)

The read model maps BookingView. No view DDL exists in the tracked migration. Its enum fields lack the explicit string mapping used by the write model.

**Recommended change**  Inspect actual DDL. Supply a versioned view or DTO query with stable per-room identity and matching enum types, aliases and guest/host IDs. Add stable sort with a unique tie-breaker.

**Acceptance test**  Migrate a blank MySQL schema. Confirm a two-room booking, read both dashboards, page repeatedly and check no missing or duplicated rows.

### B14 · Stay and cancellation outcomes need consistent rules

**P2 · Policy**  [BookingModifyingService.java L80](https://github.com/tanishqsinghal527/Book-My-Stay/blob/b321ffe0381d26fc572594fbf71c3eb2396f9f5a/bookingService/src/main/java/com/booking/booking/Services/BookingService/BookingModifyingService.java#L80) · [BookingModifyingService.java L117](https://github.com/tanishqsinghal527/Book-My-Stay/blob/b321ffe0381d26fc572594fbf71c3eb2396f9f5a/bookingService/src/main/java/com/booking/booking/Services/BookingService/BookingModifyingService.java#L117) · [BookingService.java L172](https://github.com/tanishqsinghal527/Book-My-Stay/blob/b321ffe0381d26fc572594fbf71c3eb2396f9f5a/bookingService/src/main/java/com/booking/booking/Services/BookingService/BookingService.java#L172)

A missed checkout date blocks checkout indefinitely. Invalid cancellations can return a success HTTP response. All rooms cancelled can leave parent CONFIRMED.

**Recommended change**  Define late checkout and parent lifecycle policy. Express illegal transitions as a conflict, preserve explicit idempotent success on replay. Keep payment history separate.

**Acceptance test**  Test overdue checkout, partial and full cancellation, already completed stays and repeated cancellation.

### B15 · Price totals use mixed rounding

**P2 · Risk**  [PriceUtil.java L15](https://github.com/tanishqsinghal527/Book-My-Stay/blob/b321ffe0381d26fc572594fbf71c3eb2396f9f5a/bookingService/src/main/java/com/booking/booking/Util/PriceUtil.java#L15) · [PriceService.java L94](https://github.com/tanishqsinghal527/Book-My-Stay/blob/b321ffe0381d26fc572594fbf71c3eb2396f9f5a/bookingService/src/main/java/com/booking/booking/Services/PriceService.java#L94) · [BookingReadService.java L55](https://github.com/tanishqsinghal527/Book-My-Stay/blob/b321ffe0381d26fc572594fbf71c3eb2396f9f5a/bookingService/src/main/java/com/booking/booking/Services/BookingService/BookingReadService.java#L55) · [BookingResMapper.java L26](https://github.com/tanishqsinghal527/Book-My-Stay/blob/b321ffe0381d26fc572594fbf71c3eb2396f9f5a/bookingService/src/main/java/com/booking/booking/Mapper/BookingResMapper.java#L26)

Double arithmetic precedes rounding, some totals are summed again without rounding, and history reports room totals separately from the booking fee.

**Recommended change**  Use decimal amounts or integer minor units consistently. Store paid line amounts and declare fee allocation and rounding once. Keep tax policy unchanged unless specified.

**Acceptance test**  Use fractional rates, several rooms and partial refunds. Charged paise must equal the displayed booking total and refunded components must reconcile.

## Catalogue, messaging and cache

### C01 · Room events have no enforced ordering

**P1 · Defect**  [OutboxService.java L74](https://github.com/tanishqsinghal527/Book-My-Stay/blob/b321ffe0381d26fc572594fbf71c3eb2396f9f5a/catalogueService/src/main/java/com/airbnb/airbnb/Events/OutboxService.java#L74) · [KafkaConsumer.java L136](https://github.com/tanishqsinghal527/Book-My-Stay/blob/b321ffe0381d26fc572594fbf71c3eb2396f9f5a/catalogueService/src/main/java/com/airbnb/airbnb/Consumer/KafkaConsumer.java#L136) · [AvailabilityService.java L100](https://github.com/tanishqsinghal527/Book-My-Stay/blob/b321ffe0381d26fc572594fbf71c3eb2396f9f5a/bookingService/src/main/java/com/booking/booking/Services/AvailabilityService/AvailabilityService.java#L100)

enqueueBookingEvent passes null revision. Consumers ignore aggregate versions. A late activation can recreate deleted inventory.

**Recommended change**  Generate monotonic room revisions in the write transaction. Forward them and the event ID to Booking, apply only newer complete snapshots atomically and retain deletion revisions. Define recovery for gaps in partial events.

**Acceptance test**  Deliver delete v3, activate v1 and deactivate v2 in that order. Inventory stays deleted.

### C02 · A successful HTTP operation can be replayed

**P1 · Risk**  [KafkaConsumer.java L49](https://github.com/tanishqsinghal527/Book-My-Stay/blob/b321ffe0381d26fc572594fbf71c3eb2396f9f5a/catalogueService/src/main/java/com/airbnb/airbnb/Consumer/KafkaConsumer.java#L49) · [KafkaConsumer.java L144](https://github.com/tanishqsinghal527/Book-My-Stay/blob/b321ffe0381d26fc572594fbf71c3eb2396f9f5a/catalogueService/src/main/java/com/airbnb/airbnb/Consumer/KafkaConsumer.java#L144) · [BookingServiceGateway.java L59](https://github.com/tanishqsinghal527/Book-My-Stay/blob/b321ffe0381d26fc572594fbf71c3eb2396f9f5a/catalogueService/src/main/java/com/airbnb/airbnb/Gateway/BookingServiceGateway.java#L59)

The consumer checks for receipt then calls Booking before recording completion. Crashes or parallel deliveries leave a gap.

**Recommended change**  Persist a unique event receipt in Booking in the same transaction as inventory mutation. Handle redelivery as success. Document how to process legacy unversioned events and retain receipts for the replay window.

**Acceptance test**  Kill the consumer after downstream commit and redeliver. Assert exactly one business effect.

### C03 · Late callbacks overwrite newer claims

**P1 · Risk**  [OutboxService.java L137](https://github.com/tanishqsinghal527/Book-My-Stay/blob/b321ffe0381d26fc572594fbf71c3eb2396f9f5a/catalogueService/src/main/java/com/airbnb/airbnb/Events/OutboxService.java#L137) · [OutboxTransactionService.java L52](https://github.com/tanishqsinghal527/Book-My-Stay/blob/b321ffe0381d26fc572594fbf71c3eb2396f9f5a/catalogueService/src/main/java/com/airbnb/airbnb/Events/OutboxTransactionService.java#L52) · [OutboxEventRepository.java L28](https://github.com/tanishqsinghal527/Book-My-Stay/blob/b321ffe0381d26fc572594fbf71c3eb2396f9f5a/catalogueService/src/main/java/com/airbnb/airbnb/Repository/WriteRepositories/OutboxEventRepository.java#L28)

An expired lease can be reclaimed but markPublished and markFailed only use row ID.

**Recommended change**  Issue a unique token per claim. Conditionally update only matching PROCESSING attempts, including failures and retry counts. Do not reuse worker ID as the attempt token.

**Acceptance test**  A times out, B succeeds, then A fails. Row remains PUBLISHED.

### C04 · Failed invalidations can be acknowledged

**P1 · Defect**  [RedisWriteRepository.java L44](https://github.com/tanishqsinghal527/Book-My-Stay/blob/b321ffe0381d26fc572594fbf71c3eb2396f9f5a/catalogueService/src/main/java/com/airbnb/airbnb/Repository/ReadRepositories/RedisWriteRepository.java#L44) · [PostCommitEventListener.java L29](https://github.com/tanishqsinghal527/Book-My-Stay/blob/b321ffe0381d26fc572594fbf71c3eb2396f9f5a/catalogueService/src/main/java/com/airbnb/airbnb/Events/PostCommitEventListener.java#L29) · [KafkaConsumer.java L220](https://github.com/tanishqsinghal527/Book-My-Stay/blob/b321ffe0381d26fc572594fbf71c3eb2396f9f5a/catalogueService/src/main/java/com/airbnb/airbnb/Consumer/KafkaConsumer.java#L220)

Redis delete exceptions are caught and discarded or converted to false. The retry listener sees normal completion and can mark a failed invalidation processed.

**Recommended change**  Make mutation errors observable. Treat a missing key as success and a connection failure as retryable. Keep read fallback. Only mark successful side effects processed.

**Acceptance test**  Disable Redis during delete and feed invalidation. Restore it and verify both keys refresh without waiting for TTL.

### C05 · Cache and index sync can disappear after commit

**P1 · Risk**  [PostCommitEventListener.java L29](https://github.com/tanishqsinghal527/Book-My-Stay/blob/b321ffe0381d26fc572594fbf71c3eb2396f9f5a/catalogueService/src/main/java/com/airbnb/airbnb/Events/PostCommitEventListener.java#L29) · [ActiveStatusService.java L66](https://github.com/tanishqsinghal527/Book-My-Stay/blob/b321ffe0381d26fc572594fbf71c3eb2396f9f5a/catalogueService/src/main/java/com/airbnb/airbnb/Services/Final/VerificationAndActiveStatusService/ActiveStatusService.java#L66) · [RoomModifyService.java L36](https://github.com/tanishqsinghal527/Book-My-Stay/blob/b321ffe0381d26fc572594fbf71c3eb2396f9f5a/catalogueService/src/main/java/com/airbnb/airbnb/Services/Final/RoomService/RoomModifyService.java#L36)

The original sync is an in-memory Spring event. The retry row is only written if the listener runs and detects an error.

**Recommended change**  Persist synchronization intent in the business transaction. Dispatch after commit and poll durably. Reload current eligibility for upsert or deletion and recover Redis and search independently.

**Acceptance test**  Terminate after commit but before callback. Restart and verify convergence. Roll back a different mutation and verify no external changes.

### C06 · Old snapshots can repopulate a cache

**P1 · Risk**  [RedisService.java L45](https://github.com/tanishqsinghal527/Book-My-Stay/blob/b321ffe0381d26fc572594fbf71c3eb2396f9f5a/catalogueService/src/main/java/com/airbnb/airbnb/Services/Final/RedisService/RedisService.java#L45) · [PropertyEntity.java L79](https://github.com/tanishqsinghal527/Book-My-Stay/blob/b321ffe0381d26fc572594fbf71c3eb2396f9f5a/catalogueService/src/main/java/com/airbnb/airbnb/Entities/PropertyEntity.java#L79) · [RedisWriteRepository.java L53](https://github.com/tanishqsinghal527/Book-My-Stay/blob/b321ffe0381d26fc572594fbf71c3eb2396f9f5a/catalogueService/src/main/java/com/airbnb/airbnb/Repository/ReadRepositories/RedisWriteRepository.java#L53)

Read/compare/write is non-atomic. Eviction removes comparison state. Room-only edits need not run the parent update callback. Feed generation can race invalidation too.

**Recommended change**  Bump an aggregate revision atomically for every relevant edit. Retain the high-water mark across eviction and make comparison and write atomic. Protect feed regeneration with a generation check.

**Acceptance test**  Pause an old cache fill. Change a room price or deactivate the property, finish invalidation, then resume. No old price or inactive listing may reappear.

### C07 · Eligibility predicates differ

**P2 · Defect**  [PropertyReadService.java L102](https://github.com/tanishqsinghal527/Book-My-Stay/blob/b321ffe0381d26fc572594fbf71c3eb2396f9f5a/catalogueService/src/main/java/com/airbnb/airbnb/Services/Final/PropertyService/PropertyReadService.java#L102) · [PropertyRepository.java L19](https://github.com/tanishqsinghal527/Book-My-Stay/blob/b321ffe0381d26fc572594fbf71c3eb2396f9f5a/catalogueService/src/main/java/com/airbnb/airbnb/Repository/WriteRepositories/PropertyRepository.java#L19) · [FeedMapper.java L15](https://github.com/tanishqsinghal527/Book-My-Stay/blob/b321ffe0381d26fc572594fbf71c3eb2396f9f5a/catalogueService/src/main/java/com/airbnb/airbnb/Mappers/FeedMapper.java#L15)

Cached details require an eligible positive-price room. MySQL fallback checks only property state. The feed query limits before checking positive price.

**Recommended change**  Use a shared eligibility definition before pagination. If unavailable detail pages are intentional return explicit availability consistently from cache and database.

**Acceptance test**  Compare hit and miss for no rooms, inactive rooms and zero-price legacy rows. Verify the top 20 feed is filled when enough valid rows exist.

### C08 · Property deactivation races room activation

**P2 · Risk**  [ActiveStatusService.java L38](https://github.com/tanishqsinghal527/Book-My-Stay/blob/b321ffe0381d26fc572594fbf71c3eb2396f9f5a/catalogueService/src/main/java/com/airbnb/airbnb/Services/Final/VerificationAndActiveStatusService/ActiveStatusService.java#L38) · [ActiveStatusService.java L72](https://github.com/tanishqsinghal527/Book-My-Stay/blob/b321ffe0381d26fc572594fbf71c3eb2396f9f5a/catalogueService/src/main/java/com/airbnb/airbnb/Services/Final/VerificationAndActiveStatusService/ActiveStatusService.java#L72) · [RoomReadService.java L35](https://github.com/tanishqsinghal527/Book-My-Stay/blob/b321ffe0381d26fc572594fbf71c3eb2396f9f5a/catalogueService/src/main/java/com/airbnb/airbnb/Services/Final/RoomService/RoomReadService.java#L35)

Room activation reads the parent while parent deactivation selects active rooms separately. Concurrent commits can leave an active child under an inactive parent. Room public reads only check the child.

**Recommended change**  Use consistent parent then room locking or version checks on both transitions. Check parent eligibility on public room reads.

**Acceptance test**  Race both operations on the same property. A deactivated parent must have no publicly bookable child.

### C09 · Registration status resolution is inconsistent with mixed rows

**P2 · Risk**  [RegistrationStepStatusService.java L80](https://github.com/tanishqsinghal527/Book-My-Stay/blob/b321ffe0381d26fc572594fbf71c3eb2396f9f5a/catalogueService/src/main/java/com/airbnb/airbnb/Services/Final/RegistrationStepStatusService/RegistrationStepStatusService.java#L80) · [CancelRegistration.java L42](https://github.com/tanishqsinghal527/Book-My-Stay/blob/b321ffe0381d26fc572594fbf71c3eb2396f9f5a/catalogueService/src/main/java/com/airbnb/airbnb/Services/Final/PropertyService/AddPropertySteps/CancelRegistration.java#L42) · [CancelRoomRegistration.java L48](https://github.com/tanishqsinghal527/Book-My-Stay/blob/b321ffe0381d26fc572594fbf71c3eb2396f9f5a/catalogueService/src/main/java/com/airbnb/airbnb/Services/Final/RoomService/Steps/CancelRoomRegistration.java#L48)

Next-step logic prioritizes cancellation. Overall status can return NOT_COMPLETED before seeing a later CANCELLED row. Cancellation locks steps, but the complete workflow needs a real race test.

**Recommended change**  Compute status over the full set with explicit precedence. Verify expected steps before completion and a consistent lock order for completion versus cancellation.

**Acceptance test**  Shuffle mixed rows and race final step against cancellation on MySQL. Assert one terminal outcome and no orphan steps.

### C10 · Dashboard and booking lookups scale with the number of results

**P2 · Risk**  [PropertyReadService.java L56](https://github.com/tanishqsinghal527/Book-My-Stay/blob/b321ffe0381d26fc572594fbf71c3eb2396f9f5a/catalogueService/src/main/java/com/airbnb/airbnb/Services/Final/PropertyService/PropertyReadService.java#L56) · [PropertyReadService.java L182](https://github.com/tanishqsinghal527/Book-My-Stay/blob/b321ffe0381d26fc572594fbf71c3eb2396f9f5a/catalogueService/src/main/java/com/airbnb/airbnb/Services/Final/PropertyService/PropertyReadService.java#L182) · [PropertyEntity.java L47](https://github.com/tanishqsinghal527/Book-My-Stay/blob/b321ffe0381d26fc572594fbf71c3eb2396f9f5a/catalogueService/src/main/java/com/airbnb/airbnb/Entities/PropertyEntity.java#L47)

Each property or room loads registration state separately, alongside eager collections. Search also performs per-hit reads.

**Recommended change**  Batch status reads by ID, use targeted projections or fetch plans and batch cache reads. Keep necessary mapping inside transaction boundaries.

**Acceptance test**  Measure SQL and Redis calls for 1 versus 50 rooms. Verify the same output with bounded round trips.

### C11 · Missing property produces ambiguous empty success

**P2 · Risk**  [PropertyReadService.java L182](https://github.com/tanishqsinghal527/Book-My-Stay/blob/b321ffe0381d26fc572594fbf71c3eb2396f9f5a/catalogueService/src/main/java/com/airbnb/airbnb/Services/Final/PropertyService/PropertyReadService.java#L182) · [Gateway.java L38](https://github.com/tanishqsinghal527/Book-My-Stay/blob/b321ffe0381d26fc572594fbf71c3eb2396f9f5a/bookingService/src/main/java/com/booking/booking/Gateway/Gateway.java#L38)

The internal lookup returns null for absent or incomplete records. Booking accepts EOF as missing so a truncated success can look like a missing property.

**Recommended change**  Define explicit 404 or a typed unavailable response. Treat broken downstream responses separately and map transport failures to a controlled 5xx. Keep URLs unchanged.

**Acceptance test**  Test absent, incomplete, unavailable, malformed and timed-out Catalogue responses.

## Auth and gateway

### A01 · Email normalization and duplicate handling are incomplete

**P2 · Defect**  [RegisterService.java L35](https://github.com/tanishqsinghal527/Book-My-Stay/blob/b321ffe0381d26fc572594fbf71c3eb2396f9f5a/authService/src/main/java/com/authService/authService/Service/RegisterService.java#L35) · [UserService.java L27](https://github.com/tanishqsinghal527/Book-My-Stay/blob/b321ffe0381d26fc572594fbf71c3eb2396f9f5a/authService/src/main/java/com/authService/authService/Service/UserService.java#L27) · [UserEntity.java L25](https://github.com/tanishqsinghal527/Book-My-Stay/blob/b321ffe0381d26fc572594fbf71c3eb2396f9f5a/authService/src/main/java/com/authService/authService/Entity/UserEntity.java#L25)

Both paths lowercase using the process locale. Registration checks existence before insert with no explicit handling of concurrent uniqueness violations.

**Recommended change**  Centralize normalization with Locale.ROOT, check existing normalized duplicates before changes, and translate the email uniqueness conflict at the transaction boundary.

**Acceptance test**  Run under two locales and submit the same normalized email concurrently. One record and one deterministic conflict result.

### A02 · Role changes can leave inconsistent identity metadata

**P2 · Risk**  [RegisterService.java L116](https://github.com/tanishqsinghal527/Book-My-Stay/blob/b321ffe0381d26fc572594fbf71c3eb2396f9f5a/authService/src/main/java/com/authService/authService/Service/RegisterService.java#L116) · [UserEntity.java L32](https://github.com/tanishqsinghal527/Book-My-Stay/blob/b321ffe0381d26fc572594fbf71c3eb2396f9f5a/authService/src/main/java/com/authService/authService/Entity/UserEntity.java#L32) · [JwtAuthenticationFilter.java L44](https://github.com/tanishqsinghal527/Book-My-Stay/blob/b321ffe0381d26fc572594fbf71c3eb2396f9f5a/authService/src/main/java/com/authService/authService/JwtFilters/JwtAuthenticationFilter.java#L44) · [UserHeaderFilter.java L71](https://github.com/tanishqsinghal527/Book-My-Stay/blob/b321ffe0381d26fc572594fbf71c3eb2396f9f5a/authService/src/main/java/com/authService/authService/APIGateway/UserHeaderFilter.java#L71)

Authentication loads current user authorities while forwarded roles come from older token claims. Concurrent list edits have no visible revision or unique membership rule.

**Recommended change**  Use one authoritative current role source for routing and propagation, define refresh behavior and serialize role updates. Enforce unique membership and decide how empty roles are handled.

**Acceptance test**  Use an existing session during host promotion and role removal. Forwarded roles and current profile must agree. Race duplicate assignments.

## Image Service

### I01 · Duplicate upload handling is inconsistent

**P2 · Defect**  [ImageService.java L64](https://github.com/tanishqsinghal527/Book-My-Stay/blob/b321ffe0381d26fc572594fbf71c3eb2396f9f5a/ImageService/src/main/java/com/ImageService/ImageService/Service/ImageService.java#L64) · [ImageEntity.java L18](https://github.com/tanishqsinghal527/Book-My-Stay/blob/b321ffe0381d26fc572594fbf71c3eb2396f9f5a/ImageService/src/main/java/com/ImageService/ImageService/Entities/ImageEntity.java#L18)

Lookup uses raw uploadId but storage trims it. Concurrent checks can both upload because publicId uniqueness is unrelated to deduplication.

**Recommended change**  Normalize once before lookup. Claim the normalized fileHash, uploadId, uploadType tuple uniquely before uploading and recover abandoned work.

**Acceptance test**  Submit whitespace variants and parallel identical uploads. Verify a single active asset and stable response.

### I02 · Remote assets and database references can diverge

**P2 · Risk**  [ImageService.java L73](https://github.com/tanishqsinghal527/Book-My-Stay/blob/b321ffe0381d26fc572594fbf71c3eb2396f9f5a/ImageService/src/main/java/com/ImageService/ImageService/Service/ImageService.java#L73) · [ImageService.java L106](https://github.com/tanishqsinghal527/Book-My-Stay/blob/b321ffe0381d26fc572594fbf71c3eb2396f9f5a/ImageService/src/main/java/com/ImageService/ImageService/Service/ImageService.java#L106) · [ImageCleanupService.java L70](https://github.com/tanishqsinghal527/Book-My-Stay/blob/b321ffe0381d26fc572594fbf71c3eb2396f9f5a/catalogueService/src/main/java/com/airbnb/airbnb/Services/Final/ImageCleanupService.java#L70)

A remote upload can succeed before local commit fails. A reference can also be added between the cleanup check and remote deletion.

**Recommended change**  Persist pending operations with reconciliation and ownership checks. Coordinate pending deletion with new references, preserve shared IDs and clean up only assets proven unused.

**Acceptance test**  Fail local commit after upload, replay deletion and race a new reference. Restore consistency without deleting a retained image.

### I03 · Upload acceptance differs across layers

**P2 · Risk**  [ImageService.java L43](https://github.com/tanishqsinghal527/Book-My-Stay/blob/b321ffe0381d26fc572594fbf71c3eb2396f9f5a/ImageService/src/main/java/com/ImageService/ImageService/Service/ImageService.java#L43) · [ImageController.java L24](https://github.com/tanishqsinghal527/Book-My-Stay/blob/b321ffe0381d26fc572594fbf71c3eb2396f9f5a/ImageService/src/main/java/com/ImageService/ImageService/Controllers/ImageController.java#L24)

The service checks declared MIME and 10 MB. Framework limits and actual decoded image format are not demonstrated by the tests.

**Recommended change**  Align multipart limits and validate actual image format and dimensions before upload. Return consistent client errors for rejected files.

**Acceptance test**  Test supported valid formats, invalid bytes, empty files and sizes just below and above the declared limit using real multipart binding.

## Database and deployment

### D01 · Migration does not upgrade an existing outbox

**P1 · Defect**  [V1__hardening_constraints_and_outbox.sql L30](https://github.com/tanishqsinghal527/Book-My-Stay/blob/b321ffe0381d26fc572594fbf71c3eb2396f9f5a/migrations/V1__hardening_constraints_and_outbox.sql#L30) · [OutboxEventEntity.java L24](https://github.com/tanishqsinghal527/Book-My-Stay/blob/b321ffe0381d26fc572594fbf71c3eb2396f9f5a/catalogueService/src/main/java/com/airbnb/airbnb/Entities/OutboxEventEntity.java#L24)

CREATE TABLE IF NOT EXISTS skips an old table. Existing rows need event IDs and new columns. Constraint additions assume absent constraints. One script spans multiple databases.

**Recommended change**  Provide versioned migrations per database for clean install and upgrade. Check MySQL dialect and physical column names. Add nullable columns, backfill unique IDs, then enforce constraints and indexes. Preserve pending work and duplicates for review.

**Acceptance test**  Apply to disposable empty and previous-release databases including pending rows. Check row counts, uniqueness, retry dispatch and safe reruns with migration history.

### D02 · Image Service still uses container-local MySQL

**P2 · Defect**  [Docker-Compose.yml L45](https://github.com/tanishqsinghal527/Book-My-Stay/blob/b321ffe0381d26fc572594fbf71c3eb2396f9f5a/Docker-Compose.yml#L45) · [application.properties L4](https://github.com/tanishqsinghal527/Book-My-Stay/blob/b321ffe0381d26fc572594fbf71c3eb2396f9f5a/ImageService/src/main/resources/application.properties#L4)

Image DB URL remains localhost and Compose does not override it.

**Recommended change**  Externalize IMAGE_DB_URL, retain local fallback and configure it consistently with the three other services.

**Acceptance test**  From the Image container, connect to isolated imageDb and run an upload metadata round trip.

### D03 · Compose needs external prerequisites

**P2 · Gap**  [Docker-Compose.yml L1](https://github.com/tanishqsinghal527/Book-My-Stay/blob/b321ffe0381d26fc572594fbf71c3eb2396f9f5a/Docker-Compose.yml#L1)

Kafka, Redis and Elasticsearch names are referenced without Compose services or a declared external network. Dockerfiles copy prebuilt JARs. Host DB access depends on environment.

**Recommended change**  Provide a usable external network and documented prerequisites or an isolated development profile. Include readiness, jar builds and host mapping where required. Avoid changing ports or databases.

**Acceptance test**  Validate compose config, build from clean checkout and verify service health and DNS from inside the network.

## Short Antigravity prompt

Read BookMyStay_Audit.md in full. Verify each ID against current HEAD and implement the confirmed fixes across all four services and Compose, following the constraints and test plan above. Preserve all controller URLs. Add regression tests, use isolated dependencies and fake providers, and run all four builds. Update BUG_FIX_REPORT.md with one row per ID, evidence, tests, unresolved decisions and new findings. Recheck the diff end to end. Do not commit, push, deploy, charge, refund or change live data.
