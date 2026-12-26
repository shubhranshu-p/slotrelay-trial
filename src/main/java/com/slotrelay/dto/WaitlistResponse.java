package com.slotrelay.dto;

import com.slotrelay.entity.Slot;
import com.slotrelay.entity.WaitlistEntry;

import java.time.LocalDateTime;

/** Position 1 is next in line. */
public record WaitlistResponse(Long id, Long slotId, String court, LocalDateTime startTime, long position) {

    public static WaitlistResponse from(WaitlistEntry entry, long position) {
        Slot slot = entry.getSlot();
        return new WaitlistResponse(entry.getId(), slot.getId(), slot.getCourt().getName(),
                slot.getStartTime(), position);
    }
}
