package org.tds.enterprise.app.config;

import java.util.List;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;
import org.tds.enterprise.app.web.filter.ApiAccessControlFilter;
import org.tds.enterprise.app.web.filter.IdempotencyFilter;
import org.tds.enterprise.app.web.filter.RequestContextFilter;

@Configuration
public class SecurityConfig {
    private final RequestContextFilter requestContextFilter;
    private final ApiAccessControlFilter apiAccessControlFilter;
    private final IdempotencyFilter idempotencyFilter;
    private final List<String> corsAllowedOriginPatterns;

    public SecurityConfig(
            RequestContextFilter requestContextFilter,
            ApiAccessControlFilter apiAccessControlFilter,
            IdempotencyFilter idempotencyFilter,
            @Value("${enterprise.cors.allowed-origin-patterns}") List<String> corsAllowedOriginPatterns) {
        this.requestContextFilter = requestContextFilter;
        this.apiAccessControlFilter = apiAccessControlFilter;
        this.idempotencyFilter = idempotencyFilter;
        this.corsAllowedOriginPatterns = corsAllowedOriginPatterns;
    }

    @Bean
    SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
        return http
                .csrf(csrf -> csrf.disable())
                .cors(Customizer.withDefaults())
                .headers(headers -> headers.frameOptions(frame -> frame.sameOrigin()))
                .authorizeHttpRequests(registry -> registry
                        .requestMatchers("/actuator/**", "/swagger-ui.html", "/swagger-ui/**", "/v3/api-docs/**", "/h2-console/**")
                        .permitAll()
                        .requestMatchers(HttpMethod.OPTIONS, "/**").permitAll()
                        .anyRequest().permitAll())
                .addFilterBefore(requestContextFilter, UsernamePasswordAuthenticationFilter.class)
                .addFilterAfter(apiAccessControlFilter, RequestContextFilter.class)
                .addFilterAfter(idempotencyFilter, ApiAccessControlFilter.class)
                .httpBasic(httpBasic -> httpBasic.disable())
                .formLogin(formLogin -> formLogin.disable())
                .build();
    }

    @Bean
    CorsConfigurationSource corsConfigurationSource() {
        var configuration = new CorsConfiguration();
        configuration.setAllowedOriginPatterns(corsAllowedOriginPatterns);
        configuration.setAllowedMethods(List.of("GET", "POST", "PUT", "DELETE", "OPTIONS"));
        configuration.setAllowedHeaders(List.of("*"));
        configuration.setExposedHeaders(List.of("Authorization", "X-Request-Id"));
        configuration.setAllowCredentials(true);
        var source = new UrlBasedCorsConfigurationSource();
        source.registerCorsConfiguration("/**", configuration);
        return source;
    }
}
