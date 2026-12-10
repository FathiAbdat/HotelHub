package hotelhub.model;

import hotelhub.exception.InvalidEmailException;

import java.util.Objects;
import java.util.regex.Pattern;

public final class Email {
    private static final Pattern VALID_EMAIL =
            Pattern.compile("^[A-Za-z0-9.!#$%&'*+/=?^_`{|}~-]+@[A-Za-z0-9-]+(?:\\.[A-Za-z0-9-]+)+$");
    private final String value;

    public Email(String value) {
        String candidate = Objects.requireNonNull(value, "email").trim();
        if (!VALID_EMAIL.matcher(candidate).matches()) {
            throw new InvalidEmailException("Invalid email: " + candidate);
        }
        this.value = candidate;
    }

    public String value() {
        return value;
    }

    @Override
    public String toString() {
        return value;
    }
}
