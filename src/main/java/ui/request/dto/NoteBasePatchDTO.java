package ui.request.dto;

import com.fasterxml.jackson.annotation.JsonSubTypes;
import com.fasterxml.jackson.annotation.JsonTypeInfo;
import server.categories.Category;
import server.note.*;

import java.util.Set;

@JsonTypeInfo(use = JsonTypeInfo.Id.NAME, include = JsonTypeInfo.As.PROPERTY, property = "note_type",
        defaultImpl = NoteBasePatchDTO.class)
@JsonSubTypes({
        @JsonSubTypes.Type(value = NotePatchDTO.class, name = "NOTE"),
        @JsonSubTypes.Type(value = EntityPatchDTO.class, name = "ENTITY"),
        @JsonSubTypes.Type(value = ContactPatchDTO.class, name = "CONTACT"),
        @JsonSubTypes.Type(value = ProductPatchDTO.class, name = "PRODUCT"),
        @JsonSubTypes.Type(value = LinkPatchDTO.class, name = "LINK"),
        @JsonSubTypes.Type(value = ScheduleItemPatchDTO.class, name = "SCHEDULE_ITEM")
})
public class NoteBasePatchDTO<T extends NoteBasePatchDTO<T>> {
    public Long id;
    public String name;
    public String description;
    public Boolean completed;
    public Set<Category> categories;
    public Double position;

    @SuppressWarnings("unchecked")
    protected T self() { return (T) this; }

    public T withID(Long id) { this.id = id; return self(); }
    public T withName(String name) { this.name = name; return self(); }
    public T withDescription(String description) { this.description = description; return self(); }
    public T withCompleted(Boolean completed) { this.completed = completed; return self(); }
    public T markCompleted() { return withCompleted(true); }
    public T withCategories(Set<Category> categories) { this.categories = categories; return self(); }
    public T withPosition(Double position) { this.position = position; return self(); }

    public static NoteBasePatchDTO<?> initializeTestNote(NoteBase note) {
        return new NoteBasePatchDTO<>().withName(note.getName()).withDescription(note.getDescription())
                .withCompleted(note.isCompleted()).withCategories(note.getCategories()).withPosition(note.getPosition());
    }
}
