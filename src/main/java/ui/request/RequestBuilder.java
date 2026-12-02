package ui.request;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;

import java.net.URI;
import java.net.http.HttpRequest;
import java.time.Duration;
import java.util.Arrays;
import java.util.Map;

import static server.NoteUtils.*;
import static ui.request.HttpHelper.*;

public class RequestBuilder {
    // ToDo: Move this to a utilities class
    private static final ObjectMapper mapper = new ObjectMapper()
            // Optional safety: ensures it formats nicely even if empty
            .configure(SerializationFeature.INDENT_OUTPUT, true);

    private final HttpMethod method;
    private final String url;
    private String body;
    private Headers headers = new Headers();
    private Integer timeout;

    /**
     * The {@link RequestBuilder} constructor. This class is a convenience wrapper around {@link HttpRequest}.
     *
     * @param method The {@link HttpMethod} type (e.g. GET, POST, etc.)
     * @param url The URL String for the request
     */
    public RequestBuilder(HttpMethod method, String url) {
        this.method = method;
        this.url = url;
    }

    public HttpMethod getHttpMethod() { return method; }
    public String getUrl() { return url; }
    public Headers getHeaders() {
        return headers;
    }
    public String getBody() {
        return body;// == null ? "{}" : body;
    }
    public Integer getTimeout() {
        return timeout; //(timeout == null || timeout == 0) ? getConfig().getDefaultRequestTimeout() : timeout;
    }

    public boolean containsHeader(String header) { return headers.toMap().containsKey(header); }

    /**
     * Specify the request body.
     *
     * @param body The String request body
     * @return This {@link RequestBuilder} object
     */
    public RequestBuilder body(String body) { this.body = body; return this; }

    // ToDo: Add header() method for adding a single header?
    public RequestBuilder headers(Headers requestHeaders) { this.headers = requestHeaders; return this; }
    public RequestBuilder headers(Map<String, String> headers) { this.headers.setHeaders(headers); return this; }

    public RequestBuilder authorization(String username, String password) {
        headers.setBasicAuthHeader(username, password);
        return this;
    }

    /**
     * Specify the timeout value for this request.
     *
     * @param timeout The request timeout value (in seconds)
     * @return This {@link RequestBuilder} object
     */
    public RequestBuilder timeout(int timeout) { this.timeout = timeout; return this; }

    /**
     * Returns an {@link HttpRequest} object with the specified parameters and defaults.
     *
     * @return An {@link HttpRequest} with the specified parameters and defaults set.
     */
    public HttpRequest build() {
        if (timeout == null) {
            timeout = 5;    // Default timeout value in seconds
            // ToDo: Assign default timeout value
            // timeout = getConfig().getDefaultRequestTimeout();
        }
        HttpRequest.BodyPublisher publisher = HttpRequest.BodyPublishers.ofString(body == null ? "{}" : body);
        HttpRequest.Builder request = HttpRequest.newBuilder().uri(URI.create(url))
                .method(method.toString(), publisher).timeout(Duration.ofSeconds(timeout));
        if (!headers.toMap().isEmpty()) {
            request.headers(headers.toArray());
        }
        return request.build();
    }

    /**
     * Returns a String representation of the {@link RequestBuilder} object.
     *
     * @return A String representation of the {@link RequestBuilder} object.
     */
    @Override
    public String toString() {
        String jsonBody = isSet(body) ? null : prettyPrintJsonString(body);
        return "METHOD : " + method + "\nURL    : " + url + "\nHEADERS: " + Arrays.toString(headers.toArray())
                + "\nTIMEOUT: " + timeout + "\nBODY:\n" + jsonBody;
    }

    /**
     * Returns a minimal String representation of the {@link RequestBuilder} object.
     *
     * @return A minimal String representation of the {@link RequestBuilder} object.
     */
    public String toSimpleString() { return method + ": " + url; }
}
