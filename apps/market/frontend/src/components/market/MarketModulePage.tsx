"use client";

import {
  ApiOutlined,
  CheckCircleOutlined,
  CloudSyncOutlined,
  FileProtectOutlined,
  PlayCircleOutlined,
  ReloadOutlined,
  SafetyCertificateOutlined,
  StopOutlined,
  SyncOutlined
} from "@ant-design/icons";
import { App, Button, Card, Col, Descriptions, Empty, Input, Row, Space, Statistic, Table, Tabs, Tag, Typography } from "antd";
import type { ColumnsType } from "antd/es/table";
import { useEffect, useMemo, useState } from "react";
import { MarketShell } from "@/components/layout/MarketShell";
import { marketApi } from "@/lib/api/market";
import { hasAdminToken } from "@/lib/auth";
import {
  AuditRecord,
  AuditArchiveRecord,
  BillingRecord,
  CatalogSnapshot,
  CredentialSnapshot,
  ExchangeStatusEvent,
  ListingPublishWorkflow,
  MarketConnector,
  MarketListing,
  MarketOrder,
  OrderApprovalPolicy,
  Organization,
  OrgIssuerAuthorization,
  Overview,
  ProductionReadiness,
  SettlementSnapshot,
  StsGrantSnapshot,
  SubjectCredentialBinding,
  WalletProjection,
  WalletSnapshot
} from "@/lib/types";

type Mode = "dashboard" | "listings" | "connectors" | "organizations" | "orders" | "identity" | "billing" | "audit";

const PAGE_META: Record<Mode, { title: string; subtitle: string }> = {
  dashboard: {
    title: "数据市场后台管理",
    subtitle: "管理入驻企业、Connector 运维、资产治理、订单监管、结算和全局审计。"
  },
  listings: {
    title: "资产治理",
    subtitle: "汇聚多个入驻企业 Connector 的资产介绍，面向个人、企业和伙伴提供申请入口。"
  },
  connectors: {
    title: "Connector 注册中心",
    subtitle: "纳管 Connector DID、VC、协议地址、健康状态和 Catalog 同步。"
  },
  organizations: {
    title: "入驻企业与组织",
    subtitle: "管理平台账号背后的企业、伙伴机构、个人主体和组织可信身份。"
  },
  orders: {
    title: "订单监管",
    subtitle: "跟踪申请、审批、STS、合同谈判、传输、账单和交付状态。"
  },
  identity: {
    title: "可信身份中心",
    subtitle: "治理组织 VC、Connector VC、账号 VC 和短期 STS 访问授权。"
  },
  billing: {
    title: "平台结算",
    subtitle: "展示市场订单账单、钱包结算引用和对账状态。"
  },
  audit: {
    title: "全局审计",
    subtitle: "串联账号、组织、Connector、资产、订单、交换和结算的审计轨迹。"
  }
};

function promptRequired(label: string) {
  const value = globalThis.window?.prompt(label)?.trim();
  if (!value) {
    throw new Error(`${label} 不能为空`);
  }
  return value;
}

export function MarketModulePage({ mode }: { mode: Mode }) {
  const { message } = App.useApp();
  const [loading, setLoading] = useState(false);
  const [keyword, setKeyword] = useState("");
  const [overview, setOverview] = useState<Overview | null>(null);
  const [readiness, setReadiness] = useState<ProductionReadiness | null>(null);
  const [organizations, setOrganizations] = useState<Organization[]>([]);
  const [connectors, setConnectors] = useState<MarketConnector[]>([]);
  const [catalogSnapshots, setCatalogSnapshots] = useState<CatalogSnapshot[]>([]);
  const [listings, setListings] = useState<MarketListing[]>([]);
  const [listingReviews, setListingReviews] = useState<ListingPublishWorkflow[]>([]);
  const [approvalPolicies, setApprovalPolicies] = useState<OrderApprovalPolicy[]>([]);
  const [orders, setOrders] = useState<MarketOrder[]>([]);
  const [exchangeEvents, setExchangeEvents] = useState<ExchangeStatusEvent[]>([]);
  const [credentials, setCredentials] = useState<CredentialSnapshot[]>([]);
  const [stsGrants, setStsGrants] = useState<StsGrantSnapshot[]>([]);
  const [issuerAuthorizations, setIssuerAuthorizations] = useState<OrgIssuerAuthorization[]>([]);
  const [subjectBindings, setSubjectBindings] = useState<SubjectCredentialBinding[]>([]);
  const [walletProjections, setWalletProjections] = useState<WalletProjection[]>([]);
  const [walletSnapshots, setWalletSnapshots] = useState<WalletSnapshot[]>([]);
  const [settlementSnapshots, setSettlementSnapshots] = useState<SettlementSnapshot[]>([]);
  const [billing, setBilling] = useState<BillingRecord[]>([]);
  const [audit, setAudit] = useState<AuditRecord[]>([]);
  const [auditArchives, setAuditArchives] = useState<AuditArchiveRecord[]>([]);

  useEffect(() => {
    if (hasAdminToken()) {
      void loadData();
    }
  }, [mode]);

  async function loadData(search = keyword) {
    setLoading(true);
    try {
      if (mode === "dashboard") {
        const [overviewRecord, readinessRecord] = await Promise.all([marketApi.overview(), marketApi.productionReadiness()]);
        setOverview(overviewRecord);
        setReadiness(readinessRecord);
      }
      if (mode === "organizations") {
        setOrganizations((await marketApi.organizations(search)).records);
      }
      if (mode === "connectors") {
        const [connectorPage, snapshotRecords] = await Promise.all([marketApi.connectors(search), marketApi.catalogSnapshots()]);
        setConnectors(connectorPage.records);
        setCatalogSnapshots(snapshotRecords);
      }
      if (mode === "listings") {
        const [listingPage, reviewRecords, policyRecords] = await Promise.all([
          marketApi.listings(search),
          marketApi.listingReviews(),
          marketApi.approvalPolicies()
        ]);
        setListings(listingPage.records);
        setListingReviews(reviewRecords);
        setApprovalPolicies(policyRecords);
      }
      if (mode === "orders") {
        const orderRecords = (await marketApi.orders(search)).records;
        setOrders(orderRecords);
        setExchangeEvents((await Promise.all(orderRecords.map((order) => marketApi.exchangeEvents(order.orderId)))).flat());
      }
      if (mode === "identity") {
        const [credentialRecords, stsRecords, walletRecords, authorizationRecords, bindingRecords] = await Promise.all([
          marketApi.credentials(),
          marketApi.stsGrants(),
          marketApi.wallet(),
          marketApi.issuerAuthorizations(),
          marketApi.subjectBindings()
        ]);
        setCredentials(credentialRecords);
        setStsGrants(stsRecords);
        setWalletProjections(walletRecords);
        setIssuerAuthorizations(authorizationRecords);
        setSubjectBindings(bindingRecords);
      }
      if (mode === "billing") {
        const [billingPage, walletSnapshotRecords, settlementSnapshotRecords] = await Promise.all([
          marketApi.billing(search),
          marketApi.walletSnapshots(),
          marketApi.settlementSnapshots()
        ]);
        setBilling(billingPage.records);
        setWalletSnapshots(walletSnapshotRecords);
        setSettlementSnapshots(settlementSnapshotRecords);
      }
      if (mode === "audit") {
        const [auditPage, archiveRecords] = await Promise.all([marketApi.audit(search), marketApi.auditArchives()]);
        setAudit(auditPage.records);
        setAuditArchives(archiveRecords);
      }
    } catch (error) {
      message.error(error instanceof Error ? error.message : "数据加载失败");
    } finally {
      setLoading(false);
    }
  }

  async function runAction(action: () => Promise<unknown>, success: string) {
    try {
      await action();
      message.success(success);
      await loadData();
    } catch (error) {
      message.error(error instanceof Error ? error.message : "操作失败");
    }
  }

  const meta = PAGE_META[mode];

  return (
    <MarketShell title={meta.title} subtitle={meta.subtitle}>
      {mode !== "dashboard" && (
        <div className="market-toolbar">
          <Input.Search
            placeholder="搜索名称、DID、Connector、订单或业务编号"
            value={keyword}
            allowClear
            enterButton
            onChange={(event) => setKeyword(event.target.value)}
            onSearch={(value) => loadData(value)}
          />
          <Button icon={<ReloadOutlined />} onClick={() => loadData()} loading={loading}>
            刷新
          </Button>
        </div>
      )}
      {mode === "dashboard" && <DashboardView overview={overview} readiness={readiness} loading={loading} reload={() => loadData()} />}
      {mode === "organizations" && (
        <OrganizationsView
          loading={loading}
          records={organizations}
          onApprove={(id) => runAction(() => marketApi.approveOrganization(id), "入驻企业已激活")}
          onSuspend={(id) => runAction(() => marketApi.suspendOrganization(id), "组织已暂停")}
          onGrantIssuer={(id) => runAction(() => marketApi.grantIssuerAuthorization(id), "企业身份颁发权已授予")}
        />
      )}
      {mode === "connectors" && (
        <ConnectorsView
          loading={loading}
          records={connectors}
          catalogSnapshots={catalogSnapshots}
          onHealth={(id) => runAction(() => marketApi.healthCheck(id), "健康检查完成")}
          onChallenge={(id) =>
            runAction(async () => {
              await marketApi.challengeConnector(id);
              await marketApi.verifyChallenge(id);
            }, "Connector DID / endpoint 握手通过")
          }
          onIssue={(id) => runAction(() => marketApi.issueConnectorCredential(id), "Connector VC 已签发")}
          onSync={(id) => runAction(() => marketApi.syncCatalog(id), "Catalog 同步完成")}
          onSuspend={(id) => runAction(() => marketApi.suspendConnector(id), "Connector 已暂停")}
          onActivate={(id) => runAction(() => marketApi.activateConnector(id), "Connector 已激活")}
        />
      )}
      {mode === "listings" && (
        <ListingsView
          loading={loading}
          records={listings}
          workflows={listingReviews}
          approvalPolicies={approvalPolicies}
          onApproveMarket={(id) => runAction(() => marketApi.approveListing(id), "市场审核通过，已校验企业 Catalog 资产并同步详情")}
          onRejectMarket={(id) => runAction(() => marketApi.rejectListing(id), "市场审核已驳回")}
          onSetOpen={(id) => runAction(() => marketApi.upsertApprovalPolicy(id, "OPEN"), "资产已配置为免审批")}
          onSetApprovalRequired={(id) => runAction(() => marketApi.upsertApprovalPolicy(id, "APPROVAL_REQUIRED"), "资产已配置为需审批")}
          onRetryCreateAsset={(id) => runAction(() => marketApi.retryCreateAsset(id), "企业 Catalog 资产校验已重试")}
          onRetryDetailSync={(id) => runAction(() => marketApi.retryDetailSync(id), "企业端详情同步已重试")}
          onFreeze={(id) => runAction(() => marketApi.freezeListing(id), "资产已冻结")}
          onRestore={(id) => runAction(() => marketApi.restoreListing(id), "资产已恢复")}
          onOffline={(id) => runAction(() => marketApi.offlineListing(id), "资产已下线")}
        />
      )}
      {mode === "orders" && (
        <OrdersView
          loading={loading}
          records={orders}
          exchangeEvents={exchangeEvents}
          onApprove={(id) => runAction(() => marketApi.approveOrder(id), "订单已审批通过")}
          onIssue={(id) => runAction(() => marketApi.issueOrderSts(id), "订单 STS 已签发")}
          onExchange={(id) => runAction(() => marketApi.startExchange(id), "交换已完成")}
          onReject={(id) => runAction(() => marketApi.rejectOrder(id), "订单已驳回")}
        />
      )}
      {mode === "identity" && (
        <IdentityView
          loading={loading}
          credentials={credentials}
          stsGrants={stsGrants}
          issuerAuthorizations={issuerAuthorizations}
          subjectBindings={subjectBindings}
          walletProjections={walletProjections}
          onIssueConnector={() =>
            runAction(() => marketApi.issueCredential("CONNECTOR", promptRequired("请输入需要签发 VC 的 Connector ID")), "Connector 凭证已签发")
          }
          onIssueSubjectBinding={() =>
            runAction(
              () =>
                marketApi.issueSubjectBinding(
                  promptRequired("请输入签发企业 orgId"),
                  promptRequired("请输入被签发账号 accountId"),
                  promptRequired("请输入被代表主体 orgId")
                ),
              "用户企业身份已签发"
            )
          }
          onRevokeIssuer={(id) => runAction(() => marketApi.revokeIssuerAuthorization(id), "企业身份颁发权已撤销")}
          onRevokeSubjectBinding={(id) => runAction(() => marketApi.revokeSubjectBinding(id), "用户身份绑定已撤销")}
          onRevokeCredential={(id) => runAction(() => marketApi.revokeCredential(id), "凭证已撤销")}
          onRevokeSts={(id) => runAction(() => marketApi.revokeSts(id), "STS 已撤销")}
        />
      )}
      {mode === "billing" && <BillingView loading={loading} records={billing} walletSnapshots={walletSnapshots} settlementSnapshots={settlementSnapshots} />}
      {mode === "audit" && (
        <AuditView
          loading={loading}
          records={audit}
          archives={auditArchives}
          onArchive={() => runAction(() => marketApi.archiveAuditTrail(), "审计哈希链归档已生成")}
        />
      )}
    </MarketShell>
  );
}

function DashboardView({
  overview,
  readiness,
  loading,
  reload
}: {
  overview: Overview | null;
  readiness: ProductionReadiness | null;
  loading: boolean;
  reload: () => void;
}) {
  if (!overview && !loading) {
    return <Empty description="暂无市场概览" />;
  }
  return (
    <Space direction="vertical" size={18} className="market-stack">
      <div className="hero-band">
        <div>
          <div className="hero-eyebrow">Federated Data Asset Market</div>
          <Typography.Title level={1}>数据市场后台管理控制台</Typography.Title>
          <Typography.Paragraph>
            统一纳管入驻企业、Connector 运维、资产治理、订单监管、STS 授权、交换执行、平台结算和全局审计。
          </Typography.Paragraph>
        </div>
        <Button type="primary" icon={<SyncOutlined />} onClick={reload} loading={loading}>
          刷新市场态势
        </Button>
      </div>
      <Row gutter={[16, 16]}>
        {(overview?.metrics || []).map((item) => (
          <Col xs={24} sm={12} xl={6} key={item.label}>
            <Card className="metric-tile">
              <Statistic title={item.label} value={item.value} />
              <Tag color={statusColor(item.status)}>{item.trend}</Tag>
            </Card>
          </Col>
        ))}
      </Row>
      <ReadinessPanel readiness={readiness} loading={loading} />
      <Row gutter={[16, 16]}>
        <Col xs={24} xl={14}>
          <Card title="热门市场资产" className="market-panel">
            <ListingsView records={overview?.hotListings || []} loading={loading} compact />
          </Card>
        </Col>
        <Col xs={24} xl={10}>
          <Card title="Connector 健康" className="market-panel">
            <ConnectorsView records={overview?.connectorHealth || []} loading={loading} compact />
          </Card>
        </Col>
      </Row>
    </Space>
  );
}

function ReadinessPanel({ readiness, loading }: { readiness: ProductionReadiness | null; loading: boolean }) {
  const gapColumns: ColumnsType<ProductionReadiness["gaps"][number]> = [
    { title: "能力", dataIndex: "capabilityName", render: (text, row) => <EntityTitle title={text} subtitle={row.capabilityCode} /> },
    { title: "状态", dataIndex: "status", render: statusTag },
    { title: "配置键", dataIndex: "envKey", render: (value) => <Typography.Text code>{value || "-"}</Typography.Text> },
    { title: "当前证据", dataIndex: "evidence" },
    { title: "生产动作", dataIndex: "nextAction" },
    { title: "整改提示", dataIndex: "remediationHint" }
  ];
  return (
    <Card title="生产就绪与外部服务边界" className="market-panel">
      <Space direction="vertical" size={14} className="market-stack">
        <Space wrap>
          <Tag color={readiness?.summary === "READY" ? "success" : "warning"}>{readiness?.summary || "CHECKING"}</Tag>
          <Tag>持久化：{readiness?.persistenceMode || "-"}</Tag>
          <Tag color="gold">{readiness?.walletSettlementStatus || "可信空间钱包状态待检查"}</Tag>
        </Space>
        <Typography.Paragraph>
          市场后台展示生产就绪清单，明确 SSO、identity-service、trusted-space/base 钱包状态接口等外部生产接入边界。
          市场侧当前保存的是身份、STS、钱包、交易和账单结算镜像，不替代权威身份服务或可信数据空间底座事实源。
        </Typography.Paragraph>
        <Table
          rowKey="capabilityCode"
          size="small"
          pagination={false}
          columns={gapColumns}
          dataSource={readiness?.gaps?.length ? readiness.gaps : readiness?.capabilities || []}
          loading={loading}
          scroll={{ x: 980 }}
        />
      </Space>
    </Card>
  );
}

function OrganizationsView({
  records,
  loading,
  onApprove,
  onSuspend,
  onGrantIssuer
}: {
  records: Organization[];
  loading: boolean;
  onApprove: (id: string) => void;
  onSuspend: (id: string) => void;
  onGrantIssuer?: (id: string) => void;
}) {
  const columns: ColumnsType<Organization> = [
    { title: "组织", dataIndex: "orgName", render: (text, row) => <EntityTitle title={text} subtitle={row.orgId} /> },
    { title: "类型", dataIndex: "orgType", render: tag },
    { title: "DID", dataIndex: "did", ellipsis: true },
    { title: "身份", dataIndex: "identityStatus", render: statusTag },
    { title: "VC", dataIndex: "vcStatus", render: statusTag },
    { title: "入驻", dataIndex: "onboardingStatus", render: statusTag },
    {
      title: "操作",
      fixed: "right",
      render: (_, row) => (
        <Space>
          <Button size="small" icon={<CheckCircleOutlined />} onClick={() => onApprove(row.orgId)}>
            激活
          </Button>
          <Button size="small" icon={<SafetyCertificateOutlined />} onClick={() => onGrantIssuer?.(row.orgId)}>
            授权颁发
          </Button>
          <Button size="small" icon={<StopOutlined />} onClick={() => onSuspend(row.orgId)}>
            暂停
          </Button>
        </Space>
      )
    }
  ];
  return <Table rowKey="orgId" columns={columns} dataSource={records} loading={loading} scroll={{ x: 980 }} />;
}

function ConnectorsView({
  records,
  loading,
  compact,
  catalogSnapshots = [],
  onHealth,
  onChallenge,
  onIssue,
  onSync,
  onSuspend,
  onActivate
}: {
  records: MarketConnector[];
  loading: boolean;
  compact?: boolean;
  catalogSnapshots?: CatalogSnapshot[];
  onHealth?: (id: string) => void;
  onChallenge?: (id: string) => void;
  onIssue?: (id: string) => void;
  onSync?: (id: string) => void;
  onSuspend?: (id: string) => void;
  onActivate?: (id: string) => void;
}) {
  const columns: ColumnsType<MarketConnector> = [
    { title: "Connector", dataIndex: "connectorName", render: (text, row) => <EntityTitle title={text} subtitle={row.connectorId} /> },
    { title: "归属企业", dataIndex: "ownerOrgName" },
    { title: "DID", dataIndex: "connectorDid", ellipsis: true },
    { title: "部署", dataIndex: "deploymentMode", render: tag },
    { title: "健康", dataIndex: "healthStatus", render: statusTag },
    { title: "可信", dataIndex: "trustStatus", render: statusTag },
    { title: "状态", dataIndex: "status", render: statusTag }
  ];
  if (!compact) {
    columns.push({
      title: "操作",
      fixed: "right",
      render: (_, row) => (
        <Space>
          <Button size="small" icon={<ApiOutlined />} onClick={() => onHealth?.(row.connectorId)}>
            探测
          </Button>
          <Button size="small" onClick={() => onChallenge?.(row.connectorId)}>
            握手
          </Button>
          <Button size="small" icon={<SafetyCertificateOutlined />} onClick={() => onIssue?.(row.connectorId)}>
            VC
          </Button>
          <Button size="small" icon={<CloudSyncOutlined />} onClick={() => onSync?.(row.connectorId)}>
            同步
          </Button>
          <Button size="small" onClick={() => onActivate?.(row.connectorId)}>
            激活
          </Button>
          <Button size="small" danger onClick={() => onSuspend?.(row.connectorId)}>
            暂停
          </Button>
        </Space>
      )
    });
  }
  const snapshotColumns: ColumnsType<CatalogSnapshot> = [
    { title: "快照", dataIndex: "snapshotId", render: (text, row) => <EntityTitle title={text} subtitle={row.connectorId} /> },
    { title: "状态", dataIndex: "syncStatus", render: statusTag },
    { title: "Payload Hash", dataIndex: "payloadHash" },
    { title: "来源", dataIndex: "sourceUrl", ellipsis: true },
    { title: "时间", dataIndex: "capturedAt", render: formatDate }
  ];
  const connectorTable = (
    <Table rowKey="connectorId" columns={columns} dataSource={records} loading={loading} pagination={compact ? false : undefined} scroll={{ x: 1080 }} />
  );
  if (compact) {
    return connectorTable;
  }
  return (
    <Space direction="vertical" className="market-stack">
      {connectorTable}
      <Card className="market-panel" title="Catalog 原始快照">
        <Table rowKey="snapshotId" columns={snapshotColumns} dataSource={catalogSnapshots} loading={loading} scroll={{ x: 980 }} />
      </Card>
    </Space>
  );
}

function ListingsView({
  records,
  loading,
  compact,
  workflows = [],
  approvalPolicies = [],
  onApply,
  onApproveMarket,
  onRejectMarket,
  onSetOpen,
  onSetApprovalRequired,
  onRetryCreateAsset,
  onRetryDetailSync,
  onFreeze,
  onRestore,
  onOffline
}: {
  records: MarketListing[];
  loading: boolean;
  compact?: boolean;
  workflows?: ListingPublishWorkflow[];
  approvalPolicies?: OrderApprovalPolicy[];
  onApply?: (listing: MarketListing) => void;
  onApproveMarket?: (id: string) => void;
  onRejectMarket?: (id: string) => void;
  onSetOpen?: (id: string) => void;
  onSetApprovalRequired?: (id: string) => void;
  onRetryCreateAsset?: (id: string) => void;
  onRetryDetailSync?: (id: string) => void;
  onFreeze?: (id: string) => void;
  onRestore?: (id: string) => void;
  onOffline?: (id: string) => void;
}) {
  const workflowByListingId = useMemo(
    () => new Map(workflows.map((workflow) => [workflow.listingId, workflow])),
    [workflows]
  );
  const policyByListingId = useMemo(
    () => new Map(approvalPolicies.map((policy) => [policy.listingId, policy])),
    [approvalPolicies]
  );
  const columns: ColumnsType<MarketListing> = [
    {
      title: "资产",
      dataIndex: "title",
      render: (text, row) => (
        <div className="listing-title-cell">
          <EntityTitle title={text} subtitle={`${row.providerOrgName} / ${row.assetId}`} />
          <Space wrap>
            {row.tags.map((item) => (
              <Tag key={item}>{item}</Tag>
            ))}
          </Space>
        </div>
      )
    },
    { title: "主题", dataIndex: "themeDomain", render: tag },
    { title: "敏感级别", dataIndex: "sensitivityLevel", render: tag },
    { title: "价格", dataIndex: "pricingMode", render: tag },
    { title: "申请", dataIndex: "applyMode", render: tag },
    { title: "可见性", dataIndex: "visibility", render: tag },
    { title: "状态", dataIndex: "listingStatus", render: statusTag }
  ];
  if (!compact) {
    columns.push(
      {
        title: "审批策略",
        render: (_, row) => statusTag(policyByListingId.get(row.listingId)?.approvalMode || row.applyMode)
      },
      {
        title: "企业审批",
        render: (_, row) => statusTag(workflowByListingId.get(row.listingId)?.enterpriseApprovalStatus || "-")
      },
      {
        title: "市场审核",
        render: (_, row) => statusTag(workflowByListingId.get(row.listingId)?.marketReviewStatus || "-")
      },
      {
        title: "可信空间",
        render: (_, row) => statusTag(workflowByListingId.get(row.listingId)?.trustedSpaceStatus || "-")
      },
      {
        title: "详情同步",
        render: (_, row) => statusTag(workflowByListingId.get(row.listingId)?.detailSyncStatus || "-")
      }
    );
    columns.push({
      title: "操作",
      fixed: "right",
      render: (_, row) => {
        const workflow = workflowByListingId.get(row.listingId);
        return (
          <Space>
            {onApply && (
              <Button size="small" type="primary" icon={<PlayCircleOutlined />} onClick={() => onApply(row)}>
                申请并交换
              </Button>
            )}
            {workflow && onApproveMarket && (
              <Button size="small" type="primary" onClick={() => onApproveMarket(row.listingId)}>
                市场通过
              </Button>
            )}
            {workflow && onRejectMarket && (
              <Button size="small" danger onClick={() => onRejectMarket(row.listingId)}>
                审核驳回
              </Button>
            )}
            <Button size="small" onClick={() => onSetOpen?.(row.listingId)}>
              免审批
            </Button>
            <Button size="small" onClick={() => onSetApprovalRequired?.(row.listingId)}>
              需审批
            </Button>
            {workflow && onRetryCreateAsset && (
              <Button size="small" icon={<CloudSyncOutlined />} onClick={() => onRetryCreateAsset(row.listingId)}>
                重试校验
              </Button>
            )}
            {workflow && onRetryDetailSync && (
              <Button size="small" icon={<SyncOutlined />} onClick={() => onRetryDetailSync(row.listingId)}>
                重试详情
              </Button>
            )}
            <Button size="small" onClick={() => onFreeze?.(row.listingId)}>
              冻结
            </Button>
            <Button size="small" onClick={() => onRestore?.(row.listingId)}>
              恢复
            </Button>
            <Button size="small" danger onClick={() => onOffline?.(row.listingId)}>
              下线
            </Button>
          </Space>
        );
      }
    });
  }
  return <Table rowKey="listingId" columns={columns} dataSource={records} loading={loading} pagination={compact ? false : undefined} scroll={{ x: 1180 }} />;
}

function OrdersView({
  records,
  loading,
  exchangeEvents = [],
  onApprove,
  onIssue,
  onExchange,
  onReject
}: {
  records: MarketOrder[];
  loading: boolean;
  exchangeEvents?: ExchangeStatusEvent[];
  onApprove: (id: string) => void;
  onIssue: (id: string) => void;
  onExchange: (id: string) => void;
  onReject: (id: string) => void;
}) {
  const terminalExchange = (status: string) => ["COMPLETED", "FAILED", "CANCELLED"].includes(status);
  const columns: ColumnsType<MarketOrder> = [
    { title: "订单", dataIndex: "orderId", render: (text, row) => <EntityTitle title={text} subtitle={row.assetTitle} /> },
    { title: "消费主体", dataIndex: "consumerOrgName" },
    { title: "Consumer", dataIndex: "consumerConnectorId" },
    { title: "Provider", dataIndex: "providerConnectorId" },
    { title: "审批", dataIndex: "approvalStatus", render: statusTag },
    { title: "信任", dataIndex: "trustStatus", render: statusTag },
    { title: "交换", dataIndex: "exchangeStatus", render: statusTag },
    { title: "账单", dataIndex: "billingStatus", render: statusTag },
    {
      title: "操作",
      fixed: "right",
      render: (_, row) => (
        <Space>
          <Button size="small" disabled={row.approvalStatus === "APPROVED" || row.approvalStatus === "REJECTED"} onClick={() => onApprove(row.orderId)}>
            审批
          </Button>
          <Button
            size="small"
            icon={<FileProtectOutlined />}
            disabled={row.approvalStatus !== "APPROVED" || row.trustStatus !== "VALID" || Boolean(row.stsGrantId)}
            onClick={() => onIssue(row.orderId)}
          >
            STS
          </Button>
          <Button
            size="small"
            type="primary"
            icon={<PlayCircleOutlined />}
            disabled={row.approvalStatus !== "APPROVED" || row.trustStatus !== "VALID" || !row.stsGrantId || terminalExchange(row.exchangeStatus)}
            onClick={() => onExchange(row.orderId)}
          >
            交换
          </Button>
          <Button size="small" danger disabled={row.approvalStatus === "REJECTED" || terminalExchange(row.exchangeStatus)} onClick={() => onReject(row.orderId)}>
            驳回
          </Button>
        </Space>
      )
    }
  ];
  const eventColumns: ColumnsType<ExchangeStatusEvent> = [
    { title: "事件", dataIndex: "eventId", render: (text, row) => <EntityTitle title={text} subtitle={row.orderId} /> },
    { title: "状态", dataIndex: "exchangeStatus", render: statusTag },
    { title: "Negotiation", dataIndex: "negotiationId", ellipsis: true },
    { title: "Agreement", dataIndex: "contractAgreementId", ellipsis: true },
    { title: "Transfer", dataIndex: "transferId", ellipsis: true },
    { title: "Trace", dataIndex: "traceId", ellipsis: true },
    { title: "签名", dataIndex: "signatureVerified", render: statusTag },
    { title: "时间", dataIndex: "eventTime", render: formatDate }
  ];
  return (
    <Space direction="vertical" className="market-stack">
      <Table rowKey="orderId" columns={columns} dataSource={records} loading={loading} scroll={{ x: 1180 }} />
      <Card className="market-panel" title="可信空间交换状态事件">
        <Table rowKey="eventId" columns={eventColumns} dataSource={exchangeEvents} loading={loading} scroll={{ x: 1280 }} />
      </Card>
    </Space>
  );
}

function IdentityView({
  credentials,
  stsGrants,
  issuerAuthorizations,
  subjectBindings,
  walletProjections,
  loading,
  onIssueConnector,
  onIssueSubjectBinding,
  onRevokeIssuer,
  onRevokeSubjectBinding,
  onRevokeCredential,
  onRevokeSts
}: {
  credentials: CredentialSnapshot[];
  stsGrants: StsGrantSnapshot[];
  issuerAuthorizations: OrgIssuerAuthorization[];
  subjectBindings: SubjectCredentialBinding[];
  walletProjections: WalletProjection[];
  loading: boolean;
  onIssueConnector: () => void;
  onIssueSubjectBinding: () => void;
  onRevokeIssuer: (id: string) => void;
  onRevokeSubjectBinding: (id: string) => void;
  onRevokeCredential: (id: string) => void;
  onRevokeSts: (id: string) => void;
}) {
  const issuerColumns: ColumnsType<OrgIssuerAuthorization> = [
    { title: "授权", dataIndex: "authorizationId", render: (text, row) => <EntityTitle title={text} subtitle={row.orgId} /> },
    { title: "Issuer DID", dataIndex: "issuerDid", ellipsis: true },
    { title: "凭证类型", dataIndex: "credentialTypes", render: (values: string[]) => values?.map(tag) },
    { title: "范围", dataIndex: "scopes", render: (values: string[]) => values?.map(tag) },
    { title: "状态", dataIndex: "status", render: statusTag },
    { title: "授权时间", dataIndex: "grantedAt", render: formatDate },
    {
      title: "操作",
      render: (_, row) => (
        <Button size="small" danger onClick={() => onRevokeIssuer(row.authorizationId)}>
          撤销
        </Button>
      )
    }
  ];
  const bindingColumns: ColumnsType<SubjectCredentialBinding> = [
    { title: "绑定", dataIndex: "bindingId", render: (text, row) => <EntityTitle title={text} subtitle={row.credentialType} /> },
    { title: "签发企业", dataIndex: "issuerOrgId" },
    { title: "账号", dataIndex: "subjectAccountId" },
    { title: "主体", dataIndex: "subjectOrgId" },
    { title: "凭证", dataIndex: "credentialId", ellipsis: true },
    { title: "状态", dataIndex: "status", render: statusTag },
    { title: "签发时间", dataIndex: "issuedAt", render: formatDate },
    {
      title: "操作",
      render: (_, row) => (
        <Button size="small" danger onClick={() => onRevokeSubjectBinding(row.bindingId)}>
          撤销
        </Button>
      )
    }
  ];
  const credentialColumns: ColumnsType<CredentialSnapshot> = [
    { title: "凭证", dataIndex: "credentialId", render: (text, row) => <EntityTitle title={text} subtitle={row.credentialType} /> },
    { title: "主体", dataIndex: "subjectId" },
    { title: "类型", dataIndex: "subjectType", render: tag },
    { title: "DID", dataIndex: "did", ellipsis: true },
    { title: "签发方", dataIndex: "issuerDid", ellipsis: true },
    { title: "状态", dataIndex: "credentialStatus", render: statusTag },
    { title: "校验", dataIndex: "verifyStatus", render: statusTag },
    {
      title: "操作",
      render: (_, row) => (
        <Button size="small" danger onClick={() => onRevokeCredential(row.credentialId)}>
          撤销
        </Button>
      )
    }
  ];
  const stsColumns: ColumnsType<StsGrantSnapshot> = [
    { title: "STS", dataIndex: "grantId", render: (text, row) => <EntityTitle title={text} subtitle={row.scope} /> },
    { title: "账号", dataIndex: "subjectAccountId" },
    { title: "组织", dataIndex: "subjectOrgId" },
    { title: "Connector", dataIndex: "connectorId" },
    { title: "Audience", dataIndex: "audience" },
    { title: "状态", dataIndex: "status", render: statusTag },
    {
      title: "操作",
      render: (_, row) => (
        <Button size="small" danger onClick={() => onRevokeSts(row.grantId)}>
          撤销
        </Button>
      )
    }
  ];
  const walletColumns: ColumnsType<WalletProjection> = [
    { title: "钱包", dataIndex: "walletId", render: (text, row) => <EntityTitle title={text} subtitle={`${row.subjectType} / ${row.subjectId}`} /> },
    { title: "状态", dataIndex: "walletStatus", render: statusTag },
    { title: "余额投影", dataIndex: "balance", render: (value, row) => `${value} ${row.currency}` },
    { title: "清结算", dataIndex: "settlementStatus", render: statusTag },
    { title: "来源", dataIndex: "projectionSource", render: tag }
  ];
  return (
    <Card className="market-panel">
      <Typography.Paragraph>
        管理端展示 VC / STS / 钱包投影治理快照和市场侧操作入口。生产环境的 DID、VC、STS 权威签发、校验和撤销仍由
        identity-service 承担；钱包余额、交易和清结算以可信数据空间底座权威接口为准，底座可内部对接 wallet-service，市场端只做只读投影。
      </Typography.Paragraph>
      <Tabs
        items={[
          {
            key: "issuer-authorizations",
            label: "企业颁发授权",
            children: <Table rowKey="authorizationId" columns={issuerColumns} dataSource={issuerAuthorizations} loading={loading} scroll={{ x: 1180 }} />
          },
          {
            key: "subject-bindings",
            label: "用户身份绑定",
            children: (
              <Space direction="vertical" className="market-stack">
                <Button type="primary" icon={<SafetyCertificateOutlined />} onClick={onIssueSubjectBinding}>
                  按账号/主体签发企业身份
                </Button>
                <Table rowKey="bindingId" columns={bindingColumns} dataSource={subjectBindings} loading={loading} scroll={{ x: 1180 }} />
              </Space>
            )
          },
          {
            key: "credentials",
            label: "VC 凭证",
            children: (
              <Space direction="vertical" className="market-stack">
                <Button type="primary" icon={<SafetyCertificateOutlined />} onClick={onIssueConnector}>
                  按 Connector ID 签发凭证
                </Button>
                <Table rowKey="credentialId" columns={credentialColumns} dataSource={credentials} loading={loading} scroll={{ x: 1120 }} />
              </Space>
            )
          },
          {
            key: "sts",
            label: "STS 授权",
            children: <Table rowKey="grantId" columns={stsColumns} dataSource={stsGrants} loading={loading} scroll={{ x: 1120 }} />
          },
          {
            key: "wallet",
            label: "钱包投影",
            children: <Table rowKey="projectionId" columns={walletColumns} dataSource={walletProjections} loading={loading} scroll={{ x: 980 }} />
          }
        ]}
      />
    </Card>
  );
}

function BillingView({
  records,
  walletSnapshots,
  settlementSnapshots,
  loading
}: {
  records: BillingRecord[];
  walletSnapshots: WalletSnapshot[];
  settlementSnapshots: SettlementSnapshot[];
  loading: boolean;
}) {
  const columns: ColumnsType<BillingRecord> = [
    { title: "账单", dataIndex: "billingId", render: (text, row) => <EntityTitle title={text} subtitle={row.orderId} /> },
    { title: "付款账号", dataIndex: "payerAccountId" },
    { title: "付款主体", dataIndex: "payerOrgId" },
    { title: "收款组织", dataIndex: "payeeOrgId" },
    { title: "金额", dataIndex: "amount", render: (value, row) => `${value} ${row.currency}` },
    { title: "状态", dataIndex: "billingStatus", render: statusTag },
    { title: "钱包结算", dataIndex: "walletSettlementId", ellipsis: true }
  ];
  const walletColumns: ColumnsType<WalletSnapshot> = [
    { title: "快照", dataIndex: "snapshotId", render: (text, row) => <EntityTitle title={text} subtitle={`${row.subjectType} / ${row.subjectId}`} /> },
    { title: "钱包", dataIndex: "walletId" },
    { title: "余额", dataIndex: "balance", render: (value, row) => `${value} ${row.currency}` },
    { title: "状态", dataIndex: "status", render: statusTag },
    { title: "Trace", dataIndex: "traceId", ellipsis: true },
    { title: "签名", dataIndex: "signatureVerified", render: statusTag },
    { title: "时间", dataIndex: "capturedAt", render: formatDate }
  ];
  const settlementColumns: ColumnsType<SettlementSnapshot> = [
    { title: "快照", dataIndex: "snapshotId", render: (text, row) => <EntityTitle title={text} subtitle={row.orderId} /> },
    { title: "结算ID", dataIndex: "settlementId", ellipsis: true },
    { title: "钱包", dataIndex: "walletId" },
    { title: "金额", dataIndex: "amount", render: (value, row) => `${value} ${row.currency}` },
    { title: "状态", dataIndex: "status", render: statusTag },
    { title: "Trace", dataIndex: "traceId", ellipsis: true },
    { title: "签名", dataIndex: "signatureVerified", render: statusTag },
    { title: "时间", dataIndex: "capturedAt", render: formatDate }
  ];
  return (
    <Space direction="vertical" className="market-stack">
      <Card className="market-panel">
        <Typography.Paragraph>
          平台结算页展示市场订单账单镜像和 walletSettlementId 引用。生产环境钱包余额、交易、分账和最终清结算以可信数据空间底座权威接口为准，市场不形成本地账本。
        </Typography.Paragraph>
      </Card>
      <Table rowKey="billingId" columns={columns} dataSource={records} loading={loading} scroll={{ x: 1080 }} />
      <Card className="market-panel" title="可信空间钱包快照">
        <Table rowKey="snapshotId" columns={walletColumns} dataSource={walletSnapshots} loading={loading} scroll={{ x: 1180 }} />
      </Card>
      <Card className="market-panel" title="可信空间结算快照">
        <Table rowKey="snapshotId" columns={settlementColumns} dataSource={settlementSnapshots} loading={loading} scroll={{ x: 1180 }} />
      </Card>
    </Space>
  );
}

function AuditView({
  records,
  archives,
  loading,
  onArchive
}: {
  records: AuditRecord[];
  archives: AuditArchiveRecord[];
  loading: boolean;
  onArchive: () => void;
}) {
  const columns: ColumnsType<AuditRecord> = [
    { title: "操作", dataIndex: "operationType", render: (text, row) => <EntityTitle title={text} subtitle={row.businessId} /> },
    { title: "账号", dataIndex: "accountId" },
    { title: "组织", dataIndex: "orgId" },
    { title: "业务", dataIndex: "businessType", render: tag },
    { title: "结果", dataIndex: "result", render: statusTag },
    { title: "详情", dataIndex: "detail", ellipsis: true }
  ];
  const archiveColumns: ColumnsType<AuditArchiveRecord> = [
    { title: "归档", dataIndex: "archiveId", render: (text, row) => <EntityTitle title={text} subtitle={row.auditId} /> },
    { title: "上一哈希", dataIndex: "previousHash", ellipsis: true },
    { title: "当前哈希", dataIndex: "currentHash", ellipsis: true },
    { title: "状态", dataIndex: "archiveStatus", render: statusTag },
    { title: "时间", dataIndex: "archivedAt", render: formatDate }
  ];
  return (
    <Space direction="vertical" className="market-stack">
      <Button type="primary" icon={<FileProtectOutlined />} onClick={onArchive}>
        生成审计哈希链
      </Button>
      <Table rowKey="auditId" columns={columns} dataSource={records} loading={loading} scroll={{ x: 980 }} />
      <Card className="market-panel" title="不可篡改归档">
        <Table rowKey="archiveId" columns={archiveColumns} dataSource={archives} loading={loading} scroll={{ x: 980 }} />
      </Card>
    </Space>
  );
}

function formatDate(value: string) {
  if (!value) return "-";
  return value.replace("T", " ").slice(0, 19);
}

function EntityTitle({ title, subtitle }: { title: string; subtitle: string }) {
  return (
    <div className="entity-title">
      <strong>{title}</strong>
      <span>{subtitle}</span>
    </div>
  );
}

function tag(value: string) {
  return <Tag>{value || "-"}</Tag>;
}

function statusTag(value: string) {
  return <Tag color={statusColor(value)}>{value || "-"}</Tag>;
}

function statusColor(value: string) {
  const normalized = `${value || ""}`.toUpperCase();
  if (["ACTIVE", "VALID", "ONLINE", "SUCCESS", "COMPLETED", "SETTLED", "APPROVED", "VERIFIED", "ARCHIVED"].includes(normalized)) return "success";
  if (["PENDING", "APPROVING", "SUBMITTED", "DEGRADED", "WATCH", "SYNCED", "OPEN"].includes(normalized)) return "warning";
  if (["FROZEN", "SUSPENDED", "OFFLINE", "REJECTED", "FAILED", "REVOKED"].includes(normalized)) return "error";
  return "processing";
}
