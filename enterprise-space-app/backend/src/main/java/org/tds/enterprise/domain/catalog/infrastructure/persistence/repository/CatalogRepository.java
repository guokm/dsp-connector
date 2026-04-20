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
import org.tds.enterprise.domain.catalog.contract.dto.CatalogTemplateSaveDTO;
import org.tds.enterprise.domain.catalog.contract.vo.CatalogDetailVO;
import org.tds.enterprise.domain.catalog.contract.dto.CatalogQueryDTO;
import org.tds.enterprise.domain.catalog.contract.vo.CatalogAssetVO;
import org.tds.enterprise.domain.catalog.contract.vo.CatalogFieldVO;
import org.tds.enterprise.domain.catalog.contract.vo.CatalogGovernanceRecordVO;
import org.tds.enterprise.domain.catalog.contract.vo.CatalogPolicyViewVO;
import org.tds.enterprise.domain.catalog.contract.vo.CatalogTemplateVO;
import org.tds.enterprise.domain.catalog.infrastructure.persistence.entity.CatalogAssetEntity;
import org.tds.enterprise.domain.catalog.infrastructure.persistence.entity.CatalogFieldEntity;
import org.tds.enterprise.domain.catalog.infrastructure.persistence.entity.CatalogGovernanceRecordEntity;
import org.tds.enterprise.domain.catalog.infrastructure.persistence.entity.CatalogPolicyEntity;
import org.tds.enterprise.domain.catalog.infrastructure.persistence.entity.CatalogTemplateEntity;
import org.tds.enterprise.domain.catalog.infrastructure.persistence.mapper.CatalogAssetMapper;
import org.tds.enterprise.domain.catalog.infrastructure.persistence.mapper.CatalogFieldMapper;
import org.tds.enterprise.domain.catalog.infrastructure.persistence.mapper.CatalogGovernanceRecordMapper;
import org.tds.enterprise.domain.catalog.infrastructure.persistence.mapper.CatalogPolicyMapper;
import org.tds.enterprise.domain.catalog.infrastructure.persistence.mapper.CatalogTemplateMapper;
import org.tds.enterprise.foundation.api.PageResult;
import org.tds.enterprise.foundation.contract.dto.PageQueryDTO;
import org.tds.enterprise.foundation.exception.BusinessException;
import org.tds.enterprise.foundation.tenant.TenantContext;

/**
 * 目录仓储。
 */
@Repository
public class CatalogRepository {
    private static final DateTimeFormatter DISPLAY_TIME_FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");

    private final CatalogAssetMapper catalogAssetMapper;
    private final CatalogFieldMapper catalogFieldMapper;
    private final CatalogPolicyMapper catalogPolicyMapper;
    private final CatalogGovernanceRecordMapper catalogGovernanceRecordMapper;
    private final CatalogTemplateMapper catalogTemplateMapper;

    public CatalogRepository(
            CatalogAssetMapper catalogAssetMapper,
            CatalogFieldMapper catalogFieldMapper,
            CatalogPolicyMapper catalogPolicyMapper,
            CatalogGovernanceRecordMapper catalogGovernanceRecordMapper,
            CatalogTemplateMapper catalogTemplateMapper) {
        this.catalogAssetMapper = catalogAssetMapper;
        this.catalogFieldMapper = catalogFieldMapper;
        this.catalogPolicyMapper = catalogPolicyMapper;
        this.catalogGovernanceRecordMapper = catalogGovernanceRecordMapper;
        this.catalogTemplateMapper = catalogTemplateMapper;
    }

    public PageResult<CatalogAssetVO> page(CatalogQueryDTO queryDTO, int pageNo, int pageSize, TenantContext context) {
        var page = new Page<CatalogAssetEntity>(pageNo, pageSize);
        var wrapper = Wrappers.<CatalogAssetEntity>lambdaQuery();
        var query = queryDTO == null ? new CatalogQueryDTO(null, null, null, null, null, null, null, null, null, null) : queryDTO;
        if (StringUtils.hasText(query.keyword())) {
            wrapper.and(condition -> condition.like(CatalogAssetEntity::getAssetName, query.keyword())
                    .or()
                    .like(CatalogAssetEntity::getDescription, query.keyword())
                    .or()
                    .like(CatalogAssetEntity::getProviderName, query.keyword())
                    .or()
                    .like(CatalogAssetEntity::getOwnerDepartment, query.keyword()));
        }
        if (StringUtils.hasText(query.themeDomain())) {
            wrapper.eq(CatalogAssetEntity::getThemeDomain, query.themeDomain());
        }
        if (StringUtils.hasText(query.ownerDepartment())) {
            wrapper.eq(CatalogAssetEntity::getOwnerDepartment, query.ownerDepartment());
        }
        if (StringUtils.hasText(query.sensitivityLevel())) {
            wrapper.eq(CatalogAssetEntity::getSensitivityLevel, query.sensitivityLevel());
        }
        if (StringUtils.hasText(query.status())) {
            wrapper.eq(CatalogAssetEntity::getStatus, query.status());
        }
        if (StringUtils.hasText(query.applyStatus())) {
            wrapper.eq(CatalogAssetEntity::getApplyStatus, query.applyStatus());
        }
        if (StringUtils.hasText(query.governanceStatus())) {
            wrapper.eq(CatalogAssetEntity::getGovernanceStatus, query.governanceStatus());
        }
        applyViewScope(wrapper, query.viewScope(), context);
        if (!StringUtils.hasText(query.governanceStatus()) && !StringUtils.hasText(query.viewScope())) {
            wrapper.ne(CatalogAssetEntity::getGovernanceStatus, "OFFLINE");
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
            entity.setOwnerDepartment(defaultValue(entity.getOwnerDepartment(), entity.getProviderName()));
            entity.setSensitivityLevel(defaultValue(command.sensitivityLevel(), "外部目录"));
            entity.setStatus(defaultValue(command.status(), "AVAILABLE"));
            entity.setApplyStatus(defaultApplyStatus(entity.getStatus()));
            entity.setGovernanceStatus(defaultValue(entity.getGovernanceStatus(), "ACTIVE"));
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
                defaultValue(asset.getOwnerDepartment(), asset.getProviderName()),
                asset.getSensitivityLevel(),
                asset.getStatus(),
                defaultValue(asset.getApplyStatus(), defaultApplyStatus(asset.getStatus())),
                defaultValue(asset.getGovernanceStatus(), "ACTIVE"),
                defaultValue(asset.getGovernanceMessage(), "-"),
                defaultValue(asset.getLastGovernedBy(), "-"),
                formatDateTime(asset.getLastGovernedAt()),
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
                defaultValue(entity.getOwnerDepartment(), entity.getProviderName()),
                entity.getSensitivityLevel(),
                entity.getStatus(),
                defaultValue(entity.getApplyStatus(), defaultApplyStatus(entity.getStatus())),
                defaultValue(entity.getGovernanceStatus(), "ACTIVE"),
                defaultValue(entity.getGovernanceMessage(), "-"),
                defaultValue(entity.getMaskingStrategy(), "NONE"),
                Boolean.TRUE.equals(entity.getWatermarkEnabled()),
                defaultValue(entity.getLineageSummary(), "-"),
                defaultValue(entity.getQualityRuleSummary(), "-"),
                defaultValue(entity.getQualityStatus(), "UNCHECKED"),
                entity.getQualityScore(),
                formatDateTime(entity.getQualityCheckedAt()),
                entity.getDescription(),
                formatDateTime(entity.getUpdatedAt()));
    }

    public CatalogAssetVO updateGovernanceStatus(
            String assetId,
            String operation,
            String governanceStatus,
            String applyStatus,
            String reason,
            String operator) {
        var asset = catalogAssetMapper.selectOne(Wrappers.<CatalogAssetEntity>lambdaQuery()
                .eq(CatalogAssetEntity::getAssetId, assetId)
                .last("limit 1"));
        if (asset == null) {
            throw new BusinessException("未找到待治理的目录资产");
        }
        var fromStatus = defaultValue(asset.getGovernanceStatus(), "ACTIVE");
        var now = LocalDateTime.now();
        asset.setGovernanceStatus(governanceStatus);
        asset.setApplyStatus(applyStatus);
        asset.setStatus(displayStatus(governanceStatus, applyStatus, asset.getStatus()));
        asset.setGovernanceMessage(defaultValue(reason, operation));
        asset.setLastGovernedBy(operator);
        asset.setLastGovernedAt(now);
        asset.setUpdatedAt(now);
        catalogAssetMapper.updateById(asset);

        var record = new CatalogGovernanceRecordEntity();
        record.setRecordId("gov-" + UUID.randomUUID().toString().substring(0, 8));
        record.setAssetId(asset.getAssetId());
        record.setAssetName(asset.getAssetName());
        record.setOperation(operation);
        record.setFromStatus(fromStatus);
        record.setToStatus(governanceStatus);
        record.setReason(defaultValue(reason, "-"));
        record.setOperator(operator);
        record.setOperatedAt(now);
        catalogGovernanceRecordMapper.insert(record);
        return toCatalogAsset(asset);
    }

    private void saveGovernanceRecord(
            CatalogAssetEntity asset,
            String operation,
            String fromStatus,
            String toStatus,
            String reason,
            String operator) {
        var record = new CatalogGovernanceRecordEntity();
        record.setRecordId("gov-" + UUID.randomUUID().toString().substring(0, 8));
        record.setAssetId(asset.getAssetId());
        record.setAssetName(asset.getAssetName());
        record.setOperation(operation);
        record.setFromStatus(fromStatus);
        record.setToStatus(toStatus);
        record.setReason(defaultValue(reason, "-"));
        record.setOperator(operator);
        record.setOperatedAt(LocalDateTime.now());
        catalogGovernanceRecordMapper.insert(record);
    }

    public CatalogAssetVO updateExecutionGovernance(
            String assetId,
            String maskingStrategy,
            Boolean watermarkEnabled,
            String lineageSummary,
            String qualityRuleSummary,
            String reason,
            String operator) {
        var asset = catalogAssetMapper.selectOne(Wrappers.<CatalogAssetEntity>lambdaQuery()
                .eq(CatalogAssetEntity::getAssetId, assetId)
                .last("limit 1"));
        if (asset == null) {
            throw new BusinessException("未找到待治理的目录资产");
        }
        var now = LocalDateTime.now();
        asset.setMaskingStrategy(defaultValue(maskingStrategy, defaultValue(asset.getMaskingStrategy(), "NONE")));
        asset.setWatermarkEnabled(Boolean.TRUE.equals(watermarkEnabled));
        asset.setLineageSummary(defaultValue(lineageSummary, asset.getLineageSummary()));
        asset.setQualityRuleSummary(defaultValue(qualityRuleSummary, asset.getQualityRuleSummary()));
        asset.setGovernanceMessage(defaultValue(reason, "已更新数据执行治理规则"));
        asset.setLastGovernedBy(operator);
        asset.setLastGovernedAt(now);
        asset.setUpdatedAt(now);
        catalogAssetMapper.updateById(asset);
        saveGovernanceRecord(asset, "更新执行治理", defaultValue(asset.getGovernanceStatus(), "ACTIVE"), defaultValue(asset.getGovernanceStatus(), "ACTIVE"), reason, operator);
        return toCatalogAsset(asset);
    }

    public CatalogAssetVO runQualityCheck(String assetId, String operator) {
        var asset = catalogAssetMapper.selectOne(Wrappers.<CatalogAssetEntity>lambdaQuery()
                .eq(CatalogAssetEntity::getAssetId, assetId)
                .last("limit 1"));
        if (asset == null) {
            throw new BusinessException("未找到待检查的目录资产");
        }
        var score = 100;
        if (!StringUtils.hasText(asset.getQualityRuleSummary())) {
            score -= 15;
        }
        if (StringUtils.hasText(asset.getSensitivityLevel()) && asset.getSensitivityLevel().contains("L3") && !StringUtils.hasText(asset.getMaskingStrategy())) {
            score -= 20;
        }
        if (!Boolean.TRUE.equals(asset.getWatermarkEnabled())) {
            score -= 10;
        }
        score = Math.max(score, 0);
        var now = LocalDateTime.now();
        asset.setQualityScore(score);
        asset.setQualityStatus(score >= 85 ? "PASS" : score >= 60 ? "WARN" : "FAIL");
        asset.setQualityCheckedAt(now);
        asset.setLastGovernedBy(operator);
        asset.setLastGovernedAt(now);
        asset.setUpdatedAt(now);
        catalogAssetMapper.updateById(asset);
        saveGovernanceRecord(asset, "执行质量检查", defaultValue(asset.getGovernanceStatus(), "ACTIVE"), defaultValue(asset.getGovernanceStatus(), "ACTIVE"), "质量评分：" + score, operator);
        return toCatalogAsset(asset);
    }

    public PageResult<CatalogGovernanceRecordVO> pageGovernanceRecords(PageQueryDTO queryDTO) {
        var pageNo = queryDTO == null || queryDTO.pageNo() == null || queryDTO.pageNo() <= 0 ? 1 : queryDTO.pageNo();
        var pageSize = queryDTO == null || queryDTO.pageSize() == null || queryDTO.pageSize() <= 0 ? 10 : queryDTO.pageSize();
        var page = new Page<CatalogGovernanceRecordEntity>(pageNo, pageSize);
        var wrapper = Wrappers.<CatalogGovernanceRecordEntity>lambdaQuery()
                .and(queryDTO != null && StringUtils.hasText(queryDTO.keyword()), query -> query
                        .like(CatalogGovernanceRecordEntity::getAssetName, queryDTO.keyword())
                        .or()
                        .like(CatalogGovernanceRecordEntity::getAssetId, queryDTO.keyword())
                        .or()
                        .like(CatalogGovernanceRecordEntity::getOperation, queryDTO.keyword()))
                .eq(queryDTO != null && StringUtils.hasText(queryDTO.status()), CatalogGovernanceRecordEntity::getToStatus, queryDTO.status())
                .orderByDesc(CatalogGovernanceRecordEntity::getOperatedAt);
        var result = catalogGovernanceRecordMapper.selectPage(page, wrapper);
        return PageResult.of(result.getRecords().stream().map(this::toGovernanceRecord).toList(), result.getTotal(), pageNo, pageSize);
    }

    public PageResult<CatalogTemplateVO> pageTemplates(PageQueryDTO queryDTO) {
        var pageNo = queryDTO == null || queryDTO.pageNo() == null || queryDTO.pageNo() <= 0 ? 1 : queryDTO.pageNo();
        var pageSize = queryDTO == null || queryDTO.pageSize() == null || queryDTO.pageSize() <= 0 ? 10 : queryDTO.pageSize();
        var page = new Page<CatalogTemplateEntity>(pageNo, pageSize);
        var wrapper = Wrappers.<CatalogTemplateEntity>lambdaQuery()
                .and(queryDTO != null && StringUtils.hasText(queryDTO.keyword()), query -> query
                        .like(CatalogTemplateEntity::getTemplateName, queryDTO.keyword())
                        .or()
                        .like(CatalogTemplateEntity::getTemplateCode, queryDTO.keyword())
                        .or()
                        .like(CatalogTemplateEntity::getTemplateType, queryDTO.keyword()))
                .eq(queryDTO != null && StringUtils.hasText(queryDTO.status()), CatalogTemplateEntity::getStatus, queryDTO.status())
                .orderByDesc(CatalogTemplateEntity::getUpdatedAt);
        var result = catalogTemplateMapper.selectPage(page, wrapper);
        return PageResult.of(result.getRecords().stream().map(this::toTemplate).toList(), result.getTotal(), pageNo, pageSize);
    }

    public CatalogTemplateVO saveTemplate(CatalogTemplateSaveDTO command, String operator) {
        var now = LocalDateTime.now();
        var entity = StringUtils.hasText(command.templateId())
                ? catalogTemplateMapper.selectOne(Wrappers.<CatalogTemplateEntity>lambdaQuery()
                        .eq(CatalogTemplateEntity::getTemplateId, command.templateId())
                        .last("limit 1"))
                : catalogTemplateMapper.selectOne(Wrappers.<CatalogTemplateEntity>lambdaQuery()
                        .eq(CatalogTemplateEntity::getTemplateCode, command.templateCode())
                        .last("limit 1"));
        if (entity == null) {
            entity = new CatalogTemplateEntity();
            entity.setTemplateId("tpl-" + UUID.randomUUID().toString().substring(0, 8));
            entity.setCreatedAt(now);
            entity.setCreatedBy(operator);
            entity.setStatus("ENABLED");
        }
        entity.setTemplateType(command.templateType());
        entity.setTemplateCode(command.templateCode());
        entity.setTemplateName(command.templateName());
        entity.setDescription(command.description());
        entity.setTemplateContent(command.templateContent());
        entity.setUpdatedAt(now);
        if (entity.getId() == null) {
            catalogTemplateMapper.insert(entity);
        } else {
            catalogTemplateMapper.updateById(entity);
        }
        return toTemplate(entity);
    }

    public CatalogTemplateVO updateTemplateStatus(String templateId, String status) {
        var entity = catalogTemplateMapper.selectOne(Wrappers.<CatalogTemplateEntity>lambdaQuery()
                .eq(CatalogTemplateEntity::getTemplateId, templateId)
                .last("limit 1"));
        if (entity == null) {
            throw new BusinessException("未找到策略或合同模板");
        }
        entity.setStatus(status);
        entity.setUpdatedAt(LocalDateTime.now());
        catalogTemplateMapper.updateById(entity);
        return toTemplate(entity);
    }

    public CatalogTemplateEntity findEnabledTemplateByCode(String templateCode) {
        if (!StringUtils.hasText(templateCode)) {
            return null;
        }
        return catalogTemplateMapper.selectOne(Wrappers.<CatalogTemplateEntity>lambdaQuery()
                .eq(CatalogTemplateEntity::getTemplateCode, templateCode)
                .eq(CatalogTemplateEntity::getStatus, "ENABLED")
                .last("limit 1"));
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

    private void applyViewScope(
            com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper<CatalogAssetEntity> wrapper,
            String viewScope,
            TenantContext context) {
        if (!StringUtils.hasText(viewScope)) {
            return;
        }
        if ("APPLY".equalsIgnoreCase(viewScope)) {
            wrapper.eq(CatalogAssetEntity::getApplyStatus, "OPEN")
                    .eq(CatalogAssetEntity::getGovernanceStatus, "ACTIVE");
            return;
        }
        if ("APPROVE".equalsIgnoreCase(viewScope)) {
            wrapper.in(CatalogAssetEntity::getApplyStatus, List.of("APPROVAL_REQUIRED", "OPEN"))
                    .eq(CatalogAssetEntity::getGovernanceStatus, "ACTIVE");
            return;
        }
        if ("PUBLISH".equalsIgnoreCase(viewScope) && context != null && StringUtils.hasText(context.displayName())) {
            wrapper.like(CatalogAssetEntity::getProviderName, context.displayName());
        }
    }

    private String defaultApplyStatus(String status) {
        if ("可申请".equals(status) || "AVAILABLE".equalsIgnoreCase(status)) {
            return "OPEN";
        }
        if ("审批中".equals(status)) {
            return "APPROVAL_REQUIRED";
        }
        return "CLOSED";
    }

    private String displayStatus(String governanceStatus, String applyStatus, String fallback) {
        if ("OFFLINE".equals(governanceStatus)) {
            return "已下线";
        }
        if ("FROZEN".equals(governanceStatus)) {
            return "已冻结";
        }
        if ("OPEN".equals(applyStatus)) {
            return "可申请";
        }
        if ("APPROVAL_REQUIRED".equals(applyStatus)) {
            return "审批中";
        }
        return defaultValue(fallback, "不可申请");
    }

    private CatalogGovernanceRecordVO toGovernanceRecord(CatalogGovernanceRecordEntity entity) {
        return new CatalogGovernanceRecordVO(
                entity.getRecordId(),
                entity.getAssetId(),
                entity.getAssetName(),
                entity.getOperation(),
                entity.getFromStatus(),
                entity.getToStatus(),
                entity.getReason(),
                entity.getOperator(),
                formatDateTime(entity.getOperatedAt()));
    }

    private CatalogTemplateVO toTemplate(CatalogTemplateEntity entity) {
        return new CatalogTemplateVO(
                entity.getTemplateId(),
                entity.getTemplateType(),
                entity.getTemplateCode(),
                entity.getTemplateName(),
                entity.getDescription(),
                entity.getTemplateContent(),
                entity.getStatus(),
                entity.getCreatedBy(),
                formatDateTime(entity.getUpdatedAt()));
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
