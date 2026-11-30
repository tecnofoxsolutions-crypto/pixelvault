package cl.duoc.pixelvault.service;

import cl.duoc.pixelvault.entity.*;
import cl.duoc.pixelvault.exception.ApiException;
import cl.duoc.pixelvault.repository.OrdenRepository;
import cl.duoc.pixelvault.repository.ProductoRepository;
import cl.duoc.pixelvault.repository.UsuarioRepository;
import cl.duoc.pixelvault.security.AuthUser;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * Reglas de las órdenes: la compra (stock y precios los calcula el servidor) y el flujo de estados.
 * Es la misma lógica que tenía el front en components/compra/pago.js y ordenes.js, ahora protegida en la API.
 */
@Service
@RequiredArgsConstructor
public class OrdenService {

    public static final int COSTO_DESPACHO = 4000;
    private static final String PREPARACION = "En preparación";
    private static final String ASIGNADO = "Asignado a repartidor";
    private static final String EN_CAMINO = "En camino";
    private static final String LISTA_RETIRO = "Lista para retiro";
    private static final String ENTREGADA = "Entregada";
    private static final String CANCELADA = "Cancelada";

    /** Paso siguiente permitido desde cada estado, y quién puede darlo. */
    private record Paso(String estadoNuevo, List<String> roles) {
    }

    private static final Map<String, Paso> FLUJO_DESPACHO = Map.of(
            PREPARACION, new Paso(ASIGNADO, List.of("Administrador", "Operador")),
            ASIGNADO, new Paso(EN_CAMINO, List.of("Administrador", "Repartidor")),
            EN_CAMINO, new Paso(ENTREGADA, List.of("Administrador", "Repartidor")));

    private static final Map<String, Paso> FLUJO_RETIRO = Map.of(
            PREPARACION, new Paso(LISTA_RETIRO, List.of("Administrador", "Operador")),
            LISTA_RETIRO, new Paso(ENTREGADA, List.of("Administrador", "Operador")));

    private final OrdenRepository ordenRepository;
    private final ProductoRepository productoRepository;
    private final UsuarioRepository usuarioRepository;

    /** Cada rol ve solo lo que le corresponde: staff de bodega todas, repartidor las suyas, cliente sus compras. */
    public List<Orden> listar(AuthUser sesion) {
        return switch (sesion.rol()) {
            case "Administrador", "Operador" -> ordenRepository.findAll(Sort.by("id"));
            case "Repartidor" -> ordenRepository.findByRepartidorId(sesion.id());
            default -> ordenRepository.findByUsuarioId(sesion.id());
        };
    }

    public Orden obtener(Long id, AuthUser sesion) {
        Orden orden = ordenRepository.findById(id).orElseThrow(() -> ApiException.notFound("No existe la orden " + id));
        boolean puedeVer = switch (sesion.rol()) {
            case "Administrador", "Operador" -> true;
            case "Repartidor" -> sesion.id().equals(orden.getRepartidorId());
            default -> sesion.id().equals(orden.getUsuarioId());
        };
        if (!puedeVer) throw ApiException.forbidden("No puedes ver esta orden");
        return orden;
    }

    /**
     * Compra: revisa que cada producto exista, esté activo y tenga stock; toma el precio desde la base de datos
     * (no el que manda el navegador), descuenta el stock y crea la orden PV. Todo o nada (@Transactional).
     */
    @Transactional
    public Orden comprar(Orden pedido, AuthUser sesion) {
        if (pedido.getItems() == null || pedido.getItems().isEmpty()) throw ApiException.badRequest("El carrito está vacío");
        if (pedido.getCliente() == null) throw ApiException.badRequest("Faltan los datos del cliente");
        String tipoEntrega = "retiro".equals(pedido.getTipoEntrega()) ? "retiro" : "despacho";

        List<OrdenItem> items = new ArrayList<>();
        int subtotal = 0;
        for (OrdenItem pedidoItem : pedido.getItems()) {
            Producto producto = productoRepository.findById(pedidoItem.getProductoId())
                    .filter(Producto::isActivo)
                    .orElseThrow(() -> ApiException.conflict(pedidoItem.getNombre() + " ya no está disponible."));
            int cantidad = pedidoItem.getCantidad() == null ? 0 : pedidoItem.getCantidad();
            if (cantidad < 1) throw ApiException.badRequest("Cantidad inválida para " + producto.getNombre());
            if (producto.getStock() < cantidad) {
                throw ApiException.conflict(producto.getStock() == 0
                        ? producto.getNombre() + " se quedó sin stock."
                        : "Solo quedan " + producto.getStock() + " unidades de " + producto.getNombre()
                          + " y pediste " + cantidad + ".");
            }
            producto.setStock(producto.getStock() - cantidad);
            productoRepository.save(producto);

            OrdenItem item = new OrdenItem();
            item.setProductoId(producto.getId());
            item.setNombre(producto.getNombre());
            item.setPrecio(producto.precioFinal());
            item.setCantidad(cantidad);
            item.setImagen(producto.getImagen());
            items.add(item);
            subtotal += item.getPrecio() * cantidad;
        }

        Orden orden = new Orden();
        orden.setNumero(siguienteNumero());
        orden.setFecha(Instant.now().toString());
        orden.setUsuarioId(sesion.id());
        orden.setCliente(pedido.getCliente());
        orden.setDireccion(pedido.getDireccion());
        orden.setTipoEntrega(tipoEntrega);
        orden.setItems(items);
        orden.setSubtotal(subtotal);
        orden.setDespacho("despacho".equals(tipoEntrega) ? COSTO_DESPACHO : 0);
        orden.setTotal(subtotal + orden.getDespacho());
        orden.setEstado(PREPARACION);
        String comprador = pedido.getCliente().getNombre() + " " + pedido.getCliente().getApellidos() + " (compra)";
        orden.getHistorialEstados().add(registro(PREPARACION, sesion.id(), comprador));
        return ordenRepository.save(orden);
    }

    /**
     * Avanza el estado de la orden. Solo se acepta el paso siguiente del flujo (no se puede saltar de
     * "En preparación" a "Entregada") y solo lo da el rol que corresponde. El Administrador puede cancelar
     * antes de que la orden salga a ruta, y en ese caso el stock vuelve a la bodega.
     */
    @Transactional
    public Orden cambiarEstado(Long id, Orden cambios, AuthUser sesion) {
        Orden orden = obtener(id, sesion);
        String estadoNuevo = cambios.getEstado();
        if (estadoNuevo == null || estadoNuevo.equals(orden.getEstado())) {
            // Sin cambio de estado: solo se permite corregir el comentario de la entrega
            orden.setComentarioEntrega(cambios.getComentarioEntrega());
            return ordenRepository.save(orden);
        }

        if (CANCELADA.equals(estadoNuevo)) {
            if (!sesion.esAdmin() || !List.of(PREPARACION, ASIGNADO, LISTA_RETIRO).contains(orden.getEstado())) {
                throw ApiException.forbidden("Solo el Administrador cancela, y antes de que la orden salga a ruta");
            }
            orden.getItems().forEach(item -> productoRepository.findById(item.getProductoId()).ifPresent(p -> {
                p.setStock(p.getStock() + item.getCantidad());
                productoRepository.save(p);
            }));
        } else {
            Map<String, Paso> flujo = "despacho".equals(orden.getTipoEntrega()) ? FLUJO_DESPACHO : FLUJO_RETIRO;
            Paso paso = flujo.get(orden.getEstado());
            if (paso == null || !paso.estadoNuevo().equals(estadoNuevo)) {
                throw ApiException.badRequest("La orden no puede pasar de \"" + orden.getEstado() + "\" a \"" + estadoNuevo + "\"");
            }
            if (!paso.roles().contains(sesion.rol())) throw ApiException.forbidden("Tu rol no puede dar este paso");

            if (ASIGNADO.equals(estadoNuevo)) {
                Usuario repartidor = usuarioRepository.findById(cambios.getRepartidorId() == null ? -1 : cambios.getRepartidorId())
                        .filter(u -> "Repartidor".equals(u.getRol()) && u.isActivo())
                        .orElseThrow(() -> ApiException.badRequest("Elige un repartidor activo"));
                orden.setRepartidorId(repartidor.getId());
                orden.setRepartidorNombre(repartidor.getNombre() + " " + repartidor.getApellidos());
            }
            if (ENTREGADA.equals(estadoNuevo) && "despacho".equals(orden.getTipoEntrega())) {
                if (cambios.getFotoEntrega() == null || cambios.getFotoEntrega().isBlank()) {
                    throw ApiException.badRequest("Para marcar la entrega adjunta una foto del paquete");
                }
                orden.setFotoEntrega(cambios.getFotoEntrega());
                orden.setComentarioEntrega(cambios.getComentarioEntrega());
            }
        }
        orden.setEstado(estadoNuevo);
        orden.getHistorialEstados().add(registro(estadoNuevo, sesion.id(), sesion.nombreCompleto()));
        return ordenRepository.save(orden);
    }

    /** Código correlativo: si la última es PV-000004, la siguiente es PV-000005 */
    private String siguienteNumero() {
        int mayor = ordenRepository.findAll().stream()
                .mapToInt(o -> Integer.parseInt(o.getNumero().replace("PV-", "")))
                .max().orElse(0);
        return String.format("PV-%06d", mayor + 1);
    }

    private static CambioEstado registro(String estado, Long usuarioId, String usuarioNombre) {
        CambioEstado registro = new CambioEstado();
        registro.setEstado(estado);
        registro.setFecha(Instant.now().toString());
        registro.setUsuarioId(usuarioId);
        registro.setUsuarioNombre(usuarioNombre);
        return registro;
    }
}
