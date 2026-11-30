package cl.duoc.pixelvault.repository;

import cl.duoc.pixelvault.entity.Producto;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ProductoRepository extends JpaRepository<Producto, Long> {
    boolean existsByCategoriaId(Long categoriaId);
}
