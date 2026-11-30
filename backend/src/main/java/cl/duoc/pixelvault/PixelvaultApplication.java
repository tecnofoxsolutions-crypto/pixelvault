package cl.duoc.pixelvault;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/** API REST de PixelVault, la tienda de videojuegos físicos. */
@SpringBootApplication
public class PixelvaultApplication {

    public static void main(String[] args) {
        SpringApplication.run(PixelvaultApplication.class, args);
    }
}
