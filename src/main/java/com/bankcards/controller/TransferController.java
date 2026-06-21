package com.bankcards.controller;

import com.bankcards.dto.TransferRequest;
import com.bankcards.dto.TransferResponse;
import com.bankcards.service.TransferService;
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
@RequestMapping("/api/transfers")
@RequiredArgsConstructor
@Tag(name = "Transfers")
@PreAuthorize("hasAnyRole('ADMIN', 'USER')")
public class TransferController {

    private final TransferService transferService;

    @PostMapping
    @Operation(summary = "Make a transfer between user's active cards")
    public TransferResponse transfer(@Valid @RequestBody TransferRequest request,
                                     Authentication authentication) {
        String username = authentication.getName();
        return transferService.transfer(username, request);
    }

    @GetMapping("/my")
    @Operation(summary = "List of user's transfers")
    public Page<TransferResponse> getMyTransfers(
            @ParameterObject
            @PageableDefault(
                    sort = "createdAt",
                    direction = Sort.Direction.DESC
            )
            Pageable pageable, Authentication authentication) {
        String username = authentication.getName();
        return transferService.getMyTransfers(username, pageable);
    }
}
