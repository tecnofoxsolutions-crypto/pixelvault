package cl.duoc.pixelvault.entity;

import jakarta.persistence.Embeddable;
import jakarta.persistence.Lob;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/** Línea de la boleta: guarda nombre y precio al momento de comprar. */
@Embeddable
@Getter
@Setter
@NoArgsConstructor
public class OrdenItem {
    private Long productoId;
    private String nombre;
    private Integer precio;
    private Integer cantidad;
    @Lob
    private String imagen;
}
