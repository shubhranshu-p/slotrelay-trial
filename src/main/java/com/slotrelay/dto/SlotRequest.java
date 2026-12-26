package com.slotrelay.dto;

import jakarta.validation.constraints.NotNull;

/** Used both to book a slot and to join its waitlist. */
public record SlotRequest(@NotNull Long slotId) {
}
