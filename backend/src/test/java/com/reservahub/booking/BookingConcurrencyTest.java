package com.reservahub.booking;

import com.reservahub.booking.BookingDtos.CreateBookingRequest;
import com.reservahub.common.Exceptions.ConflictException;
import com.reservahub.space.Space;
import com.reservahub.space.SpaceRepository;
import com.reservahub.space.SpaceType;
import com.reservahub.user.Role;
import com.reservahub.user.User;
import com.reservahub.user.UserRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.test.context.ActiveProfiles;
import org.testcontainers.containers.MySQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicInteger;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * El test estrella del proyecto: N usuarios intentan reservar EL MISMO espacio
 * a LA MISMA hora en el MISMO instante. Debe ganar exactamente uno.
 *
 * Usa un MySQL real en Docker (Testcontainers), porque el comportamiento de bloqueos
 * de una base en memoria como H2 no es el de MySQL.
 */
@SpringBootTest
@ActiveProfiles("test")
@Testcontainers(disabledWithoutDocker = true)
class BookingConcurrencyTest {

    @Container
    @ServiceConnection
    static MySQLContainer<?> mysql = new MySQLContainer<>("mysql:8.4");

    @Autowired BookingService bookingService;
    @Autowired BookingRepository bookingRepository;
    @Autowired SpaceRepository spaceRepository;
    @Autowired UserRepository userRepository;

    @Test
    void soloUnaReservaGanaCuandoVariasLleganALaVez() throws Exception {
        int threads = 8;
        Space space = spaceRepository.save(
                new Space("Sala concurrida", null, SpaceType.MEETING_ROOM, 6, new BigDecimal("1000")));

        List<Long> userIds = new ArrayList<>();
        for (int i = 0; i < threads; i++) {
            userIds.add(userRepository.save(
                    new User("User " + i, "user" + i + "@test.dev", "x", Role.USER)).getId());
        }

        var start = LocalDate.now().plusDays(3).atTime(10, 0);
        var request = new CreateBookingRequest(space.getId(), start, start.plusHours(1), null);

        ExecutorService pool = Executors.newFixedThreadPool(threads);
        CountDownLatch ready = new CountDownLatch(threads);
        CountDownLatch go = new CountDownLatch(1);
        AtomicInteger ok = new AtomicInteger();
        AtomicInteger conflicts = new AtomicInteger();

        List<Future<?>> futures = new ArrayList<>();
        for (Long userId : userIds) {
            futures.add(pool.submit(() -> {
                ready.countDown();
                go.await();               // todos arrancan a la vez
                try {
                    bookingService.create(userId, request);
                    ok.incrementAndGet();
                } catch (ConflictException e) {
                    conflicts.incrementAndGet();
                }
                return null;
            }));
        }

        ready.await();
        go.countDown();
        for (Future<?> f : futures) {
            f.get(30, TimeUnit.SECONDS);
        }
        pool.shutdown();

        assertThat(ok.get()).isEqualTo(1);
        assertThat(conflicts.get()).isEqualTo(threads - 1);
        assertThat(bookingRepository.existsOverlap(space.getId(), start, start.plusHours(1))).isTrue();
    }
}
