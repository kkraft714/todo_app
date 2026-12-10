package ui.request.dto;

import server.categories.Category;
import server.note.Entity;

import java.math.BigDecimal;

public class ProductPatchDTO extends NotePatchDTO {
    public Entity owner;
    public Category type;
    public BigDecimal price;

    public ProductPatchDTO withOwner(Entity owner) { this.owner = owner; return this; }
    public ProductPatchDTO withType(Category type) { this.type = type; return this; }
    public ProductPatchDTO withPrice(BigDecimal price) { this.price = price; return this; }
    public ProductPatchDTO withPrice(double price) { this.price = new BigDecimal(price); return this; }
}
