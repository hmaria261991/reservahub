package com.reservahub.config;

import com.reservahub.booking.Booking;
import com.reservahub.booking.BookingRepository;
import com.reservahub.space.Space;
import com.reservahub.space.SpaceRepository;
import com.reservahub.space.SpaceType;
import com.reservahub.user.Role;
import com.reservahub.user.User;
import com.reservahub.user.UserRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalTime;

/**
 * Datos de demo para que quien abra el proyecto vea algo al instante.
 * Solo se ejecuta si la base está vacía y app.seed.enabled=true.
 */
@Component
@ConditionalOnProperty(name = "app.seed.enabled", havingValue = "true")
public class DataSeeder implements CommandLineRunner {

    private static final Logger log = LoggerFactory.getLogger(DataSeeder.class);

    private final UserRepository users;
    private final SpaceRepository spaces;
    private final BookingRepository bookings;
    private final PasswordEncoder encoder;
    private final Clock clock;

    public DataSeeder(UserRepository users, SpaceRepository spaces, BookingRepository bookings,
                      PasswordEncoder encoder, Clock clock) {
        this.users = users;
        this.spaces = spaces;
        this.bookings = bookings;
        this.encoder = encoder;
        this.clock = clock;
    }

    @Override
    @Transactional
    public void run(String... args) {
        if (users.count() > 0) {
            return;
        }
        log.info("Base vacía: cargando datos de demo");

        users.save(new User("Admin ReservaHub", "admin@reservahub.dev", encoder.encode("Admin123!"), Role.ADMIN));
        User demo = users.save(new User("Usuaria Demo", "demo@reservahub.dev", encoder.encode("Demo123!"), Role.USER));

        Space sala = spaces.save(new Space("Sala Volcán Arenal",
                "Sala de reuniones con pantalla 4K y pizarra.", SpaceType.MEETING_ROOM, 8, new BigDecimal("15000.00")));
        Space escritorio = spaces.save(new Space("Escritorio Flex 1",
                "Escritorio junto a la ventana, monitor externo incluido.", SpaceType.DESK, 1, new BigDecimal("2500.00")));
        spaces.save(new Space("Oficina Privada Monteverde",
                "Oficina cerrada para 4 personas, ideal para equipos pequeños.", SpaceType.PRIVATE_OFFICE, 4, new BigDecimal("9000.00")));
        spaces.save(new Space("Salón Pacífico",
                "Salón para talleres y eventos, con sonido y proyector.", SpaceType.EVENT_HALL, 60, new BigDecimal("40000.00")));

        LocalDate tomorrow = LocalDate.now(clock).plusDays(1);
        bookings.save(new Booking(demo, sala, tomorrow.atTime(LocalTime.of(9, 0)), tomorrow.atTime(LocalTime.of(11, 0)), "Reunión de equipo"));
        bookings.save(new Booking(demo, escritorio, tomorrow.atTime(LocalTime.of(13, 0)), tomorrow.atTime(LocalTime.of(17, 0)), null));
    }
}
