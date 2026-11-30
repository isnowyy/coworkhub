package com.coworkhub.presentacion.dto;

import java.math.BigDecimal;

import com.coworkhub.negocio.service.ServicioCalificaciones;

import io.swagger.v3.oas.annotations.media.Schema;

/** Total de calificaciones de una sala y su promedio con un decimal. */
public record RespuestaResumenCalificaciones(
        @Schema(example = "2") Long salaId,
        @Schema(example = "3") long total,
        @Schema(example = "4.3") BigDecimal promedio) {

    public static RespuestaResumenCalificaciones desde(ServicioCalificaciones.Resumen resumen) {
        return new RespuestaResumenCalificaciones(resumen.salaId(), resumen.total(), resumen.promedio());
    }
}
