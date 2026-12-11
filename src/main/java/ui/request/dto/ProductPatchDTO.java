package ui.request.dto;

import server.categories.Category;
import server.note.Entity;

import java.math.BigDecimal;
import java.math.RoundingMode;

public class ProductPatchDTO extends NotePatchDTO {
    public Entity owner;
    public Category type;
    public BigDecimal price;

    public ProductPatchDTO withOwner(Entity owner) { this.owner = owner; return this; }
    public ProductPatchDTO withType(Category type) { this.type = type; return this; }
    public ProductPatchDTO withPrice(BigDecimal price) {
        this.price = price.setScale(2, RoundingMode.HALF_DOWN);
        return this;
    }
    public ProductPatchDTO withPrice(double price) { return withPrice(new BigDecimal(price)); }
}
