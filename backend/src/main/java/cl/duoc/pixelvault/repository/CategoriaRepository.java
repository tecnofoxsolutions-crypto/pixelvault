package cl.duoc.pixelvault.repository;

import cl.duoc.pixelvault.entity.Categoria;
import org.springframework.data.jpa.repository.JpaRepository;

public interface CategoriaRepository extends JpaRepository<Categoria, Long> {
}
