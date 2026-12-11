# HotelHub

Clean Java 17 implementation of the Advanced Software Engineering final project.
The original `legacy-hotel/` folder and the two classes in `payment-sdk/` are preserved unchanged.

## Requirements

- JDK 17 or newer (`java` and `javac` on `PATH`)
- PowerShell 7+ for the `.ps1` scripts; macOS/Linux can use the supplied shell test script
- Maven is optional; the project has no external runtime dependencies

## Build and run

To download the final submission version from `main`:

```text
git clone https://github.com/FathiAbdat/HotelHub.git
cd HotelHub
```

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

On macOS/Linux, build and verify with `sh scripts/test.sh`, then start the interactive menu with
`java -cp build/classes hotelhub.Main rooms.txt`.

## Main features

- Rooms loaded from `rooms.txt`, including maintenance status
- Immutable `Money`, `DateRange` and `Email` value objects
- Overlap-safe bookings with lifecycle states and date rules
- Exact `BigDecimal` pricing and refund calculations using an injected `Clock`
- PayFast and GlobalPay adapters; refunds use the original provider
- Email, optional SMS, housekeeping and audit observers
- Multi-level receptionist undo/redo with refund safety
- Occupancy and revenue reports exported to `reports/`
- Custom exceptions, constructor dependency injection, and repository interfaces for rooms, bookings and housekeeping tasks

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

## Verification

Run `sh scripts/test.sh` on macOS/Linux, or `./scripts/test.ps1` in PowerShell.
This compiles Java 17 sources and runs all 24 acceptance scenarios plus 16 focused regression checks.

Monthly revenue is assigned to the booking check-in month; occupancy uses the nights within each month.
Feature PRs #3, #4 and #5 were reviewed and merged into `integration`. The final integration cleanup adds an injected housekeeping task repository and its regression checks. The validated integration was merged into `main` through PR #6. The default `main` branch is the final submission target.

## Regenerate design documentation

Install Python `reportlab` and obtain PlantUML 1.2025.2 or newer.
Render the authored detail/pattern sources in `docs/diagrams` using PlantUML's PNG output,
then run `python tools/generate_design_pdf.py`.
Smetana layout is selected in the sources, so Graphviz is optional.
