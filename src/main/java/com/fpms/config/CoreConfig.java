package com.fpms.config;

import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.time.Clock;
import java.time.LocalDateTime;
import java.time.ZoneId;

@Configuration
@EnableConfigurationProperties(AppProperties.class)
public class CoreConfig {

    @Bean
    public Clock clock(AppProperties props) {
        ZoneId zone = ZoneId.systemDefault();
        if (props.clock() != null && props.clock().fixed() != null && !props.clock().fixed().isBlank()) {
            return Clock.fixed(LocalDateTime.parse(props.clock().fixed()).atZone(zone).toInstant(), zone);
        }
        return Clock.system(zone);
    }

    @Bean
    public PasswordEncoder passwordEncoder(AppProperties props) {
        int strength = props.security() == null ? 10 : props.security().bcryptStrength();
        return new BCryptPasswordEncoder(strength);
    }
}
