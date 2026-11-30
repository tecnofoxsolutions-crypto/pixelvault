package cl.duoc.pixelvault.controller;

import cl.duoc.pixelvault.entity.ConId;
import cl.duoc.pixelvault.exception.ApiException;
import io.swagger.v3.oas.annotations.Operation;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * CRUD REST genérico que heredan los controladores de PixelVault:
 * GET /recurso, GET /recurso/{id}, POST /recurso, PUT /recurso/{id} y DELETE /recurso/{id}.
 * Cada controlador agrega sus reglas sobrescribiendo validar(...) o antesDeEliminar(...).
 * Quién puede llamar a cada método se define en SecurityConfig.
 */
public abstract class CrudController<T extends ConId> {

    protected final JpaRepository<T, Long> repositorio;

    protected CrudController(JpaRepository<T, Long> repositorio) {
        this.repositorio = repositorio;
    }

    @Operation(summary = "Listar")
    @GetMapping
    public List<T> listar() {
        return repositorio.findAll(Sort.by("id"));
    }

    @Operation(summary = "Obtener por id")
    @GetMapping("/{id}")
    public T obtener(@PathVariable Long id) {
        return repositorio.findById(id).orElseThrow(() -> ApiException.notFound("No existe el registro " + id));
    }

    @Operation(summary = "Crear")
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public T crear(@RequestBody T nuevo) {
        nuevo.setId(null); // el id lo asigna la base de datos
        validar(nuevo, null);
        return despuesDeCrear(repositorio.save(nuevo));
    }

    @Operation(summary = "Reemplazar (editar)")
    @PutMapping("/{id}")
    public T reemplazar(@PathVariable Long id, @RequestBody T cambios) {
        T actual = obtener(id);
        cambios.setId(id);
        validar(cambios, actual);
        return repositorio.save(cambios);
    }

    @Operation(summary = "Eliminar")
    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void eliminar(@PathVariable Long id) {
        T actual = obtener(id);
        antesDeEliminar(actual);
        repositorio.delete(actual);
    }

    /** Reglas de negocio antes de guardar. anterior es null al crear. Lanza ApiException si algo no cumple. */
    protected void validar(T nuevo, T anterior) {
    }

    /** Ajustes después de crear (por ejemplo, el ticket que depende del id). Devuelve lo que se responde. */
    protected T despuesDeCrear(T creado) {
        return creado;
    }

    /** Reglas antes de eliminar (por ejemplo, no borrar una categoría con productos). */
    protected void antesDeEliminar(T actual) {
    }
}
