package org.tds.market.app.config;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;
import org.springframework.web.filter.OncePerRequestFilter;
import org.tds.market.domain.application.MarketSessionQuery;
import org.tds.market.domain.application.MarketSubjectContextQuery;

@Component
public class MarketHeaderAuthenticationFilter extends OncePerRequestFilter {
    private final String serviceToken;
    private final MarketSessionQuery sessionQuery;
    private final MarketSubjectContextQuery subjectContextQuery;

    public MarketHeaderAuthenticationFilter(
            @Value("${tds.market.security.service-token:market-dev-service-token}") String serviceToken,
            MarketSessionQuery sessionQuery,
            MarketSubjectContextQuery subjectContextQuery) {
        this.serviceToken = serviceToken;
        this.sessionQuery = sessionQuery;
        this.subjectContextQuery = subjectContextQuery;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain filterChain)
            throws ServletException, IOException {
        if (SecurityContextHolder.getContext().getAuthentication() == null) {
            var authentication = resolveAuthentication(request);
            if (authentication != null) {
                SecurityContextHolder.getContext().setAuthentication(authentication);
            }
        }
        filterChain.doFilter(request, response);
    }

    private UsernamePasswordAuthenticationToken resolveAuthentication(HttpServletRequest request) {
        var integrationToken = request.getHeader("X-Market-Service-Token");
        if (StringUtils.hasText(integrationToken) && serviceToken.equals(integrationToken)) {
            return new UsernamePasswordAuthenticationToken(
                    "enterprise-space",
                    "N/A",
                    List.of(new SimpleGrantedAuthority("ROLE_INTEGRATION")));
        }

        var bearerToken = bearerToken(request);
        if (!StringUtils.hasText(bearerToken)) {
            return null;
        }
        var session = sessionQuery.sessionByToken(bearerToken);
        if (session == null || !"ACTIVE".equalsIgnoreCase(session.status())) {
            return null;
        }

        var authorities = new ArrayList<SimpleGrantedAuthority>();
        authorities.add(new SimpleGrantedAuthority("ROLE_MARKET_USER"));
        var contexts = subjectContextQuery.contexts(session.accountId());
        if ("acct-market-admin".equals(session.accountId())
                || contexts.stream().flatMap(item -> item.roles().stream()).anyMatch("PLATFORM_ADMIN"::equals)) {
            authorities.add(new SimpleGrantedAuthority("ROLE_PLATFORM_ADMIN"));
        }
        if (contexts.stream().flatMap(item -> item.roles().stream()).anyMatch("PERSONAL_DATA_CONSUMER"::equals)) {
            authorities.add(new SimpleGrantedAuthority("ROLE_PERSONAL_DATA_CONSUMER"));
        }
        return new UsernamePasswordAuthenticationToken(session.accountId(), "N/A", List.copyOf(authorities));
    }

    private String bearerToken(HttpServletRequest request) {
        var authorization = request.getHeader("Authorization");
        if (!StringUtils.hasText(authorization) || !authorization.startsWith("Bearer ")) {
            return null;
        }
        return authorization.substring("Bearer ".length()).trim();
    }
}
