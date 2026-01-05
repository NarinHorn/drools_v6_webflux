package com.hunesion.drools_v6_webflux.domain;

import lombok.Builder;
import lombok.Value;

import java.util.Map;
import java.util.Set;

@Value
@Builder
public class AccessRequest {
    String userId;
    String httpMethod;
    String path;

    Set<String> roles;           // RBAC input
    Map<String, String> attrs;   // ABAC input
    
    // Helper methods for Drools constraints
    public String getDepartment() {
        return attrs != null ? attrs.get("department") : null;
    }
    
    public String getClearance() {
        return attrs != null ? attrs.get("clearance") : null;
    }
}
