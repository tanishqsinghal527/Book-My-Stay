# Book My Stay · Review of de26980

[GitHub commit](https://github.com/tanishqsinghal527/Book-My-Stay/commit/de26980ac852187facd4816e57ff5b8dccd137e6) · [Original 34 checks](https://github.com/tanishqsinghal527/Book-My-Stay/blob/de26980ac852187facd4816e57ff5b8dccd137e6/BookMyStay_Audit.md) · [Submitted fix report](https://github.com/tanishqsinghal527/Book-My-Stay/blob/de26980ac852187facd4816e57ff5b8dccd137e6/BUG_FIX_REPORT.md)

**Keep the audit open.** First fix the payment loss path in B06, the refund worker in B02 and the event ordering error in C01. Prepare B13 and D01 before running upgrades. B05 can restore a stock level that Booking rejected. N01 is a separate calendar finding.

## Coverage

| Classification | Count | Original IDs |
|---|---:|---|
| Open defect or incomplete requirement | 18 | B01, B02, B05, B06, B07, B12, B13, B15, C01, C06, C07, C09, C10, A01, I02, I03, D01, D03 |
| Concurrency or failure risk to reproduce | 7 | B03, B04, B08, B09, C02, C08, I01 |
| Main change present, runtime verification pending | 8 | B10, B11, C03, C04, C05, C11, A02, D02 |
| Product decision | 1 | B14 |

The counts describe audit items. Some IDs cover several related symptoms. A race is a code path requiring a timing or failure test. An implemented item has a corresponding code change and still needs runtime evidence. N01 is outside these counts.

## How to use this review

Save this file beside BookMyStay_Audit.md in the project root or attach it to Antigravity. Paste the prompt below.

> Read BookMyStay_Review_de26980.md and BookMyStay_Audit.md. Recheck HEAD, fix every Open item including N01, reproduce and address the seven Race items, and regression-test the eight Implemented items. Keep B14 explicit. Prioritize B06, B02, C01, B05 and safe B13/D01 migrations. Keep controller URLs, HTTP methods, trailing slashes, nightly pricing, ports and DB names unchanged. Fix callers. Preserve local changes and data. Use disposable infrastructure and fake external providers. Run all four Gradle suites and builds. Update BUG_FIX_REPORT.md per ID with files, tests, actual results and blockers. Never count mock-only evidence as an integration pass. Do not commit, push, deploy or make live charges.

## Verification limits

I compared main at de26980 to b321ffe across 82 changed files, traced requests and events across services, and checked the mapping diff. No existing controller mapping changed. The checkout contains 35 test methods, including eight in Booking. I found no direct tests invoking confirmPayment, proceedToPay or the scheduled refund dispatcher. In particular, the refund cap test covers recording a request, without exercising provider dispatch.

All four Gradle wrapper test attempts stopped before compilation because the distributions were unavailable and the download failed. No live provider, database, broker, cache or Compose test ran. I ran a separate Java 21 probe using a scratch copy of PriceUtil without the Spring component annotation and checked ImageIO reader availability on that runtime. The GitHub project was left unchanged.

## Reference behavior

The analysis uses the Spring documentation for [transaction rollback](https://docs.spring.io/spring/reference/7.0/data-access/transaction/declarative/rolling-back.html) and [physical naming](https://docs.spring.io/spring-boot/how-to/data-access.html), plus Razorpay’s [payment states](https://razorpay.com/docs/api/payments) and [retry guidance](https://razorpay.com/blog/payment-gateway-webhooks-india/). Verify the selected Razorpay SDK and merchant configuration with a fake HTTP provider before rollout.

## Booking and payment

### B01 · Old holds can still live forever

**Open** · [BookingRepo.java L21](https://github.com/tanishqsinghal527/Book-My-Stay/blob/de26980ac852187facd4816e57ff5b8dccd137e6/bookingService/src/main/java/com/booking/booking/Repositories/BookingRepo.java#L21) · [BookingService.java L156](https://github.com/tanishqsinghal527/Book-My-Stay/blob/de26980ac852187facd4816e57ff5b8dccd137e6/bookingService/src/main/java/com/booking/booking/Services/BookingService/BookingService.java#L156) · [PaymentService.java L54](https://github.com/tanishqsinghal527/Book-My-Stay/blob/de26980ac852187facd4816e57ff5b8dccd137e6/bookingService/src/main/java/com/booking/booking/Services/BookingService/PaymentService.java#L54) · [V1__inventory_payment_and_view.sql L62](https://github.com/tanishqsinghal527/Book-My-Stay/blob/de26980ac852187facd4816e57ff5b8dccd137e6/migrations/bookingDb/V1__inventory_payment_and_view.sql#L62)

New holds have a deadline and a DB sweeper. Upgraded RESERVED rows get NULL. The scan excludes them and the payment guards skip expiry for NULL.

**Next check**  Reconcile existing holds against reliable timestamps and payment records before enforcing a deadline on every RESERVED row. The old createdAt is date-only, so avoid inventing an exact start time. Test a legacy row with Redis empty, plus a new hold expiring exactly once.

### B02 · Refund dispatch can repeat or report premature success

**Open** · [RefundService.java L59](https://github.com/tanishqsinghal527/Book-My-Stay/blob/de26980ac852187facd4816e57ff5b8dccd137e6/bookingService/src/main/java/com/booking/booking/Services/BookingService/RefundService.java#L59) · [RazorpayPaymentProvider.java L73](https://github.com/tanishqsinghal527/Book-My-Stay/blob/de26980ac852187facd4816e57ff5b8dccd137e6/bookingService/src/main/java/com/booking/booking/Services/BookingService/RazorpayPaymentProvider.java#L73) · [RefundRepository.java L15](https://github.com/tanishqsinghal527/Book-My-Stay/blob/de26980ac852187facd4816e57ff5b8dccd137e6/bookingService/src/main/java/com/booking/booking/Repositories/RefundRepository.java#L15)

Workers read the same first 20 PENDING rows without claiming them. The scheduler calls its own transactional method directly. A key inside notes is just metadata. Any refund ID becomes SUCCEEDED regardless of provider state. A timeout can trigger another submission, and repeatedly failing rows can starve newer entries.

**Next check**  Claim atomically in a short transaction, use the provider’s supported refund idempotency mechanism, then reconcile unknown or pending outcomes. Apply backoff and bounded retries. With two workers, simulate provider success followed by a lost response. Assert one refund per eligible item, correct final status and progress for later rows.

### B03 · Room removal can miss a payment transition

**Race** · [AvailabilityService.java L178](https://github.com/tanishqsinghal527/Book-My-Stay/blob/de26980ac852187facd4816e57ff5b8dccd137e6/bookingService/src/main/java/com/booking/booking/Services/AvailabilityService/AvailabilityService.java#L178) · [PaymentService.java L173](https://github.com/tanishqsinghal527/Book-My-Stay/blob/de26980ac852187facd4816e57ff5b8dccd137e6/bookingService/src/main/java/com/booking/booking/Services/BookingService/PaymentService.java#L173) · [BookingRoomsRepo.java L29](https://github.com/tanishqsinghal527/Book-My-Stay/blob/de26980ac852187facd4816e57ff5b8dccd137e6/bookingService/src/main/java/com/booking/booking/Repositories/BookingRoomsRepo.java#L29)

Deletion now finds unpaid holds, but confirmation locks the booking and reads inventory without a lock. Deletion locks inventory and reads RESERVED and UPCOMING separately. Under repeatable read, those queries can see the earlier state while a booking lock sees a newer one.

**Next check**  Use a single lock order across both flows. Lock sorted inventory IDs, then affected bookings and lines, rechecking current state. Race confirmation of A+B against retiring A. Verify the paid or unpaid cancellation policy, B’s inventory and a single refund decision.

### B04 · The bulk cancellation reload can return stale state

**Race** · [BookingModifyingService.java L177](https://github.com/tanishqsinghal527/Book-My-Stay/blob/de26980ac852187facd4816e57ff5b8dccd137e6/bookingService/src/main/java/com/booking/booking/Services/BookingService/BookingModifyingService.java#L177) · [BookingRoomsRepo.java L26](https://github.com/tanishqsinghal527/Book-My-Stay/blob/de26980ac852187facd4816e57ff5b8dccd137e6/bookingService/src/main/java/com/booking/booking/Repositories/BookingRoomsRepo.java#L26) · [AvailabilityRepo.java L40](https://github.com/tanishqsinghal527/Book-My-Stay/blob/de26980ac852187facd4816e57ff5b8dccd137e6/bookingService/src/main/java/com/booking/booking/Repositories/AvailabilityRepo.java#L40)

The initial query loads managed room entities before acquiring booking locks. A second ordinary query can return the same managed object after a concurrent check-in or cancellation. The release update increments without a ceiling.

**Next check**  Select scalar IDs first. Lock parents in order and perform a current locked read or a conditional UPCOMING transition. Only the winner releases inventory. Race check-in, host removal and guest cancellation. Check every date against original stock.

### B05 · A rejected second edit can restore unconfirmed stock

**Open** · [RoomModifyService.java L113](https://github.com/tanishqsinghal527/Book-My-Stay/blob/de26980ac852187facd4816e57ff5b8dccd137e6/catalogueService/src/main/java/com/airbnb/airbnb/Services/Final/RoomService/RoomModifyService.java#L113) · [KafkaConsumer.java L178](https://github.com/tanishqsinghal527/Book-My-Stay/blob/de26980ac852187facd4816e57ff5b8dccd137e6/catalogueService/src/main/java/com/airbnb/airbnb/Consumer/KafkaConsumer.java#L178) · [BookingServiceGateway.java L46](https://github.com/tanishqsinghal527/Book-My-Stay/blob/de26980ac852187facd4816e57ff5b8dccd137e6/catalogueService/src/main/java/com/airbnb/airbnb/Gateway/BookingServiceGateway.java#L46) · [AvailabilityService.java L144](https://github.com/tanishqsinghal527/Book-My-Stay/blob/de26980ac852187facd4816e57ff5b8dccd137e6/bookingService/src/main/java/com/booking/booking/Services/AvailabilityService/AvailabilityService.java#L144)

With 10 confirmed and 8 sold, submit 5 then 4 before replies. The second write saves 5 as confirmed. The first rejection is stale and the second can restore 5 while Booking keeps 10. Missing inventory can also return HTTP success and every 409 is treated as a stock rejection. The host response does not expose the eventual error.

**Next check**  Keep requested and acknowledged quantities separate. Advance confirmed stock only on a matching applied result. Return typed outcomes, distinguish a missing master or unrelated conflict, and expose status through existing host responses. Test 10 → 5 → 4, then a valid 9.

### B06 · Late money can lose its refund record and authorization can confirm a stay

**Open** · [PaymentService.java L119](https://github.com/tanishqsinghal527/Book-My-Stay/blob/de26980ac852187facd4816e57ff5b8dccd137e6/bookingService/src/main/java/com/booking/booking/Services/BookingService/PaymentService.java#L119) · [PaymentService.java L153](https://github.com/tanishqsinghal527/Book-My-Stay/blob/de26980ac852187facd4816e57ff5b8dccd137e6/bookingService/src/main/java/com/booking/booking/Services/BookingService/PaymentService.java#L153) · [PaymentService.java L166](https://github.com/tanishqsinghal527/Book-My-Stay/blob/de26980ac852187facd4816e57ff5b8dccd137e6/bookingService/src/main/java/com/booking/booking/Services/BookingService/PaymentService.java#L166) · [PaymentService.java L180](https://github.com/tanishqsinghal527/Book-My-Stay/blob/de26980ac852187facd4816e57ff5b8dccd137e6/bookingService/src/main/java/com/booking/booking/Services/BookingService/PaymentService.java#L180) · [RefundService.java L28](https://github.com/tanishqsinghal527/Book-My-Stay/blob/de26980ac852187facd4816e57ff5b8dccd137e6/bookingService/src/main/java/com/booking/booking/Services/BookingService/RefundService.java#L28) · [PaymentService.java L95](https://github.com/tanishqsinghal527/Book-My-Stay/blob/de26980ac852187facd4816e57ff5b8dccd137e6/bookingService/src/main/java/com/booking/booking/Services/BookingService/PaymentService.java#L95)

The expired and unavailable paths save refund work then throw IllegalStateException in the same transaction. Default rollback undoes the work. An authorized payment is accepted as paid before capture. Order creation has no exclusive worker claim or recovery after a lost provider response. Binding does not recheck the hold. The remote verification call runs while holding the booking lock.

**Next check**  Persist a typed payment outcome and refund intent atomically. Return that result through a committed transaction before translating it into an HTTP conflict. Confirm only captured funds. Claim attempts, verify remotely outside long locks, recheck under ordered locks and reconcile lost callbacks or unknown orders. Use fake provider tests for timeout, authorization only, two initiations and a late capture. Query a new transaction after HTTP 409 for exactly one durable refund.

### B07 · Booking replay compares only part of the request

**Open** · [BookingService.java L72](https://github.com/tanishqsinghal527/Book-My-Stay/blob/de26980ac852187facd4816e57ff5b8dccd137e6/bookingService/src/main/java/com/booking/booking/Services/BookingService/BookingService.java#L72) · [BookingService.java L189](https://github.com/tanishqsinghal527/Book-My-Stay/blob/de26980ac852187facd4816e57ff5b8dccd137e6/bookingService/src/main/java/com/booking/booking/Services/BookingService/BookingService.java#L189) · [BookingService.java L228](https://github.com/tanishqsinghal527/Book-My-Stay/blob/de26980ac852187facd4816e57ff5b8dccd137e6/bookingService/src/main/java/com/booking/booking/Services/BookingService/BookingService.java#L228) · [BookingController.java L30](https://github.com/tanishqsinghal527/Book-My-Stay/blob/de26980ac852187facd4816e57ff5b8dccd137e6/bookingService/src/main/java/com/booking/booking/Controllers/BookingController.java#L30)

Changing guest name, phone or email leaves the fingerprint unchanged. A keyed retry can silently return the previous guest data. Two requests can both miss the initial lookup before stock changes. The losing request can fail before seeing the winning booking. Replay recalculates prices. Requests without a key remain unprotected.

**Next check**  Validate the key length and canonicalize all meaningful client fields. Claim the key before inventory work and resolve conflicts in a fresh transaction. Replay saved amounts and the same booking ID. Test concurrent identical requests for the last room and a changed guest with the same key.

### B08 · An insert failure can poison the transaction

**Race** · [RoomInventoryTxHelper.java L24](https://github.com/tanishqsinghal527/Book-My-Stay/blob/de26980ac852187facd4816e57ff5b8dccd137e6/bookingService/src/main/java/com/booking/booking/Services/AvailabilityService/RoomInventoryTxHelper.java#L24) · [RoomInventoryTxHelper.java L43](https://github.com/tanishqsinghal527/Book-My-Stay/blob/de26980ac852187facd4816e57ff5b8dccd137e6/bookingService/src/main/java/com/booking/booking/Services/AvailabilityService/RoomInventoryTxHelper.java#L43) · [AvailabilityService.java L139](https://github.com/tanishqsinghal527/Book-My-Stay/blob/de26980ac852187facd4816e57ff5b8dccd137e6/bookingService/src/main/java/com/booking/booking/Services/AvailabilityService/AvailabilityService.java#L139)

saveAndFlush exceptions are caught inside the failing transaction. A failed flush can leave it rollback-only. Calendar inserts swallow all integrity exceptions. The missing-row status path still locks before invoking a separate insert transaction, which can block under MySQL gap locking.

**Next check**  Use a contention-safe upsert and current read, or handle only the expected duplicate outside the failed transaction. Avoid nested insert transactions under a missing-row lock. Test simultaneous first activations and unrelated integrity errors on MySQL.

### B09 · Inventory, dates and the event receipt can commit separately

**Race** · [AvailabilityService.java L229](https://github.com/tanishqsinghal527/Book-My-Stay/blob/de26980ac852187facd4816e57ff5b8dccd137e6/bookingService/src/main/java/com/booking/booking/Services/AvailabilityService/AvailabilityService.java#L229) · [RoomInventoryTxHelper.java L43](https://github.com/tanishqsinghal527/Book-My-Stay/blob/de26980ac852187facd4816e57ff5b8dccd137e6/bookingService/src/main/java/com/booking/booking/Services/AvailabilityService/RoomInventoryTxHelper.java#L43) · [AvailabilityService.java L234](https://github.com/tanishqsinghal527/Book-My-Stay/blob/de26980ac852187facd4816e57ff5b8dccd137e6/bookingService/src/main/java/com/booking/booking/Services/AvailabilityService/AvailabilityService.java#L234)

The scheduled job now checks the full window. Master creation and calendar seeding still run in separate REQUIRES_NEW transactions. A failed outer event can leave active stock or dates behind. An equal-version retry may return before repair.

**Next check**  Apply master, version, missing nights and receipt in one transaction or keep the master unavailable until reconciliation. Inject failure after each step. Replay and require one row per date, unchanged sold quantities and one receipt.

### B10 · Reservation checks the locked master

**Implemented** · [CheckAvailabilityAndReserveStep.java L35](https://github.com/tanishqsinghal527/Book-My-Stay/blob/de26980ac852187facd4816e57ff5b8dccd137e6/bookingService/src/main/java/com/booking/booking/Services/BookingService/BookingSteps/CheckAvailabilityAndReserveStep.java#L35) · [BookingService.java L111](https://github.com/tanishqsinghal527/Book-My-Stay/blob/de26980ac852187facd4816e57ff5b8dccd137e6/bookingService/src/main/java/com/booking/booking/Services/BookingService/BookingService.java#L111)

The reserve step checks ACTIVE under a master lock and request rooms are sorted. In-flight Catalogue changes still depend on event delivery.

**Next check**  Race a reserve against a committed deactivation in Booking. Verify zero partial decrements. Monitor the delivery delay separately.

### B11 · Release mismatches produce durable repair tasks

**Implemented** · [CancelBookingReservation.java L49](https://github.com/tanishqsinghal527/Book-My-Stay/blob/de26980ac852187facd4816e57ff5b8dccd137e6/bookingService/src/main/java/com/booking/booking/Services/BookingService/BookingSteps/CancelBookingReservation.java#L49) · [BookingModifyingService.java L143](https://github.com/tanishqsinghal527/Book-My-Stay/blob/de26980ac852187facd4816e57ff5b8dccd137e6/bookingService/src/main/java/com/booking/booking/Services/BookingService/BookingModifyingService.java#L143)

Both unpaid and paid paths persist mismatches and distinguish retired inventory. This records the discrepancy. Operations still need to resolve outstanding tasks.

**Next check**  Delete one date in a disposable fixture, cancel twice and verify one actionable task. Document a safe reconciliation procedure.

### B12 · Malformed room lists can take different error paths

**Open** · [BookingService.java L72](https://github.com/tanishqsinghal527/Book-My-Stay/blob/de26980ac852187facd4816e57ff5b8dccd137e6/bookingService/src/main/java/com/booking/booking/Services/BookingService/BookingService.java#L72) · [BookingService.java L86](https://github.com/tanishqsinghal527/Book-My-Stay/blob/de26980ac852187facd4816e57ff5b8dccd137e6/bookingService/src/main/java/com/booking/booking/Services/BookingService/BookingService.java#L86) · [BookingService.java L233](https://github.com/tanishqsinghal527/Book-My-Stay/blob/de26980ac852187facd4816e57ff5b8dccd137e6/bookingService/src/main/java/com/booking/booking/Services/BookingService/BookingService.java#L233) · [PriceService.java L31](https://github.com/tanishqsinghal527/Book-My-Stay/blob/de26980ac852187facd4816e57ff5b8dccd137e6/bookingService/src/main/java/com/booking/booking/Services/PriceService.java#L31) · [BookingRequestValidator.java L14](https://github.com/tanishqsinghal527/Book-My-Stay/blob/de26980ac852187facd4816e57ff5b8dccd137e6/bookingService/src/main/java/com/booking/booking/Services/BookingService/BookingRequestValidator.java#L14)

Capacity and stay validation are shared. A null room with a key can fail in fingerprinting and be wrapped as a conflict. Without a key the create flow looks up the property before validating the room list. Quote checks structure first.

**Next check**  Run one structural validator before hashing or remote work. Test null elements, duplicate IDs and invalid quantities on both APIs, with and without a key. Require consistent 400 responses and no downstream call for malformed input.

### B13 · The history view has a different physical name

**Open** · [BookingViewEntity.java L24](https://github.com/tanishqsinghal527/Book-My-Stay/blob/de26980ac852187facd4816e57ff5b8dccd137e6/bookingService/src/main/java/com/booking/booking/Entities/BookingViewEntity.java#L24) · [V1__inventory_payment_and_view.sql L101](https://github.com/tanishqsinghal527/Book-My-Stay/blob/de26980ac852187facd4816e57ff5b8dccd137e6/migrations/bookingDb/V1__inventory_payment_and_view.sql#L101) · [BookingReadService.java L39](https://github.com/tanishqsinghal527/Book-My-Stay/blob/de26980ac852187facd4816e57ff5b8dccd137e6/bookingService/src/main/java/com/booking/booking/Services/BookingService/BookingReadService.java#L39)

The script creates BookingView. The normal Spring Boot naming strategy maps the entity to booking_view, just as BookingRooms maps to booking_rooms. With ddl-auto=update a separate empty table can mask the problem. Enum mapping and sorting improved.

**Next check**  Use booking_view explicitly on both sides, check existing tables and views without deleting data, and validate the schema after migration. Insert two lines and query both guest and host history with stable pagination.

### B14 · Parent booking after all rooms are cancelled

**Policy** · [BookingModifyingService.java L68](https://github.com/tanishqsinghal527/Book-My-Stay/blob/de26980ac852187facd4816e57ff5b8dccd137e6/bookingService/src/main/java/com/booking/booking/Services/BookingService/BookingModifyingService.java#L68) · [BookingModifyingService.java L119](https://github.com/tanishqsinghal527/Book-My-Stay/blob/de26980ac852187facd4816e57ff5b8dccd137e6/bookingService/src/main/java/com/booking/booking/Services/BookingService/BookingModifyingService.java#L119)

Overdue checkout and repeated checkout are handled. Cancelling the last paid line leaves the parent CONFIRMED. This can be intentional if that field records payment history.

**Next check**  Decide whether CONFIRMED means payment or live stay. Preserve payment history. Test partial and full cancellation and define what guests and hosts see. Do not invent a refund policy.

### B15 · History and replay still recompute paid amounts

**Open** · [PriceUtil.java L33](https://github.com/tanishqsinghal527/Book-My-Stay/blob/de26980ac852187facd4816e57ff5b8dccd137e6/bookingService/src/main/java/com/booking/booking/Util/PriceUtil.java#L33) · [BookingReadService.java L62](https://github.com/tanishqsinghal527/Book-My-Stay/blob/de26980ac852187facd4816e57ff5b8dccd137e6/bookingService/src/main/java/com/booking/booking/Services/BookingService/BookingReadService.java#L62) · [BookingService.java L197](https://github.com/tanishqsinghal527/Book-My-Stay/blob/de26980ac852187facd4816e57ff5b8dccd137e6/bookingService/src/main/java/com/booking/booking/Services/BookingService/BookingService.java#L197) · [BookingService.java L175](https://github.com/tanishqsinghal527/Book-My-Stay/blob/de26980ac852187facd4816e57ff5b8dccd137e6/bookingService/src/main/java/com/booking/booking/Services/BookingService/BookingService.java#L175)

The new decimal line columns help cancellation. History still adds doubles. An isolated Java 21 probe using PriceUtil and the history addition produced 1050.0700000000002 for one night at 1000.07, versus 1050.07 for the rounded line. This demonstrates representation drift, not an observed overcharge.

**Next check**  Use paise or BigDecimal through calculation and storage. Project the stored line amounts into history and replay. Keep explicit fallback for older rows. Compare quote, reservation, replay, payment and refund exactly.

## Catalogue and messaging

### C01 · Older events can revive or remove the wrong inventory

**Open** · [AvailabilityService.java L139](https://github.com/tanishqsinghal527/Book-My-Stay/blob/de26980ac852187facd4816e57ff5b8dccd137e6/bookingService/src/main/java/com/booking/booking/Services/AvailabilityService/AvailabilityService.java#L139) · [AvailabilityService.java L178](https://github.com/tanishqsinghal527/Book-My-Stay/blob/de26980ac852187facd4816e57ff5b8dccd137e6/bookingService/src/main/java/com/booking/booking/Services/AvailabilityService/AvailabilityService.java#L178) · [AvailabilityService.java L233](https://github.com/tanishqsinghal527/Book-My-Stay/blob/de26980ac852187facd4816e57ff5b8dccd137e6/bookingService/src/main/java/com/booking/booking/Services/AvailabilityService/AvailabilityService.java#L233) · [RoomEntity.java L80](https://github.com/tanishqsinghal527/Book-My-Stay/blob/de26980ac852187facd4816e57ff5b8dccd137e6/catalogueService/src/main/java/com/airbnb/airbnb/Entities/RoomEntity.java#L80)

INACTIVE v2 on a missing master is acknowledged without storing v2. ACTIVE v1 can then create stock. Delete never compares its incoming version with the master or the previous tombstone. A late delete can also lower a tombstone. Catalogue increments room versions in memory without a common lock on all writers.

**Next check**  Persist a per-room last-seen version even when inventory is absent. Reject stale deletes before cancellation. Preserve the maximum version atomically, serialize source increments and define legacy event handling. Test INACTIVE v2 before ACTIVE v1, DELETE v7 then DELETE v5 then ACTIVE v6, and concurrent price-independent stock and status changes.

### C02 · A receipt does not atomically claim the event

**Race** · [AvailabilityService.java L53](https://github.com/tanishqsinghal527/Book-My-Stay/blob/de26980ac852187facd4816e57ff5b8dccd137e6/bookingService/src/main/java/com/booking/booking/Services/AvailabilityService/AvailabilityService.java#L53) · [AvailabilityService.java L173](https://github.com/tanishqsinghal527/Book-My-Stay/blob/de26980ac852187facd4816e57ff5b8dccd137e6/bookingService/src/main/java/com/booking/booking/Services/AvailabilityService/AvailabilityService.java#L173) · [AvailabilityService.java L203](https://github.com/tanishqsinghal527/Book-My-Stay/blob/de26980ac852187facd4816e57ff5b8dccd137e6/bookingService/src/main/java/com/booking/booking/Services/AvailabilityService/AvailabilityService.java#L203) · [OutboxService.java L76](https://github.com/tanishqsinghal527/Book-My-Stay/blob/de26980ac852187facd4816e57ff5b8dccd137e6/catalogueService/src/main/java/com/airbnb/airbnb/Events/OutboxService.java#L76)

Event IDs now travel to Booking. Two deliveries can both pass existsById before the lock. Saving a receipt with an assigned ID after effects is insufficient to claim ownership, especially with separate inventory transactions.

**Next check**  Atomically insert or claim the event ID in the same transaction as all effects, handle a duplicate as success and validate its identity. Run simultaneous duplicate deletes and restart after commit before the HTTP response.

### C03 · Stale outbox callbacks are guarded

**Implemented** · [OutboxTransactionService.java L30](https://github.com/tanishqsinghal527/Book-My-Stay/blob/de26980ac852187facd4816e57ff5b8dccd137e6/catalogueService/src/main/java/com/airbnb/airbnb/Events/OutboxTransactionService.java#L30) · [OutboxEventRepository.java L49](https://github.com/tanishqsinghal527/Book-My-Stay/blob/de26980ac852187facd4816e57ff5b8dccd137e6/catalogueService/src/main/java/com/airbnb/airbnb/Repository/WriteRepositories/OutboxEventRepository.java#L49)

Success and failure updates require the active claim token and PROCESSING state.

**Next check**  Reclaim a timed-out row, complete the new claim, then fail the old one. Check final status and retry count.

### C04 · Redis write failures propagate

**Implemented** · [RedisWriteRepository.java L86](https://github.com/tanishqsinghal527/Book-My-Stay/blob/de26980ac852187facd4816e57ff5b8dccd137e6/catalogueService/src/main/java/com/airbnb/airbnb/Repository/ReadRepositories/RedisWriteRepository.java#L86) · [KafkaConsumer.java L253](https://github.com/tanishqsinghal527/Book-My-Stay/blob/de26980ac852187facd4816e57ff5b8dccd137e6/catalogueService/src/main/java/com/airbnb/airbnb/Consumer/KafkaConsumer.java#L253)

The mutation path throws on Redis connection failure. The consumer marks the receipt after mutation.

**Next check**  Disable Redis during invalidation and restore it. Verify retry and feed refresh before expiry.

### C05 · Important writes now enqueue durable cache and search work

**Implemented** · [OutboxService.java L102](https://github.com/tanishqsinghal527/Book-My-Stay/blob/de26980ac852187facd4816e57ff5b8dccd137e6/catalogueService/src/main/java/com/airbnb/airbnb/Events/OutboxService.java#L102) · [ActiveStatusService.java L69](https://github.com/tanishqsinghal527/Book-My-Stay/blob/de26980ac852187facd4816e57ff5b8dccd137e6/catalogueService/src/main/java/com/airbnb/airbnb/Services/Final/VerificationAndActiveStatusService/ActiveStatusService.java#L69) · [RoomModifyService.java L41](https://github.com/tanishqsinghal527/Book-My-Stay/blob/de26980ac852187facd4816e57ff5b8dccd137e6/catalogueService/src/main/java/com/airbnb/airbnb/Services/Final/RoomService/RoomModifyService.java#L41) · [AmenityService.java L107](https://github.com/tanishqsinghal527/Book-My-Stay/blob/de26980ac852187facd4816e57ff5b8dccd137e6/catalogueService/src/main/java/com/airbnb/airbnb/Services/Final/AmenityService/AmenityService.java#L107)

Source transactions now store separate Redis and search messages. The poller can recover missed callbacks. C06 covers stale fills separately.

**Next check**  Kill the service immediately after commit. Restart and verify both stores converge. Roll back another edit and verify no messages escape.

### C06 · An old cache fill can undo invalidation

**Open** · [RedisWriteRepository.java L35](https://github.com/tanishqsinghal527/Book-My-Stay/blob/de26980ac852187facd4816e57ff5b8dccd137e6/catalogueService/src/main/java/com/airbnb/airbnb/Repository/ReadRepositories/RedisWriteRepository.java#L35) · [RedisWriteRepository.java L112](https://github.com/tanishqsinghal527/Book-My-Stay/blob/de26980ac852187facd4816e57ff5b8dccd137e6/catalogueService/src/main/java/com/airbnb/airbnb/Repository/ReadRepositories/RedisWriteRepository.java#L112) · [KafkaConsumer.java L239](https://github.com/tanishqsinghal527/Book-My-Stay/blob/de26980ac852187facd4816e57ff5b8dccd137e6/catalogueService/src/main/java/com/airbnb/airbnb/Consumer/KafkaConsumer.java#L239) · [AmenityService.java L107](https://github.com/tanishqsinghal527/Book-My-Stay/blob/de26980ac852187facd4816e57ff5b8dccd137e6/catalogueService/src/main/java/com/airbnb/airbnb/Services/Final/AmenityService/AmenityService.java#L107) · [DeleteProperty.java L55](https://github.com/tanishqsinghal527/Book-My-Stay/blob/de26980ac852187facd4816e57ff5b8dccd137e6/catalogueService/src/main/java/com/airbnb/airbnb/Services/Final/PropertyService/AddPropertySteps/DeleteProperty.java#L55)

Lua compares incoming versions against a stored value. Invalidation deletes only the payload and ignores the revision header. A paused v4 writer can restore v4 after deactivation v5. Amenity deletion supplies no revision and property deletion can reuse the previous one.

**Next check**  Increment the aggregate revision atomically on all relevant edits and deletions. Consume the revision and use Lua to retain a deletion marker and reject stale fills, while allowing a valid current rebuild. Pause a fill, deactivate or delete, invalidate, then resume. Also test reactivation and a newer successful write.

### C07 · Mixed-price properties leak ineligible rooms

**Open** · [UserMapper.java L118](https://github.com/tanishqsinghal527/Book-My-Stay/blob/de26980ac852187facd4816e57ff5b8dccd137e6/catalogueService/src/main/java/com/airbnb/airbnb/Mappers/UserMapper.java#L118) · [UserMapper.java L220](https://github.com/tanishqsinghal527/Book-My-Stay/blob/de26980ac852187facd4816e57ff5b8dccd137e6/catalogueService/src/main/java/com/airbnb/airbnb/Mappers/UserMapper.java#L220) · [RedisMapper.java L88](https://github.com/tanishqsinghal527/Book-My-Stay/blob/de26980ac852187facd4816e57ff5b8dccd137e6/catalogueService/src/main/java/com/airbnb/airbnb/Mappers/RedisMapper.java#L88) · [PropertyService.java L46](https://github.com/tanishqsinghal527/Book-My-Stay/blob/de26980ac852187facd4816e57ff5b8dccd137e6/bookingService/src/main/java/com/booking/booking/Services/PropertyService.java#L46)

The property detail check requires at least one eligible room. Both detail mappers still include every active verified room even if its price is zero. The Booking check also omits price. A valid room can hide a zero-price legacy sibling in tests that check only the parent.

**Next check**  Use one per-room eligibility rule on both detail paths and enforce a positive price in Booking. Test one positive and one zero-price active verified room on a cache hit, miss, quote and reserve.

### C08 · The parent lock comes after loading the room

**Race** · [ActiveStatusService.java L76](https://github.com/tanishqsinghal527/Book-My-Stay/blob/de26980ac852187facd4816e57ff5b8dccd137e6/catalogueService/src/main/java/com/airbnb/airbnb/Services/Final/VerificationAndActiveStatusService/ActiveStatusService.java#L76) · [RoomEntity.java L62](https://github.com/tanishqsinghal527/Book-My-Stay/blob/de26980ac852187facd4816e57ff5b8dccd137e6/catalogueService/src/main/java/com/airbnb/airbnb/Entities/RoomEntity.java#L62) · [RoomReadService.java L39](https://github.com/tanishqsinghal527/Book-My-Stay/blob/de26980ac852187facd4816e57ff5b8dccd137e6/catalogueService/src/main/java/com/airbnb/airbnb/Services/Final/RoomService/RoomReadService.java#L39)

Parent checks improved. Initial findById loads the room and its eager parent before the parent lock. A second findById can return the same managed state after another transaction updates it.

**Next check**  Project only the parent ID, then lock the parent and load a fresh locked room in a consistent order. Race room activation against property deactivation on MySQL. Check both stored statuses and emitted versions.

### C09 · A truncated registration can be treated as complete

**Open** · [RegistrationStepStatusService.java L76](https://github.com/tanishqsinghal527/Book-My-Stay/blob/de26980ac852187facd4816e57ff5b8dccd137e6/catalogueService/src/main/java/com/airbnb/airbnb/Services/Final/RegistrationStepStatusService/RegistrationStepStatusService.java#L76) · [RegistrationStepStatusService.java L91](https://github.com/tanishqsinghal527/Book-My-Stay/blob/de26980ac852187facd4816e57ff5b8dccd137e6/catalogueService/src/main/java/com/airbnb/airbnb/Services/Final/RegistrationStepStatusService/RegistrationStepStatusService.java#L91) · [CancelRoomRegistration.java L58](https://github.com/tanishqsinghal527/Book-My-Stay/blob/de26980ac852187facd4816e57ff5b8dccd137e6/catalogueService/src/main/java/com/airbnb/airbnb/Services/Final/RoomService/Steps/CancelRoomRegistration.java#L58)

Cancellation precedence and step locking improved. All existing rows being complete still suffices even when the terminal step is missing. That can also block cancellation of a damaged registration.

**Next check**  Check the required persisted steps for each registration type against the configured flow. Treat incomplete sets explicitly. Remove the terminal step in a fixture and race final completion against cancellation.

### C10 · Search still performs one cache lookup per result

**Open** · [PropertyReadService.java L151](https://github.com/tanishqsinghal527/Book-My-Stay/blob/de26980ac852187facd4816e57ff5b8dccd137e6/catalogueService/src/main/java/com/airbnb/airbnb/Services/Final/PropertyService/PropertyReadService.java#L151) · [PropertyReadService.java L186](https://github.com/tanishqsinghal527/Book-My-Stay/blob/de26980ac852187facd4816e57ff5b8dccd137e6/catalogueService/src/main/java/com/airbnb/airbnb/Services/Final/PropertyService/PropertyReadService.java#L186) · [PropertyReadService.java L64](https://github.com/tanishqsinghal527/Book-My-Stay/blob/de26980ac852187facd4816e57ff5b8dccd137e6/catalogueService/src/main/java/com/airbnb/airbnb/Services/Final/PropertyService/PropertyReadService.java#L64)

Dashboard registration queries are batched and history has stable sorting. Search still loops over IDs and calls Redis and potentially MySQL individually. This is a performance gap.

**Next check**  Batch cache reads and load misses in a bounded query plan. Restore search order. Compare query and cache round trips for one and fifty IDs.

### C11 · Missing properties now yield explicit 404

**Implemented** · [PropertyReadService.java L198](https://github.com/tanishqsinghal527/Book-My-Stay/blob/de26980ac852187facd4816e57ff5b8dccd137e6/catalogueService/src/main/java/com/airbnb/airbnb/Services/Final/PropertyService/PropertyReadService.java#L198) · [Gateway.java L44](https://github.com/tanishqsinghal527/Book-My-Stay/blob/de26980ac852187facd4816e57ff5b8dccd137e6/bookingService/src/main/java/com/booking/booking/Gateway/Gateway.java#L44) · [PropertyService.java L57](https://github.com/tanishqsinghal527/Book-My-Stay/blob/de26980ac852187facd4816e57ff5b8dccd137e6/bookingService/src/main/java/com/booking/booking/Services/PropertyService.java#L57)

Missing or incomplete properties get a 404. The former special EOF catch is gone. A successful response with an empty body still deserves a separate contract test.

**Next check**  Test 404, malformed JSON, timeout and empty 2xx separately. Treat an unexpected empty success as downstream failure if the contract requires a body.

## Authentication and gateway

### A01 · Duplicate email reaches the wrong HTTP handler

**Open** · [RegisterService.java L53](https://github.com/tanishqsinghal527/Book-My-Stay/blob/de26980ac852187facd4816e57ff5b8dccd137e6/authService/src/main/java/com/authService/authService/Service/RegisterService.java#L53) · [RegisterService.java L67](https://github.com/tanishqsinghal527/Book-My-Stay/blob/de26980ac852187facd4816e57ff5b8dccd137e6/authService/src/main/java/com/authService/authService/Service/RegisterService.java#L67) · [GlobalExceptionHandler.java L17](https://github.com/tanishqsinghal527/Book-My-Stay/blob/de26980ac852187facd4816e57ff5b8dccd137e6/authService/src/main/java/com/authService/authService/Exceptions/GlobalExceptionHandler.java#L17) · [AuthSecurityFixesTest.java L74](https://github.com/tanishqsinghal527/Book-My-Stay/blob/de26980ac852187facd4816e57ff5b8dccd137e6/authService/src/test/java/com/authService/authService/AuthSecurityFixesTest.java#L74)

Locale.ROOT normalization is present. Both duplicate cases use InvalidException, which maps to 400. The new 409 handler never sees the caught duplicate. The catch labels any integrity violation as duplicate email. The test asserts the exception type only.

**Next check**  Map just the email uniqueness violation and the precheck to one domain conflict. Preserve 400 for invalid input. Test concurrent normalized registration through HTTP for one success and one 409.

### A02 · Current roles and serialized writes

**Implemented** · [UserHeaderFilter.java L89](https://github.com/tanishqsinghal527/Book-My-Stay/blob/de26980ac852187facd4816e57ff5b8dccd137e6/authService/src/main/java/com/authService/authService/APIGateway/UserHeaderFilter.java#L89) · [RegisterService.java L127](https://github.com/tanishqsinghal527/Book-My-Stay/blob/de26980ac852187facd4816e57ff5b8dccd137e6/authService/src/main/java/com/authService/authService/Service/RegisterService.java#L127) · [RegisterService.java L144](https://github.com/tanishqsinghal527/Book-My-Stay/blob/de26980ac852187facd4816e57ff5b8dccd137e6/authService/src/main/java/com/authService/authService/Service/RegisterService.java#L144) · [UserRepo.java L19](https://github.com/tanishqsinghal527/Book-My-Stay/blob/de26980ac852187facd4816e57ff5b8dccd137e6/authService/src/main/java/com/authService/authService/Repositories/UserRepo.java#L19)

The gateway reads current DB roles. Role changes lock the user and removal of the final role is guarded.

**Next check**  Reuse a token across promotion and removal. Compare gateway headers with profile output and race two assignments.

## Image service

### I01 · Concurrent uploads reread a failed persistence context

**Race** · [ImageService.java L95](https://github.com/tanishqsinghal527/Book-My-Stay/blob/de26980ac852187facd4816e57ff5b8dccd137e6/ImageService/src/main/java/com/ImageService/ImageService/Service/ImageService.java#L95) · [ImageService.java L119](https://github.com/tanishqsinghal527/Book-My-Stay/blob/de26980ac852187facd4816e57ff5b8dccd137e6/ImageService/src/main/java/com/ImageService/ImageService/Service/ImageService.java#L119) · [ImageService.java L127](https://github.com/tanishqsinghal527/Book-My-Stay/blob/de26980ac852187facd4816e57ff5b8dccd137e6/ImageService/src/main/java/com/ImageService/ImageService/Service/ImageService.java#L127)

Trimming and tuple uniqueness improved. The loser catches a flush failure and queries again inside the same transaction, which may already be rollback-only.

**Next check**  Claim the normalized tuple in a short transaction. Read the winner in a clean transaction after a duplicate. Test parallel whitespace variants against MySQL with a fake uploader.

### I02 · Cloudinary work can outlive the database transaction

**Open** · [ImageService.java L141](https://github.com/tanishqsinghal527/Book-My-Stay/blob/de26980ac852187facd4816e57ff5b8dccd137e6/ImageService/src/main/java/com/ImageService/ImageService/Service/ImageService.java#L141) · [ImageService.java L170](https://github.com/tanishqsinghal527/Book-My-Stay/blob/de26980ac852187facd4816e57ff5b8dccd137e6/ImageService/src/main/java/com/ImageService/ImageService/Service/ImageService.java#L170) · [ImageService.java L184](https://github.com/tanishqsinghal527/Book-My-Stay/blob/de26980ac852187facd4816e57ff5b8dccd137e6/ImageService/src/main/java/com/ImageService/ImageService/Service/ImageService.java#L184) · [ValidateService.java L50](https://github.com/tanishqsinghal527/Book-My-Stay/blob/de26980ac852187facd4816e57ff5b8dccd137e6/ImageService/src/main/java/com/ImageService/ImageService/Service/ValidateService.java#L50)

PENDING and DELETE_PENDING are flushed inside the remote operation’s transaction. A commit failure after upload bypasses the method’s catch. A successful destroy followed by rollback can leave an ACTIVE record with no asset. A new reference may race cleanup.

**Next check**  Commit the claim before remote work. Use a stable asset identity, guard references during deletion, finalize in a second transaction and reconcile abandoned work. Inject failures after remote success and race a new reference.

### I03 · Format checks and advertised support diverge

**Open** · [ImageService.java L35](https://github.com/tanishqsinghal527/Book-My-Stay/blob/de26980ac852187facd4816e57ff5b8dccd137e6/ImageService/src/main/java/com/ImageService/ImageService/Service/ImageService.java#L35) · [ImageService.java L81](https://github.com/tanishqsinghal527/Book-My-Stay/blob/de26980ac852187facd4816e57ff5b8dccd137e6/ImageService/src/main/java/com/ImageService/ImageService/Service/ImageService.java#L81) · [build.gradle L30](https://github.com/tanishqsinghal527/Book-My-Stay/blob/de26980ac852187facd4816e57ff5b8dccd137e6/ImageService/build.gradle#L30)

The MIME allowlist and decode check are separate. Decodable bytes of another format can pass. Dimensions are checked only after full decoding. WebP is listed but the isolated Java 21 runtime had no WebP reader and the build declares no explicit plugin.

**Next check**  Verify actual reader format against the allowlist and MIME, inspect dimensions and pixel count first, then decode. Include a supported WebP reader or align advertised formats. Test genuine WebP, mislabeled PNG, invalid data and multipart boundaries.

## Data and deployment

### D01 · Per-database scripts cannot bootstrap empty schemas

**Open** · [V1__inventory_payment_and_view.sql L62](https://github.com/tanishqsinghal527/Book-My-Stay/blob/de26980ac852187facd4816e57ff5b8dccd137e6/migrations/bookingDb/V1__inventory_payment_and_view.sql#L62) · [V1__outbox_and_constraints.sql L1](https://github.com/tanishqsinghal527/Book-My-Stay/blob/de26980ac852187facd4816e57ff5b8dccd137e6/migrations/catalogueDb/V1__outbox_and_constraints.sql#L1) · [V1__auth_constraints.sql L1](https://github.com/tanishqsinghal527/Book-My-Stay/blob/de26980ac852187facd4816e57ff5b8dccd137e6/migrations/authDb/V1__auth_constraints.sql#L1) · [V1__image_constraints.sql L1](https://github.com/tanishqsinghal527/Book-My-Stay/blob/de26980ac852187facd4816e57ff5b8dccd137e6/migrations/imageDb/V1__image_constraints.sql#L1)

Each script assumes existing base tables. For example, an empty bookingDb reaches ALTER TABLE booking without creating booking. The procedures can also remain after an interrupted call. ddl-auto=update makes the outcome dependent on startup order.

**Next check**  Provide a tested baseline and versioned upgrades for all four schemas, including legacy holds and the correct history view. Preflight duplicate rows and preserve pending events. Test empty, previous, interrupted and already migrated schemas before switching to validation.

### D02 · Image DB address is configurable

**Implemented** · [application.properties L4](https://github.com/tanishqsinghal527/Book-My-Stay/blob/de26980ac852187facd4816e57ff5b8dccd137e6/ImageService/src/main/resources/application.properties#L4) · [Docker-Compose.yml L78](https://github.com/tanishqsinghal527/Book-My-Stay/blob/de26980ac852187facd4816e57ff5b8dccd137e6/Docker-Compose.yml#L78)

The local datasource retains localhost and Compose supplies IMAGE_DB_URL plus host mapping.

**Next check**  Check an isolated imageDb metadata round trip from inside the container.

### D03 · Compose still requires unconfigured dependencies

**Open** · [Docker-Compose.yml L8](https://github.com/tanishqsinghal527/Book-My-Stay/blob/de26980ac852187facd4816e57ff5b8dccd137e6/Docker-Compose.yml#L8) · [Docker-Compose.yml L52](https://github.com/tanishqsinghal527/Book-My-Stay/blob/de26980ac852187facd4816e57ff5b8dccd137e6/Docker-Compose.yml#L52) · [Dockerfile L1](https://github.com/tanishqsinghal527/Book-My-Stay/blob/de26980ac852187facd4816e57ff5b8dccd137e6/bookingService/Dockerfile#L1)

Default services reference redis and elasticsearch, both behind the infra profile. Even with that profile, kafka is referenced without a broker service. MySQL is external and Dockerfiles expect prebuilt jars. The new network is a project bridge.

**Next check**  Supply a documented working external setup or a complete development profile, including broker DNS and readiness, database setup and bootJar builds. Test from a clean checkout with docker compose config and service health checks.

## Additional finding outside the original 34

### N01 · Availability lists include historical dates

**Open** · [AvailabilityRepo.java L16](https://github.com/tanishqsinghal527/Book-My-Stay/blob/de26980ac852187facd4816e57ff5b8dccd137e6/bookingService/src/main/java/com/booking/booking/Repositories/AvailabilityRepo.java#L16) · [AvailabilityService.java L77](https://github.com/tanishqsinghal527/Book-My-Stay/blob/de26980ac852187facd4816e57ff5b8dccd137e6/bookingService/src/main/java/com/booking/booking/Services/AvailabilityService/AvailabilityService.java#L77) · [AvailabilityService.java L91](https://github.com/tanishqsinghal527/Book-My-Stay/blob/de26980ac852187facd4816e57ff5b8dccd137e6/bookingService/src/main/java/com/booking/booking/Services/AvailabilityService/AvailabilityService.java#L91)

The public available and unavailable queries filter quantities but apply no date bound or sorting. The unavailable path also skips the active-master check. Existing historical rows can surface as current dates.

**Next check**  For the booking calendar, filter from a consistent business date to the agreed horizon and sort. Define the inactive response consistently. Test yesterday, today, sold-out nights and a retired room.
