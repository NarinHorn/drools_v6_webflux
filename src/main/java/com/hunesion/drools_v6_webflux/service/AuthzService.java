package com.hunesion.drools_v6_webflux.service;

import com.hunesion.drools_v6_webflux.domain.AccessRequest;
import com.hunesion.drools_v6_webflux.domain.Decision;
import com.hunesion.drools_v6_webflux.domain.PolicyContext;
import com.hunesion.drools_v6_webflux.domain.UserAttrRow;
import com.hunesion.drools_v6_webflux.repo.UserAttrRepository;
import com.hunesion.drools_v6_webflux.repo.UserRoleRepository;
import lombok.RequiredArgsConstructor;
import org.kie.api.runtime.StatelessKieSession;
import org.springframework.stereotype.Service;
import reactor.core.publisher.Mono;
import reactor.core.scheduler.Schedulers;

import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class AuthzService {

    private final UserRoleRepository roleRepo;
    private final UserAttrRepository attrRepo;
    private final StatelessKieSession authzSession;

    public Mono<Decision> authorize(String userId, String method, String path) {

        Mono<Set<String>> rolesMono =
                roleRepo.findRoles(userId).collect(Collectors.toSet());

        Mono<Map<String, String>> attrsMono =
                attrRepo.findAttrs(userId)
                        .collectMap(UserAttrRow::getAttrKey, UserAttrRow::getAttrValue);

        return Mono.zip(rolesMono, attrsMono)
                .map(tuple -> AccessRequest.builder()
                        .userId(userId)
                        .httpMethod(method)
                        .path(path)
                        .roles(tuple.getT1())
                        .attrs(tuple.getT2())
                        .build())
                .flatMap(req ->
                        Mono.fromCallable(() -> {
                            PolicyContext ctx = new PolicyContext();
                            // Insert both ctx and request. Rules will mutate ctx.decision.
                            authzSession.execute(java.util.List.of(ctx, req));
                            return ctx.getDecision();
                        })
                        // Drools is CPU-bound/synchronous; keep it off Netty event-loop
                        .subscribeOn(Schedulers.boundedElastic())
                );
    }
}
