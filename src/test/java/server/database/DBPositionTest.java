package server.database;

import server.note.*;
import org.junit.jupiter.api.Test;

import static server.NoteTestHelper.*;
import static org.junit.jupiter.api.Assertions.*;

public class DBPositionTest extends DBTestBase {
    @Test
    public void addFirstNote() {
        testUser.addNote(getSimpleNote(), 0);
        testUser = commitUserToDB(testUser);
        assertEquals(1, testUser.getNotes().size(), "Number of notes for user " + testUser.getName());
        assertEquals(10000.0, testUser.getNotes().getFirst().getPosition(), 0.0001, "Note position");
    }

    @Test
    public void addSecondNoteAbove() {
        testUser.addNote(getSimpleNote(), 0);
        testUser.addNote(getSimpleNote(), 0);
        testUser = commitUserToDB(testUser);
        assertEquals(2, testUser.getNotes().size(), "Number of notes for user " + testUser.getName());
        assertEquals(0.0, testUser.getNotes().getFirst().getPosition(), 0.0001, "Note position");
    }

    @Test
    public void addSecondNoteBelow() {
        testUser.addNote(getSimpleNote(), 0);
        testUser.addNote(getSimpleNote(), 1);
        testUser = commitUserToDB(testUser);
        assertEquals(2, testUser.getNotes().size(), "Number of notes for user " + testUser.getName());
        assertEquals(20000.0, testUser.getNotes().getLast().getPosition(), 0.0001, "Note position");
    }

    // Note that commitAndRetrieveTestUser() also verifies Note positions
    @Test
    public void addNoteAtTopOfList() {
        User testBedUser = createFiveNoteTestBed();
        NoteBase newNote = getSimpleNote();
        testBedUser.addNote(newNote, 0);
        Double newNotePosition = newNote.getPosition();
        testBedUser = commitAndRetrieveTestUser(testBedUser);
        assertEquals(6, testBedUser.getNotes().size(), "Number of notes for User");
        assertEquals(newNotePosition, testBedUser.getNotes().getFirst().getPosition(), "Position of first Note");
    }

    @Test
    public void addNoteAtBottomOfList() {
        User testBedUser = createFiveNoteTestBed();
        NoteBase newNote = getSimpleNote();
        testBedUser.addNote(newNote, 5);
        Double newNotePosition = newNote.getPosition();
        testBedUser = commitAndRetrieveTestUser(testBedUser);
        assertEquals(6, testBedUser.getNotes().size(), "Number of notes for User");
        assertEquals(newNotePosition, testBedUser.getNotes().getLast().getPosition(), "Position of last Note");
    }

    @Test
    public void addNoteInMiddleOfList() {
        User testBedUser = createFiveNoteTestBed();
        NoteBase newNote = getSimpleNote();
        testBedUser.addNote(newNote, 2);
        Double newNotePosition = newNote.getPosition();
        testBedUser = commitAndRetrieveTestUser(testBedUser);
        assertEquals(6, testBedUser.getNotes().size(), "Number of notes for User");
        assertEquals(newNotePosition, testBedUser.getNotes().get(2).getPosition(), "Position of 3rd Note");
    }

    // Note that addNote() calls insertNote() which automatically handles the MOVE case
    @Test
    public void moveNoteToTopOfList() {
        User testBedUser = createFiveNoteTestBed();
        NoteBase noteToMove = testBedUser.getNotes().get(2);
        testBedUser.addNote(noteToMove, 0);
        testBedUser = commitAndRetrieveTestUser(testBedUser);
        assertEquals(noteToMove, testBedUser.getNotes().getFirst(), "First Note in list");
        assertEquals(5, testBedUser.getNotes().size(), "Size of list after moving a Note");
    }

    @Test
    public void moveNoteToBottomOfList() {
        User testBedUser = createFiveNoteTestBed();
        NoteBase noteToMove = testBedUser.getNotes().get(2);
        testBedUser.addNote(noteToMove, 5);
        testBedUser = commitAndRetrieveTestUser(testBedUser);
        assertEquals(noteToMove, testBedUser.getNotes().getLast(), "Last Note in list");
        assertEquals(5, testBedUser.getNotes().size(), "Size of list after moving a Note");
    }

    @Test
    public void moveNoteToMiddleOfList() {
        User testBedUser = createFiveNoteTestBed();
        // Move 1st note in between 3rd and 4th (index 2 and 3)
        NoteBase noteAbove = testBedUser.getNotes().get(2);
        NoteBase noteBelow = testBedUser.getNotes().get(3);
        NoteBase noteToMove = testBedUser.getNotes().getFirst();
        testBedUser.addNote(noteToMove, 2);
        testBedUser = commitAndRetrieveTestUser(testBedUser);
        assertEquals(noteAbove, testBedUser.getNotes().get(1), "2nd Note in list");
        assertEquals(noteToMove, testBedUser.getNotes().get(2), "3rd Note in list");
        assertEquals(noteBelow, testBedUser.getNotes().get(3), "4th Note in list");
        assertEquals(5, testBedUser.getNotes().size(), "Size of list after moving a Note");
    }

    @Test
    public void childNotesAreRetrievedFromDBInPositionOrder() {
        // ToDo: Add addChildren() method?
        Note testNote = getTestNote();
        for (Link link : createFiveLinkTestBedOutOfPositionOrder()) {
            // Skip the automated Note position handling here and manually add parent
            link.setParent(testNote);
            testNote.getChildNotes().add(link);
        }
        testNote = commitAndRetrieveTestNote(testNote);
        assertNotesAreInPositionOrder(testNote.getChildNotes());
    }

    @Test
    public void linksAreRetrievedFromDBInPositionOrder() {
        // ToDo: Clean up this code? Maybe add addChildren() and commitAndRetrieveTestNote()?
        Note testNote = getTestNote();
        // Skip the automated Note position handling here
        for (Link link : createFiveLinkTestBedOutOfPositionOrder()) { testNote.getLinks().add(link); }
        testNote = commitAndRetrieveTestNote(testNote);
        assertNotesAreInPositionOrder(testNote.getLinks());
    }

    @Test
    public void deleteNoteFromTopOfList() { runDeleteTestOnFiveNoteList(0); }

    @Test
    public void deleteNoteFromBottomOfList() { runDeleteTestOnFiveNoteList(4); }

    @Test
    public void deleteNoteFromMiddleOfList() { runDeleteTestOnFiveNoteList(2); }

    private void runDeleteTestOnFiveNoteList(int noteIndex) {
        User testBedUser = createFiveNoteTestBed();
        NoteBase removedNote = testBedUser.removeNote(noteIndex);
        testBedUser = commitAndRetrieveTestUser(testBedUser);
        assertEquals(4, testBedUser.getNotes().size(), "Number of notes for User");
        assertFalse(testBedUser.getNotes().contains(removedNote), "Deleted Note still in list");
    }
}
