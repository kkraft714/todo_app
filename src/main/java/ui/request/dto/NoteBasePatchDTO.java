package ui.request.dto;

import server.categories.Category;
import server.note.Note;

import java.util.Set;

public class NoteBasePatchDTO {
    public String name;
    public String description;
    public Boolean completed;
    public Set<Category> categories;
    // ToDo: Should I include position?
    public Note parent;

    public NoteBasePatchDTO withName(String name) { this.name = name; return this; }
    public NoteBasePatchDTO withDescription(String description) { this.description = description; return this; }
    public NoteBasePatchDTO isCompleted() { this.completed = true; return this; }
    public NoteBasePatchDTO withCategories(Set<Category> categories) { this.categories = categories; return this; }
    public NoteBasePatchDTO withParent(Note parent) { this.parent = parent; return this; }
}
