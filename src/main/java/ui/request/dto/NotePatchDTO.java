package ui.request.dto;

import server.note.*;

import java.util.ArrayList;
import java.util.List;

public class NotePatchDTO<T extends NotePatchDTO<T>> extends NoteBasePatchDTO<T> {
    public List<NoteBasePatchDTO<?>> childNotes;
    // ToDo: Need to add a DTO for Link if I want to support partial updates
    public List<Link> links;

    public T withChildNotes(List<NoteBasePatchDTO<?>> childNotes) { this.childNotes = childNotes; return self(); }
    public T withLinks(List<Link> links) { this.links = links; return self(); }
}
