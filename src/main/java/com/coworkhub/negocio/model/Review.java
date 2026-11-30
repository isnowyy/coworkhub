package com.coworkhub.negocio.model;

import java.time.LocalDateTime;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.OneToOne;
import jakarta.persistence.Table;

/**
 * Calificación de una reserva terminada La sala y el miembro son los de la reserva:
 * no se repiten aquí. Relación 1 → 1 con Booking; el lado dueño es Review (tiene booking_id).
 * La columna booking_id es única: la base de datos impide calificar dos veces la misma reserva
 * (EX-02), aunque lleguen dos solicitudes a la vez.
 */
@Entity
@Table(name = "reviews")
public class Review {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /** Puntaje de 1 a 5. */
    @Column(nullable = false)
    private int score;

    @Column(nullable = false, length = 500)
    private String comment;

    /** Lo asigna el sistema con el Clock. */
    @Column(name = "created_at", nullable = false)
    private LocalDateTime createdAt;

    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "booking_id", nullable = false, unique = true)
    private Booking booking;

    protected Review() {
        // requerido por JPA
    }

    public Review(Booking booking, int score, String comment, LocalDateTime createdAt) {
        this.booking = booking;
        this.score = score;
        this.comment = comment;
        this.createdAt = createdAt;
    }

    public Long getId() { return id; }

    public int getScore() { return score; }

    public String getComment() { return comment; }

    public LocalDateTime getCreatedAt() { return createdAt; }

    public Booking getBooking() { return booking; }
}
