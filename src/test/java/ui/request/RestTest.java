package ui.request;

import server.database.DBTestBase;
import server.note.NoteBase;
import org.junit.jupiter.api.*;
import io.javalin.Javalin;
import java.net.http.HttpResponse;

import static server.NotesApp.initializeNotesApp;
import static server.NoteTestHelper.*;
import static ui.request.HttpHelper.*;
import static ui.request.ResponseHandler.creationResponse;
import static org.junit.jupiter.api.Assertions.*;

public class RestTest extends DBTestBase {
    private static final String SERVER_URL = "http://localhost:7000";
    private static final String BASE_TEST_URL = SERVER_URL + "/api";
    private static Javalin application;

    @BeforeAll
    public static void startApp() {
        initializeTestTransactionManager();
        application = initializeNotesApp();
        application.start(7000);
    }

    @AfterAll
    public static void stopApp() { if (application != null) { application.stop(); }}

    @Test
    public void saveAndGetSimpleNote() {
        NoteBase note = commitNoteToDB(getSimpleNote());
        HttpResponse<String> response = sendRequest(new RequestBuilder(HttpMethod.GET,
                BASE_TEST_URL + "/notes/" + note.getId()), creationResponse());
        assertEquals(200, response.statusCode(), "HTTP response status");
        assertTrue(response.body().contains(note.getId().toString()), "Response body contains note ID");
        // System.out.println("Response body:\n" + response.body());
    }

    @Test
    public void postAndGetSimpleNote() {
        NoteBase note = getSimpleNote();
        HttpResponse<String> postResponse = sendRequest(new RequestBuilder(HttpMethod.POST,
                BASE_TEST_URL + "/notes").body(serializeToJson(note)), creationResponse());
        assertEquals(201, postResponse.statusCode(), "HTTP response status for POST");
        String locationHeader = postResponse.headers().firstValue("Location").orElse(null);
        assertNotNull(locationHeader, "Location header in POST response");
        HttpResponse<String> response
                = sendRequest(new RequestBuilder(HttpMethod.GET, SERVER_URL + locationHeader), null);
        assertEquals(200, response.statusCode(), "HTTP response status for GET");
        assertTrue(response.body().contains(note.getName()), "Response body contains note name " + note.getName());
        // assertTrue(getResponse.body().contains(note.getId().toString()), "Response body contains note ID");
        System.out.println("Response body:\n" + response.body());
    }

    // ToDo: Add save and get tests for each note type
    // ToDo: Add save and get tests for note with sub-notes
    // ToDo: Add save and get tests for note categories
}
