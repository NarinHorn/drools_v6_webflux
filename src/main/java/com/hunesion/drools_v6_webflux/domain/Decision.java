package com.hunesion.drools_v6_webflux.domain;

import lombok.Value;

@Value
public class Decision {
    public enum Effect { PERMIT, DENY }
    Effect effect;
    String reason;

    public static Decision permit(String reason) { return new Decision(Effect.PERMIT, reason); }
    public static Decision deny(String reason) { return new Decision(Effect.DENY, reason); }
}
