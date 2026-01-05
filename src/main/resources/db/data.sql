INSERT INTO user_roles(user_id, role_name) VALUES
                                               ('u-admin', 'ADMIN'),
                                               ('u-it', 'IT_USER'),
                                               ('u-guest', 'GUEST');

INSERT INTO user_attrs(user_id, attr_key, attr_value) VALUES
                                                          ('u-admin', 'department', 'SECURITY'),
                                                          ('u-admin', 'clearance', 'HIGH'),
                                                          ('u-it', 'department', 'IT'),
                                                          ('u-it', 'clearance', 'MEDIUM'),
                                                          ('u-guest', 'department', 'PUBLIC'),
                                                          ('u-guest', 'clearance', 'LOW');
