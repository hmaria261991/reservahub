package com.reservahub.booking;

import com.reservahub.booking.BookingDtos.CreateBookingRequest;
import com.reservahub.common.Exceptions.BusinessRuleException;
import com.reservahub.common.Exceptions.ConflictException;
import com.reservahub.space.Space;
import com.reservahub.space.SpaceRepository;
import com.reservahub.space.SpaceType;
import com.reservahub.user.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

/** Tests unitarios: reglas de negocio sin base de datos (milisegundos). */
@ExtendWith(MockitoExtension.class)
class BookingServiceTest {

    @Mock BookingRepository bookings;
    @Mock SpaceRepository spaces;
    @Mock UserRepository users;

    // Tiempo congelado: 1 de diciembre de 2026, 08:00
    private final Clock clock = Clock.fixed(Instant.parse("2026-12-01T14:00:00Z"), ZoneId.of("America/Costa_Rica"));
    private final LocalDateTime now = LocalDateTime.now(clock);

    private BookingService service;

    @BeforeEach
    void setUp() {
        service = new BookingService(bookings, spaces, users, clock, 8);
    }

    @Test
    void rechazaReservaCuandoElFinEsAntesDelInicio() {
        var req = new CreateBookingRequest(1L, now.plusHours(3), now.plusHours(2), null);

        assertThatThrownBy(() -> service.create(1L, req))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessageContaining("posterior");
        verifyNoInteractions(spaces, bookings);
    }

    @Test
    void rechazaReservaMasLargaQueElMaximo() {
        var req = new CreateBookingRequest(1L, now.plusHours(1), now.plusHours(10), null);

        assertThatThrownBy(() -> service.create(1L, req))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessageContaining("máxima");
    }

    @Test
    void rechazaReservaMasCortaQueTreintaMinutos() {
        var req = new CreateBookingRequest(1L, now.plusHours(1), now.plusHours(1).plusMinutes(15), null);

        assertThatThrownBy(() -> service.create(1L, req))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessageContaining("mínima");
    }

    @Test
    void rechazaReservaQueSeSolapaConOtra() {
        Space space = new Space("Sala", null, SpaceType.MEETING_ROOM, 4, new BigDecimal("1000"));
        when(spaces.findByIdForUpdate(1L)).thenReturn(Optional.of(space));
        when(bookings.existsOverlap(any(), any(), any())).thenReturn(true);

        var req = new CreateBookingRequest(1L, now.plusHours(1), now.plusHours(2), null);

        assertThatThrownBy(() -> service.create(1L, req))
                .isInstanceOf(ConflictException.class);
        verify(bookings, never()).save(any());
    }
}
