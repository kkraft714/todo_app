package ui.request.dto;

import server.note.Entity.EntityType;

public class EntityPatchDTO<T extends EntityPatchDTO<T>> extends NotePatchDTO<T> {
    public EntityType type;
    public T withType(EntityType type) { this.type = type; return self(); }
}
