package com.slotrelay.dto;

import com.slotrelay.entity.Court;

public record CourtResponse(Long id, String name) {

    public static CourtResponse from(Court court) {
        return new CourtResponse(court.getId(), court.getName());
    }
}
