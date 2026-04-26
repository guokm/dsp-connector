package org.tds.market.domain.identity.infrastructure.persistence;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import java.util.Collection;
import java.util.List;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Repository;
import org.tds.market.domain.identity.infrastructure.persistence.entity.MarketCredentialSnapshotEntity;
import org.tds.market.domain.identity.infrastructure.persistence.mapper.MarketCredentialSnapshotMapper;
import org.tds.market.domain.model.MarketModels.CredentialSnapshot;

@Repository
@Profile("mysql")
public class MybatisMarketCredentialPersistence implements MarketCredentialPersistence {
    private final MarketCredentialSnapshotMapper credentialMapper;

    public MybatisMarketCredentialPersistence(MarketCredentialSnapshotMapper credentialMapper) {
        this.credentialMapper = credentialMapper;
    }

    @Override
    public List<CredentialSnapshot> credentials() {
        return credentialMapper.selectList(new QueryWrapper<MarketCredentialSnapshotEntity>().orderByDesc("issued_at"))
                .stream()
                .map(this::toCredential)
                .toList();
    }

    @Override
    public List<CredentialSnapshot> credentialsForSubjects(Collection<String> subjectIds) {
        if (subjectIds == null || subjectIds.isEmpty()) {
            return List.of();
        }
        return credentialMapper.selectList(new QueryWrapper<MarketCredentialSnapshotEntity>()
                        .in("subject_id", subjectIds)
                        .orderByDesc("issued_at"))
                .stream()
                .map(this::toCredential)
                .toList();
    }

    @Override
    public void saveCredential(CredentialSnapshot credential) {
        var entity = toEntity(credential);
        if (credentialMapper.updateById(entity) == 0) {
            credentialMapper.insert(entity);
        }
    }

    private CredentialSnapshot toCredential(MarketCredentialSnapshotEntity entity) {
        return new CredentialSnapshot(
                entity.subjectType,
                entity.subjectId,
                entity.did,
                entity.credentialId,
                entity.credentialType,
                entity.issuerDid,
                entity.credentialStatus,
                entity.verifyStatus,
                entity.issuedAt,
                entity.expiresAt);
    }

    private MarketCredentialSnapshotEntity toEntity(CredentialSnapshot credential) {
        var entity = new MarketCredentialSnapshotEntity();
        entity.credentialId = credential.credentialId();
        entity.subjectType = credential.subjectType();
        entity.subjectId = credential.subjectId();
        entity.did = credential.did();
        entity.credentialType = credential.credentialType();
        entity.issuerDid = credential.issuerDid();
        entity.credentialStatus = credential.credentialStatus();
        entity.verifyStatus = credential.verifyStatus();
        entity.issuedAt = credential.issuedAt();
        entity.expiresAt = credential.expiresAt();
        return entity;
    }
}
