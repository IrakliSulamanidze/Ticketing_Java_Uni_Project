package com.ticketing.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;

// login is email + password on every request (HTTP Basic)
// this only checks that you are logged in, what each role may do is checked in the services
@Configuration
public class SecurityConfig {

    @Bean
    public SecurityFilterChain filterChain(HttpSecurity http) throws Exception {
        http.csrf(csrf -> csrf.disable());
        http.authorizeHttpRequests(auth -> auth
                .requestMatchers("/", "/*.html", "/*.js", "/*.css").permitAll()
                .requestMatchers(HttpMethod.POST, "/api/register").permitAll()
                .requestMatchers(HttpMethod.GET, "/api/events", "/api/events/*/seats").permitAll()
                .requestMatchers("/error").permitAll()
                .anyRequest().authenticated());
        // a wrong login goes to spring's /error page, so it gets a json body too and no browser popup
        http.httpBasic(basic -> basic.authenticationEntryPoint(
                (request, response, e) -> response.sendError(401, "Please sign in with a correct email and password")));
        return http.build();
    }

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }
}
