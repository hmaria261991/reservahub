package com.reservahub.admin;

import com.reservahub.booking.BookingDtos.BookingResponse;
import com.reservahub.booking.BookingRepository;
import com.reservahub.booking.BookingService;
import com.reservahub.booking.BookingStatus;
import com.reservahub.space.SpaceDtos.SpaceRequest;
import com.reservahub.space.SpaceDtos.SpaceResponse;
import com.reservahub.space.SpaceRepository;
import com.reservahub.space.SpaceService;
import com.reservahub.user.UserRepository;
import jakarta.validation.Valid;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

import java.time.Clock;
import java.time.LocalDateTime;
import java.util.List;

/** Todo lo que cuelga de /api/admin exige ROLE_ADMIN (ver SecurityConfig). */
@RestController
@RequestMapping("/api/admin")
public class AdminController {

    private final SpaceService spaceService;
    private final BookingService bookingService;
    private final BookingRepository bookings;
    private final SpaceRepository spaces;
    private final UserRepository users;
    private final Clock clock;

    public AdminController(SpaceService spaceService, BookingService bookingService,
                           BookingRepository bookings, SpaceRepository spaces,
                           UserRepository users, Clock clock) {
        this.spaceService = spaceService;
        this.bookingService = bookingService;
        this.bookings = bookings;
        this.spaces = spaces;
        this.users = users;
        this.clock = clock;
    }

    public record UsageItem(String spaceName, long bookings) {}

    public record Stats(long activeSpaces, long users, long confirmedBookings,
                        long upcomingBookings, List<UsageItem> usageBySpace) {}

    @GetMapping("/stats")
    @Transactional(readOnly = true)
    public Stats stats() {
        List<UsageItem> usage = bookings.usageBySpace().stream()
                .map(u -> new UsageItem(u.getSpaceName(), u.getBookings()))
                .toList();
        return new Stats(
                spaces.countByActiveTrue(),
                users.count(),
                bookings.countByStatus(BookingStatus.CONFIRMED),
                bookings.countByStatusAndStartTimeAfter(BookingStatus.CONFIRMED, LocalDateTime.now(clock)),
                usage);
    }

    @GetMapping("/bookings")
    public Page<BookingResponse> allBookings(@PageableDefault(size = 20) Pageable pageable) {
        return bookingService.allBookings(pageable);
    }

    @PostMapping("/spaces")
    @ResponseStatus(HttpStatus.CREATED)
    public SpaceResponse createSpace(@Valid @RequestBody SpaceRequest request) {
        return spaceService.create(request);
    }

    @PutMapping("/spaces/{id}")
    public SpaceResponse updateSpace(@PathVariable Long id, @Valid @RequestBody SpaceRequest request) {
        return spaceService.update(id, request);
    }

    @DeleteMapping("/spaces/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deactivateSpace(@PathVariable Long id) {
        spaceService.deactivate(id);
    }
}
