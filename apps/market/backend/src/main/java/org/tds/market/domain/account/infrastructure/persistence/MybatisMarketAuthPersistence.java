package org.tds.market.domain.account.infrastructure.persistence;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.util.List;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Repository;
import org.springframework.util.StringUtils;
import org.tds.market.domain.model.MarketModels.AuthSession;
import org.tds.market.domain.model.MarketModels.PlatformAccount;
import org.tds.market.domain.model.MarketModels.SubjectContext;

@Repository
@Profile("mysql")
public class MybatisMarketAuthPersistence implements MarketAuthPersistence {
    private static final ObjectMapper OBJECT_MAPPER = new ObjectMapper();
    private final MarketAccountMapper accountMapper;
    private final MarketSessionMapper sessionMapper;
    private final MarketSubjectContextMapper contextMapper;

    public MybatisMarketAuthPersistence(
            MarketAccountMapper accountMapper,
            MarketSessionMapper sessionMapper,
            MarketSubjectContextMapper contextMapper) {
        this.accountMapper = accountMapper;
        this.sessionMapper = sessionMapper;
        this.contextMapper = contextMapper;
    }

    @Override
    public PlatformAccount accountById(String accountId) {
        var entity = accountMapper.selectById(accountId);
        return entity == null ? null : toAccount(entity);
    }

    @Override
    public AuthSession sessionByToken(String token) {
        if (!StringUtils.hasText(token)) {
            return null;
        }
        var query = new LambdaQueryWrapper<MarketSessionEntity>()
                .eq(MarketSessionEntity::getTokenFingerprint, token)
                .orderByDesc(MarketSessionEntity::getIssuedAt)
                .last("LIMIT 1");
        var entity = sessionMapper.selectOne(query);
        return entity == null ? null : toSession(entity);
    }

    @Override
    public List<SubjectContext> contexts(String accountId) {
        var query = new LambdaQueryWrapper<MarketSubjectContextEntity>()
                .eq(MarketSubjectContextEntity::getAccountId, accountId)
                .eq(MarketSubjectContextEntity::getStatus, "ACTIVE")
                .orderByAsc(MarketSubjectContextEntity::getContextId);
        return contextMapper.selectList(query).stream()
                .map(this::toContext)
                .toList();
    }

    @Override
    public void saveAccount(PlatformAccount account) {
        var entity = toAccountEntity(account);
        var update = new LambdaUpdateWrapper<MarketAccountEntity>()
                .eq(MarketAccountEntity::getAccountId, account.accountId())
                .set(MarketAccountEntity::getPhone, account.phone())
                .set(MarketAccountEntity::getEmail, account.email())
                .set(MarketAccountEntity::getDisplayName, account.displayName())
                .set(MarketAccountEntity::getAccountType, account.accountType())
                .set(MarketAccountEntity::getRealNameStatus, account.realNameStatus())
                .set(MarketAccountEntity::getStatus, account.status());
        if (accountMapper.update(entity, update) == 0) {
            accountMapper.insert(entity);
        }
    }

    @Override
    public void saveSession(AuthSession session) {
        var entity = toSessionEntity(session);
        var update = new LambdaUpdateWrapper<MarketSessionEntity>()
                .eq(MarketSessionEntity::getSessionId, session.sessionId())
                .set(MarketSessionEntity::getStatus, session.status())
                .set(MarketSessionEntity::getIssuedAt, session.issuedAt())
                .set(MarketSessionEntity::getExpiresAt, session.expiresAt());
        if (sessionMapper.update(entity, update) == 0) {
            sessionMapper.insert(entity);
        }
    }

    @Override
    public void saveSubjectContext(String accountId, SubjectContext context) {
        var entity = toContextEntity(accountId, context);
        var update = new LambdaUpdateWrapper<MarketSubjectContextEntity>()
                .eq(MarketSubjectContextEntity::getAccountId, accountId)
                .eq(MarketSubjectContextEntity::getSubjectType, context.subjectType())
                .eq(MarketSubjectContextEntity::getSubjectOrgId, context.subjectOrgId())
                .set(MarketSubjectContextEntity::getDisplayName, context.displayName())
                .set(MarketSubjectContextEntity::getConnectorId, context.connectorId())
                .set(MarketSubjectContextEntity::getRolesJson, jsonArray(context.roles()))
                .set(MarketSubjectContextEntity::getStatus, "ACTIVE");
        if (contextMapper.update(entity, update) == 0) {
            contextMapper.insert(entity);
        }
    }

    private PlatformAccount toAccount(MarketAccountEntity entity) {
        return new PlatformAccount(
                entity.getAccountId(),
                entity.getLoginName(),
                entity.getPhone(),
                entity.getEmail(),
                entity.getDisplayName(),
                entity.getAccountType(),
                entity.getRealNameStatus(),
                entity.getStatus());
    }

    private MarketAccountEntity toAccountEntity(PlatformAccount account) {
        var entity = new MarketAccountEntity();
        entity.setAccountId(account.accountId());
        entity.setLoginName(account.loginName());
        entity.setPhone(account.phone());
        entity.setEmail(account.email());
        entity.setDisplayName(account.displayName());
        entity.setAccountType(account.accountType());
        entity.setRealNameStatus(account.realNameStatus());
        entity.setStatus(account.status());
        return entity;
    }

    private AuthSession toSession(MarketSessionEntity entity) {
        return new AuthSession(
                entity.getSessionId(),
                entity.getAccountId(),
                entity.getTokenFingerprint(),
                entity.getStatus(),
                entity.getIssuedAt(),
                entity.getExpiresAt());
    }

    private MarketSessionEntity toSessionEntity(AuthSession session) {
        var entity = new MarketSessionEntity();
        entity.setSessionId(session.sessionId());
        entity.setAccountId(session.accountId());
        entity.setTokenFingerprint(session.tokenFingerprint());
        entity.setStatus(session.status());
        entity.setIssuedAt(session.issuedAt());
        entity.setExpiresAt(session.expiresAt());
        return entity;
    }

    private SubjectContext toContext(MarketSubjectContextEntity entity) {
        return new SubjectContext(
                entity.getContextId(),
                entity.getSubjectType(),
                entity.getSubjectOrgId(),
                entity.getDisplayName(),
                entity.getConnectorId(),
                roles(entity.getRolesJson()));
    }

    private MarketSubjectContextEntity toContextEntity(String accountId, SubjectContext context) {
        var entity = new MarketSubjectContextEntity();
        entity.setContextId(context.contextId());
        entity.setAccountId(accountId);
        entity.setSubjectType(context.subjectType());
        entity.setSubjectOrgId(context.subjectOrgId());
        entity.setDisplayName(context.displayName());
        entity.setConnectorId(context.connectorId());
        entity.setRolesJson(jsonArray(context.roles()));
        entity.setStatus("ACTIVE");
        return entity;
    }

    private List<String> roles(String rolesJson) {
        if (!StringUtils.hasText(rolesJson)) {
            return List.of();
        }
        try {
            return OBJECT_MAPPER.readValue(rolesJson, new TypeReference<>() {
            });
        } catch (Exception ex) {
            return List.of();
        }
    }

    private String jsonArray(List<String> values) {
        try {
            return OBJECT_MAPPER.writeValueAsString(values == null ? List.of() : values);
        } catch (Exception ex) {
            return "[]";
        }
    }
}
