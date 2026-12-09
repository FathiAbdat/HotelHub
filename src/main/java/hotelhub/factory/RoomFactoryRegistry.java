package hotelhub.factory;

import hotelhub.exception.InvalidBookingException;

import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;

public final class RoomFactoryRegistry {
    private final Map<String, RoomCreator> creators = new HashMap<>();

    public RoomFactoryRegistry register(String type, RoomCreator creator) {
        creators.put(normalize(type), Objects.requireNonNull(creator, "creator"));
        return this;
    }

    public RoomCreator creatorFor(String type) {
        RoomCreator creator = creators.get(normalize(type));
        if (creator == null) {
            throw new InvalidBookingException("Unknown room type: " + type);
        }
        return creator;
    }

    private String normalize(String type) {
        return Objects.requireNonNull(type, "type").trim().toUpperCase(Locale.ROOT);
    }
}
