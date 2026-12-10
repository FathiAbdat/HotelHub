package hotelhub.model;

import hotelhub.exception.InvalidBookingException;

import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

public final class Guest {
    private final UUID id;
    private final String name;
    private final Email email;
    private final String phoneNumber;
    private final MembershipLevel membershipLevel;

    public Guest(String name, Email email, String phoneNumber, MembershipLevel membershipLevel) {
        String candidateName = Objects.requireNonNull(name, "name").trim();
        if (candidateName.isEmpty()) {
            throw new InvalidBookingException("Guest name is required");
        }
        this.id = UUID.randomUUID();
        this.name = candidateName;
        this.email = Objects.requireNonNull(email, "email");
        this.phoneNumber = phoneNumber == null || phoneNumber.isBlank() ? null : phoneNumber.trim();
        this.membershipLevel = Objects.requireNonNull(membershipLevel, "membershipLevel");
    }

    public UUID id() { return id; }
    public String name() { return name; }
    public Email email() { return email; }
    public Optional<String> phoneNumber() { return Optional.ofNullable(phoneNumber); }
    public MembershipLevel membershipLevel() { return membershipLevel; }
}
