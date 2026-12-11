package ui.request.dto;

import server.note.*;

import java.util.List;

public class NotePatchDTO<T extends NotePatchDTO<T>> extends NoteBasePatchDTO<T> {
    public List<NoteBase> childNotes;
    public List<Link> links;

    public T withChildNotes(List<NoteBase> childNotes) { this.childNotes = childNotes; return self(); }
    public T withLinks(List<Link> links) { this.links = links; return self(); }
}
