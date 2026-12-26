package com.slotrelay.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record CourtRequest(@NotBlank @Size(max = 100) String name) {
}
