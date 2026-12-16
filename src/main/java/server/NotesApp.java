package server;

import com.fasterxml.jackson.annotation.JsonProperty;
import io.javalin.http.Context;
import io.javalin.http.HttpStatus;
import io.javalin.http.NotFoundResponse;
import server.note.*;

import io.javalin.Javalin;
import io.javalin.json.JavalinJackson;

import static server.NoteUtils.LOG;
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

    public NotesApp() {}

    public static Javalin initializeNotesApp() {
        return Javalin.create(config -> {
            config.jsonMapper(new JavalinJackson().updateMapper(mapper -> {
                NoteUtils.configureObjectMapper(mapper);
                mapper.addMixIn(NoteBase.class, ServerNoteBaseMixin.class);
            }));
            // Port 7000 is for the Java backend server, while port 3000 is for UI frontend testing
            config.bundledPlugins.enableCors(cors -> {
                cors.addRule(it -> it.allowHost("http://localhost:3000")); // For UI development
            });
            config.routes.apiBuilder(() -> {
                path("/api/notes", () -> {
                    post(ctx -> {
                        LOG.debug("Raw Request Body:\n{}", ctx.body());
                        NoteBase savedNote = commitNoteToDB(ctx.bodyAsClass(NoteBase.class));
                        // ToDo: Do I need some kind of error-checking here?
                        ctx.header("Location", ctx.path() + savedNote.getId());
                        ctx.status(201).json(savedNote);
                    });
                    path("/{id}", () -> {
                        get(ctx -> {
                            ctx.json(getNoteFromDB(ctx));
                        });
                        patch(ctx -> {
                            NoteBase originalNote = getNoteFromDB(ctx);
                            NoteBase updatedNote = updateNote(originalNote, ctx);
                            ctx.json(updatedNote);
                        });
                        delete(ctx -> {
                            Long id = ctx.pathParamAsClass("id", Long.class).get();
                            try {
                                removeNoteByID(id);
                            } catch (IllegalArgumentException ex) {
                                throw new NotFoundResponse(ex.getMessage());
                            }
                            ctx.status(HttpStatus.NO_CONTENT);
                        });
                    });
                });
            });
        });
    }

    public static void main(String[] args) {
        // ToDo: Move this into a separate method for testing (e.g. initializeTestServer())?
        // initializeProductionTransactionManager();
        initializeNotesApp().start(7000);
    }

    private static NoteBase getNoteFromDB(Context ctx) {
        Long id = ctx.pathParamAsClass("id", Long.class).get();
        NoteBase note = retrieveNoteFromDB(id);
        if (note == null) {
            ctx.status(404);
            throw new NotFoundResponse("Failed to find note with ID " + id);
        }
        return note;
    }

    // ToDo: Looks like the updates don't currently preserve Note position
    public static <T extends NoteBase> T updateNote(T note, Context ctx) {
        try {
            ((JavalinJackson)ctx.jsonMapper()).getMapper().readerForUpdating(note).readValue(ctx.body());
        } catch (Exception ex) {
            throw new RuntimeException("Failed to update " + (note == null ? " null note" : "note " + note.getId())
                    + " with JSON patch: " + ctx.body(), ex);
        }
        // ToDo: Log updated Note instead?
        LOG.debug("JSON patch string: {}\nUpdated Note: {}", ctx.body(), note.toString());
        return commitNoteToDB(note);
    }

    // ToDo: Why not move this to configureObjectMapper() in NoteUtils?
    private abstract static class ServerNoteBaseMixin {
        @JsonProperty(value = "id", access = JsonProperty.Access.READ_ONLY)
        Long id;
    }
}
