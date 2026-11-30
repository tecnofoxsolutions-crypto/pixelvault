package cl.duoc.pixelvault.controller;

import cl.duoc.pixelvault.entity.Articulo;
import cl.duoc.pixelvault.exception.ApiException;
import cl.duoc.pixelvault.repository.ArticuloRepository;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** Blog. GET es público; crear, editar y eliminar: Administrador y Editor. */
@Tag(name = "Blog")
@RestController
@RequestMapping("/api/blog")
public class ArticuloController extends CrudController<Articulo> {

    public ArticuloController(ArticuloRepository repositorio) {
        super(repositorio);
    }

    @Override
    protected void validar(Articulo a, Articulo anterior) {
        if (a.getTitulo() == null || a.getTitulo().isBlank()) throw ApiException.badRequest("Completa el título");
    }
}
