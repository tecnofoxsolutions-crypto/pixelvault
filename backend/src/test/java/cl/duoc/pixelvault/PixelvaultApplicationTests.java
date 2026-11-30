package cl.duoc.pixelvault;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

/** Verifica que la aplicación arranque completa (con H2 en memoria) y cargue los datos iniciales. */
@SpringBootTest
@ActiveProfiles("h2")
class PixelvaultApplicationTests {

    @Test
    void cargaElContexto() {
    }
}
