package com.fpms.web;

import com.fpms.dto.AuthDtos.AuthResponse;
import com.fpms.dto.AuthDtos.LoginRequest;
import com.fpms.dto.AuthDtos.RegisterRequest;
import com.fpms.dto.AuthDtos.UserDto;
import com.fpms.exception.ApiException;
import com.fpms.repository.UserRepository;
import com.fpms.security.AppUserPrincipal;
import com.fpms.security.JwtAuthenticationFilter;
import com.fpms.service.AuthService;
import com.fpms.service.DtoMapper;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.time.Instant;

@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final AuthService authService;
    private final UserRepository userRepository;

    public AuthController(AuthService authService, UserRepository userRepository) {
        this.authService = authService;
        this.userRepository = userRepository;
    }

    @PostMapping("/register")
    public ResponseEntity<AuthResponse> register(@RequestBody RegisterRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(authService.register(request));
    }

    @PostMapping("/login")
    public AuthResponse login(@RequestBody LoginRequest request) {
        return authService.login(request);
    }

    @PostMapping("/logout")
    public ResponseEntity<Void> logout(HttpServletRequest request) {
        Object id = request.getAttribute(JwtAuthenticationFilter.TOKEN_ID_ATTR);
        Object exp = request.getAttribute(JwtAuthenticationFilter.TOKEN_EXP_ATTR);
        authService.logout(id == null ? null : id.toString(), exp instanceof Instant i ? i : Instant.now());
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/me")
    @Transactional(readOnly = true)
    public UserDto me(@AuthenticationPrincipal AppUserPrincipal principal) {
        return userRepository.findById(principal.id()).map(DtoMapper::user)
                .orElseThrow(() -> ApiException.notFound("User not found"));
    }
}
