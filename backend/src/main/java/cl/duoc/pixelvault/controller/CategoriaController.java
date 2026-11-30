package cl.duoc.pixelvault.controller;

import cl.duoc.pixelvault.entity.Categoria;
import cl.duoc.pixelvault.exception.ApiException;
import cl.duoc.pixelvault.repository.CategoriaRepository;
import cl.duoc.pixelvault.repository.ProductoRepository;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** Categorías. GET es público; crear, editar y eliminar: solo Administrador. */
@Tag(name = "Categorías")
@RestController
@RequestMapping("/api/categorias")
public class CategoriaController extends CrudController<Categoria> {

    private final ProductoRepository productoRepository;

    public CategoriaController(CategoriaRepository repositorio, ProductoRepository productoRepository) {
        super(repositorio);
        this.productoRepository = productoRepository;
    }

    @Override
    protected void validar(Categoria c, Categoria anterior) {
        if (c.getNombre() == null || c.getNombre().trim().length() < 3) {
            throw ApiException.badRequest("El nombre debe tener al menos 3 caracteres");
        }
    }

    /** RN-07: no se elimina una categoría que todavía tiene productos */
    @Override
    protected void antesDeEliminar(Categoria c) {
        if (productoRepository.existsByCategoriaId(c.getId())) {
            throw ApiException.conflict("No se puede eliminar: la categoría tiene productos");
        }
    }
}
