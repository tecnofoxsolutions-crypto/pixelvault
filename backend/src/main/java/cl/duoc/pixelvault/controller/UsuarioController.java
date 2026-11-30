package cl.duoc.pixelvault.controller;

import cl.duoc.pixelvault.entity.Usuario;
import cl.duoc.pixelvault.exception.ApiException;
import cl.duoc.pixelvault.repository.UsuarioRepository;
import cl.duoc.pixelvault.security.AuthUser;
import cl.duoc.pixelvault.service.Validaciones;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * Usuarios. Listar: Administrador y Operador (para asignar repartidores). Crear y eliminar: Administrador.
 * Editar: el Administrador edita a cualquiera; los demás solo su propio perfil, sin cambiar su rol ni su estado.
 * La clave nunca viaja de vuelta en el JSON y se guarda cifrada con BCrypt.
 */
@Tag(name = "Usuarios")
@RestController
@RequestMapping("/api/usuarios")
public class UsuarioController extends CrudController<Usuario> {

    private static final List<String> ROLES = List.of("Administrador", "Operador", "Editor", "Repartidor", "Cliente");

    private final UsuarioRepository usuarioRepository;
    private final PasswordEncoder passwordEncoder;

    public UsuarioController(UsuarioRepository repositorio, PasswordEncoder passwordEncoder) {
        super(repositorio);
        this.usuarioRepository = repositorio;
        this.passwordEncoder = passwordEncoder;
    }

    @Override
    protected void validar(Usuario u, Usuario anterior) {
        AuthUser sesion = AuthUser.actual();
        boolean esAdmin = sesion != null && sesion.esAdmin();

        if (anterior != null && !esAdmin) {
            // Un usuario que no es admin solo puede editar su propio perfil y no puede subirse de rol
            if (sesion == null || !sesion.id().equals(anterior.getId())) throw ApiException.forbidden("Solo puedes editar tu perfil");
            u.setRol(anterior.getRol());
            u.setActivo(anterior.isActivo());
        }
        if (anterior != null && esAdmin && sesion.id().equals(anterior.getId()) && !u.isActivo()) {
            throw ApiException.badRequest("No puedes desactivar tu propia cuenta");
        }

        if (u.getRol() == null || !ROLES.contains(u.getRol())) throw ApiException.badRequest("Rol inválido");
        u.setCorreo(Validaciones.correo(u.getCorreo()));
        u.setRut(Validaciones.rut(u.getRut()));
        usuarioRepository.findByCorreoIgnoreCase(u.getCorreo())
                .filter(otro -> !otro.getId().equals(u.getId()))
                .ifPresent(otro -> { throw ApiException.conflict("Ese correo ya pertenece a otra cuenta"); });
        if (u.getUsuario() == null || u.getUsuario().isBlank()) u.setUsuario(u.getCorreo());

        // Clave: al crear es obligatoria; al editar, si viene vacía se mantiene la actual
        if (u.getClave() == null || u.getClave().isBlank()) {
            if (anterior == null) throw ApiException.badRequest("Completa la contraseña");
            u.setClave(anterior.getClave());
        } else {
            u.setClave(passwordEncoder.encode(Validaciones.clave(u.getClave())));
        }
    }

    @Override
    protected void antesDeEliminar(Usuario u) {
        AuthUser sesion = AuthUser.actual();
        if (sesion != null && sesion.id().equals(u.getId())) throw ApiException.badRequest("No puedes eliminar tu propia cuenta");
    }
}
