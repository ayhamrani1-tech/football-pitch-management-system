package com.fpms.security;

import com.fpms.repository.UserRepository;
import io.jsonwebtoken.Claims;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.lang.NonNull;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.time.Clock;
import java.time.LocalDateTime;

/**
 * Authenticates requests carrying "Authorization: Bearer &lt;jwt&gt;". The user is re-loaded
 * on every request so deactivated or locked accounts lose access immediately.
 */
@Component
public class JwtAuthenticationFilter extends OncePerRequestFilter {

    public static final String TOKEN_ID_ATTR = "fpms.tokenId";
    public static final String TOKEN_EXP_ATTR = "fpms.tokenExp";

    private final JwtService jwtService;
    private final TokenRevocationService revocationService;
    private final UserRepository userRepository;
    private final Clock clock;

    public JwtAuthenticationFilter(JwtService jwtService, TokenRevocationService revocationService,
                                   UserRepository userRepository, Clock clock) {
        this.jwtService = jwtService;
        this.revocationService = revocationService;
        this.userRepository = userRepository;
        this.clock = clock;
    }

    @Override
    protected void doFilterInternal(@NonNull HttpServletRequest request, @NonNull HttpServletResponse response,
                                    @NonNull FilterChain chain) throws ServletException, IOException {
        String header = request.getHeader("Authorization");
        if (header != null && header.startsWith("Bearer ")) {
            String token = header.substring(7).trim();
            jwtService.parse(token)
                    .filter(claims -> !revocationService.isRevoked(claims.getId()))
                    .ifPresent(claims -> authenticate(request, claims));
        }
        chain.doFilter(request, response);
    }

    private void authenticate(HttpServletRequest request, Claims claims) {
        Long userId;
        try {
            userId = Long.valueOf(claims.getSubject());
        } catch (NumberFormatException ex) {
            return;
        }
        userRepository.findById(userId)
                .filter(u -> u.isEnabled() && !u.isLocked(LocalDateTime.now(clock)))
                .ifPresent(user -> {
                    AppUserPrincipal principal = AppUserPrincipal.from(user);
                    var auth = new UsernamePasswordAuthenticationToken(principal, null, principal.authorities());
                    SecurityContextHolder.getContext().setAuthentication(auth);
                    request.setAttribute(TOKEN_ID_ATTR, claims.getId());
                    request.setAttribute(TOKEN_EXP_ATTR, claims.getExpiration().toInstant());
                });
    }
}
