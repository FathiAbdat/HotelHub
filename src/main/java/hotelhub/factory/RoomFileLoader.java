package hotelhub.factory;

import hotelhub.exception.InvalidBookingException;
import hotelhub.model.Room;
import hotelhub.model.RoomStatus;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.Set;

public final class RoomFileLoader {
    private final RoomFactoryRegistry registry;

    public RoomFileLoader(RoomFactoryRegistry registry) {
        this.registry = Objects.requireNonNull(registry, "registry");
    }

    public List<Room> load(Path path) {
        try {
            List<Room> rooms = new ArrayList<>();
            Set<Integer> roomNumbers = new HashSet<>();
            int lineNumber = 0;
            for (String rawLine : Files.readAllLines(path)) {
                lineNumber++;
                String line = rawLine.trim();
                if (line.isEmpty() || line.startsWith("#")) {
                    continue;
                }
                String[] parts = line.split(";");
                if (parts.length < 2 || parts.length > 3) {
                    throw new InvalidBookingException("Invalid rooms.txt line " + lineNumber + ": " + rawLine);
                }
                int number = Integer.parseInt(parts[1].trim());
                if (!roomNumbers.add(number)) {
                    throw new InvalidBookingException("Duplicate room number " + number + " at line " + lineNumber);
                }
                RoomStatus status = parts.length == 3
                        ? RoomStatus.valueOf(parts[2].trim().toUpperCase(Locale.ROOT))
                        : RoomStatus.AVAILABLE;
                rooms.add(registry.creatorFor(parts[0]).create(number, status));
            }
            return List.copyOf(rooms);
        } catch (IOException | IllegalArgumentException exception) {
            throw new InvalidBookingException("Could not load rooms from " + path + ": " + exception.getMessage());
        }
    }
}
