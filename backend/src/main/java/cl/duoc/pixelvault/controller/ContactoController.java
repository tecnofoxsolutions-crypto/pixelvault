package cl.duoc.pixelvault.controller;

import cl.duoc.pixelvault.entity.Contacto;
import cl.duoc.pixelvault.exception.ApiException;
import cl.duoc.pixelvault.repository.ContactoRepository;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.time.Instant;

/** Mensajes de contacto. Cualquiera puede enviar uno (POST); leerlos es solo para el Administrador. */
@Tag(name = "Contacto")
@RestController
@RequestMapping("/api/contactos")
public class ContactoController extends CrudController<Contacto> {

    public ContactoController(ContactoRepository repositorio) {
        super(repositorio);
    }

    @Override
    protected void validar(Contacto c, Contacto anterior) {
        if (c.getNombre() == null || c.getNombre().isBlank()) throw ApiException.badRequest("Completa tu nombre");
        if (c.getCorreo() == null || !c.getCorreo().contains("@")) throw ApiException.badRequest("Ingresa un correo válido");
        if (c.getMensaje() == null || c.getMensaje().length() > 500) {
            throw ApiException.badRequest("El mensaje es obligatorio y tiene un máximo de 500 caracteres");
        }
        if (anterior == null) {
            c.setFecha(Instant.now().toString());
            c.setEstado("Pendiente");
        }
    }

    /** El ticket se arma con el id que asignó la base de datos: PVT-000001 */
    @Override
    protected Contacto despuesDeCrear(Contacto creado) {
        creado.setTicket(String.format("PVT-%06d", creado.getId()));
        return repositorio.save(creado);
    }
}
