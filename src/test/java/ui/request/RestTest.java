package ui.request;

import server.database.DBTestBase;
import server.note.*;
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
        application = initializeNotesApp();
        application.start(7000);
    }

    @AfterAll
    public static void stopApp() { if (application != null) { application.stop(); }}

    @Test
    public void saveAndGetSimpleNote() {
        NoteBase note = commitNoteToDB(getSimpleNote());
        HttpResponse<String> response = sendRequest(new RequestBuilder(HttpMethod.GET,
                BASE_TEST_URL + "/notes/" + note.getId()), null);    // Default ResponseHandler expects 200
        assertEquals(200, response.statusCode(), "HTTP response status");
        assertTrue(response.body().contains(note.getId().toString()), "Response body contains note ID");
        // System.out.println("Response body:\n" + response.body());
    }

    // ToDo: Have a pure POST test where I POST and query the DB?

    @Test
    public void postAndGetSimpleNote() {
        testPostAndGetNote(getSimpleNote());
    }

    @Test
    public void postAndGetNote() {
        testPostAndGetNote(getTestNote());
    }

    @Test
    public void postAndGetEntity() {
        testPostAndGetNote(getTestArtist());
    }

    @Test
    public void postAndGetContact() {
        testPostAndGetNote(getTestPerson());
    }

    @Test
    public void postAndGetProduct() {
        testPostAndGetNote(getTestProduct());
    }

    @Test
    public void postAndGetLink() {
        Link testLink = testPostAndGetNote(getGoogleLink());
        System.out.println("Test link URL: " + testLink.getURLString());
    }

    @Test
    public void postAndGetScheduleItem() {
        ScheduleItem testItem = testPostAndGetNote(getTestScheduleItem());
    }

    // ToDo: Add save and get tests for note with sub-notes
    // ToDo: Add save and get tests for note categories

    @SuppressWarnings("unchecked")
    <T extends NoteBase> T testPostAndGetNote(T note) {
        HttpResponse<String> postResponse = sendRequest(new RequestBuilder(HttpMethod.POST,
                BASE_TEST_URL + "/notes").body(serializeToJson(note)), creationResponse());
        assertEquals(201, postResponse.statusCode(), "HTTP response status for POST");
        String locationHeader = postResponse.headers().firstValue("Location").orElse(null);
        assertNotNull(locationHeader, "Location header in POST response");
        HttpResponse<String> getResponse
                = sendRequest(new RequestBuilder(HttpMethod.GET, SERVER_URL + locationHeader), null);
        assertEquals(200, getResponse.statusCode(), "HTTP response status for GET");
        assertTrue(getResponse.body().contains(note.getName()), "Response body contains note name " + note.getName());
        // assertTrue(getResponse.body().contains(note.getId().toString()), "Response body contains note ID");
        // System.out.println("Response body:\n" + getResponse.body());
        return deserializeFromJson(getResponse.body(), (Class<T>)note.getClass());
    }
}
