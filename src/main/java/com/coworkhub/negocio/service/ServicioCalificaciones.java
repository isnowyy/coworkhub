package com.coworkhub.negocio.service;

import java.math.BigDecimal;
import java.util.List;

import com.coworkhub.negocio.model.Review;
import com.coworkhub.presentacion.dto.SolicitudCalificacion;

/** Calificación de salas a partir de reservas terminadas. */
public interface ServicioCalificaciones {

    /** Total de calificaciones de una sala y su promedio con un decimal (0 y 0 si no tiene). */
    record Resumen(Long salaId, long total, BigDecimal promedio) {
    }

    /** Califica una reserva COMPLETED (EX-01) que todavía no tiene calificación (EX-02). */
    Review calificar(Long reservaId, SolicitudCalificacion solicitud);

    List<Review> listarPorSala(Long salaId);

    Resumen resumenPorSala(Long salaId);
}
