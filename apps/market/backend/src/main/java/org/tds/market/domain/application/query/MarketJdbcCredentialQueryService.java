package org.tds.market.domain.application.query;

import java.util.Collection;
import java.util.List;
import java.util.stream.Collectors;
import org.springframework.jdbc.core.JdbcTemplate;
import org.tds.market.domain.model.MarketModels.CredentialSnapshot;

public class MarketJdbcCredentialQueryService {
    private final JdbcTemplate jdbcTemplate;

    public MarketJdbcCredentialQueryService(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    public List<CredentialSnapshot> credentials() {
        return jdbcTemplate.query("SELECT * FROM market_credential_snapshot ORDER BY issued_at DESC",
                MarketJdbcRowMappers::credential);
    }

    public List<CredentialSnapshot> credentialsForSubjects(Collection<String> subjectIds) {
        if (subjectIds == null || subjectIds.isEmpty()) {
            return List.of();
        }
        var placeholders = subjectIds.stream().map(ignored -> "?").collect(Collectors.joining(","));
        return jdbcTemplate.query("""
                SELECT * FROM market_credential_snapshot
                WHERE subject_id IN (%s)
                ORDER BY issued_at DESC
                """.formatted(placeholders), MarketJdbcRowMappers::credential, subjectIds.toArray());
    }
}
