package com.reservahub.config;

import jakarta.annotation.PostConstruct;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.web.config.EnableSpringDataWebSupport;

import java.time.Clock;
import java.time.ZoneId;
import java.util.TimeZone;

import static org.springframework.data.web.config.EnableSpringDataWebSupport.PageSerializationMode.VIA_DTO;

@Configuration
// Serializa Page<T> como { content: [...], page: { size, number, totalElements, totalPages } }
@EnableSpringDataWebSupport(pageSerializationMode = VIA_DTO)
public class AppConfig {

    private final ZoneId zone;

    public AppConfig(@Value("${app.timezone}") String timezone) {
        this.zone = ZoneId.of(timezone);
    }

    /** Así "ahora" significa lo mismo en el servidor (Docker = UTC) que para quien reserva. */
    @PostConstruct
    void setDefaultTimezone() {
        TimeZone.setDefault(TimeZone.getTimeZone(zone));
    }

    /**
     * Inyectar un Clock en vez de llamar a LocalDateTime.now() directamente
     * permite congelar el tiempo en los tests.
     */
    @Bean
    Clock clock() {
        return Clock.system(zone);
    }
}
