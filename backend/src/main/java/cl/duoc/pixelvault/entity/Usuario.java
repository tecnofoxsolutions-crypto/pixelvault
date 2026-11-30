package cl.duoc.pixelvault.entity;

import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * Usuario de la tienda. rol: Administrador, Operador, Editor, Repartidor o Cliente.
 * La clave se guarda cifrada con BCrypt y nunca se devuelve en el JSON (WRITE_ONLY).
 */
@Entity
@Table(name = "usuarios")
@Getter
@Setter
@NoArgsConstructor
public class Usuario implements ConId {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private String usuario;

    @Column(unique = true, length = 12)
    private String rut;

    private String nombre;
    private String apellidos;

    @Column(unique = true, nullable = false)
    private String correo;

    @JsonProperty(access = JsonProperty.Access.WRITE_ONLY)
    private String clave;

    @Column(nullable = false, length = 20)
    private String rol;

    private String region;
    private String comuna;
    private String direccion;
    private boolean activo = true;
}
