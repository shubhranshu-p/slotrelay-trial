package com.slotrelay.dto;

import jakarta.validation.constraints.FutureOrPresent;
import jakarta.validation.constraints.NotNull;

import java.time.LocalDate;

public record CreateSlotsRequest(@NotNull @FutureOrPresent LocalDate date) {
}
