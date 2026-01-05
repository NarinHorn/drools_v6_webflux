package com.hunesion.drools_v6_webflux.domain;

import lombok.Getter;

@Getter
public class PolicyContext {
    private Decision decision = Decision.deny("No rule matched (default deny)");

    public void permit(String reason) { this.decision = Decision.permit(reason); }
    public void deny(String reason) { this.decision = Decision.deny(reason); }
}
