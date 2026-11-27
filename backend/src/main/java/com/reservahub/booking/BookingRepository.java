package com.reservahub.booking;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;
import java.util.List;

public interface BookingRepository extends JpaRepository<Booking, Long> {

    /**
     * Dos intervalos [a1, a2) y [b1, b2) se solapan si y solo si a1 < b2 AND b1 < a2.
     * Con intervalos semiabiertos, 10:00–11:00 y 11:00–12:00 NO se solapan.
     */
    @Query("""
            select b from Booking b
            where b.space.id = :spaceId
              and b.status = :status
              and b.startTime < :end
              and b.endTime > :start
            order by b.startTime
            """)
    List<Booking> findOverlapping(@Param("spaceId") Long spaceId,
                                  @Param("status") BookingStatus status,
                                  @Param("start") LocalDateTime start,
                                  @Param("end") LocalDateTime end);

    @Query("""
            select count(b) > 0 from Booking b
            where b.space.id = :spaceId
              and b.status = com.reservahub.booking.BookingStatus.CONFIRMED
              and b.startTime < :end
              and b.endTime > :start
            """)
    boolean existsOverlap(@Param("spaceId") Long spaceId,
                          @Param("start") LocalDateTime start,
                          @Param("end") LocalDateTime end);

    // @EntityGraph evita el problema N+1: trae espacio y usuario en la misma consulta
    @EntityGraph(attributePaths = {"space", "user"})
    Page<Booking> findByUserIdOrderByStartTimeDesc(Long userId, Pageable pageable);

    @EntityGraph(attributePaths = {"space", "user"})
    Page<Booking> findAllByOrderByStartTimeDesc(Pageable pageable);

    long countByStatusAndStartTimeAfter(BookingStatus status, LocalDateTime after);

    long countByStatus(BookingStatus status);

    /** Proyección por interfaz para el panel de administración. */
    interface SpaceUsage {
        String getSpaceName();
        Long getBookings();
    }

    @Query("""
            select b.space.name as spaceName, count(b) as bookings
            from Booking b
            where b.status = com.reservahub.booking.BookingStatus.CONFIRMED
            group by b.space.name
            order by count(b) desc
            """)
    List<SpaceUsage> usageBySpace();
}
