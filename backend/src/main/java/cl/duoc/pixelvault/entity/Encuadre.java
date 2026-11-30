package cl.duoc.pixelvault.entity;

import jakarta.persistence.Embeddable;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/** Parte de la imagen que se muestra en la tarjeta: x e y en % (0 a 100) y zoom (1 a 2.5). */
@Embeddable
@Getter
@Setter
@NoArgsConstructor
public class Encuadre {
    private Double x;
    private Double y;
    private Double zoom;
}
