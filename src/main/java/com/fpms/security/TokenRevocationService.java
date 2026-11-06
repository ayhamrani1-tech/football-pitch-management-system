package com.fpms.security;

import org.springframework.stereotype.Service;

import java.time.Clock;
import java.time.Instant;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/** Keeps the ids of logged-out tokens until they would have expired anyway. */
@Service
public class TokenRevocationService {

    private final Map<String, Instant> revoked = new ConcurrentHashMap<>();
    private final Clock clock;

    public TokenRevocationService(Clock clock) {
        this.clock = clock;
    }

    public void revoke(String tokenId, Instant expiresAt) {
        if (tokenId != null) {
            revoked.put(tokenId, expiresAt);
        }
    }

    public boolean isRevoked(String tokenId) {
        Instant now = Instant.now(clock);
        revoked.entrySet().removeIf(e -> e.getValue().isBefore(now));
        return tokenId != null && revoked.containsKey(tokenId);
    }
}
