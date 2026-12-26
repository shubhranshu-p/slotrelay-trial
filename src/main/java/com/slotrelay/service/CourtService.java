package com.slotrelay.service;

import com.slotrelay.dto.CourtResponse;
import com.slotrelay.dto.SlotResponse;
import com.slotrelay.entity.Court;
import com.slotrelay.entity.Slot;
import com.slotrelay.exception.ConflictException;
import com.slotrelay.exception.NotFoundException;
import com.slotrelay.repository.CourtRepository;
import com.slotrelay.repository.SlotRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Service
public class CourtService {

    // Courts are open from 06:00 to 22:00, in slots of one hour.
    private static final int OPENING_HOUR = 6;
    private static final int CLOSING_HOUR = 22;

    private final CourtRepository courts;
    private final SlotRepository slots;

    public CourtService(CourtRepository courts, SlotRepository slots) {
        this.courts = courts;
        this.slots = slots;
    }

    public List<CourtResponse> listCourts() {
        return courts.findAll().stream().map(CourtResponse::from).toList();
    }

    /** Availability: every slot of the day, each marked AVAILABLE or BOOKED. */
    public List<SlotResponse> listSlots(Long courtId, LocalDate date) {
        findCourt(courtId);
        return slots.findByCourtIdAndStartTimeGreaterThanEqualAndStartTimeLessThanOrderByStartTime(
                        courtId, date.atStartOfDay(), date.plusDays(1).atStartOfDay())
                .stream().map(SlotResponse::from).toList();
    }

    @Transactional
    public CourtResponse createCourt(String name) {
        if (courts.existsByName(name)) {
            throw new ConflictException("A court with this name already exists");
        }
        return CourtResponse.from(courts.save(new Court(name)));
    }

    /** Creates one day of empty slots, so that they can be booked. */
    @Transactional
    public List<SlotResponse> createSlots(Long courtId, LocalDate date) {
        Court court = findCourt(courtId);
        if (slots.existsByCourtIdAndStartTimeGreaterThanEqualAndStartTimeLessThan(
                courtId, date.atStartOfDay(), date.plusDays(1).atStartOfDay())) {
            throw new ConflictException("Slots for this day already exist");
        }
        List<Slot> day = new ArrayList<>();
        for (int hour = OPENING_HOUR; hour < CLOSING_HOUR; hour++) {
            LocalDateTime start = date.atTime(hour, 0);
            day.add(new Slot(court, start, start.plusHours(1)));
        }
        return slots.saveAll(day).stream().map(SlotResponse::from).toList();
    }

    private Court findCourt(Long courtId) {
        return courts.findById(courtId).orElseThrow(() -> new NotFoundException("Court not found"));
    }
}
