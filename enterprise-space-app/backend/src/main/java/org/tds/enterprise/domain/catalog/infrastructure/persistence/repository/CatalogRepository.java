package org.tds.enterprise.domain.catalog.infrastructure.persistence.repository;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.Collectors;
import org.springframework.stereotype.Repository;
import org.springframework.util.StringUtils;
import org.tds.enterprise.domain.catalog.contract.dto.CatalogAssetSyncDTO;
import org.tds.enterprise.domain.catalog.contract.vo.CatalogDetailVO;
import org.tds.enterprise.domain.catalog.contract.dto.CatalogQueryDTO;
import org.tds.enterprise.domain.catalog.contract.vo.CatalogAssetVO;
import org.tds.enterprise.domain.catalog.contract.vo.CatalogFieldVO;
import org.tds.enterprise.domain.catalog.contract.vo.CatalogPolicyViewVO;
import org.tds.enterprise.domain.catalog.infrastructure.persistence.entity.CatalogAssetEntity;
import org.tds.enterprise.domain.catalog.infrastructure.persistence.entity.CatalogFieldEntity;
import org.tds.enterprise.domain.catalog.infrastructure.persistence.entity.CatalogPolicyEntity;
import org.tds.enterprise.domain.catalog.infrastructure.persistence.mapper.CatalogAssetMapper;
import org.tds.enterprise.domain.catalog.infrastructure.persistence.mapper.CatalogFieldMapper;
import org.tds.enterprise.domain.catalog.infrastructure.persistence.mapper.CatalogPolicyMapper;
import org.tds.enterprise.foundation.api.PageResult;

/**
 * 目录仓储。
 */
@Repository
public class CatalogRepository {
    private static final DateTimeFormatter DISPLAY_TIME_FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");

    private final CatalogAssetMapper catalogAssetMapper;
    private final CatalogFieldMapper catalogFieldMapper;
    private final CatalogPolicyMapper catalogPolicyMapper;

    public CatalogRepository(
            CatalogAssetMapper catalogAssetMapper,
            CatalogFieldMapper catalogFieldMapper,
            CatalogPolicyMapper catalogPolicyMapper) {
        this.catalogAssetMapper = catalogAssetMapper;
        this.catalogFieldMapper = catalogFieldMapper;
        this.catalogPolicyMapper = catalogPolicyMapper;
    }

    public PageResult<CatalogAssetVO> page(CatalogQueryDTO queryDTO, int pageNo, int pageSize) {
        var page = new Page<CatalogAssetEntity>(pageNo, pageSize);
        var wrapper = Wrappers.<CatalogAssetEntity>lambdaQuery();
        if (StringUtils.hasText(queryDTO.keyword())) {
            wrapper.and(query -> query.like(CatalogAssetEntity::getAssetName, queryDTO.keyword())
                    .or()
                    .like(CatalogAssetEntity::getDescription, queryDTO.keyword()));
        }
        if (StringUtils.hasText(queryDTO.themeDomain())) {
            wrapper.eq(CatalogAssetEntity::getThemeDomain, queryDTO.themeDomain());
        }
        if (StringUtils.hasText(queryDTO.status())) {
            wrapper.eq(CatalogAssetEntity::getStatus, queryDTO.status());
        }
        wrapper.orderByDesc(CatalogAssetEntity::getUpdatedAt).orderByDesc(CatalogAssetEntity::getHeat);
        var result = catalogAssetMapper.selectPage(page, wrapper);
        return PageResult.of(result.getRecords().stream().map(this::toCatalogAsset).toList(), result.getTotal(), pageNo, pageSize);
    }

    public List<CatalogAssetEntity> listTopHotAssets(int limit) {
        return catalogAssetMapper.selectList(Wrappers.<CatalogAssetEntity>lambdaQuery()
                .orderByDesc(CatalogAssetEntity::getHeat)
                .orderByDesc(CatalogAssetEntity::getUpdatedAt)
                .last("limit " + limit));
    }

    public Map<String, Long> countByThemeDomain() {
        return catalogAssetMapper.selectList(Wrappers.<CatalogAssetEntity>lambdaQuery()
                        .orderByDesc(CatalogAssetEntity::getHeat))
                .stream()
                .collect(Collectors.groupingBy(CatalogAssetEntity::getThemeDomain, Collectors.counting()));
    }

    public Optional<LocalDateTime> findLatestSyncTime() {
        var entity = catalogAssetMapper.selectOne(Wrappers.<CatalogAssetEntity>lambdaQuery()
                .orderByDesc(CatalogAssetEntity::getUpdatedAt)
                .last("limit 1"));
        return Optional.ofNullable(entity).map(CatalogAssetEntity::getUpdatedAt);
    }

    public Optional<CatalogAssetEntity> findByAssetName(String assetName) {
        return Optional.ofNullable(catalogAssetMapper.selectOne(Wrappers.<CatalogAssetEntity>lambdaQuery()
                .eq(CatalogAssetEntity::getAssetName, assetName)
                .last("limit 1")));
    }

    /**
     * 将可信数据空间返回的目录资产写入本地缓存。
     * 同步采用“资产 upsert、字段/策略替换”的方式，保证页面读取的是最新一次底座视图。
     */
    public int upsertSyncedAssets(List<CatalogAssetSyncDTO> assets) {
        if (assets == null || assets.isEmpty()) {
            return 0;
        }
        var now = LocalDateTime.now();
        for (var command : assets) {
            if (command == null || !StringUtils.hasText(command.assetId())) {
                continue;
            }
            var entity = catalogAssetMapper.selectOne(Wrappers.<CatalogAssetEntity>lambdaQuery()
                    .eq(CatalogAssetEntity::getAssetId, command.assetId())
                    .last("limit 1"));
            if (entity == null) {
                entity = new CatalogAssetEntity();
                entity.setAssetId(command.assetId());
                entity.setHeat(0);
            }
            entity.setAssetName(defaultValue(command.assetName(), command.assetId()));
            entity.setThemeDomain(defaultValue(command.themeDomain(), "可信数据空间"));
            entity.setProviderName(defaultValue(command.providerName(), "可信数据空间 Provider"));
            entity.setSensitivityLevel(defaultValue(command.sensitivityLevel(), "外部目录"));
            entity.setStatus(defaultValue(command.status(), "AVAILABLE"));
            entity.setDescription(defaultValue(command.description(), "来自可信数据空间目录同步。"));
            entity.setUpdatedAt(now);
            if (entity.getId() == null) {
                catalogAssetMapper.insert(entity);
            } else {
                catalogAssetMapper.updateById(entity);
            }
            replaceFields(command, now);
            replacePolicies(command, now);
        }
        return assets.size();
    }

    public CatalogDetailVO findDetail(String assetId) {
        var asset = catalogAssetMapper.selectOne(Wrappers.<CatalogAssetEntity>lambdaQuery()
                .eq(CatalogAssetEntity::getAssetId, assetId)
                .last("limit 1"));
        if (asset == null) {
            return null;
        }
        var fields = catalogFieldMapper.selectList(Wrappers.<CatalogFieldEntity>lambdaQuery()
                        .eq(CatalogFieldEntity::getAssetId, assetId)
                        .orderByAsc(CatalogFieldEntity::getSortOrder)
                        .orderByAsc(CatalogFieldEntity::getFieldName))
                .stream()
                .map(this::toCatalogField)
                .toList();
        return new CatalogDetailVO(
                asset.getAssetId(),
                asset.getAssetName(),
                asset.getThemeDomain(),
                asset.getProviderName(),
                asset.getSensitivityLevel(),
                asset.getStatus(),
                asset.getDescription(),
                formatDateTime(asset.getUpdatedAt()),
                fields,
                buildPolicyViews(asset));
    }

    private CatalogAssetVO toCatalogAsset(CatalogAssetEntity entity) {
        return new CatalogAssetVO(
                entity.getAssetId(),
                entity.getAssetName(),
                entity.getThemeDomain(),
                entity.getProviderName(),
                entity.getSensitivityLevel(),
                entity.getStatus(),
                entity.getDescription(),
                formatDateTime(entity.getUpdatedAt()));
    }

    private CatalogFieldVO toCatalogField(CatalogFieldEntity entity) {
        return new CatalogFieldVO(
                entity.getFieldId(),
                entity.getFieldName(),
                entity.getFieldType(),
                entity.getClassificationLevel(),
                Boolean.TRUE.equals(entity.getNullableFlag()),
                entity.getDescription());
    }

    private List<CatalogPolicyViewVO> buildPolicyViews(CatalogAssetEntity entity) {
        var cachedPolicies = catalogPolicyMapper.selectList(Wrappers.<CatalogPolicyEntity>lambdaQuery()
                        .eq(CatalogPolicyEntity::getAssetId, entity.getAssetId())
                        .orderByAsc(CatalogPolicyEntity::getId))
                .stream()
                .map(policy -> new CatalogPolicyViewVO(
                        policy.getPolicyName(),
                        policy.getPolicyValue(),
                        policy.getPolicyDescription()))
                .toList();
        if (!cachedPolicies.isEmpty()) {
            return cachedPolicies;
        }
        return List.of(
                new CatalogPolicyViewVO("可申请状态", entity.getStatus(), "目录当前对员工的业务可申请状态。"),
                new CatalogPolicyViewVO("字段最高分级", entity.getSensitivityLevel(), "按字段分级汇总得到的资产主敏感级别。"),
                new CatalogPolicyViewVO(
                        "默认用途约束",
                        "企业内部授权场景",
                        "未同步到底座 ODRL 策略时，使用业务默认策略摘要。"));
    }

    private void replaceFields(CatalogAssetSyncDTO command, LocalDateTime now) {
        catalogFieldMapper.delete(Wrappers.<CatalogFieldEntity>lambdaQuery()
                .eq(CatalogFieldEntity::getAssetId, command.assetId()));
        if (command.fields() == null || command.fields().isEmpty()) {
            return;
        }
        for (var field : command.fields()) {
            var entity = new CatalogFieldEntity();
            entity.setFieldId("field-" + shortId(command.assetId()));
            entity.setAssetId(command.assetId());
            entity.setFieldName(defaultValue(field.fieldName(), "资产元数据"));
            entity.setFieldType(defaultValue(field.fieldType(), "STRING"));
            entity.setClassificationLevel(defaultValue(field.classificationLevel(), "L1"));
            entity.setNullableFlag(field.nullableFlag() == null || field.nullableFlag());
            entity.setDescription(defaultValue(field.description(), "可信数据空间目录元数据字段。"));
            entity.setSortOrder(field.sortOrder() == null ? 0 : field.sortOrder());
            catalogFieldMapper.insert(entity);
        }
    }

    private void replacePolicies(CatalogAssetSyncDTO command, LocalDateTime now) {
        catalogPolicyMapper.delete(Wrappers.<CatalogPolicyEntity>lambdaQuery()
                .eq(CatalogPolicyEntity::getAssetId, command.assetId()));
        if (command.policies() == null || command.policies().isEmpty()) {
            return;
        }
        for (var policy : command.policies()) {
            var entity = new CatalogPolicyEntity();
            entity.setPolicyId("policy-cache-" + shortId(command.assetId()));
            entity.setAssetId(command.assetId());
            entity.setPolicyName(defaultValue(policy.policyName(), "ODRL 策略"));
            entity.setPolicyValue(defaultValue(policy.policyValue(), "-"));
            entity.setPolicyDescription(defaultValue(policy.policyDescription(), "可信数据空间返回的策略摘要。"));
            entity.setPolicyRaw(policy.policyRaw());
            entity.setUpdatedAt(now);
            catalogPolicyMapper.insert(entity);
        }
    }

    private String defaultValue(String value, String defaultValue) {
        return StringUtils.hasText(value) ? value : defaultValue;
    }

    private String shortId(String seed) {
        var random = UUID.randomUUID().toString().substring(0, 8);
        if (!StringUtils.hasText(seed)) {
            return random;
        }
        var normalized = seed.toLowerCase().replaceAll("[^a-z0-9]+", "-");
        if (normalized.length() > 32) {
            normalized = normalized.substring(0, 32);
        }
        return normalized + "-" + random;
    }

    private String formatDateTime(LocalDateTime value) {
        return value == null ? "-" : value.format(DISPLAY_TIME_FORMATTER);
    }
}
