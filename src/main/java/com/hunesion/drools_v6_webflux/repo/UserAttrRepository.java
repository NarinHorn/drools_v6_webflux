package com.hunesion.drools_v6_webflux.repo;

import com.hunesion.drools_v6_webflux.domain.UserAttrRow;
import org.springframework.data.r2dbc.repository.Query;
import org.springframework.data.repository.Repository;
import reactor.core.publisher.Flux;

public interface UserAttrRepository extends Repository<UserAttrRow, String> {
    @Query("select attr_key, attr_value from user_attrs where user_id = :userId")
    Flux<UserAttrRow> findAttrs(String userId);
}
