package com.reservahub.booking;

import com.reservahub.booking.BookingDtos.BookingResponse;
import com.reservahub.booking.BookingDtos.CreateBookingRequest;
import com.reservahub.common.Exceptions.BusinessRuleException;
import com.reservahub.common.Exceptions.ConflictException;
import com.reservahub.common.Exceptions.NotFoundException;
import com.reservahub.space.Space;
import com.reservahub.space.SpaceRepository;
import com.reservahub.user.User;
import com.reservahub.user.UserRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.Duration;
import java.time.LocalDateTime;

@Service
public class BookingService {

    private static final Duration MIN_DURATION = Duration.ofMinutes(30);

    private final BookingRepository bookings;
    private final SpaceRepository spaces;
    private final UserRepository users;
    private final Clock clock;
    private final Duration maxDuration;

    public BookingService(BookingRepository bookings,
                          SpaceRepository spaces,
                          UserRepository users,
                          Clock clock,
                          @Value("${app.booking.max-hours:8}") int maxHours) {
        this.bookings = bookings;
        this.spaces = spaces;
        this.users = users;
        this.clock = clock;
        this.maxDuration = Duration.ofHours(maxHours);
    }

    /**
     * Crea una reserva garantizando que NUNCA haya dos reservas solapadas del mismo espacio,
     * aunque lleguen varias peticiones a la vez.
     *
     * <p>Cómo:
     * <ol>
     *   <li>Bloqueamos la fila del espacio (SELECT ... FOR UPDATE). Las demás transacciones
     *       que quieran reservar ESE espacio esperan aquí.</li>
     *   <li>Con el bloqueo en mano, comprobamos solapamientos y hacemos el INSERT.</li>
     *   <li>Al hacer commit se libera el bloqueo y la siguiente transacción ya ve nuestra reserva.</li>
     * </ol>
     *
     * <p>¿Por qué READ_COMMITTED? En MySQL el nivel por defecto es REPEATABLE_READ, que toma una
     * "foto" de los datos en la primera lectura. Si esa foto se tomara antes de obtener el bloqueo,
     * no veríamos la reserva que otra transacción acaba de confirmar. READ_COMMITTED hace que cada
     * consulta vea lo último confirmado. El test {@code BookingConcurrencyTest} lo demuestra.
     */
    @Transactional(isolation = Isolation.READ_COMMITTED)
    public BookingResponse create(Long userId, CreateBookingRequest req) {
        validateTimeRange(req.startTime(), req.endTime());

        Space space = spaces.findByIdForUpdate(req.spaceId())
                .orElseThrow(() -> new NotFoundException("Espacio " + req.spaceId() + " no existe"));
        if (!space.isActive()) {
            throw new BusinessRuleException("Este espacio ya no admite reservas");
        }

        if (bookings.existsOverlap(space.getId(), req.startTime(), req.endTime())) {
            throw new ConflictException("Ese horario ya está reservado. Elige otra franja.");
        }

        // getReferenceById no hace SELECT: solo necesitamos la FK
        User user = users.getReferenceById(userId);
        Booking saved = bookings.save(new Booking(user, space, req.startTime(), req.endTime(), req.notes()));
        return BookingResponse.from(saved);
    }

    @Transactional(readOnly = true)
    public Page<BookingResponse> myBookings(Long userId, Pageable pageable) {
        return bookings.findByUserIdOrderByStartTimeDesc(userId, pageable).map(BookingResponse::from);
    }

    @Transactional(readOnly = true)
    public Page<BookingResponse> allBookings(Pageable pageable) {
        return bookings.findAllByOrderByStartTimeDesc(pageable).map(BookingResponse::from);
    }

    @Transactional
    public BookingResponse cancel(Long bookingId, User currentUser) {
        Booking booking = bookings.findById(bookingId)
                .orElseThrow(() -> new NotFoundException("Reserva " + bookingId + " no existe"));

        if (!booking.isOwnedBy(currentUser) && !currentUser.isAdmin()) {
            throw new AccessDeniedException("Solo puedes cancelar tus propias reservas");
        }
        if (booking.getStatus() == BookingStatus.CANCELLED) {
            throw new BusinessRuleException("La reserva ya estaba cancelada");
        }
        if (!booking.getStartTime().isAfter(LocalDateTime.now(clock))) {
            throw new BusinessRuleException("No se puede cancelar una reserva que ya empezó");
        }

        booking.cancel();
        return BookingResponse.from(booking);
    }

    private void validateTimeRange(LocalDateTime start, LocalDateTime end) {
        if (!end.isAfter(start)) {
            throw new BusinessRuleException("La hora de fin debe ser posterior a la de inicio");
        }
        if (!start.isAfter(LocalDateTime.now(clock))) {
            throw new BusinessRuleException("La reserva debe empezar en el futuro");
        }
        Duration duration = Duration.between(start, end);
        if (duration.compareTo(MIN_DURATION) < 0) {
            throw new BusinessRuleException("La reserva mínima es de 30 minutos");
        }
        if (duration.compareTo(maxDuration) > 0) {
            throw new BusinessRuleException("La reserva máxima es de " + maxDuration.toHours() + " horas");
        }
    }
}
