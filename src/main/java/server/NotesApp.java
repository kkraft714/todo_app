package server;

import server.note.*;

import io.javalin.Javalin;
import io.javalin.json.JavalinJackson;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import static server.database.HibernateUtil.*;
import static io.javalin.apibuilder.ApiBuilder.*;

// ToDo: Convert this class to be the application entry point
// ToDo: Add searchForContacts() API (can just search with noteType Contact)?
// ToDo: Track contacts by type (e.g. people and businesses)?
// ToDo: Have a mechanism to complete/deactivate notes and don't load them by default
// ToDo: Add Javadoc (this is the main program / entry point)!
//   E.g. user-defined versus internal categories
// ToDo: Add DEBUG logging (for exception context)
// ToDo: Can (or should) this class be a static singleton (how would that work with Hibernate)?
public class NotesApp {
    // ToDo: Create one universal logger for the whole app?
    private static final Logger LOG = LogManager.getLogger(NotesApp.class);

    public NotesApp() {
    }

    public static Javalin initializeNotesApp() {
        // ToDo: Set up standard Note categories (e.g. scheduled, purchase, etc.)
        return Javalin.create(config -> {
            config.jsonMapper(new JavalinJackson().updateMapper(objectMapper -> {
                objectMapper.registerModule(new com.fasterxml.jackson.datatype.jsr310.JavaTimeModule());
                objectMapper.disable(com.fasterxml.jackson.databind.SerializationFeature.WRITE_DATES_AS_TIMESTAMPS);
            }));
            // Port 7000 is for the Java backend server, while port 3000 is for UI frontend testing
            config.bundledPlugins.enableCors(cors -> {
                cors.addRule(it -> it.allowHost("http://localhost:3000")); // For UI development
            });
            config.routes.apiBuilder(() -> {

                path("/api/notes", () -> {

                    get("/{id}", ctx -> {
                        Long id = ctx.pathParamAsClass("id", Long.class).get();
                        NoteBase note = retrieveNoteFromDB(id);
                        if (note != null) {
                            ctx.json(note);
                        } else {
                            ctx.status(404);
                        }
                    });
                    path("/{id}/childnotes", () -> {
                        post(ctx -> {
                            String parentId = ctx.pathParam("id");
                            NoteBase incomingSubNote = ctx.bodyAsClass(NoteBase.class);
                        });
                    });
                    post(ctx -> {
                        NoteBase savedNote = commitNoteToDB(ctx.bodyAsClass(NoteBase.class));
                        ctx.header("Location", ctx.path() + "/" + savedNote.getId());
                        ctx.status(201).json(savedNote);
                    });
                });
            });
        });
    }

    public static void main(String[] args) {
        initializeTestTransactionManager();     // ToDo: Find a better way to initialize test vs. production runs
        initializeNotesApp().start(7000);
    }
}
