package cl.duoc.pixelvault.controller;

import cl.duoc.pixelvault.entity.Producto;
import cl.duoc.pixelvault.exception.ApiException;
import cl.duoc.pixelvault.repository.ProductoRepository;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** Catálogo. GET es público; crear, editar y eliminar: Administrador y Operador (SecurityConfig). */
@Tag(name = "Productos", description = "Videojuegos del catálogo")
@RestController
@RequestMapping("/api/productos")
public class ProductoController extends CrudController<Producto> {

    public ProductoController(ProductoRepository repositorio) {
        super(repositorio);
    }

    @Override
    protected void validar(Producto p, Producto anterior) {
        if (p.getNombre() == null || p.getNombre().isBlank()) throw ApiException.badRequest("Completa el nombre");
        if (p.getCodigo() == null || p.getCodigo().isBlank()) throw ApiException.badRequest("Completa el código");
        if (p.getPrecio() == null || p.getPrecio() <= 0) throw ApiException.badRequest("El precio debe ser mayor a 0");
        if (p.getStock() == null || p.getStock() < 0) throw ApiException.badRequest("El stock no puede ser negativo");
        if (p.getPrecioOferta() != null && p.getPrecioOferta() >= p.getPrecio()) {
            throw ApiException.badRequest("El precio de oferta debe ser menor al precio normal");
        }
    }
}
