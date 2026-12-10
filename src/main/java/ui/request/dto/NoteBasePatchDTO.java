package ui.request.dto;

import server.categories.Category;
import server.note.Note;

import java.util.Set;

public class NoteBasePatchDTO<T extends NoteBasePatchDTO<T>> {
    public String name;
    public String description;
    public Boolean completed;
    public Set<Category> categories;
    // ToDo: Should I include position?
    public Note parent;

    @SuppressWarnings("unchecked")
    protected T self() { return (T) this; }

    public T withName(String name) { this.name = name; return self(); }
    public T withDescription(String description) { this.description = description; return self(); }
    public T withCompleted(Boolean completed) { this.completed = completed; return self(); }
    public T markCompleted() { return withCompleted(true); }
    public T withCategories(Set<Category> categories) { this.categories = categories; return self(); }
    // From PR review: Patching a transient Note (id == null) will fail in session.merge
    public T withParent(Note parent) { this.parent = parent; return self(); }
}
