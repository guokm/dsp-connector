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
import {
  AuditRecord,
  BillingRecord,
  CredentialSnapshot,
  MarketConnector,
  MarketListing,
  MarketOrder,
  Organization,
  Overview,
  StsGrantSnapshot
} from "@/lib/types";

type Mode = "dashboard" | "listings" | "connectors" | "organizations" | "orders" | "identity" | "billing" | "audit";

const PAGE_META: Record<Mode, { title: string; subtitle: string }> = {
  dashboard: {
    title: "市场工作台",
    subtitle: "统一观察入驻企业、Connector 健康、资产上架、订单交换和审计风险。"
  },
  listings: {
    title: "资产市场",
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
    title: "市场订单",
    subtitle: "跟踪申请、审批、STS、合同谈判、传输、账单和交付状态。"
  },
  identity: {
    title: "可信身份中心",
    subtitle: "治理组织 VC、Connector VC、账号 VC 和短期 STS 访问授权。"
  },
  billing: {
    title: "账单结算",
    subtitle: "展示市场订单账单、钱包结算引用和对账状态。"
  },
  audit: {
    title: "审计中心",
    subtitle: "串联账号、组织、Connector、资产、订单、交换和结算的审计轨迹。"
  }
};

export function MarketModulePage({ mode }: { mode: Mode }) {
  const { message } = App.useApp();
  const [loading, setLoading] = useState(false);
  const [keyword, setKeyword] = useState("");
  const [overview, setOverview] = useState<Overview | null>(null);
  const [organizations, setOrganizations] = useState<Organization[]>([]);
  const [connectors, setConnectors] = useState<MarketConnector[]>([]);
  const [listings, setListings] = useState<MarketListing[]>([]);
  const [orders, setOrders] = useState<MarketOrder[]>([]);
  const [credentials, setCredentials] = useState<CredentialSnapshot[]>([]);
  const [stsGrants, setStsGrants] = useState<StsGrantSnapshot[]>([]);
  const [billing, setBilling] = useState<BillingRecord[]>([]);
  const [audit, setAudit] = useState<AuditRecord[]>([]);

  useEffect(() => {
    void loadData();
  }, [mode]);

  async function loadData(search = keyword) {
    setLoading(true);
    try {
      if (mode === "dashboard") {
        setOverview(await marketApi.overview());
      }
      if (mode === "organizations") {
        setOrganizations((await marketApi.organizations(search)).records);
      }
      if (mode === "connectors") {
        setConnectors((await marketApi.connectors(search)).records);
      }
      if (mode === "listings") {
        setListings((await marketApi.listings(search)).records);
      }
      if (mode === "orders") {
        setOrders((await marketApi.orders(search)).records);
      }
      if (mode === "identity") {
        const [credentialRecords, stsRecords] = await Promise.all([marketApi.credentials(), marketApi.stsGrants()]);
        setCredentials(credentialRecords);
        setStsGrants(stsRecords);
      }
      if (mode === "billing") {
        setBilling((await marketApi.billing(search)).records);
      }
      if (mode === "audit") {
        setAudit((await marketApi.audit(search)).records);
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
      {mode === "dashboard" && <DashboardView overview={overview} loading={loading} reload={() => loadData()} />}
      {mode === "organizations" && (
        <OrganizationsView
          loading={loading}
          records={organizations}
          onApprove={(id) => runAction(() => marketApi.approveOrganization(id), "入驻企业已激活")}
          onSuspend={(id) => runAction(() => marketApi.suspendOrganization(id), "组织已暂停")}
        />
      )}
      {mode === "connectors" && (
        <ConnectorsView
          loading={loading}
          records={connectors}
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
          onApply={(listing) =>
            runAction(async () => {
              const publicAsset = listing.visibility === "PUBLIC";
              const order = await marketApi.createOrder({
                listingId: listing.listingId,
                consumerSubjectType: publicAsset ? "PERSONAL" : "ENTERPRISE",
                consumerOrgId: publicAsset ? "personal-lisi" : "org-b",
                consumerConnectorId: publicAsset ? "connector-market-hosted" : "connector-b",
                applicantAccountId: publicAsset ? "acct-lisi" : "acct-zhangsan",
                usagePurpose: publicAsset ? "个人市场资产研究" : "企业市场资产申请",
                deliveryMode: publicAsset ? "MARKET_WORKSPACE" : "OBJECT_STORAGE"
              });
              await marketApi.approveOrder(order.orderId);
              await marketApi.issueOrderSts(order.orderId);
              await marketApi.startExchange(order.orderId);
            }, "订单已审批、授权并完成交换")
          }
          onFreeze={(id) => runAction(() => marketApi.freezeListing(id), "资产已冻结")}
          onRestore={(id) => runAction(() => marketApi.restoreListing(id), "资产已恢复")}
          onOffline={(id) => runAction(() => marketApi.offlineListing(id), "资产已下线")}
        />
      )}
      {mode === "orders" && (
        <OrdersView
          loading={loading}
          records={orders}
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
          onIssueConnector={() => runAction(() => marketApi.issueCredential("CONNECTOR", "connector-b"), "Connector 凭证已签发")}
          onRevokeCredential={(id) => runAction(() => marketApi.revokeCredential(id), "凭证已撤销")}
          onRevokeSts={(id) => runAction(() => marketApi.revokeSts(id), "STS 已撤销")}
        />
      )}
      {mode === "billing" && <BillingView loading={loading} records={billing} />}
      {mode === "audit" && <AuditView loading={loading} records={audit} />}
    </MarketShell>
  );
}

function DashboardView({ overview, loading, reload }: { overview: Overview | null; loading: boolean; reload: () => void }) {
  if (!overview && !loading) {
    return <Empty description="暂无市场概览" />;
  }
  return (
    <Space direction="vertical" size={18} className="market-stack">
      <div className="hero-band">
        <div>
          <div className="hero-eyebrow">Federated Data Asset Market</div>
          <Typography.Title level={1}>多 Connector 资产市场控制台</Typography.Title>
          <Typography.Paragraph>
            统一纳管入驻企业、Connector DID / VC、市场资产、申请订单、STS 授权、交换执行和结算审计。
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

function OrganizationsView({
  records,
  loading,
  onApprove,
  onSuspend
}: {
  records: Organization[];
  loading: boolean;
  onApprove: (id: string) => void;
  onSuspend: (id: string) => void;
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
  return <Table rowKey="connectorId" columns={columns} dataSource={records} loading={loading} pagination={compact ? false : undefined} scroll={{ x: 1080 }} />;
}

function ListingsView({
  records,
  loading,
  compact,
  onApply,
  onFreeze,
  onRestore,
  onOffline
}: {
  records: MarketListing[];
  loading: boolean;
  compact?: boolean;
  onApply?: (listing: MarketListing) => void;
  onFreeze?: (id: string) => void;
  onRestore?: (id: string) => void;
  onOffline?: (id: string) => void;
}) {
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
    columns.push({
      title: "操作",
      fixed: "right",
      render: (_, row) => (
        <Space>
          <Button size="small" type="primary" icon={<PlayCircleOutlined />} onClick={() => onApply?.(row)}>
            申请并交换
          </Button>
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
      )
    });
  }
  return <Table rowKey="listingId" columns={columns} dataSource={records} loading={loading} pagination={compact ? false : undefined} scroll={{ x: 1180 }} />;
}

function OrdersView({
  records,
  loading,
  onApprove,
  onIssue,
  onExchange,
  onReject
}: {
  records: MarketOrder[];
  loading: boolean;
  onApprove: (id: string) => void;
  onIssue: (id: string) => void;
  onExchange: (id: string) => void;
  onReject: (id: string) => void;
}) {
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
          <Button size="small" onClick={() => onApprove(row.orderId)}>
            审批
          </Button>
          <Button size="small" icon={<FileProtectOutlined />} onClick={() => onIssue(row.orderId)}>
            STS
          </Button>
          <Button size="small" type="primary" icon={<PlayCircleOutlined />} onClick={() => onExchange(row.orderId)}>
            交换
          </Button>
          <Button size="small" danger onClick={() => onReject(row.orderId)}>
            驳回
          </Button>
        </Space>
      )
    }
  ];
  return <Table rowKey="orderId" columns={columns} dataSource={records} loading={loading} scroll={{ x: 1180 }} />;
}

function IdentityView({
  credentials,
  stsGrants,
  loading,
  onIssueConnector,
  onRevokeCredential,
  onRevokeSts
}: {
  credentials: CredentialSnapshot[];
  stsGrants: StsGrantSnapshot[];
  loading: boolean;
  onIssueConnector: () => void;
  onRevokeCredential: (id: string) => void;
  onRevokeSts: (id: string) => void;
}) {
  const credentialColumns: ColumnsType<CredentialSnapshot> = [
    { title: "凭证", dataIndex: "credentialId", render: (text, row) => <EntityTitle title={text} subtitle={row.credentialType} /> },
    { title: "主体", dataIndex: "subjectId" },
    { title: "类型", dataIndex: "subjectType", render: tag },
    { title: "DID", dataIndex: "did", ellipsis: true },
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
  return (
    <Card className="market-panel">
      <Tabs
        items={[
          {
            key: "credentials",
            label: "VC 凭证",
            children: (
              <Space direction="vertical" className="market-stack">
                <Button type="primary" icon={<SafetyCertificateOutlined />} onClick={onIssueConnector}>
                  签发 Connector B 凭证
                </Button>
                <Table rowKey="credentialId" columns={credentialColumns} dataSource={credentials} loading={loading} scroll={{ x: 1120 }} />
              </Space>
            )
          },
          {
            key: "sts",
            label: "STS 授权",
            children: <Table rowKey="grantId" columns={stsColumns} dataSource={stsGrants} loading={loading} scroll={{ x: 1120 }} />
          }
        ]}
      />
    </Card>
  );
}

function BillingView({ records, loading }: { records: BillingRecord[]; loading: boolean }) {
  const columns: ColumnsType<BillingRecord> = [
    { title: "账单", dataIndex: "billingId", render: (text, row) => <EntityTitle title={text} subtitle={row.orderId} /> },
    { title: "付款主体", dataIndex: "payerOrgId" },
    { title: "收款组织", dataIndex: "payeeOrgId" },
    { title: "金额", dataIndex: "amount", render: (value, row) => `${value} ${row.currency}` },
    { title: "状态", dataIndex: "billingStatus", render: statusTag },
    { title: "钱包结算", dataIndex: "walletSettlementId" }
  ];
  return <Table rowKey="billingId" columns={columns} dataSource={records} loading={loading} scroll={{ x: 980 }} />;
}

function AuditView({ records, loading }: { records: AuditRecord[]; loading: boolean }) {
  const columns: ColumnsType<AuditRecord> = [
    { title: "操作", dataIndex: "operationType", render: (text, row) => <EntityTitle title={text} subtitle={row.businessId} /> },
    { title: "账号", dataIndex: "accountId" },
    { title: "组织", dataIndex: "orgId" },
    { title: "业务", dataIndex: "businessType", render: tag },
    { title: "结果", dataIndex: "result", render: statusTag },
    { title: "详情", dataIndex: "detail", ellipsis: true }
  ];
  return <Table rowKey="auditId" columns={columns} dataSource={records} loading={loading} scroll={{ x: 980 }} />;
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
  if (["ACTIVE", "VALID", "ONLINE", "SUCCESS", "COMPLETED", "SETTLED", "APPROVED"].includes(normalized)) return "success";
  if (["PENDING", "APPROVING", "SUBMITTED", "DEGRADED", "WATCH", "SYNCED"].includes(normalized)) return "warning";
  if (["FROZEN", "SUSPENDED", "OFFLINE", "REJECTED", "FAILED", "REVOKED"].includes(normalized)) return "error";
  return "processing";
}
