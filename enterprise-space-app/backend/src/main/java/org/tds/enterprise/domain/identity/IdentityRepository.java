package org.tds.enterprise.domain.identity;

import org.springframework.dao.EmptyResultDataAccessException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;
import org.tds.enterprise.domain.contract.IdentityProviderSaveRequest;
import org.tds.enterprise.domain.contract.IdentityProviderSummary;

import java.sql.Timestamp;
import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.List;

@Repository
public class IdentityRepository {

    private final JdbcTemplate jdbcTemplate;

    public IdentityRepository(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    public List<IdentityProviderSummary> listProviders() {
        return jdbcTemplate.query(
                "select provider_code, provider_name, protocol_type, tenant_code, issuer_uri, client_id, authorize_path, user_mapping_rule, status " +
                        "from identity_provider_config order by provider_code",
                (rs, rowNum) -> new IdentityProviderSummary(
                        rs.getString("provider_code"),
                        rs.getString("provider_name"),
                        rs.getString("protocol_type"),
                        rs.getString("tenant_code"),
                        rs.getString("issuer_uri"),
                        rs.getString("client_id"),
                        rs.getString("authorize_path"),
                        rs.getString("user_mapping_rule"),
                        rs.getString("status")
                )
        );
    }

    public IdentityProviderSummary findProvider(String providerCode) {
        try {
            return jdbcTemplate.queryForObject(
                    "select provider_code, provider_name, protocol_type, tenant_code, issuer_uri, client_id, authorize_path, user_mapping_rule, status " +
                            "from identity_provider_config where provider_code = ?",
                    (rs, rowNum) -> new IdentityProviderSummary(
                            rs.getString("provider_code"),
                            rs.getString("provider_name"),
                            rs.getString("protocol_type"),
                            rs.getString("tenant_code"),
                            rs.getString("issuer_uri"),
                            rs.getString("client_id"),
                            rs.getString("authorize_path"),
                            rs.getString("user_mapping_rule"),
                            rs.getString("status")
                    ),
                    providerCode
            );
        } catch (EmptyResultDataAccessException exception) {
            return null;
        }
    }

    public IdentityProviderSummary findDefaultProviderForTenant(String tenantCode) {
        try {
            return jdbcTemplate.queryForObject(
                    "select provider_code, provider_name, protocol_type, tenant_code, issuer_uri, client_id, authorize_path, user_mapping_rule, status " +
                            "from identity_provider_config where tenant_code = ? and status = 'ACTIVE' order by provider_code fetch first 1 row only",
                    (rs, rowNum) -> new IdentityProviderSummary(
                            rs.getString("provider_code"),
                            rs.getString("provider_name"),
                            rs.getString("protocol_type"),
                            rs.getString("tenant_code"),
                            rs.getString("issuer_uri"),
                            rs.getString("client_id"),
                            rs.getString("authorize_path"),
                            rs.getString("user_mapping_rule"),
                            rs.getString("status")
                    ),
                    tenantCode
            );
        } catch (EmptyResultDataAccessException exception) {
            return null;
        }
    }

    public void saveProvider(IdentityProviderSaveRequest request) {
        var now = Timestamp.valueOf(LocalDateTime.now());
        jdbcTemplate.update(
                "merge into identity_provider_config key(provider_code) values (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)",
                request.providerCode(),
                request.providerName(),
                request.protocolType(),
                request.tenantCode(),
                request.issuerUri(),
                request.clientId(),
                request.authorizePath(),
                request.userMappingRule(),
                request.status() == null || request.status().isBlank() ? "ACTIVE" : request.status(),
                now,
                now
        );
    }

    public UserAccountRecord findUserByUsername(String username) {
        try {
            return jdbcTemplate.queryForObject(
                    "select user_code, username, display_name, password, identity_type, default_provider_code, email, status " +
                            "from user_account where username = ?",
                    (rs, rowNum) -> new UserAccountRecord(
                            rs.getString("user_code"),
                            rs.getString("username"),
                            rs.getString("display_name"),
                            rs.getString("password"),
                            rs.getString("identity_type"),
                            rs.getString("default_provider_code"),
                            rs.getString("email"),
                            rs.getString("status")
                    ),
                    username
            );
        } catch (EmptyResultDataAccessException exception) {
            return null;
        }
    }

    public boolean hasMembership(String userCode, String tenantCode) {
        Integer count = jdbcTemplate.queryForObject(
                "select count(*) from user_tenant_membership where user_code = ? and tenant_code = ? and status = 'ACTIVE'",
                Integer.class,
                userCode,
                tenantCode
        );
        return count != null && count > 0;
    }

    public List<String> listRoles(String userCode, String tenantCode) {
        return jdbcTemplate.queryForList(
                "select role_code from user_tenant_membership where user_code = ? and tenant_code = ? and status = 'ACTIVE' order by role_code",
                String.class,
                userCode,
                tenantCode
        );
    }

    public boolean tenantExists(String tenantCode) {
        Integer count = jdbcTemplate.queryForObject(
                "select count(*) from tenant_info where tenant_code = ?",
                Integer.class,
                tenantCode
        );
        return count != null && count > 0;
    }

    public String findTenantName(String tenantCode) {
        try {
            return jdbcTemplate.queryForObject(
                    "select tenant_name from tenant_info where tenant_code = ?",
                    String.class,
                    tenantCode
            );
        } catch (EmptyResultDataAccessException exception) {
            return tenantCode;
        }
    }

    public void saveSession(String token, UserAccountRecord user, String tenantCode, String providerCode, List<String> roles, LocalDateTime expiresAt) {
        var now = Timestamp.valueOf(LocalDateTime.now());
        jdbcTemplate.update(
                "merge into portal_login_session key(session_token) values (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)",
                token,
                user.userCode(),
                user.username(),
                tenantCode,
                providerCode,
                user.identityType(),
                user.displayName(),
                String.join(",", roles),
                Timestamp.valueOf(expiresAt),
                now,
                now
        );
    }

    public SessionRecord findSession(String token) {
        try {
            return jdbcTemplate.queryForObject(
                    "select session_token, user_code, username, tenant_code, provider_code, identity_type, display_name, roles_csv, expires_at " +
                            "from portal_login_session where session_token = ?",
                    (rs, rowNum) -> new SessionRecord(
                            rs.getString("session_token"),
                            rs.getString("user_code"),
                            rs.getString("username"),
                            rs.getString("tenant_code"),
                            rs.getString("provider_code"),
                            rs.getString("identity_type"),
                            rs.getString("display_name"),
                            rs.getString("roles_csv"),
                            rs.getTimestamp("expires_at").toLocalDateTime()
                    ),
                    token
            );
        } catch (EmptyResultDataAccessException exception) {
            return null;
        }
    }

    public int countActiveSessions() {
        Integer count = jdbcTemplate.queryForObject(
                "select count(*) from portal_login_session where expires_at >= ?",
                Integer.class,
                Timestamp.valueOf(LocalDateTime.now())
        );
        return count == null ? 0 : count;
    }

    record UserAccountRecord(
            String userCode,
            String username,
            String displayName,
            String password,
            String identityType,
            String defaultProviderCode,
            String email,
            String status
    ) {
    }

    record SessionRecord(
            String sessionToken,
            String userCode,
            String username,
            String tenantCode,
            String providerCode,
            String identityType,
            String displayName,
            String rolesCsv,
            LocalDateTime expiresAt
    ) {
        List<String> roles() {
            if (rolesCsv == null || rolesCsv.isBlank()) {
                return List.of();
            }
            return Arrays.stream(rolesCsv.split(","))
                    .map(String::trim)
                    .filter(item -> !item.isBlank())
                    .toList();
        }
    }
}
