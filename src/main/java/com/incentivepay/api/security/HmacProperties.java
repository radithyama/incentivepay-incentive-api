package com.incentivepay.api.security;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "incentivepay.hmac")
public class HmacProperties {

    /** Shared secret used to verify X-Signature on mutating requests. */
    private String secret;

    /** How far a request's X-Timestamp may drift from server time before it's rejected as stale/replayed. */
    private long maxClockSkewSeconds = 300;

    public String getSecret() {
        return secret;
    }

    public void setSecret(String secret) {
        this.secret = secret;
    }

    public long getMaxClockSkewSeconds() {
        return maxClockSkewSeconds;
    }

    public void setMaxClockSkewSeconds(long maxClockSkewSeconds) {
        this.maxClockSkewSeconds = maxClockSkewSeconds;
    }
}
