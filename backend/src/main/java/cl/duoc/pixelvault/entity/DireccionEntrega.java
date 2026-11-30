package cl.duoc.pixelvault.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Embeddable
@Getter
@Setter
@NoArgsConstructor
public class DireccionEntrega {
    private String calle;
    private String depto;
    private String region;
    private String comuna;
    @Column(length = 300)
    private String indicaciones;
}
