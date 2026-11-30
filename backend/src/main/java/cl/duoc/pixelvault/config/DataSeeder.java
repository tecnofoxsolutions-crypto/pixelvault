package cl.duoc.pixelvault.config;

import cl.duoc.pixelvault.entity.*;
import cl.duoc.pixelvault.repository.*;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.core.io.ClassPathResource;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.io.InputStream;
import java.util.List;

/**
 * Carga los datos iniciales de la tienda (resources/seed.json, los mismos de la Evaluación 2)
 * solo si la base de datos está vacía. Las contraseñas se guardan cifradas con BCrypt.
 * Con ADMIN_PASSWORD y DEMO_USER_PASSWORD se reemplazan las claves de prueba (obligatorio en AWS).
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class DataSeeder implements CommandLineRunner {

    private final UsuarioRepository usuarioRepository;
    private final CategoriaRepository categoriaRepository;
    private final ProductoRepository productoRepository;
    private final OrdenRepository ordenRepository;
    private final ArticuloRepository articuloRepository;
    private final MovimientoRepository movimientoRepository;
    private final PasswordEncoder passwordEncoder;

    @Value("${app.seed.admin-password:}")
    private String adminPassword;

    @Value("${app.seed.demo-password:}")
    private String demoPassword;

    @Override
    @Transactional
    public void run(String... args) throws Exception {
        if (usuarioRepository.count() > 0) return;

        ObjectMapper mapper = new ObjectMapper().configure(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES, false);
        JsonNode seed;
        try (InputStream entrada = new ClassPathResource("seed.json").getInputStream()) {
            seed = mapper.readTree(entrada);
        }

        // El orden importa: en una base vacía los ids quedan 1, 2, 3... como en el seed,
        // así las órdenes siguen apuntando a los mismos usuarios y productos.
        List<Usuario> usuarios = leer(mapper, seed, "usuarios", new TypeReference<>() {});
        usuarios.forEach(u -> u.setClave(passwordEncoder.encode(claveInicial(u))));
        usuarioRepository.saveAll(usuarios);
        categoriaRepository.saveAll(leer(mapper, seed, "categorias", new TypeReference<List<Categoria>>() {}));
        productoRepository.saveAll(leer(mapper, seed, "productos", new TypeReference<List<Producto>>() {}));
        List<Orden> ordenes = leer(mapper, seed, "ordenes", new TypeReference<>() {});
        ordenes.forEach(o -> usuarioRepository.findById(o.getRepartidorId() == null ? -1 : o.getRepartidorId())
                .ifPresent(r -> o.setRepartidorNombre(r.getNombre() + " " + r.getApellidos())));
        ordenRepository.saveAll(ordenes);
        articuloRepository.saveAll(leer(mapper, seed, "blog", new TypeReference<List<Articulo>>() {}));
        movimientoRepository.saveAll(leer(mapper, seed, "movimientos", new TypeReference<List<Movimiento>>() {}));
        log.info("Datos iniciales cargados: {} usuarios, {} productos, {} órdenes",
                usuarioRepository.count(), productoRepository.count(), ordenRepository.count());
    }

    private String claveInicial(Usuario u) {
        boolean esAdmin = "Administrador".equals(u.getRol());
        if (esAdmin && !adminPassword.isBlank()) return adminPassword;
        if (!esAdmin && !demoPassword.isBlank()) return demoPassword;
        return u.getClave();
    }

    private static <T extends ConId> List<T> leer(ObjectMapper mapper, JsonNode seed, String coleccion, TypeReference<List<T>> tipo) {
        List<T> lista = mapper.convertValue(seed.path(coleccion), tipo);
        lista.forEach(item -> item.setId(null)); // el id lo asigna la base de datos
        return lista;
    }
}
