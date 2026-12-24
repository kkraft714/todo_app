package server;

import io.javalin.http.BadRequestResponse;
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
            config.jsonMapper(new JavalinJackson().updateMapper(NoteUtils::configureObjectMapper));
            // Port 7000 is for the Java backend server, while port 3000 is for UI frontend testing
            config.bundledPlugins.enableCors(cors -> {
                cors.addRule(it -> it.allowHost("http://localhost:3000")); // For UI development
            });
            config.routes.apiBuilder(() -> {
                path("/api/notes", () -> {
                    post(ctx -> {
                        LOG.debug("Raw Request Body:\n{}", ctx.body());
                        NoteBase newNote = ctx.bodyAsClass(NoteBase.class);
                        // ToDo: Do I need additional error-checking here?
                        if (newNote.getId() != null) {
                            throw new BadRequestResponse("Can't use POST call on an existing Note (ID "
                                    + newNote.getId() + ")");
                        }
                        NoteBase savedNote = commitNoteToDB(newNote);
                        ctx.header("Location", "/api/notes/" + savedNote.getId());
                        ctx.status(201).json(savedNote);
                    });
                    path("/{id}", () -> {
                        get(ctx -> {
                            ctx.json(getNoteFromDB(ctx));
                        });
                        put(ctx -> {
                            Long pathId = ctx.pathParamAsClass("id", Long.class).get();
                            NoteBase incomingNote = ctx.bodyAsClass(NoteBase.class);
                            NoteBase existingNote = getNoteFromDB(ctx);
                            if (incomingNote.getId() == null || !incomingNote.getId().equals(pathId)) {
                                throw new BadRequestResponse("Body ID (" + incomingNote.getId()
                                        + ") does not match path ID (" + pathId + ")");
                            }
                            if (existingNote.getParent() != null) {
                                throw new BadRequestResponse("Unable to update child note #" + incomingNote.getId()
                                        + ". Must update notes at the top parent level");
                            }
                            ctx.json(commitNoteToDB(incomingNote));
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
}
