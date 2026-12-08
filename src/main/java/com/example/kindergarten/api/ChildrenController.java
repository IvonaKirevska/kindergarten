package com.example.kindergarten.api;

import com.example.kindergarten.api.dto.ChildDtos;
import com.example.kindergarten.service.ChildService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/children")
public class ChildrenController {
    private final ChildService childService;

    public ChildrenController(ChildService childService) {
        this.childService = childService;
    }

    @GetMapping
    public List<ChildDtos.Response> list(@AuthenticationPrincipal Jwt jwt) {
        return childService.list(userId(jwt));
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public ChildDtos.Response create(
            @AuthenticationPrincipal Jwt jwt,
            @Valid @RequestBody ChildDtos.CreateRequest request) {
        return childService.create(userId(jwt), request);
    }

    @PutMapping("/{childId}")
    public ChildDtos.Response update(
            @AuthenticationPrincipal Jwt jwt,
            @PathVariable UUID childId,
            @Valid @RequestBody ChildDtos.UpdateRequest request) {
        return childService.update(userId(jwt), childId, request);
    }

    private UUID userId(Jwt jwt) {
        return UUID.fromString(jwt.getSubject());
    }
}
