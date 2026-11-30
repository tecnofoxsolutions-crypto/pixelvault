package cl.duoc.pixelvault.repository;

import cl.duoc.pixelvault.entity.Orden;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface OrdenRepository extends JpaRepository<Orden, Long> {
    List<Orden> findByUsuarioId(Long usuarioId);
    List<Orden> findByRepartidorId(Long repartidorId);
}
