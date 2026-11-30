package cl.duoc.pixelvault.dto;

import cl.duoc.pixelvault.entity.Usuario;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** Datos que entran y salen de /api/auth. */
public final class AuthDtos {

    private AuthDtos() {
    }

    public record LoginRequest(
            @Schema(description = "Nombre de usuario o correo", example = "Jim") @NotBlank String identificador,
            @Schema(example = "admin") @NotBlank String clave) {
    }

    public record RegistroRequest(
            @NotBlank @Size(min = 2, max = 50) String nombre,
            @NotBlank @Size(min = 2, max = 60) String apellidos,
            @Schema(example = "12345678-5") @NotBlank String rut,
            @NotBlank @Email String correo,
            @NotBlank @Size(min = 6, max = 30) String clave,
            String region,
            String comuna,
            String direccion) {
    }

    public record CambioClaveRequest(@NotBlank String claveActual, @NotBlank @Size(min = 6, max = 30) String claveNueva) {
    }

    @Schema(description = "Token JWT y datos del usuario (sin la clave)")
    public record AuthResponse(String token, Usuario usuario) {
    }
}
