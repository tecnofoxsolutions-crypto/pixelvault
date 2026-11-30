package cl.duoc.pixelvault.controller;

import cl.duoc.pixelvault.entity.Orden;
import cl.duoc.pixelvault.exception.ApiException;
import cl.duoc.pixelvault.repository.OrdenRepository;
import cl.duoc.pixelvault.security.AuthUser;
import cl.duoc.pixelvault.service.OrdenService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/** Órdenes de compra. Todas las rutas exigen sesión; qué ve y qué puede hacer cada rol lo decide OrdenService. */
@Tag(name = "Órdenes")
@RestController
@RequestMapping("/api/ordenes")
@RequiredArgsConstructor
public class OrdenController {

    private final OrdenService ordenService;
    private final OrdenRepository ordenRepository;

    @Operation(summary = "Listar", description = "Admin y Operador: todas · Repartidor: las asignadas · Cliente: sus compras")
    @GetMapping
    public List<Orden> listar(@AuthenticationPrincipal AuthUser sesion) {
        return ordenService.listar(sesion);
    }

    @Operation(summary = "Obtener una orden")
    @GetMapping("/{id}")
    public Orden obtener(@PathVariable Long id, @AuthenticationPrincipal AuthUser sesion) {
        return ordenService.obtener(id, sesion);
    }

    @Operation(summary = "Comprar", description = "Valida stock, toma los precios de la base de datos, descuenta stock y crea la orden PV")
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public Orden comprar(@RequestBody Orden pedido, @AuthenticationPrincipal AuthUser sesion) {
        return ordenService.comprar(pedido, sesion);
    }

    @Operation(summary = "Avanzar el estado [Administrador, Operador, Repartidor]",
            description = "Solo acepta el paso siguiente del flujo; al asignar pide repartidorId y al entregar un despacho, fotoEntrega")
    @PutMapping("/{id}")
    public Orden cambiarEstado(@PathVariable Long id, @RequestBody Orden cambios, @AuthenticationPrincipal AuthUser sesion) {
        return ordenService.cambiarEstado(id, cambios, sesion);
    }

    @Operation(summary = "Eliminar [Administrador]")
    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void eliminar(@PathVariable Long id) {
        if (!ordenRepository.existsById(id)) throw ApiException.notFound("No existe la orden " + id);
        ordenRepository.deleteById(id);
    }
}
