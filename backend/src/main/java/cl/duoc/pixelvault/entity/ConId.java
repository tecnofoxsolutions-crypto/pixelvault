package cl.duoc.pixelvault.entity;

/** Lo cumplen todas las entidades con id: permite un controlador CRUD genérico (CrudController). */
public interface ConId {
    Long getId();

    void setId(Long id);
}
