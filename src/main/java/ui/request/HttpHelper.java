package ui.request;

import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;

import com.fasterxml.jackson.databind.ObjectMapper;
import server.note.NoteBase;
import ui.request.dto.NoteBasePatchDTO;

import static server.NoteUtils.*;
import static server.database.HibernateUtil.commitNoteToDB;

// ToDo: Note sure what to call this (ApiHelper? HttpUtil? RequestUtil?)
public class HttpHelper {
    public enum HttpMethod { GET, POST, PUT, PATCH, DELETE }
    private static final ObjectMapper mapper = getObjectMapperWithTimeModule();
    // ToDo: Make timeout a config parameter
    public static final Duration DEFAULT_TIMEOUT = Duration.ofSeconds(10);
    private static final HttpClient httpClient = HttpClient.newBuilder().connectTimeout(DEFAULT_TIMEOUT).build();

    /**
     * Return an {@link HttpResponse<String>} given the input {@link HttpRequest} and optional {@link ResponseHandler}.
     *
     * @param request A {@link HttpRequest} object containing a URL and optional body, header, and timeout values.
     * @param handler A {@link ResponseHandler} object optionally specifying expected HTTP response status,
     *                number of retries, and verbose log mode.
     * @return An {@link HttpResponse<String>} for the request
     */
    public static HttpResponse<String> sendRequest(HttpRequest request, ResponseHandler handler) {
        LOG.debug("Sending request below with expected status: {}\n{}",
                handler.expectedStatus() == null ? "none" : handler.expectedStatus(), request);
        HttpResponse<String> response = null;
        for (int iteration = 0; iteration < handler.retryCount(); iteration++) {
            try {
                response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());
                // ToDo: Need to set -ie (can this be done programmatically?)
                assert handler.expectedStatus() == null || response.statusCode() == handler.expectedStatus() :
                        "Invalid response status: " + response.statusCode()
                                + " (expected " + handler.expectedStatus() + ")";
                LOG.trace("Got response:\nStatus: {}\nBody:\n{}", response.statusCode(), response.body());
                return response;
            } catch (AssertionError | Exception ex) {
                Integer responseStatus = response != null ? response.statusCode() : null;
                // ToDo: Only do retries for certain types of exceptions and not 4xx or 5xx errors?
                if (iteration < handler.retryCount() - 1) {
                    LOG.warn("Attempt {} of {} failed with {}: {}", iteration + 1, handler.retryCount(),
                            ex.getClass().getSimpleName(), ex.getMessage());
                    // ToDo: Need sleep() util
                    // HelperUtils.sleep(1000, "Waiting to retry API request: %s %s", request.method(), request.uri());
                } else {
                    if (handler.verboseMode()) {
                        LOG.error("\nREQUEST:\n{}\nRESPONSE:\n{}",
                                request, response != null ? response.body() : null, ex);
                    }
                    if (responseStatus != null && responseStatus == 401) {
                        LOG.error("Check username/password for API request");
                    }
                    throw new RuntimeException("Attempt #" + handler.retryCount() + " of " + handler.retryCount()
                            + ": " + request.method() + " request failed with status "
                            + responseStatus + " for URL " + request.uri().toString(), ex);
                }
            }
        }
        return null;    // ToDo: Return dummy response here as recommended by Gemini?
    }

    /**
     * Return an {@link HttpResponse<String>} given an input {@link RequestBuilder} and optional {@link ResponseHandler}.
     *
     * @param builder A {@link RequestBuilder} object containing a URL and optional body, header, and timeout values.
     * @param handler A {@link ResponseHandler} object optionally specifying expected HTTP response status,
     *                number of retries, and verbose log mode.
     * @return An {@link HttpResponse<String>} for the request
     */
    public static HttpResponse<String> sendRequest(RequestBuilder builder, ResponseHandler handler) {
        return sendRequest(builder.build(), handler != null ? handler : new ResponseHandler());
    }

    public static HttpResponse<String> sendRequest(RequestBuilder builder) { return sendRequest(builder, null); }

    public static ObjectMapper getObjectMapperWithTimeModule() { return configureObjectMapper(new ObjectMapper()); }

    // ToDo: Looks like the updates don't currently preserve Note position
    // ToDo: PR review says I should move this to NoteUtils (but that seems like a weird place for it)?
    public static <T extends NoteBase> T updateNote(T note, String jsonPatch) {
        try {
            mapper.readerForUpdating(note).readValue(jsonPatch);
            // ToDo: Log serialized Note instead?
            LOG.debug("JSON patch string: {}\nUpdated Note: {}", jsonPatch, note.toString());
            return commitNoteToDB(note);
        } catch (Exception e) {
            if (note != null) {
                throw new RuntimeException("Failed to update note " + note.getId() + " with JSON patch: " + jsonPatch, e);
            }
            else {
                throw new RuntimeException("Unable to update null Note with JSON patch: " + jsonPatch, e);
            }
        }
    }

    public static <T extends NoteBasePatchDTO<?>> String serializePatchDTO(T patchDTO) {
        try {
            return mapper.writeValueAsString(patchDTO);
        } catch (Exception e) {
            throw new RuntimeException("Failed to serialize patch DTO to JSON: " + patchDTO.toString(), e);
        }
    }

    public static <T extends NoteBase> String serializeToJson(T note) {
        try {
            return mapper.writeValueAsString(note);
        } catch (Exception e) {
            throw new RuntimeException("Failed to serialize object to JSON: " + note.toString(), e);
        }
    }

    public static <T extends NoteBase> T deserializeFromJson(String jsonString, Class<T> cls) {
        try {
            return mapper.readValue(jsonString, cls);
        } catch (Exception e) {
            throw new RuntimeException("Failed to deserialize JSON string to object: " + jsonString, e);
        }
    }

    public static String prettyPrintJsonString(String jsonString) {
        if (jsonString == null || jsonString.trim().isEmpty()) {
            return "";
        }
        try {
            return mapper.writerWithDefaultPrettyPrinter().writeValueAsString(mapper.readTree(jsonString));
        } catch (Exception e) {
            // ToDo: Log warning
            return jsonString;   // If it's not valid JSON, return the raw string so toString() doesn't crash
        }
    }
}
