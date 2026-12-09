package hotelhub.audit;

import java.io.PrintStream;
import java.time.Clock;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/** Shared by event listeners and, later, the command history. */
public final class AuditLog {
    private final Clock clock;
    private final PrintStream output;
    private final List<String> entries = new ArrayList<>();

    public AuditLog(Clock clock, PrintStream output) {
        this.clock = Objects.requireNonNull(clock, "clock");
        this.output = Objects.requireNonNull(output, "output");
    }

    public void record(String message) {
        if (message == null || message.isBlank()) {
            throw new IllegalArgumentException("Audit message cannot be blank");
        }
        String entry = clock.instant() + " | " + message;
        entries.add(entry);
        output.println("[AUDIT] " + entry);
    }

    public List<String> entries() {
        return List.copyOf(entries);
    }
}
