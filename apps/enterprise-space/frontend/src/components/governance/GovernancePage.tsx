"use client";

import {
  ApiOutlined,
  CheckCircleOutlined,
  CloudServerOutlined,
  DownloadOutlined,
  KeyOutlined,
  ReloadOutlined,
  SafetyCertificateOutlined,
  SaveOutlined,
  ThunderboltOutlined,
  WarningOutlined
} from "@ant-design/icons";
import { App, Button, Card, Col, Form, Input, InputNumber, Modal, Popconfirm, Row, Select, Space, Statistic, Switch, Table, Tabs, Tag } from "antd";
import type { TabsProps } from "antd";
import { useRouter } from "next/navigation";
import type { ReactNode } from "react";
import { useEffect, useMemo, useState } from "react";
import { ConsoleShell } from "@/components/layout/ConsoleShell";
import { getMeProfile } from "@/lib/api/auth";
import { getCatalogList } from "@/lib/api/catalog";
import {
  createWalletSettlementExport,
  disableCatalogTemplate,
  enableCatalogTemplate,
  freezeCatalogAsset,
  getCatalogGovernanceRecordList,
  getCatalogTemplateList,
  getFunctionalChecks,
  getStsGrantList,
  getIntegrationRetryTaskList,
  getTrustedCredentialList,
  getTrustedIssuerList,
  generateWalletStatement,
  getWalletSettlementAppealList,
  getWalletSettlementExportList,
  getWalletSettlementList,
  getWalletSettlementRuleList,
  getWalletSettlementReviewList,
  getWalletSettlementSummary,
  getWalletStatementList,
  getWalletSubjectViews,
  issueStsToken,
  issueTrustedCredential,
  reconcileWalletSettlements,
  refreshTrustedIssuerStatus,
  restoreCatalogAsset,
  revokeTrustedCredential,
  offlineCatalogAsset,
  runCatalogQualityCheck,
  saveCatalogExecutionRule,
  saveCatalogTemplate,
  scanExpiringTrustedCredentials,
  verifyTrustedCredential,
  resolveWalletSettlementAppeal,
  resolveWalletSettlementReview,
  retryIntegrationTaskNow,
  saveWalletSettlementRule
} from "@/lib/api/governance";
import { clearSession, getAccessToken, getProfile, saveProfile } from "@/lib/session";
import {
  IntegrationRetryTask,
  CatalogAsset,
  CatalogGovernanceRecord,
  CatalogTemplate,
  FunctionalChecks,
  MeProfile,
  StsAccessGrant,
  TrustedCredential,
  TrustedIssuer,
  WalletBillingStatement,
  WalletSettlementAppealRequest,
  WalletSettlementExportRecord,
  WalletSettlementRecord,
  WalletSettlementRule,
  WalletSettlementReviewRequest,
  WalletSettlementSummary,
  WalletSubjectView
} from "@/lib/types";

/**
 * 治理中心页。
 */
export function GovernancePage() {
  const { message } = App.useApp();
  const router = useRouter();
  const [credentialForm] = Form.useForm();
  const [stsForm] = Form.useForm();
  const [templateForm] = Form.useForm();
  const [statementForm] = Form.useForm();
  const [ruleForm] = Form.useForm();
  const [profile, setProfile] = useState<MeProfile | null>(getProfile());
  const [loading, setLoading] = useState(false);
  const [saving, setSaving] = useState(false);
  const [keyword, setKeyword] = useState("");
  const [retryTasks, setRetryTasks] = useState<IntegrationRetryTask[]>([]);
  const [settlements, setSettlements] = useState<WalletSettlementRecord[]>([]);
  const [settlementReviews, setSettlementReviews] = useState<WalletSettlementReviewRequest[]>([]);
  const [walletStatements, setWalletStatements] = useState<WalletBillingStatement[]>([]);
  const [settlementExports, setSettlementExports] = useState<WalletSettlementExportRecord[]>([]);
  const [settlementAppeals, setSettlementAppeals] = useState<WalletSettlementAppealRequest[]>([]);
  const [settlementRules, setSettlementRules] = useState<WalletSettlementRule[]>([]);
  const [subjectWallets, setSubjectWallets] = useState<WalletSubjectView[]>([]);
  const [settlementSummary, setSettlementSummary] = useState<WalletSettlementSummary | null>(null);
  const [issuers, setIssuers] = useState<TrustedIssuer[]>([]);
  const [credentials, setCredentials] = useState<TrustedCredential[]>([]);
  const [stsGrants, setStsGrants] = useState<StsAccessGrant[]>([]);
  const [governedAssets, setGovernedAssets] = useState<CatalogAsset[]>([]);
  const [governanceRecords, setGovernanceRecords] = useState<CatalogGovernanceRecord[]>([]);
  const [catalogTemplates, setCatalogTemplates] = useState<CatalogTemplate[]>([]);
  const [functionalChecks, setFunctionalChecks] = useState<FunctionalChecks | null>(null);
  const [credentialModalOpen, setCredentialModalOpen] = useState(false);
  const [stsModalOpen, setStsModalOpen] = useState(false);
  const [templateModalOpen, setTemplateModalOpen] = useState(false);
  const [statementModalOpen, setStatementModalOpen] = useState(false);
  const [ruleModalOpen, setRuleModalOpen] = useState(false);

  useEffect(() => {
    if (!getAccessToken()) {
      router.replace("/login");
      return;
    }
    void loadPage();
  }, []);

  const retryRiskCount = retryTasks.filter((item) => ["PENDING", "FAILED", "PROCESSING"].includes(item.taskStatus)).length;
  const settlementFailedCount = settlements.filter((item) => item.settlementStatus === "FAILED").length;
  const settlementExceptionCount = settlementSummary?.exceptionRecords ?? settlements.filter((item) => item.reconciliationStatus === "EXCEPTION").length;
  const pendingSettlementReviewCount = settlementReviews.filter((item) => item.reviewStatus === "PENDING").length;
  const pendingSettlementAppealCount = settlementAppeals.filter((item) => item.appealStatus === "PENDING").length;
  const activeCredentialCount = credentials.filter((item) => ["ACTIVE", "VALID", "SYNCED", "ISSUED"].includes(item.credentialStatus)).length;
  const activeStsCount = stsGrants.filter((item) => item.status === "ACTIVE").length;
  const passedCheckCount = functionalChecks?.checks.filter((item) => item.status === "PASS").length ?? 0;
  const warningCheckCount = functionalChecks?.checks.filter((item) => item.status === "WARN").length ?? 0;
  const failedCheckCount = functionalChecks?.checks.filter((item) => item.status === "FAIL").length ?? 0;

  const filteredRetryTasks = useMemo(() => {
    if (!keyword.trim()) {
      return retryTasks;
    }
    return retryTasks.filter((item) => JSON.stringify(item).toLowerCase().includes(keyword.toLowerCase()));
  }, [keyword, retryTasks]);

  const filteredSettlements = useMemo(() => {
    if (!keyword.trim()) {
      return settlements;
    }
    return settlements.filter((item) => JSON.stringify(item).toLowerCase().includes(keyword.toLowerCase()));
  }, [keyword, settlements]);

  const filteredSettlementReviews = useMemo(() => {
    if (!keyword.trim()) {
      return settlementReviews;
    }
    return settlementReviews.filter((item) => JSON.stringify(item).toLowerCase().includes(keyword.toLowerCase()));
  }, [keyword, settlementReviews]);

  const filteredWalletStatements = useMemo(() => {
    if (!keyword.trim()) {
      return walletStatements;
    }
    return walletStatements.filter((item) => JSON.stringify(item).toLowerCase().includes(keyword.toLowerCase()));
  }, [keyword, walletStatements]);

  const filteredSettlementExports = useMemo(() => {
    if (!keyword.trim()) {
      return settlementExports;
    }
    return settlementExports.filter((item) => JSON.stringify(item).toLowerCase().includes(keyword.toLowerCase()));
  }, [keyword, settlementExports]);

  const filteredSettlementAppeals = useMemo(() => {
    if (!keyword.trim()) {
      return settlementAppeals;
    }
    return settlementAppeals.filter((item) => JSON.stringify(item).toLowerCase().includes(keyword.toLowerCase()));
  }, [keyword, settlementAppeals]);

  const filteredSettlementRules = useMemo(() => {
    if (!keyword.trim()) {
      return settlementRules;
    }
    return settlementRules.filter((item) => JSON.stringify(item).toLowerCase().includes(keyword.toLowerCase()));
  }, [keyword, settlementRules]);

  const filteredSubjectWallets = useMemo(() => {
    if (!keyword.trim()) {
      return subjectWallets;
    }
    return subjectWallets.filter((item) => JSON.stringify(item).toLowerCase().includes(keyword.toLowerCase()));
  }, [keyword, subjectWallets]);

  const filteredIssuers = useMemo(() => {
    if (!keyword.trim()) {
      return issuers;
    }
    return issuers.filter((item) => JSON.stringify(item).toLowerCase().includes(keyword.toLowerCase()));
  }, [keyword, issuers]);

  const filteredCredentials = useMemo(() => {
    if (!keyword.trim()) {
      return credentials;
    }
    return credentials.filter((item) => JSON.stringify(item).toLowerCase().includes(keyword.toLowerCase()));
  }, [keyword, credentials]);

  const filteredStsGrants = useMemo(() => {
    if (!keyword.trim()) {
      return stsGrants;
    }
    return stsGrants.filter((item) => JSON.stringify(item).toLowerCase().includes(keyword.toLowerCase()));
  }, [keyword, stsGrants]);

  const filteredGovernedAssets = useMemo(() => {
    if (!keyword.trim()) {
      return governedAssets;
    }
    return governedAssets.filter((item) => JSON.stringify(item).toLowerCase().includes(keyword.toLowerCase()));
  }, [keyword, governedAssets]);

  const filteredGovernanceRecords = useMemo(() => {
    if (!keyword.trim()) {
      return governanceRecords;
    }
    return governanceRecords.filter((item) => JSON.stringify(item).toLowerCase().includes(keyword.toLowerCase()));
  }, [keyword, governanceRecords]);

  const filteredCatalogTemplates = useMemo(() => {
    if (!keyword.trim()) {
      return catalogTemplates;
    }
    return catalogTemplates.filter((item) => JSON.stringify(item).toLowerCase().includes(keyword.toLowerCase()));
  }, [keyword, catalogTemplates]);

  async function loadPage() {
    setLoading(true);
    try {
      const [
        currentProfile,
        retryPage,
        settlementPage,
        settlementSummaryResult,
        settlementReviewPage,
        statementPage,
        exportPage,
        appealPage,
        rulePage,
        subjectWalletResult,
        issuerPage,
        credentialPage,
        stsPage,
        activeAssetPage,
        frozenAssetPage,
        offlineAssetPage,
        governanceRecordPage,
        templatePage,
        functionalCheckResult
      ] = await Promise.all([
        getMeProfile(),
        getIntegrationRetryTaskList(),
        getWalletSettlementList(),
        getWalletSettlementSummary(),
        getWalletSettlementReviewList(),
        getWalletStatementList(),
        getWalletSettlementExportList(),
        getWalletSettlementAppealList(),
        getWalletSettlementRuleList(),
        getWalletSubjectViews(),
        getTrustedIssuerList(),
        getTrustedCredentialList(),
        getStsGrantList(),
        getCatalogList({ pageNo: 1, pageSize: 50, governanceStatus: "ACTIVE" }),
        getCatalogList({ pageNo: 1, pageSize: 50, governanceStatus: "FROZEN" }),
        getCatalogList({ pageNo: 1, pageSize: 50, governanceStatus: "OFFLINE" }),
        getCatalogGovernanceRecordList(),
        getCatalogTemplateList(),
        getFunctionalChecks()
      ]);
      setProfile(currentProfile);
      saveProfile(currentProfile);
      setRetryTasks(retryPage.records);
      setSettlements(settlementPage.records);
      setSettlementSummary(settlementSummaryResult);
      setSettlementReviews(settlementReviewPage.records);
      setWalletStatements(statementPage.records);
      setSettlementExports(exportPage.records);
      setSettlementAppeals(appealPage.records);
      setSettlementRules(rulePage.records);
      setSubjectWallets(subjectWalletResult);
      setIssuers(issuerPage.records);
      setCredentials(credentialPage.records);
      setStsGrants(stsPage.records);
      setGovernedAssets(mergeCatalogAssets([
        ...activeAssetPage.records,
        ...frozenAssetPage.records,
        ...offlineAssetPage.records
      ]));
      setGovernanceRecords(governanceRecordPage.records);
      setCatalogTemplates(templatePage.records);
      setFunctionalChecks(functionalCheckResult);
    } catch (error) {
      clearSession();
      message.error(error instanceof Error ? error.message : "治理中心加载失败，请重新登录");
      router.replace("/login");
    } finally {
      setLoading(false);
    }
  }

  async function handleRefreshIssuer() {
    try {
      await refreshTrustedIssuerStatus();
      message.success("可信签发方状态已刷新");
      await loadPage();
    } catch (error) {
      message.error(error instanceof Error ? error.message : "可信签发方刷新失败");
    }
  }

  async function handleScanExpiringCredentials() {
    try {
      setSaving(true);
      const result = await scanExpiringTrustedCredentials(30);
      message.success(`凭证到期扫描完成，命中 ${result.matchedCredentials} 张`);
      await loadPage();
    } catch (error) {
      message.error(error instanceof Error ? error.message : "凭证到期扫描失败");
    } finally {
      setSaving(false);
    }
  }

  async function handleIssueCredential() {
    try {
      const values = await credentialForm.validateFields();
      setSaving(true);
      await issueTrustedCredential(values);
      message.success("可信身份凭证已进入签发流程");
      setCredentialModalOpen(false);
      credentialForm.resetFields();
      await loadPage();
    } catch (error) {
      if (error instanceof Error) {
        message.error(error.message);
      }
    } finally {
      setSaving(false);
    }
  }

  async function handleVerifyCredential(credentialId: string) {
    try {
      await verifyTrustedCredential(credentialId);
      message.success("凭证校验已完成");
      await loadPage();
    } catch (error) {
      message.error(error instanceof Error ? error.message : "凭证校验失败");
    }
  }

  async function handleRevokeCredential(credentialId: string) {
    try {
      await revokeTrustedCredential({ credentialId, reason: "治理中心手工撤销" });
      message.success("凭证撤销已提交");
      await loadPage();
    } catch (error) {
      message.error(error instanceof Error ? error.message : "凭证撤销失败");
    }
  }

  async function handleIssueStsToken() {
    try {
      const values = await stsForm.validateFields();
      setSaving(true);
      const token = await issueStsToken(values);
      message.success(`STS 票据已签发，指纹 ${token.tokenFingerprint}`);
      setStsModalOpen(false);
      stsForm.resetFields();
      await loadPage();
    } catch (error) {
      if (error instanceof Error) {
        message.error(error.message);
      }
    } finally {
      setSaving(false);
    }
  }

  async function handleRetryNow(retryTaskId: string) {
    try {
      await retryIntegrationTaskNow(retryTaskId);
      message.success("补偿任务已放回待执行队列");
      await loadPage();
    } catch (error) {
      message.error(error instanceof Error ? error.message : "补偿任务重试失败");
    }
  }

  async function handleApplyExecutionRule(record: CatalogAsset) {
    try {
      setSaving(true);
      await saveCatalogExecutionRule({
        assetId: record.assetId,
        maskingStrategy: record.sensitivityLevel?.includes("L3") ? "MASK_STRICT" : record.sensitivityLevel?.includes("L2") ? "MASK_SENSITIVE" : "NONE",
        watermarkEnabled: true,
        lineageSummary: `${record.providerName} -> 企业协同空间 -> 申请/订阅执行`,
        qualityRuleSummary: "字段完整率>=95%;敏感字段需脱敏;交换结果需水印追踪",
        reason: "应用生产基线执行治理规则"
      });
      message.success("执行治理规则已保存");
      await loadPage();
    } catch (error) {
      message.error(error instanceof Error ? error.message : "执行治理规则保存失败");
    } finally {
      setSaving(false);
    }
  }

  async function handleRunQualityCheck(assetId: string) {
    try {
      await runCatalogQualityCheck(assetId);
      message.success("资产质量检查已完成");
      await loadPage();
    } catch (error) {
      message.error(error instanceof Error ? error.message : "资产质量检查失败");
    }
  }

  async function handleReconcileSettlements() {
    try {
      setSaving(true);
      const summary = await reconcileWalletSettlements();
      setSettlementSummary(summary);
      message.success("钱包结算对账已完成");
      await loadPage();
    } catch (error) {
      message.error(error instanceof Error ? error.message : "钱包结算对账失败");
    } finally {
      setSaving(false);
    }
  }

  async function handleResolveSettlementReview(record: WalletSettlementReviewRequest, reviewResult: "APPROVED" | "REJECTED") {
    try {
      setSaving(true);
      await resolveWalletSettlementReview({
        reviewRequestId: record.reviewRequestId,
        reviewResult,
        reviewComment: reviewResult === "APPROVED" ? "治理中心确认复核通过" : "治理中心驳回复核申请"
      });
      message.success("钱包结算复核已处理");
      await loadPage();
    } catch (error) {
      message.error(error instanceof Error ? error.message : "钱包结算复核处理失败");
    } finally {
      setSaving(false);
    }
  }

  async function handleGenerateStatement() {
    try {
      const values = await statementForm.validateFields();
      setSaving(true);
      await generateWalletStatement(values);
      message.success("钱包账单已生成");
      setStatementModalOpen(false);
      statementForm.resetFields();
      await loadPage();
    } catch (error) {
      if (error instanceof Error) {
        message.error(error.message);
      }
    } finally {
      setSaving(false);
    }
  }

  async function handleCreateSettlementExport(statement: WalletBillingStatement, exportType: "SETTLEMENT_NOTE" | "INVOICE") {
    try {
      setSaving(true);
      await createWalletSettlementExport({
        exportType,
        statementId: statement.statementId,
        fileFormat: exportType === "INVOICE" ? "PDF" : "CSV"
      });
      message.success(exportType === "INVOICE" ? "发票导出记录已生成" : "结算单导出记录已生成");
      await loadPage();
    } catch (error) {
      message.error(error instanceof Error ? error.message : "结算导出生成失败");
    } finally {
      setSaving(false);
    }
  }

  async function handleResolveSettlementAppeal(record: WalletSettlementAppealRequest, appealResult: "APPROVED" | "REJECTED") {
    try {
      setSaving(true);
      await resolveWalletSettlementAppeal({
        appealRequestId: record.appealRequestId,
        appealResult,
        appealComment: appealResult === "APPROVED" ? "财务确认申诉有效，进入补偿处理" : "财务确认申诉不成立"
      });
      message.success("结算申诉已处理");
      await loadPage();
    } catch (error) {
      message.error(error instanceof Error ? error.message : "结算申诉处理失败");
    } finally {
      setSaving(false);
    }
  }

  async function handleSaveSettlementRule() {
    try {
      const values = await ruleForm.validateFields();
      setSaving(true);
      await saveWalletSettlementRule(values);
      message.success("钱包结算规则已保存");
      setRuleModalOpen(false);
      ruleForm.resetFields();
      await loadPage();
    } catch (error) {
      if (error instanceof Error) {
        message.error(error.message);
      }
    } finally {
      setSaving(false);
    }
  }

  async function handleGovernAsset(action: "freeze" | "offline" | "restore", assetId: string) {
    try {
      const reasonMap = {
        freeze: "治理中心手工冻结，暂停新增申请",
        offline: "治理中心手工下线，目录暂不开放",
        restore: "治理中心手工恢复，重新开放申请"
      };
      if (action === "freeze") {
        await freezeCatalogAsset({ assetId, reason: reasonMap.freeze });
      } else if (action === "offline") {
        await offlineCatalogAsset({ assetId, reason: reasonMap.offline });
      } else {
        await restoreCatalogAsset({ assetId, reason: reasonMap.restore });
      }
      message.success("目录资产治理状态已更新");
      await loadPage();
    } catch (error) {
      message.error(error instanceof Error ? error.message : "目录资产治理失败");
    }
  }

  async function handleSaveTemplate() {
    try {
      const values = await templateForm.validateFields();
      setSaving(true);
      await saveCatalogTemplate(values);
      message.success("策略合同模板已保存");
      setTemplateModalOpen(false);
      templateForm.resetFields();
      await loadPage();
    } catch (error) {
      if (error instanceof Error) {
        message.error(error.message);
      }
    } finally {
      setSaving(false);
    }
  }

  async function handleUpdateTemplateStatus(templateId: string, enabled: boolean) {
    try {
      if (enabled) {
        await enableCatalogTemplate(templateId);
      } else {
        await disableCatalogTemplate(templateId);
      }
      message.success(enabled ? "模板已启用" : "模板已停用");
      await loadPage();
    } catch (error) {
      message.error(error instanceof Error ? error.message : "模板状态更新失败");
    }
  }

  const tabItems: TabsProps["items"] = [
    {
      key: "system-health",
      label: "系统健康",
      children: (
        <Space direction="vertical" size={16} style={{ width: "100%" }}>
          <Card bordered={false} className="governance-panel-card">
            <div style={{ display: "flex", justifyContent: "space-between", gap: 16, alignItems: "flex-start", marginBottom: 16 }}>
              <div>
                <div className="section-title">运行就绪度</div>
                <div className="section-caption">聚合 MySQL、Redis、可信数据空间底座、身份签发和持久化拓扑，作为生产验收前的固定检查口径。</div>
              </div>
              <Space>
                <Tag color={functionalCheckStatusColor(functionalChecks?.status)}>
                  {functionalChecks?.status || "UNKNOWN"}
                </Tag>
                <Button icon={<ReloadOutlined />} onClick={() => void loadPage()}>
                  重新检查
                </Button>
              </Space>
            </div>
            <Row gutter={16}>
              <Col span={6}>
                <HealthMiniCard title="总体状态" value={functionalChecks?.ready ? "READY" : "WAITING"} tone={functionalChecks?.ready ? "#52C41A" : "#FAAD14"} />
              </Col>
              <Col span={6}>
                <HealthMiniCard title="通过项" value={passedCheckCount} tone="#52C41A" />
              </Col>
              <Col span={6}>
                <HealthMiniCard title="警告项" value={warningCheckCount} tone="#FAAD14" />
              </Col>
              <Col span={6}>
                <HealthMiniCard title="失败项" value={failedCheckCount} tone="#FF4D4F" />
              </Col>
            </Row>
          </Card>

          <Card bordered={false} className="governance-panel-card">
            <div className="section-title" style={{ marginBottom: 12 }}>检查明细</div>
            <Table
              rowKey="code"
              loading={loading}
              pagination={false}
              dataSource={functionalChecks?.checks || []}
              columns={[
                {
                  title: "状态",
                  dataIndex: "status",
                  width: 110,
                  render: (value: string) => <Tag color={functionalCheckStatusColor(value)}>{value}</Tag>
                },
                { title: "检查项", dataIndex: "name", width: 180 },
                { title: "摘要", dataIndex: "summary", width: 260 },
                { title: "详情", dataIndex: "detail", ellipsis: true }
              ]}
            />
          </Card>

          <Row gutter={16}>
            <Col span={14}>
              <Card bordered={false} className="governance-panel-card">
                <div className="section-title" style={{ marginBottom: 12 }}>核心计数</div>
                <div className="health-counter-grid">
                  {Object.entries(functionalChecks?.counters || {}).map(([key, value]) => (
                    <div className="health-counter-item" key={key}>
                      <span>{counterLabel(key)}</span>
                      <strong>{value}</strong>
                    </div>
                  ))}
                </div>
              </Card>
            </Col>
            <Col span={10}>
              <Card bordered={false} className="governance-panel-card">
                <div className="section-title" style={{ marginBottom: 12 }}>建议</div>
                <Space direction="vertical" size={10} style={{ width: "100%" }}>
                  {(functionalChecks?.recommendations || ["等待检查结果"]).map((item) => (
                    <div className="health-recommendation" key={item}>
                      {functionalChecks?.status === "PASS" ? <CheckCircleOutlined /> : <WarningOutlined />}
                      <span>{item}</span>
                    </div>
                  ))}
                </Space>
                <div className="section-caption" style={{ marginTop: 16 }}>
                  最近检查：{functionalChecks?.checkedAt ? new Date(functionalChecks.checkedAt).toLocaleString() : "-"}
                </div>
              </Card>
            </Col>
          </Row>
        </Space>
      )
    },
    {
      key: "asset-governance",
      label: "资产治理",
      children: (
        <Space direction="vertical" size={16} style={{ width: "100%" }}>
          <Card bordered={false} className="governance-panel-card">
            <div style={{ display: "flex", justifyContent: "space-between", alignItems: "center", marginBottom: 16 }}>
              <div>
                <div className="section-title">目录资产治理</div>
                <div className="section-caption">对目录缓存资产执行冻结、下线和恢复，补齐生产级资产生命周期治理动作。</div>
              </div>
              <Button
                type="primary"
                icon={<SaveOutlined />}
                onClick={() => {
                  templateForm.setFieldsValue({
                    templateType: "POLICY",
                    status: "ENABLED",
                    templateContent: "{\"permission\":\"use\",\"constraint\":[]}"
                  });
                  setTemplateModalOpen(true);
                }}
              >
                新增模板
              </Button>
            </div>
            <Table
              rowKey="assetId"
              loading={loading}
              pagination={{ pageSize: 8 }}
              dataSource={filteredGovernedAssets}
              columns={[
                { title: "资产名称", dataIndex: "assetName", width: 220 },
                { title: "主题域", dataIndex: "themeDomain", width: 120 },
                { title: "责任部门", dataIndex: "ownerDepartment", width: 150 },
                {
                  title: "敏感级别",
                  dataIndex: "sensitivityLevel",
                  width: 130,
                  render: (value: string) => <Tag color={value?.includes("L3") ? "red" : "blue"}>{value}</Tag>
                },
                {
                  title: "可申请",
                  dataIndex: "applyStatus",
                  width: 110,
                  render: (value: string) => <Tag color={value === "OPEN" ? "green" : value === "CLOSED" ? "red" : "gold"}>{applyStatusText(value)}</Tag>
                },
                {
                  title: "治理状态",
                  dataIndex: "governanceStatus",
                  width: 110,
                  render: (value: string) => <Tag color={governanceStatusColor(value)}>{governanceStatusText(value)}</Tag>
                },
                {
                  title: "执行规则",
                  dataIndex: "maskingStrategy",
                  width: 150,
                  render: (value: string, record: CatalogAsset) => (
                    <Space size={4} wrap>
                      <Tag color={value === "NONE" ? "default" : "blue"}>{value || "NONE"}</Tag>
                      {record.watermarkEnabled ? <Tag color="cyan">水印</Tag> : <Tag>无水印</Tag>}
                    </Space>
                  )
                },
                {
                  title: "质量",
                  dataIndex: "qualityStatus",
                  width: 130,
                  render: (value: string, record: CatalogAsset) => (
                    <Tag color={qualityStatusColor(value)}>{value || "UNCHECKED"}{record.qualityScore == null ? "" : ` ${record.qualityScore}`}</Tag>
                  )
                },
                { title: "血缘/规则摘要", width: 240, ellipsis: true, render: (_, record: CatalogAsset) => record.lineageSummary || record.qualityRuleSummary || "-" },
                { title: "治理说明", dataIndex: "governanceMessage", ellipsis: true },
                {
                  title: "操作",
                  key: "actions",
                  width: 310,
                  render: (_, record: CatalogAsset) => (
                    <Space wrap>
                      <Button size="small" type="primary" ghost loading={saving} onClick={() => void handleApplyExecutionRule(record)}>
                        规则
                      </Button>
                      <Button size="small" onClick={() => void handleRunQualityCheck(record.assetId)}>
                        质检
                      </Button>
                      <Button size="small" onClick={() => void handleGovernAsset("freeze", record.assetId)} disabled={record.governanceStatus === "FROZEN"}>
                        冻结
                      </Button>
                      <Popconfirm title="确认下线该目录资产吗？" onConfirm={() => void handleGovernAsset("offline", record.assetId)}>
                        <Button size="small" danger disabled={record.governanceStatus === "OFFLINE"}>
                          下线
                        </Button>
                      </Popconfirm>
                      <Button size="small" type="primary" ghost onClick={() => void handleGovernAsset("restore", record.assetId)}>
                        恢复
                      </Button>
                    </Space>
                  )
                }
              ]}
            />
          </Card>

          <Card bordered={false} className="governance-panel-card">
            <div className="section-title" style={{ marginBottom: 12 }}>策略 / 合同模板</div>
            <Table
              rowKey="templateId"
              loading={loading}
              pagination={{ pageSize: 6 }}
              dataSource={filteredCatalogTemplates}
              columns={[
                { title: "模板编码", dataIndex: "templateCode", width: 220 },
                {
                  title: "类型",
                  dataIndex: "templateType",
                  width: 100,
                  render: (value: string) => <Tag color={value === "POLICY" ? "blue" : "cyan"}>{value}</Tag>
                },
                { title: "模板名称", dataIndex: "templateName", width: 180 },
                { title: "说明", dataIndex: "description", ellipsis: true },
                {
                  title: "状态",
                  dataIndex: "status",
                  width: 100,
                  render: (value: string) => <Tag color={value === "ENABLED" ? "green" : "default"}>{value}</Tag>
                },
                { title: "更新时间", dataIndex: "updatedAt", width: 160 },
                {
                  title: "操作",
                  key: "actions",
                  width: 170,
                  render: (_, record: CatalogTemplate) => (
                    <Space>
                      <Button
                        size="small"
                        onClick={() => {
                          templateForm.setFieldsValue(record);
                          setTemplateModalOpen(true);
                        }}
                      >
                        编辑
                      </Button>
                      <Button
                        size="small"
                        type="primary"
                        ghost
                        onClick={() => void handleUpdateTemplateStatus(record.templateId, record.status !== "ENABLED")}
                      >
                        {record.status === "ENABLED" ? "停用" : "启用"}
                      </Button>
                    </Space>
                  )
                }
              ]}
            />
          </Card>

          <Card bordered={false} className="governance-panel-card">
            <div className="section-title" style={{ marginBottom: 12 }}>治理动作记录</div>
            <Table
              rowKey="recordId"
              loading={loading}
              pagination={{ pageSize: 6 }}
              dataSource={filteredGovernanceRecords}
              columns={[
                { title: "资产名称", dataIndex: "assetName", width: 220 },
                { title: "动作", dataIndex: "operation", width: 120 },
                { title: "状态变化", width: 160, render: (_, record: CatalogGovernanceRecord) => `${governanceStatusText(record.fromStatus)} -> ${governanceStatusText(record.toStatus)}` },
                { title: "原因", dataIndex: "reason", ellipsis: true },
                { title: "操作人", dataIndex: "operator", width: 120 },
                { title: "时间", dataIndex: "operatedAt", width: 170 }
              ]}
            />
          </Card>
        </Space>
      )
    },
    {
      key: "trust",
      label: "可信身份",
      children: (
        <Space direction="vertical" size={16} style={{ width: "100%" }}>
          <Card bordered={false} className="governance-panel-card">
            <div style={{ display: "flex", justifyContent: "space-between", alignItems: "center", marginBottom: 16 }}>
              <div>
                <div className="section-title">可信签发方</div>
                <div className="section-caption">对接底座 Identity Issuer，维护当前企业信任的 VC 签发方。</div>
              </div>
              <Space>
                <Button icon={<WarningOutlined />} loading={saving} onClick={() => void handleScanExpiringCredentials()}>
                  扫描到期
                </Button>
                <Button icon={<ReloadOutlined />} onClick={() => void handleRefreshIssuer()}>
                  刷新签发方
                </Button>
                <Button
                  type="primary"
                  icon={<SafetyCertificateOutlined />}
                  onClick={() => {
                    credentialForm.setFieldsValue({
                      credentialType: "PartnerOrganizationCredential",
                      vcFormat: "JWT_VC"
                    });
                    setCredentialModalOpen(true);
                  }}
                >
                  签发凭证
                </Button>
                <Button
                  icon={<KeyOutlined />}
                  onClick={() => {
                    stsForm.setFieldsValue({
                      audience: "tds-catalog-api",
                      scope: "catalog:read application:create",
                      ttlMinutes: 60
                    });
                    setStsModalOpen(true);
                  }}
                >
                  签发 STS
                </Button>
              </Space>
            </div>
            <Table
              rowKey="issuerId"
              loading={loading}
              pagination={false}
              dataSource={filteredIssuers}
              columns={[
                { title: "签发方编号", dataIndex: "issuerId", width: 160 },
                { title: "签发方 DID", dataIndex: "issuerDid", width: 240 },
                { title: "名称", dataIndex: "issuerName", width: 180 },
                {
                  title: "信任状态",
                  dataIndex: "trustStatus",
                  width: 120,
                  render: (value: string) => <Tag color={trustStatusColor(value)}>{value}</Tag>
                },
                { title: "支持凭证类型", dataIndex: "supportedCredentialTypes" },
                {
                  title: "检查状态",
                  dataIndex: "lastCheckStatus",
                  width: 120,
                  render: (value: string | null) => <Tag color={value === "READY" ? "green" : value === "UNAVAILABLE" ? "red" : "blue"}>{value || "-"}</Tag>
                },
                { title: "最近检查", dataIndex: "lastCheckedAt", width: 170 }
              ]}
            />
          </Card>

          <Card bordered={false} className="governance-panel-card">
            <div className="section-title" style={{ marginBottom: 12 }}>VC 凭证生命周期</div>
            <Table
              rowKey="credentialId"
              loading={loading}
              pagination={{ pageSize: 8 }}
              dataSource={filteredCredentials}
              columns={[
                { title: "凭证编号", dataIndex: "credentialId", width: 180 },
                { title: "伙伴机构", dataIndex: "partnerOrgId", width: 150 },
                { title: "主体 DID", dataIndex: "did", width: 220 },
                { title: "签发方 DID", dataIndex: "issuerDid", width: 220 },
                { title: "凭证类型", dataIndex: "credentialType", width: 190 },
                {
                  title: "凭证状态",
                  dataIndex: "credentialStatus",
                  width: 130,
                  render: (value: string) => <Tag color={credentialStatusColor(value)}>{value}</Tag>
                },
                {
                  title: "校验状态",
                  dataIndex: "verifyStatus",
                  width: 130,
                  render: (value: string | null) => <Tag color={verifyStatusColor(value)}>{value || "UNVERIFIED"}</Tag>
                },
                { title: "过期时间", dataIndex: "expirationDate", width: 170 },
                { title: "到期提醒", dataIndex: "expirationDate", width: 130, render: (value: string | null) => {
                  const expiry = formatCredentialExpiry(value);
                  return <Tag color={expiry.color}>{expiry.shortLabel}</Tag>;
                } },
                { title: "回执摘要", dataIndex: "rawSummary", ellipsis: true },
                {
                  title: "操作",
                  key: "actions",
                  width: 160,
                  render: (_, record: TrustedCredential) => (
                    <Space>
                      <Button size="small" onClick={() => void handleVerifyCredential(record.credentialId)}>
                        校验
                      </Button>
                      <Popconfirm title="确认撤销这张可信身份凭证吗？" onConfirm={() => void handleRevokeCredential(record.credentialId)}>
                        <Button size="small" danger disabled={record.credentialStatus?.includes("REVOKED")}>
                          撤销
                        </Button>
                      </Popconfirm>
                    </Space>
                  )
                }
              ]}
            />
          </Card>

          <Card bordered={false} className="governance-panel-card">
            <div className="section-title" style={{ marginBottom: 12 }}>STS 访问授权</div>
            <Table
              rowKey="grantId"
              loading={loading}
              pagination={{ pageSize: 8 }}
              dataSource={filteredStsGrants}
              columns={[
                { title: "授权编号", dataIndex: "grantId", width: 150 },
                { title: "伙伴机构", dataIndex: "partnerOrgId", width: 150 },
                { title: "凭证编号", dataIndex: "credentialId", width: 180 },
                { title: "主体 DID", dataIndex: "subjectDid", width: 220 },
                { title: "访问对象", dataIndex: "audience", width: 170 },
                { title: "访问范围", dataIndex: "scope" },
                { title: "令牌指纹", dataIndex: "tokenFingerprint", width: 120 },
                { title: "DCP 证明", dataIndex: "dcpProofId", width: 150 },
                {
                  title: "证明状态",
                  dataIndex: "dcpProofStatus",
                  width: 120,
                  render: (value: string | null) => <Tag color={dcpProofStatusColor(value)}>{value || "-"}</Tag>
                },
                { title: "证明摘要", dataIndex: "dcpProofSummary", width: 260, ellipsis: true },
                {
                  title: "状态",
                  dataIndex: "status",
                  width: 100,
                  render: (value: string) => <Tag color={value === "ACTIVE" ? "green" : "default"}>{value}</Tag>
                },
                { title: "过期时间", dataIndex: "expiresAt", width: 170 }
              ]}
            />
          </Card>
        </Space>
      )
    },
    {
      key: "retry",
      label: "补偿任务",
      children: (
        <Card bordered={false} className="governance-panel-card">
          <Table
            rowKey="retryTaskId"
            loading={loading}
            pagination={{ pageSize: 10 }}
            dataSource={filteredRetryTasks}
              columns={[
                { title: "任务编号", dataIndex: "retryTaskId", width: 150 },
                { title: "Outbox事件", dataIndex: "outboxEventId", width: 150 },
                { title: "任务类型", dataIndex: "taskType", width: 190 },
                { title: "业务类型", dataIndex: "businessType", width: 150 },
                { title: "业务编号", dataIndex: "businessId", width: 190 },
              {
                title: "状态",
                dataIndex: "taskStatus",
                width: 120,
                render: (value: string) => <Tag color={retryStatusColor(value)}>{value}</Tag>
              },
              { title: "次数", width: 100, render: (_, record: IntegrationRetryTask) => `${record.retryCount}/${record.maxRetryCount}` },
              { title: "下次执行", dataIndex: "nextRetryAt", width: 170 },
              { title: "最近错误", dataIndex: "lastErrorMessage", ellipsis: true },
              { title: "死信原因", dataIndex: "deadLetterReason", width: 220, ellipsis: true },
              { title: "死信时间", dataIndex: "deadLetterAt", width: 170 },
              {
                title: "操作",
                key: "actions",
                width: 120,
                render: (_, record: IntegrationRetryTask) => (
                  <Button size="small" icon={<ReloadOutlined />} onClick={() => void handleRetryNow(record.retryTaskId)}>
                    重试
                  </Button>
                )
              }
            ]}
          />
        </Card>
      )
    },
    {
      key: "settlement",
      label: "钱包结算",
      children: (
        <Space direction="vertical" size={16} style={{ width: "100%" }}>
          <Card bordered={false} className="governance-panel-card">
            <div style={{ display: "flex", justifyContent: "space-between", alignItems: "center", marginBottom: 16 }}>
              <div>
                <div className="section-title">钱包结算对账</div>
                <div className="section-caption">将本地业务台账与可信数据空间钱包/激励状态对齐，异常进入人工复核口径。</div>
              </div>
              <Space>
                <Button
                  icon={<SaveOutlined />}
                  onClick={() => {
                    statementForm.setFieldsValue({
                      partnerOrgId: "partner-org-001",
                      billPeriod: currentBillPeriod(),
                      billCycle: "MONTHLY",
                      currency: "POINT"
                    });
                    setStatementModalOpen(true);
                  }}
                >
                  生成账单
                </Button>
                <Button
                  onClick={() => {
                    ruleForm.setFieldsValue({
                      partnerOrgId: "partner-org-001",
                      subjectType: "PARTNER_ORG",
                      currency: "POINT",
                      billCycle: "MONTHLY",
                      settlementRatioBps: 10000,
                      minSettlementAmount: 0,
                      autoReconcileFlag: true,
                      multiCurrencyFlag: false,
                      status: "ENABLED"
                    });
                    setRuleModalOpen(true);
                  }}
                >
                  新增规则
                </Button>
                <Button type="primary" loading={saving} onClick={() => void handleReconcileSettlements()}>
                  执行对账
                </Button>
              </Space>
            </div>
            <Row gutter={16}>
              <Col span={6}>
                <HealthMiniCard title="台账总数" value={settlementSummary?.totalRecords ?? settlements.length} tone="#1677FF" />
              </Col>
              <Col span={6}>
                <HealthMiniCard title="已匹配" value={settlementSummary?.reconciledRecords ?? 0} tone="#52C41A" />
              </Col>
              <Col span={6}>
                <HealthMiniCard title="异常对账" value={settlementExceptionCount} tone={settlementExceptionCount > 0 ? "#FF4D4F" : "#52C41A"} />
              </Col>
              <Col span={6}>
                <HealthMiniCard title="结算金额" value={settlementSummary?.totalAmount ?? 0} tone="#0958D9" />
              </Col>
            </Row>
            <div style={{ marginTop: 12 }}>
              <Row gutter={16}>
                <Col span={8}>
                  <HealthMiniCard title="待复核申请" value={pendingSettlementReviewCount} tone={pendingSettlementReviewCount > 0 ? "#FA8C16" : "#52C41A"} />
                </Col>
                <Col span={8}>
                  <HealthMiniCard title="待处理申诉" value={pendingSettlementAppealCount} tone={pendingSettlementAppealCount > 0 ? "#FA8C16" : "#52C41A"} />
                </Col>
                <Col span={8}>
                  <HealthMiniCard title="账单数量" value={walletStatements.length} tone="#1677FF" />
                </Col>
              </Row>
            </div>
          </Card>

          <Card bordered={false} className="governance-panel-card">
            <div className="section-title" style={{ marginBottom: 12 }}>账单中心</div>
            <Table
              rowKey="statementId"
              loading={loading}
              pagination={{ pageSize: 6 }}
              dataSource={filteredWalletStatements}
              columns={[
                { title: "账单编号", dataIndex: "statementNo", width: 180 },
                { title: "伙伴机构", dataIndex: "partnerOrgId", width: 150 },
                { title: "账期", dataIndex: "billPeriod", width: 100 },
                { title: "周期", dataIndex: "billCycle", width: 110 },
                { title: "币种", dataIndex: "currency", width: 90 },
                { title: "流水", dataIndex: "recordCount", width: 90 },
                { title: "总金额", width: 130, render: (_, record: WalletBillingStatement) => `${record.totalAmount} ${record.currency}` },
                { title: "已结算", dataIndex: "settledAmount", width: 120 },
                { title: "待结算", dataIndex: "pendingAmount", width: 120 },
                { title: "异常", dataIndex: "exceptionAmount", width: 120 },
                {
                  title: "状态",
                  dataIndex: "statementStatus",
                  width: 130,
                  render: (value: string) => <Tag color={value === "NEEDS_REVIEW" ? "gold" : "green"}>{value}</Tag>
                },
                { title: "生成时间", dataIndex: "generatedAt", width: 160 },
                {
                  title: "导出",
                  key: "actions",
                  width: 190,
                  render: (_, record: WalletBillingStatement) => (
                    <Space>
                      <Button size="small" icon={<DownloadOutlined />} loading={saving} onClick={() => void handleCreateSettlementExport(record, "SETTLEMENT_NOTE")}>
                        结算单
                      </Button>
                      <Button size="small" loading={saving} onClick={() => void handleCreateSettlementExport(record, "INVOICE")}>
                        发票
                      </Button>
                    </Space>
                  )
                }
              ]}
            />
          </Card>

          <Card bordered={false} className="governance-panel-card">
            <Table
              rowKey="settlementRecordId"
              loading={loading}
              pagination={{ pageSize: 10 }}
              dataSource={filteredSettlements}
              columns={[
                { title: "台账编号", dataIndex: "settlementRecordId", width: 150 },
                { title: "账期", dataIndex: "billPeriod", width: 100 },
                { title: "业务类型", dataIndex: "businessType", width: 150 },
                { title: "业务编号", dataIndex: "businessId", width: 190 },
                { title: "伙伴机构", dataIndex: "partnerOrgId", width: 160 },
                { title: "钱包用户", dataIndex: "walletUserId", width: 160 },
                { title: "结算编号", dataIndex: "settlementId", width: 180 },
                {
                  title: "结算状态",
                  dataIndex: "settlementStatus",
                  width: 130,
                  render: (value: string) => <Tag color={settlementStatusColor(value)}>{value}</Tag>
                },
                {
                  title: "奖励状态",
                  dataIndex: "rewardStatus",
                  width: 130,
                  render: (value: string | null) => <Tag color={value === "FAILED" ? "red" : "blue"}>{value || "-"}</Tag>
                },
                {
                  title: "对账状态",
                  dataIndex: "reconciliationStatus",
                  width: 130,
                  render: (value: string) => <Tag color={reconciliationStatusColor(value)}>{value || "-"}</Tag>
                },
                { title: "对账说明", dataIndex: "reconciliationMessage", width: 240, ellipsis: true },
                { title: "对账时间", dataIndex: "reconciledAt", width: 170 },
                { title: "金额", width: 120, render: (_, record: WalletSettlementRecord) => record.amount == null ? "-" : `${record.amount} ${record.currency}` },
                { title: "错误信息", dataIndex: "errorMessage", ellipsis: true },
                { title: "更新时间", dataIndex: "updatedAt", width: 170 }
              ]}
            />
          </Card>

          <Card bordered={false} className="governance-panel-card">
            <div className="section-title" style={{ marginBottom: 12 }}>结算单与发票导出</div>
            <Table
              rowKey="exportId"
              loading={loading}
              pagination={{ pageSize: 6 }}
              dataSource={filteredSettlementExports}
              columns={[
                { title: "导出编号", dataIndex: "exportId", width: 150 },
                {
                  title: "类型",
                  dataIndex: "exportType",
                  width: 130,
                  render: (value: string) => <Tag color={value === "INVOICE" ? "purple" : "blue"}>{value}</Tag>
                },
                { title: "账单", dataIndex: "statementId", width: 150, render: (value: string | null) => value || "-" },
                { title: "台账", dataIndex: "settlementRecordId", width: 150, render: (value: string | null) => value || "-" },
                { title: "伙伴机构", dataIndex: "partnerOrgId", width: 150, render: (value: string | null) => value || "-" },
                { title: "账期", dataIndex: "billPeriod", width: 100 },
                { title: "文件", dataIndex: "fileName", width: 230 },
                {
                  title: "状态",
                  dataIndex: "exportStatus",
                  width: 120,
                  render: (value: string) => <Tag color={value === "GENERATED" ? "green" : "gold"}>{value}</Tag>
                },
                { title: "发起人", dataIndex: "requesterName", width: 120 },
                { title: "生成时间", dataIndex: "generatedAt", width: 160 }
              ]}
            />
          </Card>

          <Card bordered={false} className="governance-panel-card">
            <div style={{ display: "flex", justifyContent: "space-between", alignItems: "center", marginBottom: 12 }}>
              <div>
                <div className="section-title">人工复核申请</div>
                <div className="section-caption">用户侧或伙伴侧提交的结算复核进入这里，由治理/财务角色统一处理。</div>
              </div>
              <Tag color={pendingSettlementReviewCount > 0 ? "gold" : "green"}>待处理 {pendingSettlementReviewCount}</Tag>
            </div>
            <Table
              rowKey="reviewRequestId"
              loading={loading}
              pagination={{ pageSize: 6 }}
              dataSource={filteredSettlementReviews}
              columns={[
                { title: "申请编号", dataIndex: "reviewRequestId", width: 170 },
                { title: "台账编号", dataIndex: "settlementRecordId", width: 150, render: (value: string | null) => value || "-" },
                { title: "伙伴机构", dataIndex: "partnerOrgId", width: 150, render: (value: string | null) => value || "-" },
                { title: "申请人", dataIndex: "requesterName", width: 120 },
                { title: "申请类型", dataIndex: "requesterType", width: 110 },
                {
                  title: "状态",
                  dataIndex: "reviewStatus",
                  width: 110,
                  render: (value: string) => <Tag color={reviewStatusColor(value)}>{value}</Tag>
                },
                { title: "原因", dataIndex: "reason", ellipsis: true },
                { title: "处理人", dataIndex: "reviewerName", width: 120, render: (value: string | null) => value || "-" },
                { title: "处理结果", dataIndex: "reviewResult", width: 120, render: (value: string | null) => value || "-" },
                { title: "申请时间", dataIndex: "createdAt", width: 170 },
                {
                  title: "操作",
                  key: "actions",
                  width: 160,
                  render: (_, record: WalletSettlementReviewRequest) => (
                    <Space>
                      <Button
                        size="small"
                        type="primary"
                        loading={saving}
                        disabled={record.reviewStatus !== "PENDING"}
                        onClick={() => void handleResolveSettlementReview(record, "APPROVED")}
                      >
                        通过
                      </Button>
                      <Button
                        size="small"
                        danger
                        loading={saving}
                        disabled={record.reviewStatus !== "PENDING"}
                        onClick={() => void handleResolveSettlementReview(record, "REJECTED")}
                      >
                        驳回
                      </Button>
                    </Space>
                  )
                }
              ]}
            />
          </Card>

          <Card bordered={false} className="governance-panel-card">
            <div style={{ display: "flex", justifyContent: "space-between", alignItems: "center", marginBottom: 12 }}>
              <div>
                <div className="section-title">异常申诉</div>
                <div className="section-caption">业务用户对钱包结算异常发起申诉后，由财务/钱包运营统一裁定。</div>
              </div>
              <Tag color={pendingSettlementAppealCount > 0 ? "gold" : "green"}>待处理 {pendingSettlementAppealCount}</Tag>
            </div>
            <Table
              rowKey="appealRequestId"
              loading={loading}
              pagination={{ pageSize: 6 }}
              dataSource={filteredSettlementAppeals}
              columns={[
                { title: "申诉编号", dataIndex: "appealRequestId", width: 170 },
                { title: "台账编号", dataIndex: "settlementRecordId", width: 150, render: (value: string | null) => value || "-" },
                { title: "账单编号", dataIndex: "statementId", width: 150, render: (value: string | null) => value || "-" },
                { title: "伙伴机构", dataIndex: "partnerOrgId", width: 150, render: (value: string | null) => value || "-" },
                { title: "申请人", dataIndex: "requesterName", width: 120 },
                {
                  title: "状态",
                  dataIndex: "appealStatus",
                  width: 110,
                  render: (value: string) => <Tag color={reviewStatusColor(value)}>{value}</Tag>
                },
                { title: "原因", dataIndex: "reason", ellipsis: true },
                { title: "处理人", dataIndex: "resolverName", width: 120, render: (value: string | null) => value || "-" },
                { title: "处理结果", dataIndex: "appealResult", width: 120, render: (value: string | null) => value || "-" },
                { title: "申请时间", dataIndex: "createdAt", width: 170 },
                {
                  title: "操作",
                  key: "actions",
                  width: 160,
                  render: (_, record: WalletSettlementAppealRequest) => (
                    <Space>
                      <Button
                        size="small"
                        type="primary"
                        loading={saving}
                        disabled={record.appealStatus !== "PENDING"}
                        onClick={() => void handleResolveSettlementAppeal(record, "APPROVED")}
                      >
                        通过
                      </Button>
                      <Button
                        size="small"
                        danger
                        loading={saving}
                        disabled={record.appealStatus !== "PENDING"}
                        onClick={() => void handleResolveSettlementAppeal(record, "REJECTED")}
                      >
                        驳回
                      </Button>
                    </Space>
                  )
                }
              ]}
            />
          </Card>

          <Row gutter={16}>
            <Col span={12}>
              <Card bordered={false} className="governance-panel-card">
                <div className="section-title" style={{ marginBottom: 12 }}>结算规则</div>
                <Table
                  rowKey="ruleId"
                  loading={loading}
                  pagination={{ pageSize: 5 }}
                  dataSource={filteredSettlementRules}
                  columns={[
                    { title: "规则", dataIndex: "ruleId", width: 140 },
                    { title: "伙伴机构", dataIndex: "partnerOrgId", width: 140, render: (value: string | null) => value || "GLOBAL" },
                    { title: "币种", dataIndex: "currency", width: 80 },
                    { title: "周期", dataIndex: "billCycle", width: 100 },
                    { title: "比例", dataIndex: "settlementRatioBps", width: 100, render: (value: number) => `${value / 100}%` },
                    {
                      title: "状态",
                      dataIndex: "status",
                      width: 100,
                      render: (value: string) => <Tag color={value === "ENABLED" ? "green" : "default"}>{value}</Tag>
                    },
                    {
                      title: "操作",
                      key: "actions",
                      width: 90,
                      render: (_, record: WalletSettlementRule) => (
                        <Button
                          size="small"
                          onClick={() => {
                            ruleForm.setFieldsValue(record);
                            setRuleModalOpen(true);
                          }}
                        >
                          编辑
                        </Button>
                      )
                    }
                  ]}
                />
              </Card>
            </Col>
            <Col span={12}>
              <Card bordered={false} className="governance-panel-card">
                <div className="section-title" style={{ marginBottom: 12 }}>三级钱包视图</div>
                <Table
                  rowKey={(record) => `${record.subjectType}-${record.subjectId}`}
                  loading={loading}
                  pagination={{ pageSize: 5 }}
                  dataSource={filteredSubjectWallets}
                  columns={[
                    {
                      title: "主体",
                      width: 170,
                      render: (_, record: WalletSubjectView) => (
                        <Space size={4} wrap>
                          <Tag color={subjectTypeColor(record.subjectType)}>{record.subjectType}</Tag>
                          <span>{record.subjectName}</span>
                        </Space>
                      )
                    },
                    { title: "伙伴机构", dataIndex: "partnerOrgId", width: 130, render: (value: string | null) => value || "-" },
                    { title: "钱包账号", dataIndex: "walletUserId", width: 150, render: (value: string | null) => value || "-" },
                    { title: "余额", width: 120, render: (_, record: WalletSubjectView) => `${record.balanceAmount} ${record.currency}` },
                    { title: "待处理", dataIndex: "pendingAmount", width: 100 },
                    { title: "异常", dataIndex: "exceptionAmount", width: 100 },
                    { title: "流水", dataIndex: "recordCount", width: 80 }
                  ]}
                />
              </Card>
            </Col>
          </Row>
        </Space>
      )
    }
  ];

  return (
    <ConsoleShell
      selectedKey="/governance"
      title="治理中心"
      subtitle="集中查看可信数据空间集成补偿、钱包结算和底座链路健康状态。"
      profile={profile}
    >
      <div className="governance-hero">
        <div>
          <div className="governance-eyebrow">TDS OPERATIONS</div>
          <h2>把底座联调的黑盒，摊平成可追踪的运行面板</h2>
          <p>目录同步、资产发布、交换发起、钱包结算都会留下补偿轨迹，治理中心用于快速发现断点并重新驱动任务。</p>
        </div>
        <Space>
          <Input.Search
            allowClear
            placeholder="搜索任务、业务编号、结算编号"
            style={{ width: 320 }}
            onSearch={setKeyword}
            onChange={(event) => setKeyword(event.target.value)}
          />
          <Button type="primary" icon={<ReloadOutlined />} onClick={() => void loadPage()}>
            刷新
          </Button>
        </Space>
      </div>

      <Row gutter={16} style={{ marginBottom: 16 }}>
        <Col span={4}>
          <MetricCard icon={<ThunderboltOutlined />} title="待关注补偿" value={retryRiskCount} suffix="个" />
        </Col>
        <Col span={4}>
          <MetricCard icon={<SafetyCertificateOutlined />} title="有效凭证" value={activeCredentialCount} suffix="张" />
        </Col>
        <Col span={4}>
          <MetricCard icon={<KeyOutlined />} title="STS 授权" value={activeStsCount} suffix="个" />
        </Col>
        <Col span={4}>
          <MetricCard icon={<ApiOutlined />} title="对账异常" value={settlementExceptionCount || settlementFailedCount} suffix="笔" />
        </Col>
        <Col span={4}>
          <MetricCard icon={<CloudServerOutlined />} title="健康检查" value={passedCheckCount} suffix="项通过" />
        </Col>
      </Row>

      <Tabs items={tabItems} />

      <Modal
        title="签发伙伴可信身份凭证"
        open={credentialModalOpen}
        confirmLoading={saving}
        onOk={() => void handleIssueCredential()}
        onCancel={() => {
          setCredentialModalOpen(false);
          credentialForm.resetFields();
        }}
      >
        <Form form={credentialForm} layout="vertical">
          <Form.Item name="partnerOrgId" label="伙伴机构编号" rules={[{ required: true, message: "请输入伙伴机构编号" }]}>
            <Input placeholder="例如 partner-org-001" />
          </Form.Item>
          <Form.Item name="credentialType" label="凭证类型" rules={[{ required: true, message: "请输入凭证类型" }]}>
            <Input />
          </Form.Item>
          <Form.Item name="vcFormat" label="VC 格式">
            <Input />
          </Form.Item>
          <Form.Item name="issuerDid" label="签发方 DID">
            <Input placeholder="为空时使用当前连接器 DID" />
          </Form.Item>
          <Form.Item name="expirationDate" label="过期时间">
            <Input placeholder="例如 2027-04-20T00:00:00" />
          </Form.Item>
          <Form.Item name="claimSummary" label="附加声明摘要">
            <Input.TextArea rows={3} placeholder="例如 企业认证通过、允许参与目录同步" />
          </Form.Item>
        </Form>
      </Modal>

      <Modal
        title="签发 STS 临时访问票据"
        open={stsModalOpen}
        confirmLoading={saving}
        onOk={() => void handleIssueStsToken()}
        onCancel={() => {
          setStsModalOpen(false);
          stsForm.resetFields();
        }}
      >
        <Form form={stsForm} layout="vertical">
          <Form.Item name="partnerOrgId" label="伙伴机构编号" rules={[{ required: true, message: "请输入伙伴机构编号" }]}>
            <Input placeholder="例如 partner-org-001" />
          </Form.Item>
          <Form.Item name="credentialId" label="凭证编号">
            <Input placeholder="为空时使用机构最新有效凭证" />
          </Form.Item>
          <Form.Item name="audience" label="访问对象" rules={[{ required: true, message: "请输入访问对象" }]}>
            <Input />
          </Form.Item>
          <Form.Item name="scope" label="访问范围">
            <Input />
          </Form.Item>
          <Form.Item name="ttlMinutes" label="有效期分钟数">
            <InputNumber min={1} max={1440} style={{ width: "100%" }} />
          </Form.Item>
        </Form>
      </Modal>

      <Modal
        title={templateForm.getFieldValue("templateId") ? "编辑策略合同模板" : "新增策略合同模板"}
        open={templateModalOpen}
        confirmLoading={saving}
        onOk={() => void handleSaveTemplate()}
        onCancel={() => {
          setTemplateModalOpen(false);
          templateForm.resetFields();
        }}
        okText="保存"
        cancelText="取消"
        width={720}
      >
        <Form form={templateForm} layout="vertical">
          <Form.Item name="templateId" hidden>
            <Input />
          </Form.Item>
          <Form.Item name="templateType" label="模板类型" rules={[{ required: true, message: "请选择模板类型" }]}>
            <Select
              options={[
                { label: "策略模板", value: "POLICY" },
                { label: "合同模板", value: "CONTRACT" }
              ]}
            />
          </Form.Item>
          <Form.Item name="templateCode" label="模板编码" rules={[{ required: true, message: "请输入模板编码" }]}>
            <Input placeholder="例如 POLICY_STANDARD_INTERNAL" />
          </Form.Item>
          <Form.Item name="templateName" label="模板名称" rules={[{ required: true, message: "请输入模板名称" }]}>
            <Input placeholder="例如 内部授权标准策略" />
          </Form.Item>
          <Form.Item name="description" label="模板说明">
            <Input.TextArea rows={3} placeholder="描述模板适用场景、审批要求和底座策略约束" />
          </Form.Item>
          <Form.Item name="templateContent" label="模板内容" rules={[{ required: true, message: "请输入模板内容" }]}>
            <Input.TextArea rows={7} placeholder='例如 {"permission":"use","constraint":[]}' />
          </Form.Item>
        </Form>
      </Modal>

      <Modal
        title="生成钱包账单"
        open={statementModalOpen}
        confirmLoading={saving}
        onOk={() => void handleGenerateStatement()}
        onCancel={() => {
          setStatementModalOpen(false);
          statementForm.resetFields();
        }}
        okText="生成"
        cancelText="取消"
      >
        <Form form={statementForm} layout="vertical">
          <Form.Item name="partnerOrgId" label="伙伴机构编号" rules={[{ required: true, message: "请输入伙伴机构编号" }]}>
            <Input placeholder="例如 partner-org-001" />
          </Form.Item>
          <Form.Item name="billPeriod" label="账期" rules={[{ required: true, message: "请输入账期" }]}>
            <Input placeholder="例如 202604" />
          </Form.Item>
          <Form.Item name="billCycle" label="结算周期" rules={[{ required: true, message: "请选择结算周期" }]}>
            <Select
              options={[
                { label: "月结", value: "MONTHLY" },
                { label: "周结", value: "WEEKLY" },
                { label: "日结", value: "DAILY" }
              ]}
            />
          </Form.Item>
          <Form.Item name="currency" label="币种" rules={[{ required: true, message: "请选择币种" }]}>
            <Select
              options={[
                { label: "POINT", value: "POINT" },
                { label: "CNY", value: "CNY" },
                { label: "TOKEN", value: "TOKEN" }
              ]}
            />
          </Form.Item>
        </Form>
      </Modal>

      <Modal
        title={ruleForm.getFieldValue("ruleId") ? "编辑钱包结算规则" : "新增钱包结算规则"}
        open={ruleModalOpen}
        confirmLoading={saving}
        onOk={() => void handleSaveSettlementRule()}
        onCancel={() => {
          setRuleModalOpen(false);
          ruleForm.resetFields();
        }}
        okText="保存"
        cancelText="取消"
      >
        <Form form={ruleForm} layout="vertical">
          <Form.Item name="ruleId" hidden>
            <Input />
          </Form.Item>
          <Form.Item name="partnerOrgId" label="伙伴机构编号">
            <Input placeholder="为空时作为全局规则" />
          </Form.Item>
          <Form.Item name="subjectType" label="主体类型" rules={[{ required: true, message: "请选择主体类型" }]}>
            <Select
              options={[
                { label: "机构钱包", value: "PARTNER_ORG" },
                { label: "用户钱包", value: "USER" },
                { label: "应用钱包", value: "APPLICATION" }
              ]}
            />
          </Form.Item>
          <Form.Item name="currency" label="币种" rules={[{ required: true, message: "请选择币种" }]}>
            <Select
              options={[
                { label: "POINT", value: "POINT" },
                { label: "CNY", value: "CNY" },
                { label: "TOKEN", value: "TOKEN" }
              ]}
            />
          </Form.Item>
          <Form.Item name="billCycle" label="结算周期" rules={[{ required: true, message: "请选择结算周期" }]}>
            <Select
              options={[
                { label: "月结", value: "MONTHLY" },
                { label: "周结", value: "WEEKLY" },
                { label: "日结", value: "DAILY" }
              ]}
            />
          </Form.Item>
          <Form.Item name="settlementRatioBps" label="分账比例 bps" rules={[{ required: true, message: "请输入分账比例" }]}>
            <InputNumber min={0} max={10000} style={{ width: "100%" }} />
          </Form.Item>
          <Form.Item name="minSettlementAmount" label="最低结算金额">
            <InputNumber min={0} precision={2} style={{ width: "100%" }} />
          </Form.Item>
          <Form.Item name="autoReconcileFlag" label="自动对账" valuePropName="checked">
            <Switch checkedChildren="开启" unCheckedChildren="关闭" />
          </Form.Item>
          <Form.Item name="multiCurrencyFlag" label="多币种" valuePropName="checked">
            <Switch checkedChildren="允许" unCheckedChildren="不允许" />
          </Form.Item>
          <Form.Item name="status" label="状态" rules={[{ required: true, message: "请选择状态" }]}>
            <Select
              options={[
                { label: "启用", value: "ENABLED" },
                { label: "停用", value: "DISABLED" }
              ]}
            />
          </Form.Item>
        </Form>
      </Modal>
    </ConsoleShell>
  );
}

function mergeCatalogAssets(records: CatalogAsset[]) {
  const assetMap = new Map<string, CatalogAsset>();
  records.forEach((item) => assetMap.set(item.assetId, item));
  return Array.from(assetMap.values());
}

function currentBillPeriod() {
  const now = new Date();
  return `${now.getFullYear()}${String(now.getMonth() + 1).padStart(2, "0")}`;
}

function MetricCard({ icon, title, value, suffix }: { icon: ReactNode; title: string; value: number; suffix: string }) {
  return (
    <Card bordered={false} className="governance-metric-card">
      <Space align="center" size={14}>
        <div className="governance-metric-icon">{icon}</div>
        <Statistic title={title} value={value} suffix={suffix} valueStyle={{ color: "#1D2129", fontSize: 28, fontWeight: 600 }} />
      </Space>
    </Card>
  );
}

function HealthMiniCard({ title, value, tone }: { title: string; value: string | number; tone: string }) {
  return (
    <div className="health-mini-card">
      <span>{title}</span>
      <strong style={{ color: tone }}>{value}</strong>
    </div>
  );
}

function functionalCheckStatusColor(status?: string | null) {
  if (status === "PASS") {
    return "green";
  }
  if (status === "FAIL") {
    return "red";
  }
  if (status === "WARN") {
    return "gold";
  }
  return "default";
}

function counterLabel(key: string) {
  const labels: Record<string, string> = {
    databaseProbe: "数据库探针",
    tenants: "租户",
    employees: "员工",
    partners: "伙伴机构",
    catalogAssets: "目录资产",
    policyContractTemplates: "策略合同模板",
    applicationOrders: "申请单",
    assetPublishOrders: "发布单",
    workflowTasks: "审批任务",
    subscriptionTasks: "订阅任务",
    integrationRetryTasks: "补偿任务",
    outboxEvents: "Outbox事件",
    deadLetterTasks: "死信任务",
    qualityCheckedAssets: "已质检资产",
    walletSettlementRecords: "结算台账",
    reconciliationExceptions: "对账异常",
    dcpBoundGrants: "DCP绑定授权",
    mfaChallenges: "MFA挑战",
    failedIntegrationAudits: "失败集成审计",
    lockedEmployees: "锁定员工",
    lockedPartnerUsers: "锁定伙伴用户",
    legacyPasswordAccounts: "待升级密码账号"
  };
  return labels[key] || key;
}

function retryStatusColor(status: string) {
  if (status === "SUCCESS") {
    return "green";
  }
  if (status === "GAVE_UP" || status === "FAILED") {
    return "red";
  }
  if (status === "PROCESSING") {
    return "blue";
  }
  return "gold";
}

function settlementStatusColor(status: string) {
  if (["RECORDED", "SUCCESS", "SETTLED"].includes(status)) {
    return "green";
  }
  if (status === "FAILED") {
    return "red";
  }
  return "gold";
}

function reconciliationStatusColor(status: string) {
  if (status === "MATCHED") {
    return "green";
  }
  if (status === "EXCEPTION") {
    return "red";
  }
  if (status === "MANUAL_REVIEW") {
    return "gold";
  }
  return "blue";
}

function reviewStatusColor(status: string) {
  if (status === "RESOLVED" || status === "APPROVED") {
    return "green";
  }
  if (status === "REJECTED") {
    return "red";
  }
  return "gold";
}

function subjectTypeColor(subjectType: string) {
  if (subjectType === "PARTNER_ORG") {
    return "blue";
  }
  if (subjectType === "USER") {
    return "green";
  }
  return "cyan";
}

function formatCredentialExpiry(expirationDate: string | null) {
  if (!expirationDate) {
    return { shortLabel: "未配置", color: "default" };
  }
  const expiration = new Date(expirationDate);
  if (Number.isNaN(expiration.getTime())) {
    return { shortLabel: "异常", color: "red" };
  }
  const today = new Date();
  today.setHours(0, 0, 0, 0);
  expiration.setHours(0, 0, 0, 0);
  const daysLeft = Math.ceil((expiration.getTime() - today.getTime()) / 86_400_000);
  if (daysLeft < 0) {
    return { shortLabel: "已过期", color: "red" };
  }
  if (daysLeft <= 7) {
    return { shortLabel: `${daysLeft} 天`, color: "red" };
  }
  if (daysLeft <= 30) {
    return { shortLabel: `${daysLeft} 天`, color: "gold" };
  }
  return { shortLabel: `${daysLeft} 天`, color: "green" };
}

function qualityStatusColor(status?: string | null) {
  if (status === "PASS") {
    return "green";
  }
  if (status === "WARN") {
    return "gold";
  }
  if (status === "FAIL") {
    return "red";
  }
  return "default";
}

function dcpProofStatusColor(status?: string | null) {
  if (status === "BOUND") {
    return "green";
  }
  if (status === "FAILED" || status === "EXPIRED") {
    return "red";
  }
  return "gold";
}

function trustStatusColor(status: string) {
  if (status === "TRUSTED") {
    return "green";
  }
  if (status === "DISABLED" || status === "UNTRUSTED") {
    return "red";
  }
  return "gold";
}

function credentialStatusColor(status: string) {
  if (["ACTIVE", "VALID", "SYNCED", "ISSUED"].includes(status)) {
    return "green";
  }
  if (status?.includes("REVOKED")) {
    return "red";
  }
  if (status?.includes("FAILED")) {
    return "volcano";
  }
  return "gold";
}

function verifyStatusColor(status: string | null) {
  if (["VALID", "LOCAL_VALID"].includes(status || "")) {
    return "green";
  }
  if ((status || "").includes("REVOKED") || (status || "").includes("INVALID")) {
    return "red";
  }
  return "gold";
}

function governanceStatusColor(status: string) {
  if (status === "ACTIVE") {
    return "green";
  }
  if (status === "FROZEN") {
    return "orange";
  }
  if (status === "OFFLINE") {
    return "red";
  }
  return "default";
}

function governanceStatusText(status: string) {
  if (status === "ACTIVE") {
    return "正常";
  }
  if (status === "FROZEN") {
    return "冻结";
  }
  if (status === "OFFLINE") {
    return "下线";
  }
  return status || "-";
}

function applyStatusText(status: string) {
  if (status === "OPEN") {
    return "开放申请";
  }
  if (status === "APPROVAL_REQUIRED") {
    return "需审批";
  }
  if (status === "CLOSED") {
    return "暂停申请";
  }
  return status || "-";
}
