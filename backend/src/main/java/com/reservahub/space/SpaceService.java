package com.reservahub.space;

import com.reservahub.booking.BookingRepository;
import com.reservahub.booking.BookingStatus;
import com.reservahub.common.Exceptions.NotFoundException;
import com.reservahub.space.SpaceDtos.BusySlot;
import com.reservahub.space.SpaceDtos.SpaceRequest;
import com.reservahub.space.SpaceDtos.SpaceResponse;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;

@Service
@Transactional(readOnly = true)
public class SpaceService {

    private final SpaceRepository spaces;
    private final BookingRepository bookings;

    public SpaceService(SpaceRepository spaces, BookingRepository bookings) {
        this.spaces = spaces;
        this.bookings = bookings;
    }

    public List<SpaceResponse> listActive(SpaceType type) {
        List<Space> result = (type == null)
                ? spaces.findByActiveTrueOrderByNameAsc()
                : spaces.findByActiveTrueAndTypeOrderByNameAsc(type);
        return result.stream().map(SpaceResponse::from).toList();
    }

    public SpaceResponse get(Long id) {
        return SpaceResponse.from(find(id));
    }

    public List<BusySlot> busySlots(Long spaceId, LocalDate date) {
        find(spaceId);
        return bookings.findOverlapping(spaceId, BookingStatus.CONFIRMED,
                        date.atStartOfDay(), date.plusDays(1).atStartOfDay())
                .stream()
                .map(b -> new BusySlot(b.getStartTime(), b.getEndTime()))
                .toList();
    }

    @Transactional
    public SpaceResponse create(SpaceRequest r) {
        Space s = spaces.save(new Space(r.name().trim(), r.description(), r.type(), r.capacity(), r.hourlyPrice()));
        return SpaceResponse.from(s);
    }

    @Transactional
    public SpaceResponse update(Long id, SpaceRequest r) {
        Space s = find(id);
        // Sin save(): la entidad está gestionada y Hibernate hace el UPDATE al hacer commit (dirty checking)
        s.update(r.name().trim(), r.description(), r.type(), r.capacity(), r.hourlyPrice());
        return SpaceResponse.from(s);
    }

    /** Borrado lógico: conservamos el historial de reservas. */
    @Transactional
    public void deactivate(Long id) {
        find(id).deactivate();
    }

    private Space find(Long id) {
        return spaces.findById(id).orElseThrow(() -> new NotFoundException("Espacio " + id + " no existe"));
    }
}
