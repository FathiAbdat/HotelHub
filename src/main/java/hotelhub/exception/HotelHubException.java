package hotelhub.exception;

public class HotelHubException extends RuntimeException {
    public HotelHubException(String message) { super(message); }
    public HotelHubException(String message, Throwable cause) { super(message, cause); }
}
