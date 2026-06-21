package com.bankcards.controller;

import com.bankcards.dto.CardResponse;
import com.bankcards.dto.CreateCardRequest;
import com.bankcards.service.CardService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/cards")
@RequiredArgsConstructor
@Tag(name = "Cards")
public class CardController {
    private final CardService cardService;

    @GetMapping
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "List of all cards (only Admin role)")
    public Page<CardResponse> getAll(
            @ParameterObject
            @PageableDefault(
                    sort = "createdAt",
                    direction = Sort.Direction.DESC
            )
            Pageable pageable) {
        return cardService.getAll(pageable);
    }

    @PostMapping
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Create a new card (only Admin role)")
    public CardResponse create(@Valid @RequestBody CreateCardRequest request) {
        return cardService.create(request);
    }

    @PostMapping("/{id}/block")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Block card (only Admin role)")
    public void block(@PathVariable Long id) {
        cardService.block(id);
    }

    @PatchMapping("/{id}/activate")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Activate card (only Admin role)")
    public void activate(@PathVariable Long id) {
        cardService.activate(id);
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Delete card (only Admin role)")
    public void delete(@PathVariable Long id) {
        cardService.delete(id);
    }

    @GetMapping("/my")
    @PreAuthorize("hasRole('USER')")
    @Operation(summary = "List of user's cards")
    public Page<CardResponse> userCards(
            @ParameterObject
            @PageableDefault(
                    sort = "createdAt",
                    direction = Sort.Direction.DESC
            )
            Pageable pageable,
            Authentication authentication) {
        String username = authentication.getName();
        return cardService.getMyCards(username, pageable);
    }

    @GetMapping("/my/{id}")
    @PreAuthorize("hasRole('USER')")
    @Operation(summary = "Get card by id")
    public CardResponse getMyCard(
            @PathVariable Long id,
            Authentication authentication) {
        String username = authentication.getName();
        return cardService.getMyCard(username, id);
    }

    @PostMapping("/my/{id}/request-block")
    @PreAuthorize("hasRole('USER')")
    @Operation(summary = "Block card by id")
    public void requestBlock(
            @PathVariable Long id,
            Authentication authentication) {
        String username = authentication.getName();
        cardService.requestBlock(username, id);
    }
}
