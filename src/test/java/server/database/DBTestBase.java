package server.database;

import org.junit.jupiter.api.*;
import server.categories.Category;
import server.element.Address;
import server.element.Email;
import server.element.Phone;
import server.note.Entity;
import server.note.User;

import java.util.Set;

import static server.NoteTestHelper.*;

public class DBTestBase {
    static User testUser;    // ToDo: Temporary placeholder
    static final Set<Category> testCategories = Set.of(Category.of("Category1"), Category.of("Category2"));
    public static final Address testAddress = new Address().setAddress1("123 4th St.").setCity("Menlo Park");
    public static final Phone testPhone = new Phone().setNumber("775-3433").setType(Phone.PhoneType.HOME);
    public static final Email testEmail = new Email().setAddress("user1@gmail.com").setType(Email.EmailType.PERSONAL);
    public static final Entity testOwner = new Entity("New owner name", "", Entity.EntityType.PERSON);

    @BeforeAll
    public static void setUpTestSessionFactory() { initializeTestTransactionManager(); }

    @BeforeEach
    public void initialize() throws Exception {
        resetTestDB();
        // ToDo: May not need this?
        testUser = getTestUser();
        // testUser = trxMgr.runTransaction(session -> { return session.merge(getTestUser()); });
    }

    @AfterEach
    public void testCleanup() {
        // ToDo: Do I need to clean up testSessionFactory here (currently done in @AfterAll)?
        resetNoteNumber();
    }

    @AfterAll
    public static void closeSessionFactory() {
        closeTestSessionFactory();
    }
}
