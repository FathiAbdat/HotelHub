# HotelHub Design Document

Advanced Software Engineering - Final Project  
An-Najah National University  
Version 1.0 - 5 December 2026

> Team members: replace this line with the names and student IDs before submission.

## 1. Executive summary

HotelHub replaces the supplied monolithic booking program with a framework-free Java 17 domain.
The implementation uses constructor injection, immutable value objects, repository ports, custom
exceptions and eight explicit design patterns. The original legacy program and payment SDK remain
unchanged. The console supports Receptionist, Housekeeping and Manager roles, while the automated
acceptance runner checks all 24 scenarios in Appendix A.

## 2. Part A - Legacy diagnosis

| # | File / method | Problem | Principle or smell | Consequence |
|---:|---|---|---|---|
| 1 | `HotelManager` | Booking, pricing, persistence, email, receipts, cancellation, reports and housekeeping are combined. | SRP | Any feature change risks unrelated behavior and the class is difficult to test. |
| 2 | `HotelService` | One broad interface contains booking, cleaning, reports and promotions. | ISP | Implementers depend on operations they do not use. |
| 3 | `HousekeepingStaff` | Throws for booking/cancellation and silently ignores reporting/email methods. | LSP / ISP | Substitution through `HotelService` can fail at runtime or silently do nothing. |
| 4 | `HotelManager` fields | Directly constructs `MySqlDatabase` and `EmailSender`. | DIP / hidden dependencies | Infrastructure cannot be replaced in tests or configuration. |
| 5 | `bookRoom` pricing switch | Room charges are selected with a type switch. | OCP | Every new room type requires editing the central booking algorithm. |
| 6 | `MaintenanceRoom` | Overrides valid `Room` operations only to throw exceptions. | LSP | Code accepting `Room` cannot safely use every subtype. |
| 7 | `bookings: Map<Integer,String>` | Booking data is encoded as comma-separated strings. | Primitive obsession | Field order is fragile, validation is absent and parsing is repeated. |
| 8 | `Room.price`, totals and refunds | Money is represented by `double`. | Precision bug / domain modelling | Binary floating-point can produce incorrect financial totals. |
| 9 | Pricing and cancellation methods | Rates, VAT, limits and discounts are magic numbers. | Maintainability smell | Rules are duplicated, unexplained and easy to change inconsistently. |
| 10 | `LocalDate.now()` | System time is read inside pricing. | DIP / hidden dependency | Summer and refund rules cannot be tested deterministically. |
| 11 | `MySqlDatabase.TABLE` | Static mutable storage is shared globally. | Encapsulation / global state | Tests influence one another and concurrent behavior is unsafe. |
| 12 | Most methods | Errors are printed and `-1` is returned instead of typed failures. | Poor error handling | Callers cannot reliably distinguish or recover from failure causes. |
| 13 | `isBooked` | A room is treated as booked forever; booking dates do not exist. | Missing domain rule | Future stays and boundary-date bookings cannot be represented correctly. |
| 14 | `Room.clean` | Public mutable field bypasses business transitions. | Encapsulation | Any caller can create an impossible room state. |
| 15 | `generateMonthlyReport` | File I/O and report calculation are fixed in the manager. | SRP / DIP | Output cannot be redirected, and reporting cannot evolve independently. |

All five SOLID principles are represented: SRP in rows 1 and 15, OCP in row 5, LSP in rows 3 and
6, ISP in rows 2 and 3, and DIP in rows 4, 10 and 15.

### 2.1 Three representative problems and their fixes

#### A. Type switch in pricing

Legacy code:

```java
switch (roomType) {
    case "DOUBLE": total = total + 10 * nights; break;
    case "SUITE": total = total + 30 * nights + 25; break;
}
```

New design: each `Room` subtype implements `chargeFor(DateRange)`. The loader asks a registered
`RoomCreator` to construct the subtype, so adding a room type adds a creator and subtype without
changing the loader or booking service.

#### B. Concrete infrastructure dependencies

Legacy code:

```java
private MySqlDatabase db = new MySqlDatabase();
private EmailSender email = new EmailSender();
```

New design: `BookingService` receives repository, payment, pricing, event and clock abstractions in
its constructor. `Main` is the only production composition root. Tests use fresh in-memory
repositories and fixed clocks.

#### C. Fat service interface

Legacy code:

```java
public interface HotelService {
    int bookRoom(...);
    void cleanRoom(int roomNumber);
    void generateMonthlyReport();
    void sendPromotionalEmails(List<String> emails);
}
```

New design: focused services and interfaces separate booking, housekeeping, reporting, payment,
events and repositories. No class has an irrelevant method, and no implementation needs an
unsupported-operation placeholder.

## 3. Part B - Requirements and design

### 3.1 Domain decisions

- `Money`, `DateRange` and `Email` are immutable value objects.
- Monetary inputs and outputs use `BigDecimal`; only final totals and refunds are rounded to scale 2
  with `HALF_UP`. Intermediate pricing policy multiplications are not rounded.
- A room's physical status is independent of date availability. `MAINTENANCE` blocks reservation,
  while `DIRTY` blocks check-in until housekeeping completes its task.
- `DateRange.overlaps` uses half-open intervals `[checkIn, checkOut)`, which accepts a new stay on a
  previous stay's check-out date.
- A booking stores the calculated total and policy name at creation, so later policy changes do not
  alter existing bookings.
- A successful payment stores its provider ID and transaction ID. Cancellation uses that original
  provider even if the manager later switches the active provider.
- `Clock` is injected into every date-sensitive service.

### 3.2 Package structure

| Package | Responsibility |
|---|---|
| `model` | Guests, rooms, statuses and immutable value objects |
| `booking` | Booking aggregate, builder and lifecycle states |
| `pricing` | Base calculation, decorators, pricing/refund strategies |
| `factory` | Extensible room creation and file loading |
| `repository` | Persistence ports and in-memory adapters |
| `payment` | Hotel payment port, adapters, registry and configuration |
| `notification` | Booking events, subject and observers |
| `housekeeping` | Cleaning tasks and room cleaning workflow |
| `service` | Booking application use cases |
| `command` | Receptionist commands and undo/redo history |
| `report` | Occupancy/revenue calculation and text export |
| `app` | Console UI, environment and acceptance runner |

### 3.3 Final class diagram

The authoritative PlantUML model is `HotelHub_Class_Diagram.puml`. It is organized by package,
shows important attributes and methods, labels all pattern roles, and includes association
multiplicities. The diagram source is maintained manually with the code rather than generated from
bytecode.

## 4. Part C - Pattern justifications

### 4.1 Factory Method - room creation

```text
RoomCreator <<Creator>> <|-- SingleRoomCreator <<Concrete Creator>> ..> SingleRoom
RoomFileLoader --> RoomFactoryRegistry --> RoomCreator
```

The loader must understand file syntax but must not know concrete room constructors. Each
`RoomCreator` subclass implements the factory method. Without this pattern the loader would contain
a growing type switch. The trade-off is one small creator class and registration entry per room type.

### 4.2 Builder - booking creation

```text
BookingBuilder <<Builder>> ..> Booking <<Product>>
BookingBuilder --> PricingPolicy
```

Bookings combine required guest/room/dates with several optional extras and requests. Fluent builder
methods keep construction readable and `build()` validates required data and performs one price
calculation. A telescoping constructor would be error-prone. The trade-off is a temporary mutable
builder, while the resulting booking has controlled state transitions.

### 4.3 Strategy - pricing and refunds

```text
PricingPolicy <<Strategy>> <|.. StandardPricingPolicy
PricingPolicy <|.. RamadanOfferPricingPolicy
RefundPolicy <<Strategy>> <|.. StandardRefundPolicy
RefundPolicy <|.. NoRefundPolicy
```

Policies vary independently from booking workflow. The manager can replace the active pricing
strategy at runtime; the booking stores the already calculated amount. Refund behavior is likewise a
strategy. Without these interfaces, conditionals would spread through the booking service. The
trade-off is additional small objects and explicit configuration.

### 4.4 Decorator - optional extras

```text
PriceCalculator <|.. BaseRoomPriceCalculator
PriceCalculator <|.. PriceDecorator
PriceDecorator <|-- ExtraBedDecorator / AirportPickupDecorator / LateCheckoutDecorator
```

Extras must be combinable in any order. Each decorator adds its charge while preserving the common
calculator interface. Subclassing every possible extras combination would grow exponentially. The
trade-off is a chain of small objects that may require debugging through several delegates.

### 4.5 Adapter - payment providers

```text
PaymentGateway <<Target>> <|.. PayFastAdapter ..> PayFastClient
PaymentGateway <|.. GlobalPayAdapter ..> GlobalPayGateway
```

The SDKs disagree on amount units and error behavior. Adapters translate cents/error codes and
`BigDecimal`/exceptions into one `PaymentGateway` contract, preventing SDK details from leaking into
services. Without adapters the service would branch by provider. The trade-off is a translation class
per SDK and the need to preserve provider-specific transaction metadata.

### 4.6 State - booking lifecycle

```text
Booking *-- BookingState <<State>>
BookingState <|.. PendingState / ConfirmedState / CheckedInState
BookingState <|.. CheckedOutState / CancelledState / NoShowState
```

Every state decides which actions are legal and performs its own next transition. This removes a
central status switch and gives invalid operations consistent custom exceptions. The trade-off is six
state classes, but transitions remain local and explainable.

### 4.7 Observer - booking events

```text
BookingEventPublisher <<Subject>> o-- BookingEventListener <<Observer>>
BookingEventListener <|.. Email / SMS / Housekeeping / Audit listeners
```

Booking use cases publish events without naming notification channels. Listeners can be added or
removed independently, and SMS naturally ignores guests without phones. Direct calls from the
booking aggregate would couple it to infrastructure. The trade-off is that event ordering and
side-effects must be understood; this implementation uses synchronous, deterministic delivery.

### 4.8 Command - receptionist undo and redo

```text
CommandHistory <<Invoker>> o-- Command <<Command>>
Command <|.. CreateBookingCommand / CheckInCommand / CheckOutCommand / CancelBookingCommand
```

Receptionist actions are objects with `execute()` and `undo()`. `CommandHistory` maintains separate
undo and redo stacks and writes execute/undo/redo activity to the audit log. Check-out undo restores
the booking, room and housekeeping task consistently. A refunded cancellation refuses undo because
money has already left the system. The trade-off is snapshot/reversal logic in each command.

## 5. Important business workflows

### 5.1 Price calculation order

1. A polymorphic room charge is wrapped by zero or more extras decorators.
2. The active pricing strategy adjusts the unrounded subtotal.
3. VAT factor `1.16` is applied.
4. `Money.from` rounds the final result to two decimals using `HALF_UP`.

### 5.2 Booking lifecycle

```text
PENDING --successful payment--> CONFIRMED --check-in date--> CHECKED_IN
CHECKED_IN --check out--> CHECKED_OUT
PENDING --cancel--> CANCELLED
CONFIRMED --cancel/refund--> CANCELLED
CONFIRMED --on/after arrival date--> NO_SHOW
```

The payment adapter is called before transition to `CONFIRMED`, so a decline leaves the booking
`PENDING`. Check-out sets the room `DIRTY`; the housekeeping observer creates a task. Completing that
task sets the room `AVAILABLE`.

### 5.3 Reporting

Occupancy uses booked room-nights intersecting the selected month divided by room count times days
in the month. Revenue is successful payments minus recorded refunds. The report is printed and sent
through a `ReportExporter`; the supplied exporter writes a text file.

## 6. Verification

The project compiles with JDK 17 and no third-party runtime dependencies. The acceptance command is:

```powershell
.\scripts\acceptance.ps1
```

Observed result: **24/24 scenarios passed**, covering P1-P5, Y1-Y3, R1-R5, L1-L8 and U1-U3.
The tests use isolated in-memory environments and fixed clocks, including the exact totals 174.00,
231.42, 1702.56, 266.22 and 3784.50.

## 7. Part D - Change Impact Report

**Status: pending instructor announcement.** The project brief intentionally does not state the day-5
change request, so inventing and implementing one would not satisfy Part D. When it is announced:

1. Tag the current baseline as `v1.0`.
2. Implement the change, preferably through new strategy, decorator, adapter, observer, command or
   factory classes plus a small composition-root registration.
3. Add tests and rerun all 24 baseline scenarios.
4. Record `git diff v1.0..HEAD --stat` here.
5. Explain which decisions helped, what was difficult and what should be redesigned.
6. Tag the completed version as `v1.1`.

### Diff stat

```text
To be inserted after the instructor provides the change request.
```

### Design impact reflection

To be completed with evidence from the actual change; no impact claims are fabricated in advance.

## 8. Contribution statement

Replace the placeholders before submission:

- **Student 1:** responsibilities and reviewed pull requests.
- **Student 2:** responsibilities and reviewed pull requests.
- **Student 3 (if applicable):** responsibilities and reviewed pull requests.

All team members must understand the entire design and be able to explain or modify any part during
the project discussion.

## 9. AI usage statement

AI assistance was used to help analyze the supplied requirements, propose the architecture, draft
implementation and documentation, and run automated checks. The team is responsible for reviewing,
understanding, testing and explaining every submitted line. No code was copied from another student
team. The instructor should be told this usage according to the course integrity policy.

## 10. Submission checklist

- [x] Legacy code and payment SDK preserved unchanged.
- [x] Java 17 implementation and role-based console menu.
- [x] Eight required patterns and SOLID-oriented design.
- [x] Appendix A runner with 24 passing scenarios.
- [x] README and PlantUML class diagram source.
- [x] Design document sections for diagnosis, architecture and pattern justifications.
- [ ] Replace team/contribution placeholders.
- [ ] Insert and implement the instructor's Part D change request.
- [ ] Create reviewed feature-branch pull requests and meaningful commits.
- [ ] Tag `v1.0` before and `v1.1` after the actual change request.
