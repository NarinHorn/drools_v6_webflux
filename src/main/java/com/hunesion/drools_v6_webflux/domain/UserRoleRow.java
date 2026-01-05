package com.hunesion.drools_v6_webflux.domain;

import lombok.Value;
import org.springframework.data.annotation.Id;
import org.springframework.data.relational.core.mapping.Column;
import org.springframework.data.relational.core.mapping.Table;

@Value
@Table("user_roles")
public class UserRoleRow {

    /**
     * NOTE:
     * user_roles has a composite primary key (user_id, role_name).
     * Spring Data still expects an @Id field. This is a pragmatic approach:
     * - We mark userId as @Id to satisfy the mapper.
     * - We keep roleName as a normal column.
     *
     * Since we are not using save/delete in this example (only read queries),
     * this works well and keeps things simple.
     *
     * If later you want full CRUD with a composite key, use a separate key class,
     * or switch to DatabaseClient-based mapping.
     */
    @Id
    @Column("user_id")
    String userId;

    @Column("role_name")
    String roleName;
}
