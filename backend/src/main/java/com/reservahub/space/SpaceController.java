package com.reservahub.space;

import com.reservahub.space.SpaceDtos.BusySlot;
import com.reservahub.space.SpaceDtos.SpaceResponse;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.List;

@RestController
@RequestMapping("/api/spaces")
public class SpaceController {

    private final SpaceService spaceService;

    public SpaceController(SpaceService spaceService) {
        this.spaceService = spaceService;
    }

    @GetMapping
    public List<SpaceResponse> list(@RequestParam(required = false) SpaceType type) {
        return spaceService.listActive(type);
    }

    @GetMapping("/{id}")
    public SpaceResponse get(@PathVariable Long id) {
        return spaceService.get(id);
    }

    /** GET /api/spaces/3/availability?date=2026-12-01 → franjas ocupadas de ese día */
    @GetMapping("/{id}/availability")
    public List<BusySlot> availability(@PathVariable Long id,
                                       @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date) {
        return spaceService.busySlots(id, date);
    }
}
