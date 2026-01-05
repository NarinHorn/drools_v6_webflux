package com.hunesion.drools_v6_webflux.repo;

import com.hunesion.drools_v6_webflux.domain.UserRoleRow;
import org.springframework.data.r2dbc.repository.Query;
import org.springframework.data.repository.Repository;
import reactor.core.publisher.Flux;

public interface UserRoleRepository extends Repository<UserRoleRow, String> {
    @Query("select role_name from user_roles where user_id = :userId")
    Flux<String> findRoles(String userId);
}
