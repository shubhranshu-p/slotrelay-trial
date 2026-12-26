package com.slotrelay.controller;

import com.slotrelay.dto.SlotRequest;
import com.slotrelay.dto.WaitlistResponse;
import com.slotrelay.service.WaitlistService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/** The user id always comes from the verified token, never from the request body. */
@RestController
@RequestMapping("/api/waitlist")
public class WaitlistController {

    private final WaitlistService waitlistService;

    public WaitlistController(WaitlistService waitlistService) {
        this.waitlistService = waitlistService;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public WaitlistResponse join(@Valid @RequestBody SlotRequest request, @AuthenticationPrincipal Jwt jwt) {
        return waitlistService.join(request.slotId(), userId(jwt));
    }

    @GetMapping
    public List<WaitlistResponse> listMine(@AuthenticationPrincipal Jwt jwt) {
        return waitlistService.listMine(userId(jwt));
    }

    @DeleteMapping("/{entryId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void leave(@PathVariable Long entryId, @AuthenticationPrincipal Jwt jwt) {
        waitlistService.leave(entryId, userId(jwt));
    }

    private Long userId(Jwt jwt) {
        return Long.valueOf(jwt.getSubject());
    }
}
