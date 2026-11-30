package cl.duoc.pixelvault.service;

import cl.duoc.pixelvault.dto.AuthDtos.AuthResponse;
import cl.duoc.pixelvault.dto.AuthDtos.CambioClaveRequest;
import cl.duoc.pixelvault.dto.AuthDtos.LoginRequest;
import cl.duoc.pixelvault.dto.AuthDtos.RegistroRequest;
import cl.duoc.pixelvault.entity.Usuario;
import cl.duoc.pixelvault.exception.ApiException;
import cl.duoc.pixelvault.repository.UsuarioRepository;
import cl.duoc.pixelvault.security.AuthUser;
import cl.duoc.pixelvault.security.JwtService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

/** Inicio de sesión, registro de clientes y cambio de contraseña. */
@Service
@RequiredArgsConstructor
public class AuthService {

    private final UsuarioRepository usuarioRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;

    /** Acepta el nombre de usuario o el correo. El mismo mensaje para "no existe" y "clave mala", para no dar pistas. */
    public AuthResponse login(LoginRequest req) {
        String identificador = req.identificador().trim();
        Usuario usuario = usuarioRepository.findByCorreoIgnoreCase(identificador)
                .or(() -> usuarioRepository.findByUsuarioIgnoreCase(identificador))
                .filter(u -> passwordEncoder.matches(req.clave(), u.getClave()))
                .orElseThrow(() -> ApiException.unauthorized("Usuario o contraseña incorrectos"));
        if (!usuario.isActivo()) throw new ApiException(HttpStatus.FORBIDDEN, "Tu cuenta está desactivada");
        return new AuthResponse(jwtService.generar(usuario), usuario);
    }

    /** Crea una cuenta con rol Cliente y la deja con sesión iniciada (devuelve el token). */
    public AuthResponse registrar(RegistroRequest req) {
        String correo = Validaciones.correo(req.correo());
        String rut = Validaciones.rut(req.rut());
        if (usuarioRepository.existsByCorreoIgnoreCase(correo)) throw ApiException.conflict("Este correo ya tiene una cuenta");
        if (usuarioRepository.existsByRut(rut)) throw ApiException.conflict("Este RUT ya está registrado");

        Usuario usuario = new Usuario();
        usuario.setUsuario(correo);
        usuario.setCorreo(correo);
        usuario.setRut(rut);
        usuario.setNombre(req.nombre().trim());
        usuario.setApellidos(req.apellidos().trim());
        usuario.setClave(passwordEncoder.encode(req.clave()));
        usuario.setRol("Cliente");
        usuario.setRegion(req.region());
        usuario.setComuna(req.comuna());
        usuario.setDireccion(req.direccion());
        usuario.setActivo(true);
        Usuario creado = usuarioRepository.save(usuario);
        return new AuthResponse(jwtService.generar(creado), creado);
    }

    public Usuario actual(AuthUser sesion) {
        return usuarioRepository.findById(sesion.id()).orElseThrow(() -> ApiException.unauthorized("No autenticado"));
    }

    public void cambiarClave(AuthUser sesion, CambioClaveRequest req) {
        Usuario usuario = actual(sesion);
        if (!passwordEncoder.matches(req.claveActual(), usuario.getClave())) {
            throw ApiException.badRequest("La contraseña actual no es correcta.");
        }
        usuario.setClave(passwordEncoder.encode(req.claveNueva()));
        usuarioRepository.save(usuario);
    }
}
