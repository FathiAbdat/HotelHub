# HotelHub

Clean Java 17 implementation of the Advanced Software Engineering final project.
The original `legacy-hotel/` folder and the two classes in `payment-sdk/` are preserved unchanged.

## Requirements

- JDK 17 or newer (`java` and `javac` on `PATH`)
- PowerShell 7+ for the included scripts
- Maven is optional; the project has no external runtime dependencies

## Build and run

From this directory:

```powershell
.\scripts\build.ps1
.\scripts\run.ps1
```

The console presents Receptionist, Housekeeping and Manager roles. Choose option `4` on the main
menu to run all 24 Appendix A acceptance scenarios. To run them non-interactively:

```powershell
.\scripts\acceptance.ps1
```

Maven users can instead run:

```text
mvn compile exec:java
```

## Main features

- Rooms loaded from `rooms.txt`, including maintenance status
- Immutable `Money`, `DateRange` and `Email` value objects
- Overlap-safe bookings with lifecycle states and date rules
- Exact `BigDecimal` pricing and refund calculations using an injected `Clock`
- PayFast and GlobalPay adapters; refunds use the original provider
- Email, optional SMS, housekeeping and audit observers
- Multi-level receptionist undo/redo with refund safety
- Occupancy and revenue reports exported to `reports/`
- Custom exceptions, repository interfaces and constructor dependency injection

## Design patterns

| Pattern | Implementation |
|---|---|
| Factory Method | `RoomCreator` and its concrete room creators |
| Builder | `BookingBuilder` |
| Strategy | `PricingPolicy` and `RefundPolicy` families |
| Decorator | `PriceDecorator` and the three booking extras |
| Adapter | `PayFastAdapter` and `GlobalPayAdapter` |
| State | `BookingState` and the six lifecycle states |
| Observer | `BookingEventPublisher` and event listeners |
| Command | Receptionist commands and `CommandHistory` |

## Project layout

```text
src/main/java/hotelhub/  new application
src/main/java/com/thirdparty/ copied SDK classes (unchanged)
legacy-hotel/             original system for Part A analysis (unchanged)
payment-sdk/              original third-party SDK source (unchanged)
docs/                     design document and PlantUML diagrams
scripts/                  build, run and acceptance scripts
rooms.txt                 room configuration
```

## Design deliverables

- `docs/HotelHub_Design_Document.pdf`
- `docs/HotelHub_Design_Document.md`
- `docs/HotelHub_Class_Diagram.puml`

Part D cannot be implemented until the instructor announces the change request. The design document
contains a clearly marked Change Impact Report template for that future change.
