package com.coworkhub.presentacion.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/** Datos para calificar una reserva terminada. */
public record SolicitudCalificacion(
        @NotNull(message = "El puntaje es obligatorio")
        @Min(value = 1, message = "El puntaje va de 1 a 5")
        @Max(value = 5, message = "El puntaje va de 1 a 5")
        @Schema(example = "4") Integer puntaje,
        @NotBlank(message = "El comentario es obligatorio")
        @Size(max = 500, message = "El comentario admite hasta 500 caracteres")
        @Schema(example = "Buena sala, el proyector tarda en encender") String comentario) {
}
