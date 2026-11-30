package com.coworkhub.presentacion.controlador;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import com.coworkhub.negocio.service.ServicioCalificaciones;
import com.coworkhub.presentacion.dto.RespuestaCalificacion;
import com.coworkhub.presentacion.dto.RespuestaResumenCalificaciones;
import com.coworkhub.presentacion.dto.SolicitudCalificacion;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;

@RestController
@RequestMapping("/api")
@Tag(name = "Calificaciones", description = "Un MEMBER califica sus reservas COMPLETED (una vez cada una); cualquier usuario autenticado consulta las calificaciones y el promedio de una sala.")
public class ControladorCalificaciones {

    private final ServicioCalificaciones servicio;

    public ControladorCalificaciones(ServicioCalificaciones servicio) {
        this.servicio = servicio;
    }

    @PostMapping("/reservas/{id}/calificacion")
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Calificar una reserva", description = "Solo MEMBER y solo sobre una reserva suya. EX-01: la reserva debe estar COMPLETED. EX-02: una sola calificación por reserva.")
    @PreAuthorize("hasRole('MEMBER') and @permisos.esSuReserva(#id)")
    public RespuestaCalificacion calificar(@Parameter(description = "Id de la reserva", example = "1") @PathVariable Long id,
                                          @Valid @RequestBody SolicitudCalificacion solicitud) {
        return RespuestaCalificacion.desde(servicio.calificar(id, solicitud));
    }

    @GetMapping("/salas/{id}/calificaciones")
    @Operation(summary = "Calificaciones de una sala", description = "Cualquier usuario autenticado. La más reciente primero; no incluye datos del miembro.")
    public List<RespuestaCalificacion> listar(@Parameter(description = "Id de la sala", example = "2") @PathVariable Long id) {
        return servicio.listarPorSala(id).stream().map(RespuestaCalificacion::desde).toList();
    }

    @GetMapping("/salas/{id}/calificaciones/resumen")
    @Operation(summary = "Total y promedio de una sala", description = "Cualquier usuario autenticado. Promedio con un decimal; sin calificaciones, total y promedio son 0.")
    public RespuestaResumenCalificaciones resumen(@Parameter(description = "Id de la sala", example = "2") @PathVariable Long id) {
        return RespuestaResumenCalificaciones.desde(servicio.resumenPorSala(id));
    }
}
