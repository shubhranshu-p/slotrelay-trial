package com.slotrelay.controller;

import com.slotrelay.dto.CourtRequest;
import com.slotrelay.dto.CourtResponse;
import com.slotrelay.dto.CreateSlotsRequest;
import com.slotrelay.dto.SlotResponse;
import com.slotrelay.service.CourtService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;
import java.util.List;

/** Anyone logged in can read. Only an ADMIN can use the POST methods (see SecurityConfig). */
@RestController
@RequestMapping("/api/courts")
public class CourtController {

    private final CourtService courtService;

    public CourtController(CourtService courtService) {
        this.courtService = courtService;
    }

    @GetMapping
    public List<CourtResponse> listCourts() {
        return courtService.listCourts();
    }

    @GetMapping("/{courtId}/slots")
    public List<SlotResponse> listSlots(@PathVariable Long courtId, @RequestParam LocalDate date) {
        return courtService.listSlots(courtId, date);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public CourtResponse createCourt(@Valid @RequestBody CourtRequest request) {
        return courtService.createCourt(request.name());
    }

    @PostMapping("/{courtId}/slots")
    @ResponseStatus(HttpStatus.CREATED)
    public List<SlotResponse> createSlots(@PathVariable Long courtId,
                                          @Valid @RequestBody CreateSlotsRequest request) {
        return courtService.createSlots(courtId, request.date());
    }
}
