package com.coworkhub.presentacion.dto;

import java.time.LocalDateTime;

import com.coworkhub.negocio.model.Review;

import io.swagger.v3.oas.annotations.media.Schema;

/** Una calificación. No incluye datos del miembro. */
public record RespuestaCalificacion(
        @Schema(example = "1") Long id,
        @Schema(example = "7") Long reservaId,
        @Schema(example = "4") int puntaje,
        @Schema(example = "Buena sala, el proyector tarda en encender") String comentario,
        @Schema(example = "2030-06-03T13:00:00") LocalDateTime fecha) {

    public static RespuestaCalificacion desde(Review calificacion) {
        return new RespuestaCalificacion(calificacion.getId(), calificacion.getBooking().getId(),
                calificacion.getScore(), calificacion.getComment(), calificacion.getCreatedAt());
    }
}
