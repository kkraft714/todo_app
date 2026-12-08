package ui.request;

import server.categories.Category;
import server.database.DBTestBase;
import server.note.*;
import org.junit.jupiter.api.*;
import io.javalin.Javalin;
import java.net.http.HttpResponse;
import java.util.HashSet;
import java.util.List;

import static server.NoteUtils.LOG;
import static server.NotesApp.initializeNotesApp;
import static server.NoteTestHelper.*;
import static ui.request.HttpHelper.*;
import static ui.request.ResponseHandler.creationResponse;
import static org.junit.jupiter.api.Assertions.*;

// These tests mostly mimic the ones in DBSanityTest, but they invoke the DB calls via the REST API endpoints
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
        NoteBase testNote = getSimpleNote();
        NoteBase fetchedNote = testPostAndGetNote(testNote);
        assertEquals(testNote.getName(), fetchedNote.getName(), "Note name");
    }

    @Test
    public void postAndGetNote() {
        NoteBase testNote = getTestNote();
        NoteBase fetchedNote = testPostAndGetNote(testNote);
        assertEquals(testNote.getName(), fetchedNote.getName(), "Note name");
    }


    @Test
    public void postAndGetEntity() {
        Entity testEntity = getTestArtist();
        Entity fetchedEntity = testPostAndGetNote(testEntity);
        assertEquals(testEntity.getType(), fetchedEntity.getType(), "Entity type");
        assertEquals(testEntity.getName(), fetchedEntity.getName(), "Entity name");
    }

    @Test
    public void postAndGetContact() {
        Contact person = Contact.newPerson("Person1", "LastName1");
        Contact fetchedNote = testPostAndGetNote(person);
        assertEquals(person.getName(), fetchedNote.getName(), "Contact name");
    }

    @Test
    public void postAndGetProduct() {
        Product newProduct = getTestProduct();
        Product fetchedProduct = testPostAndGetNote(newProduct);
        assertEquals(newProduct.getName(), fetchedProduct.getName(), "Product name");
        assertEquals(newProduct.getOwner().getName(), fetchedProduct.getOwner().getName(), "Owner name");
        assertEquals(newProduct.getPrice(), fetchedProduct.getPrice(), "Product price");
    }

    @Test
    public void postAndGetLink() {
        Link newLink = getGoogleLink();
        Link fetchedLink = testPostAndGetNote(newLink);
        assertEquals(newLink.getUrl(), fetchedLink.getUrl(), "Link URL");
    }

    @Test
    public void postAndGetScheduleItem() {
        ScheduleItem event = new ScheduleItem("Deadline", null, ScheduleItem.convertToDate("2020-06-12 00:00:00 AM"));
        ScheduleItem fetchedItem = testPostAndGetNote(event);
        assertEquals(event.getName(), fetchedItem.getName(), "Schedule item name");
        assertEquals(event.getDate(), fetchedItem.getDate(), "Event date");
    }

    @Test
    public void postAndGetNoteWithOneChildNote() {
        String childNoteName = "ChildNote1";
        Note testNote = new Note("NewNote2", "Testing adding a child note")
                .addChildNote(new Note(childNoteName, "Testing adding a child note"));
        Note fetchedNote = testPostAndGetNote(testNote);
        assertEquals(1, fetchedNote.getChildNotes().size(), "Number of child notes");
        assertEquals(childNoteName, fetchedNote.getChildNote(0).getName(), "Child note name");
    }

    @Test
    public void postAndGetThreeLevelNote() {   // I.e. a note with a child note that has a child
        Note testNote = new Note("NewNote2", "Testing adding a grandchild note")
                .addChildNote(new Note("Child Note 1", "Adding a child note")
                .addChildNote(new Note("Grandchild Note 1", "Adding a grandchild note")));
        Note fetchedNote = testPostAndGetNote(testNote);
        assertEquals(1, fetchedNote.getChildNotes().size(), "Number of child notes");
        Note childNote = (Note)fetchedNote.getChildNote(0);
        assertEquals(1, childNote.getChildNotes().size(), "Number of grandchild notes");
    }

    @Test
    public void postAndGetNoteWithOneChildOfEachNoteType() {
        Note newNote = getTestNote().addChildNote(getSimpleNote()).addChildNote(getTestNote())
                .addChildNote(getTestPerson()).addChildNote(getTestBusiness()).addChildNote(getTestProduct())
                .addChildNote(getTestArtist()).addChildNote(getGoogleLink()).addChildNote(getTestScheduleItem());
        Note fetchedNote = testPostAndGetNote(newNote);
        assertEquals(8, fetchedNote.getChildNotes().size(), "Number of child notes");
        List<Class<? extends NoteBase>> childTypes = List.of(NoteBase.class, Note.class, Contact.class,
                Contact.class, Product.class, Entity.class, Link.class, ScheduleItem.class);
        for (int i = 0; i < childTypes.size(); i++) {
            assertEquals(childTypes.get(i), fetchedNote.getChildNotes().get(i).getClass(),
                    "Type for child #" + (i + 1));
        }
    }

    @Test
    public void postAndGetNoteWithCategory() {
        String categoryName = "Test Category";
        NoteBase testNote = getSimpleNote().addCategory(Category.of(categoryName));
        NoteBase fetchedNote = testPostAndGetNote(testNote);
        assertEquals(1, fetchedNote.getCategories().size(), "Number of categories");
        assertEquals(categoryName, fetchedNote.getCategories().iterator().next().getName(), "Category name");
    }

    @SuppressWarnings("unchecked")
    private <T extends NoteBase> T testPostAndGetNote(T note) {
        HttpResponse<String> postResponse = sendRequest(new RequestBuilder(HttpMethod.POST,
                BASE_TEST_URL + "/notes").body(serializeToJson(note)), creationResponse());
        assertEquals(201, postResponse.statusCode(), "HTTP response status for POST");
        String locationHeader = postResponse.headers().firstValue("Location").orElse(null);
        assertNotNull(locationHeader, "Location header in POST response");
        HttpResponse<String> getResponse
                = sendRequest(new RequestBuilder(HttpMethod.GET, SERVER_URL + locationHeader), null);
        assertEquals(200, getResponse.statusCode(), "HTTP response status for GET");
        assertTrue(getResponse.body().contains(note.getName()), "Response body contains note name " + note.getName());
        T savedNote = deserializeFromJson(postResponse.body(), (Class<T>)note.getClass());
        LOG.debug("POST response: {}", postResponse.body());
        assertNotNull(savedNote.getId(), "Saved note ID is set");
        assertTrue(getResponse.body().contains(savedNote.getId().toString()), "Response body contains note ID");
        // System.out.println("Response body:\n" + getResponse.body());
        return deserializeFromJson(getResponse.body(), (Class<T>)note.getClass());
    }
}
