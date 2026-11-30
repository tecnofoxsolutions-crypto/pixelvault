package cl.duoc.pixelvault.controller;

import cl.duoc.pixelvault.entity.Movimiento;
import cl.duoc.pixelvault.repository.MovimientoRepository;
import cl.duoc.pixelvault.security.AuthUser;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.time.Instant;

/**
 * Historial de movimientos. Cualquier usuario con sesión registra sus acciones (POST);
 * leer, editar o borrar el historial es solo para el Administrador.
 */
@Tag(name = "Historial")
@RestController
@RequestMapping("/api/movimientos")
public class MovimientoController extends CrudController<Movimiento> {

    public MovimientoController(MovimientoRepository repositorio) {
        super(repositorio);
    }

    /** Quién hizo el cambio lo decide el token, no el cuerpo de la petición: así nadie firma por otro. */
    @Override
    protected void validar(Movimiento m, Movimiento anterior) {
        AuthUser usuario = AuthUser.actual();
        if (anterior == null && usuario != null) {
            m.setUsuarioId(usuario.id());
            m.setUsuarioNombre(usuario.nombreCompleto());
            m.setRol(usuario.rol());
        }
        if (m.getFecha() == null) m.setFecha(Instant.now().toString());
    }
}
