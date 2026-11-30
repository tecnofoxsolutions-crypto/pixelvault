package cl.duoc.pixelvault.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/** Artículo del blog. El cuerpo es HTML. */
@Entity
@Table(name = "articulos")
@Getter
@Setter
@NoArgsConstructor
public class Articulo implements ConId {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private String slug;
    private String categoria;
    private String nombreCategoria;
    private String badgeColor;

    @Column(nullable = false)
    private String titulo;

    private String autor;
    private String fecha;
    private String tiempoLectura;

    @Lob
    private String imagen;

    @Column(length = 1000)
    private String resumen;

    @Lob
    private String cuerpo;
}
