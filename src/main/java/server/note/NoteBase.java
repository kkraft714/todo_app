package server.note;

import com.fasterxml.jackson.annotation.JsonBackReference;
import com.fasterxml.jackson.annotation.JsonProperty;
import server.categories.Category;
import server.categories.InternalCategory;

import jakarta.persistence.*;
import java.time.LocalDateTime;
import java.util.HashSet;
import java.util.Set;

import com.fasterxml.jackson.annotation.JsonSubTypes;
import com.fasterxml.jackson.annotation.JsonTypeInfo;

import static server.NoteUtils.isSet;
import static server.database.HibernateUtil.*;

/**
 * This is the base class for all Note objects. It can be used for leaf-type notes with no child elements.
 */
// ToDo: Provide separate logger here for Note classes (instead of server.NoteUtils.LOG)?
@JsonTypeInfo(use = JsonTypeInfo.Id.NAME, include = JsonTypeInfo.As.PROPERTY, property = "note_type",
        defaultImpl = NoteBase.class)
@JsonSubTypes({
        @JsonSubTypes.Type(value = Note.class, name = "NOTE"),
        @JsonSubTypes.Type(value = Entity.class, name = "ENTITY"),
        @JsonSubTypes.Type(value = Contact.class, name = "CONTACT"),
        @JsonSubTypes.Type(value = Product.class, name = "PRODUCT"),
        @JsonSubTypes.Type(value = Link.class, name = "LINK"),
        @JsonSubTypes.Type(value = ScheduleItem.class, name = "SCHEDULE_ITEM")
})
@jakarta.persistence.Entity    // Import includes full path due to conflict with the Entity class
@Table(name = "note_base")
@Inheritance(strategy = InheritanceType.SINGLE_TABLE)
@DiscriminatorColumn(name = "note_type", discriminatorType = DiscriminatorType.STRING)
@DiscriminatorValue("SIMPLE_NOTE")
public class NoteBase {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id", updatable = false, nullable = false)
    // Adding access = JsonProperty.Access.READ_ONLY causes unset IDs
    // @JsonProperty(value = "id", access = JsonProperty.Access.READ_ONLY)   // This is required to serialize the ID field
    // @JsonProperty(access = JsonProperty.Access.READ_ONLY)
    @JsonProperty("id")
    private Long id;
    protected String name;
    protected String description;
    // ToDo: Should a child Note inherit its parent's categories (maybe conceptually but not literally)?
    @ElementCollection(fetch = FetchType.EAGER)
    @CollectionTable(name = "categories", joinColumns = @JoinColumn(name = "note_id"))
    protected Set<Category> categories = new HashSet<>();
    @JsonProperty(access = JsonProperty.Access.READ_ONLY)
    private final LocalDateTime dateCreated = LocalDateTime.now();
    private Boolean completed = false;
    private Double position;    // Position in list display on UI
    // Self-reference back to the parent Note container row, required for Hibernate
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "parent_note_id")
    @JsonBackReference
    private Note parent;

    // ToDo: Maybe require name and get rid of complicated "name or description" logic?
    public NoteBase(String newName, String newDescription) {
        // ToDo: Add validation method for name and description (i.e. not null/empty)
        this.name = setName(newName, newDescription);
        // ToDo: Set description to empty if we use it for the name?
        this.description = newDescription;
    }

    // ToDo: How to enforce required fields when Jackson and Hibernate start with no-arg constructor?
    protected NoteBase() {}    // Required zero-arg constructor for Hibernate

    // Enforce that either name of description must be provided
    private static String setName(String newName, String newDescription) {
        if (!isSet(newName)) {
            if (!isSet(newDescription)) {
                throw new IllegalArgumentException("Must provide a name or description for a note");
            }
            return newDescription;
        }
        return newName;
    }

    public Note getParent() { return parent; }
    public void setParent(Note parent) { this.parent = parent; }
    public Long getId() { return id; }
    public String getName() { return name; }
    // ToDo: Move name validation to the constructor and throw an exception if for null/empty name?
    public NoteBase setName(String newName) { this.name = setName(newName, description); return this; }
    public String getDescription() { return description; }
    public NoteBase setDescription(String newDescription) { description = newDescription; return this; }
    // ToDo: Add Javadoc
    public Set<Category> getCategories() { return categories; }
    public NoteBase addCategory(Category cat) { categories.add(cat); return this; }
    public NoteBase addCategory(String cat) { categories.add(Category.of(cat)); return this; }
    public NoteBase addCategory(InternalCategory cat) { categories.add(Category.of(cat)); return this; }
    public NoteBase addCategories(Set<Category> cats) { categories.addAll(cats); return this; }
    public NoteBase removeCategory(String cat) { categories.remove(Category.of(cat)); return this; }
    public LocalDateTime getDateCreated() { return dateCreated; }
    public boolean isCompleted() { return completed != null && completed; }
    public NoteBase setCompleted(boolean isCompleted) { completed = isCompleted; return this; }
    public NoteBase markCompleted() { return setCompleted(true); }
    public Double getPosition() { return position; }
    public void setPosition(Double position) { this.position = position; }

    @SuppressWarnings("EqualsWhichDoesntCheckParameterClass")
    @Override
    public boolean equals(Object obj) { return equalsHelper(this, obj); }

    @Override
    // Apparently this is a standard Hibernate kludge (HashSet falls back to equals() for resolving collisions)
    public int hashCode() { return getClass().hashCode(); }
    // ToDo: Support toString() method?
}
