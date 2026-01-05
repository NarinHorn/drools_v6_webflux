CREATE TABLE IF NOT EXISTS user_roles (
                                          user_id     VARCHAR(64) NOT NULL,
    role_name   VARCHAR(64) NOT NULL,
    PRIMARY KEY (user_id, role_name)
    );

CREATE TABLE IF NOT EXISTS user_attrs (
                                          user_id     VARCHAR(64) NOT NULL,
    attr_key    VARCHAR(80) NOT NULL,
    attr_value  VARCHAR(255) NOT NULL,
    PRIMARY KEY (user_id, attr_key)
    );