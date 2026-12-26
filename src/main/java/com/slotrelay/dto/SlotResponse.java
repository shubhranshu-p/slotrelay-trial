package com.slotrelay.dto;

import com.slotrelay.entity.Slot;
import com.slotrelay.entity.SlotStatus;

import java.time.LocalDateTime;

public record SlotResponse(Long id, LocalDateTime startTime, LocalDateTime endTime, SlotStatus status) {

    public static SlotResponse from(Slot slot) {
        return new SlotResponse(slot.getId(), slot.getStartTime(), slot.getEndTime(), slot.getStatus());
    }
}
