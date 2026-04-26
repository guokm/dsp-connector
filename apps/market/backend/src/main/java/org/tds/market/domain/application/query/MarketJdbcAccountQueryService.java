package org.tds.market.domain.application.query;

import java.util.List;
import org.springframework.jdbc.core.JdbcTemplate;
import org.tds.market.domain.model.MarketModels.AuthSession;
import org.tds.market.domain.model.MarketModels.PlatformAccount;
import org.tds.market.domain.model.MarketModels.SubjectContext;

public class MarketJdbcAccountQueryService {
    private final JdbcTemplate jdbcTemplate;

    public MarketJdbcAccountQueryService(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    public PlatformAccount accountById(String accountId) {
        var items = jdbcTemplate.query("""
                SELECT account_id, login_name, phone, email, display_name, account_type, real_name_status, status
                FROM market_account
                WHERE account_id = ?
                """, MarketJdbcRowMappers::account, accountId);
        return items.isEmpty() ? null : items.getFirst();
    }

    public AuthSession sessionByToken(String token) {
        var sessions = jdbcTemplate.query("""
                SELECT session_id, account_id, token_fingerprint, status, issued_at, expires_at
                FROM market_session
                WHERE token_fingerprint = ?
                ORDER BY issued_at DESC
                """, MarketJdbcRowMappers::session, token);
        return sessions.isEmpty() ? null : sessions.getFirst();
    }

    public List<SubjectContext> contexts(String accountId) {
        return jdbcTemplate.query("""
                SELECT context_id, subject_type, subject_org_id, display_name, connector_id, roles_json
                FROM market_subject_context
                WHERE account_id = ? AND status = 'ACTIVE'
                ORDER BY context_id
                """, MarketJdbcRowMappers::subjectContext, accountId);
    }
}
