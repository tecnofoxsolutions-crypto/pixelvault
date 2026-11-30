package cl.duoc.pixelvault.entity;

import jakarta.persistence.Embeddable;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/** Registro del historial de estados de una orden: quién la movió y cuándo. */
@Embeddable
@Getter
@Setter
@NoArgsConstructor
public class CambioEstado {
    private String estado;
    private String fecha;
    private Long usuarioId;
    private String usuarioNombre;
}
