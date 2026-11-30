package com.coworkhub.persistence.repository;

import java.util.List;

import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.coworkhub.negocio.model.Review;

public interface ReviewRepository extends JpaRepository<Review, Long> {

    /** EX-02: ¿la reserva ya tiene calificación? */
    boolean existsByBookingId(Long bookingId);

    /** Calificaciones de una sala, la más reciente primero. Trae la reserva en la misma consulta (sin N+1). */
    @EntityGraph(attributePaths = {"booking"})
    List<Review> findByBookingRoomIdOrderByCreatedAtDescIdDesc(Long roomId);

    long countByBookingRoomId(Long roomId);

    /** Promedio del puntaje de una sala; null si no tiene calificaciones. */
    @Query("select avg(r.score) from Review r where r.booking.room.id = :roomId")
    Double averageScoreByRoomId(@Param("roomId") Long roomId);
}
