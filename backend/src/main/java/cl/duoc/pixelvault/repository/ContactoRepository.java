package cl.duoc.pixelvault.repository;

import cl.duoc.pixelvault.entity.Contacto;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ContactoRepository extends JpaRepository<Contacto, Long> {
}
