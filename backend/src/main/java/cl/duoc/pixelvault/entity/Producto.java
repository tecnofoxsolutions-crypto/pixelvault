package cl.duoc.pixelvault.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/** Videojuego físico a la venta. El código se arma por plataforma: PS5-0001, NSW-0002... */
@Entity
@Table(name = "productos")
@Getter
@Setter
@NoArgsConstructor
public class Producto implements ConId {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, length = 20)
    private String codigo;

    @Column(nullable = false)
    private String nombre;

    private Long categoriaId;
    private String plataforma;

    @Column(nullable = false)
    private Integer precio;

    /** Precio rebajado, o null si no está en oferta */
    private Integer precioOferta;

    @Column(nullable = false)
    private Integer stock;

    private Integer stockCritico;

    @Lob
    private String descripcion;

    /** Ruta de la imagen (/img/x.jpg), URL externa o imagen comprimida en base64 */
    @Lob
    private String imagen;

    @Embedded
    private Encuadre encuadre;

    private boolean activo = true;
    private boolean destacado;

    /** Precio que se cobra: el de oferta si existe y es menor que el normal */
    public int precioFinal() {
        return precioOferta != null && precioOferta < precio ? precioOferta : precio;
    }
}
