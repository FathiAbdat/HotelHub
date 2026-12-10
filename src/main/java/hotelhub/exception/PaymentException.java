package hotelhub.exception;

public final class PaymentException extends HotelHubException {
    public PaymentException(String message) { super(message); }
    public PaymentException(String message, Throwable cause) { super(message, cause); }
}
