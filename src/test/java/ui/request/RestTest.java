package ui.request;

import io.javalin.http.BadRequestResponse;
import server.SearchCriteria;
import server.categories.Category;
import server.database.DBTestBase;
import server.element.Price;
import server.note.*;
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

// ToDo:
//  - Test updating parent (i.e. moving a note)
//  - Test updating a Link (update name, description, change broken to true)
//  - Test updating values to null or empty
//  - Add Contact POST test with Address, Phone, and, Email
//  - Test POST Note with sub-links
//  - Test POST on an existing note (should fail)
//  - Test PUT with a missing ID
//  - Test PUT with an invalid ID
//  - Add negative tests for 404 on GET/PUT
//  - Add negative tests for deleting a nonexistent ID (404) and a non-numeric ID (400)
//  - Test deleting an Entity/Contact referenced as Product.owner (should fail due to FK constraint error (500))

// These tests mostly mimic the ones in DBSanityTest, but they invoke the DB calls via the REST API endpoints
public class RestTest extends DBTestBase {
    private static final String SERVER_URL = "http://localhost:7000";
    private static final String NOTES_URL = SERVER_URL + "/api/notes/";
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
                NOTES_URL + note.getId()), null);    // Default ResponseHandler expects 200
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
        assertEquals(fetchedNote, fetchedNote.getChildNote(0).getParent(), "Parent of child note");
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
        assertEquals(fetchedNote, childNote.getParent(), "Parent of child note");
        assertEquals(childNote, childNote.getChildNote(0).getParent(), "Parent of grandchild note");
    }

    @Test
    public void postAndGetNoteWithOneChildOfEachNoteType() {
        // ToDo: Note that Link types are now routed to the links list (create a separate test))
        Note newNote = getTestNote().addChildNote(getSimpleNote()).addChildNote(getTestNote())
                .addChildNote(getTestPerson()).addChildNote(getTestBusiness()).addChildNote(getTestProduct())
                .addChildNote(getTestArtist()).addChildNote(getTestScheduleItem());
        Note fetchedNote = testPostAndGetNote(newNote);
        assertEquals(7, fetchedNote.getChildNotes().size(), "Number of child notes");
        List<Class<? extends NoteBase>> childTypes = List.of(NoteBase.class, Note.class, Contact.class,
                Contact.class, Product.class, Entity.class, ScheduleItem.class);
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
                NOTES_URL).body(serializeToJson(note)), expectedStatus(201));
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
    public void updateSimpleNote() {
        NoteBase originalNote = testPostAndGetNote(getSimpleNote());
        String newNoteName = "New note name";
        String newDescription = "New note description";
        NoteBase updatedNote = testPutAndGetNote(
                originalNote.setName(newNoteName).setDescription(newDescription).markCompleted());
        assertEquals(newNoteName, updatedNote.getName(), "Updated Note name");
        assertEquals(newDescription, updatedNote.getDescription(), "Updated Note description");
        assertTrue(updatedNote.isCompleted(), "Updated Note completion status");
    }

    @Test
    public void updateNoteWithChildNote() {
        Note originalNote = testPostAndGetNote(getTestNote());
        Note updatedNote = testPutAndGetNote(originalNote.addChildNote(getSimpleNote()));
        assertEquals(1, updatedNote.getChildNotes().size(), "Number of child notes");
    }

    @Test
    public void updateNoteWithSecondChildNote() {
        Note originalNote = testPostAndGetNote(getTestNote().addChildNote(getSimpleNote()));
        Note updatedNote = testPutAndGetNote(originalNote.addChildNote(getSimpleNote()));
        assertEquals(2, updatedNote.getChildNotes().size(), "Number of child notes");
    }

    @Test
    public void updateNoteWithGrandchildNote() {
        Note originalNote = testPostAndGetNote(getTestNote().addChildNote(getTestNote()));
        assertEquals(0, ((Note)originalNote.getChildNote(0)).getChildNotes().size(), "Number of grandchild notes");
        ((Note)originalNote.getChildNotes().getFirst()).addChildNote(getSimpleNote());
        Note updatedNote = testPutAndGetNote(originalNote);
        assertEquals(1, ((Note)updatedNote.getChildNote(0)).getChildNotes().size(), "Number of grandchild notes");
    }

    // ToDo: Can I enforce/validate these requirements at the request level (e.g. validateRequest())?
    @Test
    public void updateChildNoteDirectly() {
        Note originalNote = testPostAndGetNote(getTestNote().addChildNote(getTestNote()));
        NoteBase childNote = originalNote.getChildNotes().getFirst();
        childNote.setName("Updated child note");
        sendRequest(new RequestBuilder(HttpMethod.PUT, NOTES_URL + childNote.getId())
                        .body(serializeToJson(childNote)), expectedStatus(400));
    }

    @Test
    public void updateNoteWithLink() {
        Note originalNote = testPostAndGetNote(getTestNote());
        Link newLink = getGoogleLink();
        Note updatedNote = testPutAndGetNote(originalNote.addLink(newLink));
        assertEquals(newLink, updatedNote.getLinks().getFirst(), "Updated Note link");
    }

    @Test
    public void updateContact() {
        Contact originalContact = testPostAndGetNote(getTestPerson());
        String newFirstName = "newFirst";
        String newLastName = "newLast";
        Contact updatedContact = testPutAndGetNote(originalContact.setFirstName(newFirstName).setLastName(newLastName)
                .addAddress(testAddress).addPhoneNumber(testPhone).addEmail(testEmail));
        assertNotNull(updatedContact.getName(), "Patched Contact name");
        assertEquals(newFirstName, updatedContact.getFirstName(), "Patched Contact first name");
        assertEquals(newLastName, updatedContact.getLastName(), "Patched Contact last name");
        assertEquals(testAddress, updatedContact.getAddresses().getFirst(), "Patched Contact address");
        assertEquals(testPhone, updatedContact.getPhoneNumbers().getFirst(), "Patched Contact phone number");
        assertEquals(testEmail, updatedContact.getEmails().getFirst(), "Patched Contact email");
    }

    // @Test
    // ToDo: Currently a null check in Contact.setContactName() prevents this from working as specified below
    public void unsetContactNameIsUpdatedBasedOnFirstAndLastName() {
        String newFirstName = "newFirst";
        String newLastName = "newLast";
        Contact originalContact = testPostAndGetNote(getTestPerson());
        Contact updatedContact = testPutAndGetNote(originalContact.setFirstName(newFirstName).setLastName(newLastName));
        assertEquals(newFirstName + " " + newLastName, updatedContact.getName(), "Patched Contact name");
    }

    @Test
    public void updateProduct() {
        Product originalProduct = testPostAndGetNote(getTestProduct());
        Category newCategory = Category.of("New type");
        Price newPrice = new Price(19.99);
        Product updatedProduct = testPutAndGetNote(originalProduct.setType(newCategory).setPrice(newPrice));
        assertEquals(newCategory, updatedProduct.getType(), "Patched Product type");
        assertTrue(updatedProduct.getCategories().contains(newCategory),
                "Patched Product categories contain new category: " + newCategory);
        assertEquals(newPrice, updatedProduct.getPrice(), "Patched Product price");
    }

    @Test
    public void updateScheduleItem() {
        ScheduleItem originalScheduleItem = testPostAndGetNote(getTestScheduleItem());
        LocalDateTime newDate = ScheduleItem.convertToDate("1961-07-06 00:00:00 AM");
        ScheduleItem.CompletionStatus newStatus = ScheduleItem.CompletionStatus.CANCELED;
        ScheduleItem updatedScheduleItem = testPutAndGetNote(originalScheduleItem.setDate(newDate).setStatus(newStatus));
        assertEquals(newDate, updatedScheduleItem.getDate(), "Patched Schedule item date");
        assertEquals(newStatus, updatedScheduleItem.getStatus(), "Patched Schedule item status");
        assertTrue(updatedScheduleItem.isCompleted(), "Patched Schedule item is completed");
    }

    @Test
    public void updateScheduleItemMarkCompleted() {
        ScheduleItem originalScheduleItem = testPostAndGetNote(getTestScheduleItem());
        ScheduleItem updatedScheduleItem = testPutAndGetNote(originalScheduleItem.markCompleted());
        assertTrue(updatedScheduleItem.isCompleted(), "ScheduleItem is completed");
        assertEquals(ScheduleItem.CompletionStatus.COMPLETED, updatedScheduleItem.getStatus(),
                "Updated ScheduleItem status");
    }

    @SuppressWarnings("unchecked")
    private <T extends NoteBase> T testPutAndGetNote(T note) {
        HttpResponse<String> putResponse = sendRequest(new RequestBuilder(HttpMethod.PUT,
                NOTES_URL + note.getId()).body(serializeToJson(note)));
        assertEquals(200, putResponse.statusCode(), "HTTP response status for PUT");
        HttpResponse<String> getResponse = sendRequest(new RequestBuilder(HttpMethod.GET, NOTES_URL + note.getId()));
        assertEquals(200, getResponse.statusCode(), "HTTP response status for GET");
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
    public void deleteNoteWithCategories() {
        NoteBase fetchedNote = testPostAndGetNote(getSimpleNote().addCategories(testCategories));
        assertEquals(testCategories.size(), retrieveCategoriesFromDB().size(), "Number of categories in DB");
        SearchCriteria criteria = new SearchCriteria().setCategories(testCategories);
        assertEquals(1, findMatchingNotesInDB(criteria).size(), "Number of Notes containing " + testCategories);
        testDeleteNote(fetchedNote);
        assertEquals(0, retrieveAllNotesFromDB().size(), "Number of Notes in DB");
        assertEquals(0, retrieveCategoriesFromDB().size(), "Number of categories in DB");
        assertEquals(0, findMatchingNotesInDB(criteria).size(), "Number of Notes containing " + testCategories);
    }

    @Test
    public void deleteNoteWithMissingID() {
        sendRequest(new RequestBuilder(HttpMethod.DELETE, NOTES_URL), expectedStatus(404));
    }

    @Test
    public void deleteNoteThatIsNotInDB() {
        NoteBase fetchedNote = commitNoteToDB(getSimpleNote());
        removeNoteFromDB(fetchedNote);
        sendRequest(new RequestBuilder(HttpMethod.DELETE, NOTES_URL+ fetchedNote.getId()), expectedStatus(404));
    }

    private <T extends NoteBase> void testDeleteNote(T note) {
        assertNotNull(note.getId(), "Node ID is not null");
        // The expected status code is validated inside sendRequest()
        sendRequest(new RequestBuilder(HttpMethod.DELETE, NOTES_URL + note.getId()), expectedStatus(204));
        sendRequest(new RequestBuilder(HttpMethod.GET, NOTES_URL + note.getId()), expectedStatus(404));
    }

    // ToDo: Position tests (need POST and PUT endpoints for adding and modifying users):
    //  - addNoteAtTopOfList()
    //  - addNoteAtBottomOfList()
    //  - addNoteInMiddleOfList()
    //  - moveNoteToTopOfList()
    //  - moveNoteToBottomOfList()
    //  - moveNoteToMiddleOfList()
    //  - deleteNoteFromTopOfList()
    //  - deleteNoteFromBottomOfList()
    //  - deleteNoteFromMiddleOfList()
    //  - deleteNoteThatHasAlreadyBeenDeleted()
}
