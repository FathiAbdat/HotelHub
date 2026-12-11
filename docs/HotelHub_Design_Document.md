# HotelHub Design Document

Advanced Software Engineering - Final Project  
An-Najah National University  
Base project - revised 11 December 2026

> Team: Fathi Abdat (FathiAbdat), Tasnim (Tasneemdaraghmeh), and Tasbeeh (TAH-code).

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


### Class detail: com.thirdparty

![Class detail](diagrams/com-thirdparty.png)

### Class detail: hotelhub.app

![Class detail](diagrams/hotelhub-app.png)

### Class detail: hotelhub.audit

![Class detail](diagrams/hotelhub-audit.png)

### Class detail: hotelhub.booking

![Class detail](diagrams/hotelhub-booking.png)

### Class detail: hotelhub.command

![Class detail](diagrams/hotelhub-command.png)

### Class detail: hotelhub.exception

![Class detail](diagrams/hotelhub-exception.png)

### Class detail: hotelhub.factory

![Class detail](diagrams/hotelhub-factory.png)

### Class detail: hotelhub.housekeeping

![Class detail](diagrams/hotelhub-housekeeping.png)

### Class detail: hotelhub.model

![Class detail](diagrams/hotelhub-model.png)

### Class detail: hotelhub.notification

![Class detail](diagrams/hotelhub-notification.png)

### Class detail: hotelhub.payment

![Class detail](diagrams/hotelhub-payment.png)

### Class detail: hotelhub.pricing

![Class detail](diagrams/hotelhub-pricing.png)

### Class detail: hotelhub.report

![Class detail](diagrams/hotelhub-report.png)

### Class detail: hotelhub.repository

![Class detail](diagrams/hotelhub-repository.png)

### Class detail: hotelhub.service

![Class detail](diagrams/hotelhub-service.png)

### Class detail: hotelhub

![Class detail](diagrams/hotelhub.png)

## 4. Part C - Pattern justifications

### 4.1 Factory Method - room creation

![Factory pattern](diagrams/pattern-factory.png)

The loader must understand file syntax but must not know concrete room constructors. Each
`RoomCreator` subclass implements the factory method. Without this pattern the loader would contain
a growing type switch. The trade-off is one small creator class and registration entry per room type.

### 4.2 Builder - booking creation

![Builder pattern](diagrams/pattern-builder.png)

Bookings combine required guest/room/dates with several optional extras and requests. Fluent builder
methods keep construction readable and `build()` validates required data and performs one price
calculation. A telescoping constructor would be error-prone. The trade-off is a temporary mutable
builder, while the resulting booking has controlled state transitions.

### 4.3 Strategy - pricing and refunds

![Strategy pattern](diagrams/pattern-strategy.png)

Policies vary independently from booking workflow. The manager can replace the active pricing
strategy at runtime; the booking stores the already calculated amount. Refund behavior is likewise a
strategy. Without these interfaces, conditionals would spread through the booking service. The
trade-off is additional small objects and explicit configuration.

### 4.4 Decorator - optional extras

![Decorator pattern](diagrams/pattern-decorator.png)

Extras must be combinable in any order. Each decorator adds its charge while preserving the common
calculator interface. Subclassing every possible extras combination would grow exponentially. The
trade-off is a chain of small objects that may require debugging through several delegates.

### 4.5 Adapter - payment providers

![Adapter pattern](diagrams/pattern-adapter.png)

The SDKs disagree on amount units and error behavior. Adapters translate cents/error codes and
`BigDecimal`/exceptions into one `PaymentGateway` contract, preventing SDK details from leaking into
services. Without adapters the service would branch by provider. The trade-off is a translation class
per SDK and the need to preserve provider-specific transaction metadata.

### 4.6 State - booking lifecycle

![State pattern](diagrams/pattern-state.png)

Every state decides which actions are legal and performs its own next transition. This removes a
central status switch and gives invalid operations consistent custom exceptions. The trade-off is six
state classes, but transitions remain local and explainable.

### 4.7 Observer - booking events

![Observer pattern](diagrams/pattern-observer.png)

Booking use cases publish events without naming notification channels. Listeners can be added or
removed independently, and SMS naturally ignores guests without phones. Direct calls from the
booking aggregate would couple it to infrastructure. The trade-off is that event ordering and
side-effects must be understood; this implementation uses synchronous, deterministic delivery.

### 4.8 Command - receptionist undo and redo

![Command pattern](diagrams/pattern-command.png)

Receptionist actions are objects with `execute()` and `undo()`. `CommandHistory` maintains separate
undo and redo stacks and writes execute/undo/redo activity to the audit log. Check-out undo restores
the booking, room and housekeeping task consistently. A refunded cancellation refuses undo because
money has already left the system. Redoing creation restores the original removed PENDING booking,
including its UUID, stored price, extras and requests, so later commands keep a valid reference.
Restoration rechecks maintenance and overlapping reservations before saving; a refused redo keeps its
history entry for retry. Without Command, the menu would need to remember and reverse individual service calls itself. The trade-off is snapshot/reversal logic in each command.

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
task sets the room `AVAILABLE`. Tasks are stored through `HousekeepingTaskRepository`; the
in-memory implementation is created in `Main` and injected into `HousekeepingService` together with
its clock. Recreating the service with the same repository retains tasks. Deleting open tasks during
undo preserves completed task history. Repository reads return immutable snapshots.

### 5.3 Reporting

Occupancy uses booked room-nights intersecting the selected month divided by room count times days
in the month. Revenue counts paid CONFIRMED, CHECKED_IN and CHECKED_OUT bookings whose check-in falls in the selected month, minus their recorded refunds. A stay crossing months has its full revenue assigned to its check-in month; occupancy is split by actual nights in each month. The report is printed and sent
through a `ReportExporter`; the supplied exporter writes a text file.

## 6. Verification

The project compiles with JDK 17 and no third-party runtime dependencies. The acceptance command is:

```powershell
.\scripts\acceptance.ps1
```

Observed result: **24/24 scenarios passed**, plus **16/16 focused regression checks passed**, covering P1-P5, Y1-Y3, R1-R5, L1-L8 and U1-U3.
The tests use isolated in-memory environments and fixed clocks, including the exact totals 174.00,
231.42, 1702.56, 266.22 and 3784.50.

## 7. Contribution statement

Contributions below follow the supplied team plan and the preserved feature-branch history.

| Team member | Contribution |
|---|---|
| Fathi Abdat (`FathiAbdat`) | Rooms, Factory Method, pricing strategies/decorators, and monthly reports, including the report month/status correction. |
| Tasnim (`Tasneemdaraghmeh`) | Guests, booking Builder and State, payment adapters, refund strategies, and repositories. The service commit retains its original author metadata (`YOUR-USERNAME`); authorship was not rewritten. |
| Tasbeeh (`TAH-code`) | Notifications, housekeeping, commands, console/menu wiring, acceptance runner, delivery documentation, and integration/regression fixes on `Tasbeeh`. AI-assisted commits retain their recorded authorship. |

Feature PRs #3 (bookings/payments), #4 (rooms/pricing/reports) and #5 (Tasbeeh integration and fixes) were approved and merged into `integration`. Subsequent integration cleanup adds the housekeeping task repository and updates this document; the historical approvals apply to the reviewed PR revisions, not to this later cleanup.

All team members must understand the entire design and be able to explain or modify any part during
the project discussion.

## 8. AI usage statement

AI assistance was used to help analyze the supplied requirements, propose the architecture, draft
implementation and documentation, and run automated checks. The team is responsible for reviewing,
understanding, testing and explaining every submitted line. No code was copied from another student
team. The instructor should be told this usage according to the course integrity policy.

## 9. Submission checklist

- [x] Legacy code and payment SDK preserved unchanged.
- [x] Java 17 implementation and role-based console menu.
- [x] Eight required patterns and SOLID-oriented design.
- [x] Appendix A runner with 24 passing scenarios.
- [x] README and PlantUML class diagram source.
- [x] Design document sections for diagnosis, architecture and pattern justifications.
- [x] Record known team members and contributions from the supplied plan and Git history.
- [x] Feature PRs #3, #4 and #5 reviewed and merged, preserving meaningful commits.
