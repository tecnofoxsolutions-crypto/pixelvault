package cl.duoc.pixelvault.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/** Datos de quien compra, copiados en la orden: la boleta no cambia si después edita su perfil. */
@Embeddable
@Getter
@Setter
@NoArgsConstructor
public class ClienteOrden {
    @Column(name = "cliente_nombre")
    private String nombre;
    @Column(name = "cliente_apellidos")
    private String apellidos;
    @Column(name = "cliente_correo")
    private String correo;
}
