package ui.request;

public record ResponseHandler(Integer expectedStatus, int retryCount, boolean verboseMode) {
    public ResponseHandler() {
        this(200, 3, false);
    }

    public static ResponseHandler expectedStatus(int statusCode) {
        return new ResponseHandler(statusCode, 3, true);
    }
}
