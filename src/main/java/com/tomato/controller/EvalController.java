package com.tomato.controller;

import com.tomato.dto.CreateActorsRequest;
import com.tomato.dto.CreateActorsResponse;
import com.tomato.service.ActorService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/eval")
@RequiredArgsConstructor
public class EvalController {

    private final ActorService actorService;

    @PostMapping("/actors")
    @ResponseStatus(HttpStatus.CREATED)
    public CreateActorsResponse createActors(
            @Valid @RequestBody CreateActorsRequest request) {

        return actorService.createActors(request);
    }
}