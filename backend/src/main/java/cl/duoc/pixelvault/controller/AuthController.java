package cl.duoc.pixelvault.controller;

import cl.duoc.pixelvault.dto.AuthDtos.AuthResponse;
import cl.duoc.pixelvault.dto.AuthDtos.CambioClaveRequest;
import cl.duoc.pixelvault.dto.AuthDtos.LoginRequest;
import cl.duoc.pixelvault.dto.AuthDtos.RegistroRequest;
import cl.duoc.pixelvault.entity.Usuario;
import cl.duoc.pixelvault.security.AuthUser;
import cl.duoc.pixelvault.service.AuthService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirements;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@Tag(name = "Auth", description = "Inicio de sesión, registro y cuenta actual")
@RestController
@RequestMapping("/api/auth")
@RequiredArgsConstructor
public class AuthController {

    private final AuthService authService;

    @Operation(summary = "Iniciar sesión", description = "Devuelve el token JWT y el usuario")
    @SecurityRequirements // público
    @PostMapping("/login")
    public AuthResponse login(@Valid @RequestBody LoginRequest req) {
        return authService.login(req);
    }

    @Operation(summary = "Registrarse como Cliente", description = "Crea la cuenta y devuelve el token (sesión iniciada)")
    @SecurityRequirements // público
    @PostMapping("/registro")
    @ResponseStatus(HttpStatus.CREATED)
    public AuthResponse registrar(@Valid @RequestBody RegistroRequest req) {
        return authService.registrar(req);
    }

    @Operation(summary = "Usuario de la sesión actual", description = "El front lo usa al recargar la página")
    @GetMapping("/me")
    public Usuario me(@AuthenticationPrincipal AuthUser sesion) {
        return authService.actual(sesion);
    }

    @Operation(summary = "Cambiar mi contraseña", description = "Exige la contraseña actual")
    @PutMapping("/clave")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void cambiarClave(@AuthenticationPrincipal AuthUser sesion, @Valid @RequestBody CambioClaveRequest req) {
        authService.cambiarClave(sesion, req);
    }
}
