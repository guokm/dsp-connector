package org.tds.market.domain.application;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.tds.market.domain.account.infrastructure.persistence.MarketAuthPersistence;
import org.tds.market.domain.model.MarketModels.AuthSession;
import org.tds.market.domain.model.MarketModels.PlatformAccount;
import org.tds.market.domain.model.MarketModels.RegisterAccountRequest;
import org.tds.market.domain.model.MarketModels.SubjectContext;

class MarketRepositoryMybatisAuthPersistenceTest {

    @Test
    void authReadsAndWritesPreferMybatisPersistenceWhenAvailable() {
        var persistence = new RecordingAuthPersistence();
        persistence.accounts.put("acct-db", new PlatformAccount(
                "acct-db",
                "db-user",
                "",
                "db-user@example.com",
                "DB 用户",
                "PERSONAL",
                "VERIFIED",
                "ACTIVE"));
        persistence.sessions.put("db-token", new AuthSession(
                "session-db",
                "acct-db",
                "db-token",
                "ACTIVE",
                LocalDateTime.now().minusMinutes(1),
                LocalDateTime.now().plusDays(1)));
        persistence.contexts.put("acct-db", new ArrayList<>(List.of(new SubjectContext(
                "ctx-db",
                "PERSONAL",
                "personal-db",
                "DB 用户个人",
                "connector-market-hosted",
                List.of("PERSONAL_DATA_CONSUMER")))));

        var repository = new MarketRepository();
        repository.setAuthPersistence(persistence);

        assertEquals("DB 用户", repository.accountById("acct-db").displayName());
        assertEquals("session-db", repository.sessionByToken("db-token").sessionId());
        assertEquals("personal-db", repository.contexts("acct-db").getFirst().subjectOrgId());
        assertEquals("mysql-mybatis-plus-auth-source-of-truth", repository.functionalChecks().persistenceMode());

        repository.registerAccount(new RegisterAccountRequest(
                "mybatis-new",
                "13900000000",
                "mybatis-new@example.com",
                "MyBatis 新用户",
                "PERSONAL"));

        assertTrue(persistence.accounts.containsKey("acct-mybatis-new"));
        assertTrue(persistence.contexts.containsKey("acct-mybatis-new"));
    }

    private static final class RecordingAuthPersistence implements MarketAuthPersistence {
        private final Map<String, PlatformAccount> accounts = new LinkedHashMap<>();
        private final Map<String, AuthSession> sessions = new LinkedHashMap<>();
        private final Map<String, List<SubjectContext>> contexts = new LinkedHashMap<>();

        @Override
        public PlatformAccount accountById(String accountId) {
            return accounts.get(accountId);
        }

        @Override
        public AuthSession sessionByToken(String token) {
            return sessions.get(token);
        }

        @Override
        public List<SubjectContext> contexts(String accountId) {
            return contexts.getOrDefault(accountId, List.of());
        }

        @Override
        public void saveAccount(PlatformAccount account) {
            accounts.put(account.accountId(), account);
        }

        @Override
        public void saveSession(AuthSession session) {
            sessions.put(session.tokenFingerprint(), session);
        }

        @Override
        public void saveSubjectContext(String accountId, SubjectContext context) {
            contexts.computeIfAbsent(accountId, ignored -> new ArrayList<>()).add(context);
        }

        @Override
        public void saveMembership(String accountId, String orgId, String memberType, String source,
                String status, String sourceEventId, LocalDateTime joinedAt) {
        }
    }
}
