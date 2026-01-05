package com.hunesion.drools_v6_webflux.controller;

import com.hunesion.drools_v6_webflux.domain.Decision;
import com.hunesion.drools_v6_webflux.service.AuthzService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import reactor.core.publisher.Mono;

@RestController
@RequiredArgsConstructor
@RequestMapping("/api/v1/authzs")
public class AuthzController {

    private final AuthzService authzService;

    @GetMapping("/authz/check")
    public Mono<Decision> check(
            @RequestParam String userId,
            @RequestParam String method,
            @RequestParam String path
    ) {
        return authzService.authorize(userId, method, path);
    }

    // Example protected endpoint
    @PostMapping("/vault/rotate")
    @ResponseStatus(HttpStatus.OK)
    public Mono<String> rotate() {
        return Mono.just("rotated");
    }
}
