package ui.request;

public class ResponseHandler {
    private final Integer expectedStatus;
    private final int retryCount;
    private final boolean verboseMode;

    public ResponseHandler(int statusCode, int numberOfRetries, boolean verbose) {
        this.expectedStatus = statusCode;
        this.retryCount = numberOfRetries;
        this.verboseMode = verbose;
    }
    public ResponseHandler() { this(200, 3, false); }

    public Integer expectedStatus() {return expectedStatus; }
    public int retryCount() { return retryCount; }
    public boolean verboseMode() { return verboseMode; }

    public static ResponseHandler creationResponse() { return new ResponseHandler(201, 3, true); }
    public static ResponseHandler failedGetResponse() { return new ResponseHandler(404, 3, true); }
    public static ResponseHandler deleteResponse() { return new ResponseHandler(204, 3, true); }
}
