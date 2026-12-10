package ui.request.dto;

import server.note.ScheduleItem.CompletionStatus;

import java.time.LocalDateTime;

public class ScheduleItemPatchDTO extends NotePatchDTO<ScheduleItemPatchDTO> {
    public LocalDateTime date;
    public CompletionStatus status;

    public ScheduleItemPatchDTO withDate(LocalDateTime newDate) { this.date = newDate; return this; }
    public ScheduleItemPatchDTO withStatus(CompletionStatus newStatus) { this.status = newStatus; return this; }
}
