package com.tomato.controller;

import com.tomato.dto.AiSupportRequest;
import com.tomato.dto.AiSupportResponse;
import com.tomato.service.AiSupportService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/support")
@RequiredArgsConstructor
public class AiSupportController {

    private final AiSupportService aiSupportService;

    @PostMapping("/ask")
    public AiSupportResponse getSupportResponse(
            @Valid @RequestBody AiSupportRequest request
    ) {
        return aiSupportService.getSupportResponse(request);
    }
}