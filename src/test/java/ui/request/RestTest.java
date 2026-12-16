package ui.request;

import server.SearchCriteria;
import server.categories.Category;
import server.database.DBTestBase;
import server.element.Price;
import server.note.*;
import ui.request.dto.*;
import org.junit.jupiter.api.*;
import io.javalin.Javalin;
import java.net.http.HttpResponse;
import java.time.LocalDateTime;
import java.util.List;

import static server.NoteUtils.LOG;
import static server.NotesApp.initializeNotesApp;
import static server.NoteTestHelper.*;
import static ui.request.HttpHelper.*;
import static ui.request.ResponseHandler.*;
import static org.junit.jupiter.api.Assertions.*;

// ToDo: Test POST Note with sub-links
// ToDo: Add Contact POST test with Address, Phone, and, Email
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
        assertEquals(newProduct.getType(), fetchedProduct.getType(), "Product type");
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
        LOG.debug("POST response: {}", postResponse.body());
        assertNotNull(locationHeader, "Location header in POST response");
        HttpResponse<String> getResponse
                = sendRequest(new RequestBuilder(HttpMethod.GET, SERVER_URL + locationHeader), null);
        assertEquals(200, getResponse.statusCode(), "HTTP response status for GET");
        assertTrue(getResponse.body().contains(note.getName()), "Response body contains note name " + note.getName());
        T savedNote = deserializeFromJson(getResponse.body(), (Class<T>)note.getClass());
        assertNotNull(savedNote.getId(), "Saved note ID is set");
        assertTrue(getResponse.body().contains(savedNote.getId().toString()), "Response body contains note ID");
        return savedNote;
    }

    @Test
    public void patchSimpleNote() {
        String newNoteName = "New note name";
        String newDescription = "New note description";
        NoteBase originalNote = testPostAndGetNote(getSimpleNote());
        NoteBasePatchDTO<?> patchDTO = new NoteBasePatchDTO<>().withName(newNoteName).withDescription(newDescription)
                .markCompleted();
        NoteBase patchedNote = testPatchDeserializeAndGetNote(originalNote, patchDTO);
        assertEquals(newNoteName, patchedNote.getName(), "Patched Note name");
        assertEquals(newDescription, patchedNote.getDescription(), "Patched Note description");
        assertTrue(patchedNote.isCompleted(), "Patched Note completion status");
    }

    @Test
    public void patchNoteWithChild() {
        Note originalNote = testPostAndGetNote(getTestNote());
        NoteBasePatchDTO<?> childNoteDTO = NoteBasePatchDTO.initializeTestNote(getSimpleNote());
        NotePatchDTO<?> patchDTO = new NotePatchDTO<>().withChildNotes(List.of(childNoteDTO));
        Note patchedNote = testPatchDeserializeAndGetNote(originalNote, patchDTO);
        assertEquals(1, patchedNote.getChildNotes().size(), "Number of child notes");
    }

    @Test
    public void patchNoteWithLink() {
        Note originalNote = testPostAndGetNote(getTestNote());
        Link newLink = getGoogleLink();
        NotePatchDTO<?> patchDTO = new NotePatchDTO<>().withLinks(List.of(newLink));
        Note patchedNote = testPatchDeserializeAndGetNote(originalNote, patchDTO);
        assertEquals(newLink, patchedNote.getLinks().getFirst(), "Updated Note link");
    }

    @Test
    public void patchContact() {
        String newFirstName = "newFirst";
        String newLastName = "newLast";
        Contact originalContact = testPostAndGetNote(getTestPerson());
        ContactPatchDTO patchDTO = new ContactPatchDTO().withFirstName(newFirstName).withLastName(newLastName)
                .withAddresses(List.of(testAddress)).withPhoneNumbers(List.of(testPhone)).withEmails(List.of(testEmail));
        Contact patchedContact = testPatchDeserializeAndGetNote(originalContact, patchDTO);
        assertNotNull(patchedContact.getName(), "Patched Contact name");
        assertEquals(newFirstName, patchedContact.getFirstName(), "Patched Contact first name");
        assertEquals(newLastName, patchedContact.getLastName(), "Patched Contact last name");
        assertEquals(testAddress, patchedContact.getAddresses().getFirst(), "Patched Contact address");
        assertEquals(testPhone, patchedContact.getPhoneNumbers().getFirst(), "Patched Contact phone number");
        assertEquals(testEmail, patchedContact.getEmails().getFirst(), "Patched Contact email");
    }

    // @Test
    // ToDo: Currently a null check in Contact.setContactName() prevents this from working as specified below
    public void unsetContactNameIsUpdatedBasedOnFirstAndLastName() {
        String newFirstName = "newFirst";
        String newLastName = "newLast";
        Contact originalContact = testPostAndGetNote(getTestPerson());
        ContactPatchDTO patchDTO = new ContactPatchDTO().withFirstName(newFirstName).withLastName(newLastName);
        Contact patchedContact = testPatchDeserializeAndGetNote(originalContact, patchDTO);
        assertEquals(newFirstName + " " + newLastName, patchedContact.getName(), "Patched Contact name");
    }

    @Test
    public void patchProduct() {
        Product originalProduct = testPostAndGetNote(getTestProduct());
        Category newCategory = Category.of("New type");
        Price newPrice = new Price(19.99);
        ProductPatchDTO patchDTO = new ProductPatchDTO().withType(newCategory).withPrice(newPrice.getPrice());
        Product patchedProduct = testPatchDeserializeAndGetNote(originalProduct, patchDTO);
        assertEquals(newCategory, patchedProduct.getType(), "Patched Product type");
        assertTrue(patchedProduct.getCategories().contains(newCategory),
                "Patched Product categories contain new category: " + newCategory);
        assertEquals(newPrice, patchedProduct.getPrice(), "Patched Product price");
    }

    @Test
    public void patchScheduleItem() {
        ScheduleItem originalScheduleItem = testPostAndGetNote(getTestScheduleItem());
        LocalDateTime newDate = ScheduleItem.convertToDate("1961-07-06 00:00:00 AM");
        ScheduleItem.CompletionStatus newStatus = ScheduleItem.CompletionStatus.CANCELED;
        ScheduleItemPatchDTO patchDTO = new ScheduleItemPatchDTO().withDate(newDate).withStatus(newStatus)
                .markCompleted();
        ScheduleItem patchedScheduleItem = testPatchDeserializeAndGetNote(originalScheduleItem, patchDTO);
        assertEquals(newDate, patchedScheduleItem.getDate(), "Patched Schedule item date");
        assertEquals(newStatus, patchedScheduleItem.getStatus(), "Patched Schedule item status");
        assertTrue(patchedScheduleItem.isCompleted(), "Patched Schedule item is completed");
    }

    // ToDo:
    //  - Test adding a child to a Note with a child
    //  - Test updating child Note directly (by passing it's ID)
    //  - Test updating parent (i.e. moving a note)
    //  - Test updating a Link (update name, description, change broken to true)
    //  - Test that position field is preserved during update
    //  - Add negative tests for 404 on GET/PATCH
    //  - Add negative tests for deleting a nonexistent ID (404) and a non-numeric ID (400)
    //  - Test deleting an Entity/Contact referenced as Product.owner (should fail due to FK constraint error (500))

    @SuppressWarnings("unchecked")
    private <T extends NoteBase, D extends NoteBasePatchDTO<?>> T testPatchDeserializeAndGetNote(T note, D patchDTO) {
        HttpResponse<String> patchResponse = sendRequest(new RequestBuilder(HttpMethod.PATCH,
                BASE_TEST_URL + "/notes/" + note.getId()).body(patchDTO));
        assertEquals(200, patchResponse.statusCode(), "HTTP response status for PATCH");
        HttpResponse<String> getResponse
                = sendRequest(new RequestBuilder(HttpMethod.GET, BASE_TEST_URL + "/notes/" + note.getId()));
        assertEquals(200, getResponse.statusCode(), "HTTP response status for GET");
        if (patchDTO.name != null) {
            assertTrue(getResponse.body().contains(patchDTO.name), "Response body contains note name " + patchDTO.name);
        }
        return deserializeFromJson(getResponse.body(), (Class<T>)note.getClass());
    }

    @Test
    public void deleteOnlyNoteFromDB() {
        Note testNote = testPostAndGetNote(getTestNote());
        testDeleteNote(testNote);
        assertEquals(0, retrieveAllNotesFromDB().size(), "Number of Notes in DB");
    }

    @Test
    public void deleteAllNotesFromDB() {
        int numberOfNotes = 5;
        List<NoteBase> notes = createTestNotes(numberOfNotes).stream().map(this::testPostAndGetNote).toList();
        for (int i = 0; i < numberOfNotes; i++) {
            testDeleteNote(notes.get(i));
            assertEquals(numberOfNotes - i - 1, retrieveAllNotesFromDB().size(), "Number of Notes in DB");
        }
    }

    @Test
    public void deletingNoteRemovesChildNotes() {
        // ToDo: Create addChildren() test helper method?
        Note testNote = getTestNote();
        createTestNotes(3).forEach(testNote::addChildNote);
        Note fetchedNote = testPostAndGetNote(testNote);
        assertEquals(4, retrieveAllNotesFromDB().size(), "Number of Notes in DB");
        testDeleteNote(fetchedNote);
        assertEquals(0, retrieveAllNotesFromDB().size(), "Number of Notes in DB");
    }

    @Test
    public void deletingNoteDeletesLinks() {
        // ToDo: Create addChildren() test helper method?
        Note testNote = getTestNote();
        createFiveLinkTestBedOutOfPositionOrder().forEach(testNote::addLink);
        Note fetchedNote = testPostAndGetNote(testNote);
        assertEquals(6, retrieveAllNotesFromDB().size(), "Number of Notes in DB");
        testDeleteNote(fetchedNote);
        assertEquals(0, retrieveAllNotesFromDB().size(), "Number of Notes in DB");
    }

    @Test
    public void deleteNoteWithCategoriesFromDB() {
        NoteBase fetchedNote = testPostAndGetNote(getSimpleNote().addCategories(testCategories));
        assertEquals(testCategories.size(), retrieveCategoriesFromDB().size(), "Number of categories in DB");
        SearchCriteria criteria = new SearchCriteria().setCategories(testCategories);
        assertEquals(1, findMatchingNotesInDB(criteria).size(), "Number of Notes containing " + testCategories);
        testDeleteNote(fetchedNote);
        assertEquals(0, retrieveAllNotesFromDB().size(), "Number of Notes in DB");
        assertEquals(0, retrieveCategoriesFromDB().size(), "Number of categories in DB");
        assertEquals(0, findMatchingNotesInDB(criteria).size(), "Number of Notes containing " + testCategories);
    }

    private <T extends NoteBase> void testDeleteNote(T note) {
        assertNotNull(note.getId(), "Node ID is not null");
        HttpResponse<String> deleteResponse = sendRequest(new RequestBuilder(HttpMethod.DELETE,
                BASE_TEST_URL + "/notes/" + note.getId()), deleteResponse());
        assertEquals(204, deleteResponse.statusCode(), "HTTP response status for DELETE");
        HttpResponse<String> getResponse = sendRequest(new RequestBuilder(HttpMethod.GET,
                BASE_TEST_URL + "/notes/" + note.getId()), failedGetResponse());
        assertEquals(404, getResponse.statusCode(), "HTTP response status for GET after DELETE");
    }
}
