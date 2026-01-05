package com.hunesion.drools_v6_webflux.domain;

import lombok.Value;
import org.springframework.data.annotation.Id;
import org.springframework.data.relational.core.mapping.Column;
import org.springframework.data.relational.core.mapping.Table;

@Value
@Table("user_attrs")
public class UserAttrRow {

    /**
     * NOTE:
     * user_attrs has a composite primary key (user_id, attr_key).
     * Spring Data R2DBC still expects an @Id field.
     *
     * For this project we only READ (no save/delete), so marking userId as @Id is a pragmatic approach
     * that keeps mapping simple and stable.
     *
     * If you later need full CRUD with a composite key, use Option B (DatabaseClient) or a key wrapper.
     */
    @Id
    @Column("user_id")
    String userId;

    @Column("attr_key")
    String attrKey;

    @Column("attr_value")
    String attrValue;
}
