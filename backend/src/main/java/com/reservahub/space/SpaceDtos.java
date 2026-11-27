package com.reservahub.space;

import jakarta.validation.constraints.*;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public final class SpaceDtos {

    private SpaceDtos() {}

    public record SpaceResponse(Long id, String name, String description, SpaceType type,
                                int capacity, BigDecimal hourlyPrice, boolean active) {
        public static SpaceResponse from(Space s) {
            return new SpaceResponse(s.getId(), s.getName(), s.getDescription(), s.getType(),
                    s.getCapacity(), s.getHourlyPrice(), s.isActive());
        }
    }

    public record SpaceRequest(
            @NotBlank(message = "El nombre es obligatorio") @Size(max = 100) String name,
            @Size(max = 500) String description,
            @NotNull(message = "El tipo es obligatorio") SpaceType type,
            @Min(value = 1, message = "La capacidad mínima es 1") @Max(500) int capacity,
            @NotNull @DecimalMin(value = "0.00", message = "El precio no puede ser negativo") BigDecimal hourlyPrice) {
    }

    /** Franja ocupada. No expone quién reservó: es un endpoint público. */
    public record BusySlot(LocalDateTime start, LocalDateTime end) {
    }
}
