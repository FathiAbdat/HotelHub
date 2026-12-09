package hotelhub.audit;

import java.time.Clock;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;

public final class AuditLog {
    private final Clock clock;
    private final List<String> entries = new ArrayList<>();

    public AuditLog(Clock clock) {
        this.clock = Objects.requireNonNull(clock, "clock");
    }

    public void record(String message) {
        entries.add(Instant.now(clock) + " | " + message);
    }

    public List<String> entries() {
        return Collections.unmodifiableList(new ArrayList<>(entries));
    }
}
