package ui.request.dto;

import server.note.*;

import java.util.List;

public class NotePatchDTO extends NoteBasePatchDTO {
    // public NotePatchDTO() { super(); }
    public List<NoteBase> childNotes;
    public List<Link> links;

    public NotePatchDTO withChildNotes(List<NoteBase> childNotes) { this.childNotes = childNotes; return this; }
    public NotePatchDTO withLinks(List<Link> links) { this.links = links; return this; }
}
