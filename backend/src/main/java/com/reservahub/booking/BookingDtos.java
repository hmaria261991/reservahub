package com.reservahub.booking;

import jakarta.validation.constraints.Future;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public final class BookingDtos {

    private BookingDtos() {}

    public record CreateBookingRequest(
            @NotNull(message = "El espacio es obligatorio") Long spaceId,
            @NotNull(message = "La hora de inicio es obligatoria")
            @Future(message = "La reserva debe empezar en el futuro") LocalDateTime startTime,
            @NotNull(message = "La hora de fin es obligatoria") LocalDateTime endTime,
            @Size(max = 255) String notes) {
    }

    public record BookingResponse(Long id, Long spaceId, String spaceName, String userName,
                                  LocalDateTime startTime, LocalDateTime endTime,
                                  BookingStatus status, BigDecimal totalPrice, String notes) {
        public static BookingResponse from(Booking b) {
            return new BookingResponse(b.getId(), b.getSpace().getId(), b.getSpace().getName(),
                    b.getUser().getFullName(), b.getStartTime(), b.getEndTime(),
                    b.getStatus(), b.totalPrice(), b.getNotes());
        }
    }
}
