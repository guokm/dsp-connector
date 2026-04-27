package org.tds.market.app.config;

import org.springframework.boot.autoconfigure.condition.ConditionalOnWebApplication;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.HttpStatusEntryPoint;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;

@Configuration
@ConditionalOnWebApplication(type = ConditionalOnWebApplication.Type.SERVLET)
public class MarketSecurityConfig {
    @Bean
    SecurityFilterChain marketSecurityFilterChain(HttpSecurity http, MarketHeaderAuthenticationFilter headerAuthenticationFilter)
            throws Exception {
        return http
                .csrf(AbstractHttpConfigurer::disable)
                .cors(Customizer.withDefaults())
                .httpBasic(AbstractHttpConfigurer::disable)
                .formLogin(AbstractHttpConfigurer::disable)
                .logout(AbstractHttpConfigurer::disable)
                .addFilterBefore(headerAuthenticationFilter, UsernamePasswordAuthenticationFilter.class)
                .exceptionHandling(exceptions -> exceptions
                        .authenticationEntryPoint(new HttpStatusEntryPoint(HttpStatus.UNAUTHORIZED))
                        .accessDeniedHandler((request, response, denied) -> response.sendError(HttpStatus.FORBIDDEN.value())))
                .authorizeHttpRequests(auth -> auth
                        .requestMatchers("/actuator/**", "/swagger-ui.html", "/swagger-ui/**", "/v3/api-docs/**").permitAll()
                        .requestMatchers(HttpMethod.GET, "/api/data-market/public/**").permitAll()
                        .requestMatchers(HttpMethod.POST, "/api/data-market/accounts/register",
                                "/api/data-market/accounts/admin/register", "/api/data-market/accounts/login").permitAll()
                        .requestMatchers(HttpMethod.POST, "/api/data-market/accounts/logout", "/api/data-market/accounts/refresh").authenticated()
                        .requestMatchers("/api/data-market/integration/**").hasRole("INTEGRATION")
                        .requestMatchers("/api/data-market/admin/**").hasRole("PLATFORM_ADMIN")
                        .requestMatchers("/api/data-market/portal/**").hasRole("MARKET_USER")
                        .requestMatchers(HttpMethod.GET, "/api/data-market/overview").hasRole("PLATFORM_ADMIN")
                        .requestMatchers(HttpMethod.GET, "/api/data-market/accounts/me", "/api/data-market/accounts/me/contexts").authenticated()
                        .requestMatchers(HttpMethod.GET, "/api/data-market/connectors/**", "/api/data-market/organizations/**", "/api/data-market/orders/**", "/api/data-market/billing/**", "/api/data-market/audit/**", "/api/data-market/identity/**").hasRole("PLATFORM_ADMIN")
                        .requestMatchers(HttpMethod.POST, "/api/data-market/orders").hasRole("MARKET_USER")
                        .requestMatchers("/api/data-market/**").hasRole("PLATFORM_ADMIN")
                        .anyRequest().authenticated())
                .build();
    }
}
