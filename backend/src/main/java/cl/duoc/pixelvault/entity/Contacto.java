package cl.duoc.pixelvault.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/** Mensaje del formulario de contacto. El ticket PVT-000001 lo asigna la API. */
@Entity
@Table(name = "contactos")
@Getter
@Setter
@NoArgsConstructor
public class Contacto implements ConId {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(length = 12)
    private String ticket;

    private String nombre;
    private String correo;
    private String asunto;

    @Column(length = 1000)
    private String mensaje;

    private String fecha;
    private String estado;
}
