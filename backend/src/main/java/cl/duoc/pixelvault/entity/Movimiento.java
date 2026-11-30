package cl.duoc.pixelvault.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/** Entrada del historial (bitácora) de la plataforma: quién hizo qué y cuándo. */
@Entity
@Table(name = "movimientos")
@Getter
@Setter
@NoArgsConstructor
public class Movimiento implements ConId {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private String fecha;
    private Long usuarioId;
    private String usuarioNombre;
    private String rol;
    private String categoria;
    private String accion;

    @Column(length = 1000)
    private String detalle;
}
