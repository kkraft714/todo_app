package ui.request.dto;

import server.note.Entity.EntityType;

public class EntityPatchDTO extends NotePatchDTO {
    public EntityType type;
    public EntityPatchDTO withType(EntityType type) { this.type = type; return this; }
}
