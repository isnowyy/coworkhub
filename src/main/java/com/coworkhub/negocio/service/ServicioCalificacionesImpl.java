package com.coworkhub.negocio.service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Clock;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.List;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.coworkhub.negocio.excepcion.ReglaNegocioException;
import com.coworkhub.negocio.model.Booking;
import com.coworkhub.negocio.model.BookingStatus;
import com.coworkhub.negocio.model.Review;
import com.coworkhub.persistence.repository.ReviewRepository;
import com.coworkhub.presentacion.dto.SolicitudCalificacion;

/** Reglas de las calificaciones: EX-01 (solo COMPLETED) y EX-02 (una sola calificación por reserva). */
@Service
public class ServicioCalificacionesImpl implements ServicioCalificaciones {

    private final ReviewRepository calificaciones;
    private final ServicioReservas servicioReservas;
    private final ServicioSalas servicioSalas;
    private final Clock reloj;

    public ServicioCalificacionesImpl(ReviewRepository calificaciones, ServicioReservas servicioReservas,
                                      ServicioSalas servicioSalas, Clock reloj) {
        this.calificaciones = calificaciones;
        this.servicioReservas = servicioReservas;
        this.servicioSalas = servicioSalas;
        this.reloj = reloj;
    }

    @Override
    @Transactional
    public Review calificar(Long reservaId, SolicitudCalificacion s) {
        Booking reserva = servicioReservas.buscar(reservaId); // 404 si no existe
        if (reserva.getStatus() != BookingStatus.COMPLETED) {
            throw new ReglaNegocioException("EX-01",
                    "Solo se califica una reserva COMPLETED (estado actual: " + reserva.getStatus() + ")");
        }
        if (calificaciones.existsByBookingId(reservaId)) {
            throw yaCalificada(reservaId);
        }
        Review calificacion = new Review(reserva, s.puntaje(), s.comentario().trim(), LocalDateTime.now(reloj).truncatedTo(ChronoUnit.SECONDS));
        try {
            // saveAndFlush: si otra solicitud la calificó a la vez, la restricción única de
            // booking_id falla aquí mismo y se responde EX-02 en vez de un error genérico.
            return calificaciones.saveAndFlush(calificacion);
        } catch (DataIntegrityViolationException e) {
            throw yaCalificada(reservaId);
        }
    }

    @Override
    @Transactional(readOnly = true)
    public List<Review> listarPorSala(Long salaId) {
        servicioSalas.buscar(salaId); // 404 si la sala no existe
        return calificaciones.findByBookingRoomIdOrderByCreatedAtDescIdDesc(salaId);
    }

    @Override
    @Transactional(readOnly = true)
    public Resumen resumenPorSala(Long salaId) {
        servicioSalas.buscar(salaId); // 404 si la sala no existe
        long total = calificaciones.countByBookingRoomId(salaId);
        Double promedio = calificaciones.averageScoreByRoomId(salaId);
        BigDecimal conUnDecimal = promedio == null
                ? BigDecimal.ZERO
                : BigDecimal.valueOf(promedio).setScale(1, RoundingMode.HALF_UP);
        return new Resumen(salaId, total, conUnDecimal);
    }

    private static ReglaNegocioException yaCalificada(Long reservaId) {
        return new ReglaNegocioException("EX-02", "La reserva " + reservaId + " ya fue calificada");
    }
}
