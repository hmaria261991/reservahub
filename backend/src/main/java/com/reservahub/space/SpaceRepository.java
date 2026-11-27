package com.reservahub.space;

import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface SpaceRepository extends JpaRepository<Space, Long> {

    List<Space> findByActiveTrueOrderByNameAsc();

    List<Space> findByActiveTrueAndTypeOrderByNameAsc(SpaceType type);

    long countByActiveTrue();

    /**
     * SELECT ... FOR UPDATE sobre la fila del espacio.
     * Mientras una transacción tenga este bloqueo, cualquier otra que intente reservar
     * el MISMO espacio espera. Así la comprobación "¿hay solapamiento?" + el INSERT
     * se vuelven atómicos por espacio, sin bloquear reservas de otros espacios.
     */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select s from Space s where s.id = :id")
    Optional<Space> findByIdForUpdate(@Param("id") Long id);
}
