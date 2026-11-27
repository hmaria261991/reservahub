package com.reservahub.booking;

import com.reservahub.booking.BookingDtos.BookingResponse;
import com.reservahub.booking.BookingDtos.CreateBookingRequest;
import com.reservahub.user.User;
import jakarta.validation.Valid;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/bookings")
public class BookingController {

    private final BookingService bookingService;

    public BookingController(BookingService bookingService) {
        this.bookingService = bookingService;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public BookingResponse create(@AuthenticationPrincipal User user,
                                  @Valid @RequestBody CreateBookingRequest request) {
        return bookingService.create(user.getId(), request);
    }

    @GetMapping("/me")
    public Page<BookingResponse> mine(@AuthenticationPrincipal User user,
                                      @PageableDefault(size = 10) Pageable pageable) {
        return bookingService.myBookings(user.getId(), pageable);
    }

    @PatchMapping("/{id}/cancel")
    public BookingResponse cancel(@AuthenticationPrincipal User user, @PathVariable Long id) {
        return bookingService.cancel(id, user);
    }
}
