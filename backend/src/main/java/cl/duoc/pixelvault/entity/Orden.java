package cl.duoc.pixelvault.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.util.ArrayList;
import java.util.List;

/**
 * Orden de compra con código PV-000001.
 * Flujo: despacho = En preparación → Asignado a repartidor → En camino → Entregada;
 *        retiro   = En preparación → Lista para retiro → Entregada. También puede quedar Cancelada.
 */
@Entity
@Table(name = "ordenes")
@Getter
@Setter
@NoArgsConstructor
public class Orden implements ConId {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, length = 12)
    private String numero;

    /** Fecha y hora en formato ISO 8601 */
    private String fecha;

    private Long usuarioId;

    @Embedded
    private ClienteOrden cliente;

    @Embedded
    private DireccionEntrega direccion;

    /** retiro | despacho */
    private String tipoEntrega;

    @ElementCollection(fetch = FetchType.EAGER)
    @CollectionTable(name = "orden_items", joinColumns = @JoinColumn(name = "orden_id"))
    @OrderColumn(name = "posicion")
    private List<OrdenItem> items = new ArrayList<>();

    private Integer subtotal;
    private Integer despacho;
    private Integer total;
    private String estado;

    private Long repartidorId;
    private String repartidorNombre;

    /** Foto del paquete entregado (imagen comprimida en base64) */
    @Lob
    private String fotoEntrega;

    @Column(length = 500)
    private String comentarioEntrega;

    @ElementCollection(fetch = FetchType.EAGER)
    @CollectionTable(name = "orden_historial", joinColumns = @JoinColumn(name = "orden_id"))
    @OrderColumn(name = "posicion")
    private List<CambioEstado> historialEstados = new ArrayList<>();
}
