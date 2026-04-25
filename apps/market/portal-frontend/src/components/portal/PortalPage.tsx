"use client";

import {
  ArrowRightOutlined,
  BankOutlined,
  CheckCircleOutlined,
  ClockCircleOutlined,
  CloudDownloadOutlined,
  DatabaseOutlined,
  FileTextOutlined,
  FilterOutlined,
  IdcardOutlined,
  LoginOutlined,
  LockOutlined,
  PlusOutlined,
  SafetyCertificateOutlined,
  SearchOutlined,
  SendOutlined,
  ThunderboltOutlined,
  WalletOutlined
} from "@ant-design/icons";
import {
  App,
  Button,
  Card,
  Col,
  Descriptions,
  Empty,
  Form,
  Input,
  Row,
  Select,
  Skeleton,
  Space,
  Statistic,
  Table,
  Tag,
  Timeline,
  Typography
} from "antd";
import type { ColumnsType } from "antd/es/table";
import Link from "next/link";
import { usePathname, useRouter } from "next/navigation";
import type { ReactNode } from "react";
import { useEffect, useMemo, useState } from "react";
import { PortalShell } from "@/components/portal/PortalShell";
import { portalApi } from "@/lib/api/portal";
import { clearPortalAuth, hasPortalToken } from "@/lib/auth";
import { PortalRequestError } from "@/lib/request";
import {
  BillingRecord,
  CredentialSnapshot,
  MarketListing,
  MarketOrder,
  Overview,
  PlatformAccount,
  PortalDraft,
  StsGrantSnapshot,
  SubjectContext,
  WalletProjection
} from "@/lib/types";

type PortalMode =
  | "home"
  | "datasets"
  | "detail"
  | "workspace"
  | "orders"
  | "deliveries"
  | "identity"
  | "billing"
  | "drafts"
  | "newDraft";

const PROTECTED_MODES: PortalMode[] = ["workspace", "orders", "deliveries", "identity", "billing", "drafts", "newDraft"];

export function PortalPage({ mode, listingId }: { mode: PortalMode; listingId?: string }) {
  const { message } = App.useApp();
  const router = useRouter();
  const pathname = usePathname();
  const [loading, setLoading] = useState(true);
  const [authRequired, setAuthRequired] = useState(false);
  const [keyword, setKeyword] = useState("");
  const [overview, setOverview] = useState<Overview | null>(null);
  const [listings, setListings] = useState<MarketListing[]>([]);
  const [listing, setListing] = useState<MarketListing | null>(null);
  const [account, setAccount] = useState<PlatformAccount | null>(null);
  const [contexts, setContexts] = useState<SubjectContext[]>([]);
  const [orders, setOrders] = useState<MarketOrder[]>([]);
  const [deliveries, setDeliveries] = useState<MarketOrder[]>([]);
  const [credentials, setCredentials] = useState<CredentialSnapshot[]>([]);
  const [stsGrants, setStsGrants] = useState<StsGrantSnapshot[]>([]);
  const [walletProjections, setWalletProjections] = useState<WalletProjection[]>([]);
  const [billing, setBilling] = useState<BillingRecord[]>([]);
  const [drafts, setDrafts] = useState<PortalDraft[]>([]);
  const [themeFilter, setThemeFilter] = useState<string>();
  const [pricingFilter, setPricingFilter] = useState<string>();
  const [sensitivityFilter, setSensitivityFilter] = useState<string>();

  useEffect(() => {
    void loadData();
  }, [mode, listingId]);

  async function loadData(search = keyword) {
    setAuthRequired(false);
    if (PROTECTED_MODES.includes(mode) && !hasPortalToken()) {
      setLoading(false);
      setAuthRequired(true);
      return;
    }
    setLoading(true);
    try {
      if (mode === "home") {
        const [overviewRecord, listingPage] = await Promise.all([portalApi.overview(), portalApi.listings(search)]);
        setOverview(overviewRecord);
        setListings(listingPage.records);
      }
      if (mode === "datasets") {
        setListings((await portalApi.listings(search)).records);
      }
      if (mode === "detail" && listingId) {
        setListing(await portalApi.listing(listingId));
      }
      if (PROTECTED_MODES.includes(mode)) {
        const [accountRecord, contextRecords] = await Promise.all([portalApi.account(), portalApi.contexts()]);
        setAccount(accountRecord);
        setContexts(contextRecords);
      }
      if (mode === "workspace") {
        const [orderPage, deliveryRecords, billingPage, draftRecords] = await Promise.all([
          portalApi.orders(),
          portalApi.deliveries(),
          portalApi.billing(),
          portalApi.drafts()
        ]);
        setOrders(orderPage.records);
        setDeliveries(deliveryRecords);
        setBilling(billingPage.records);
        setDrafts(draftRecords);
      }
      if (mode === "orders") {
        setOrders((await portalApi.orders(search)).records);
      }
      if (mode === "deliveries") {
        setDeliveries(await portalApi.deliveries());
      }
      if (mode === "identity") {
        const [credentialRecords, stsRecords, walletRecords] = await Promise.all([portalApi.credentials(), portalApi.stsGrants(), portalApi.wallet()]);
        setCredentials(credentialRecords);
        setStsGrants(stsRecords);
        setWalletProjections(walletRecords);
      }
      if (mode === "billing") {
        setBilling((await portalApi.billing()).records);
      }
      if (mode === "drafts") {
        setDrafts(await portalApi.drafts());
      }
    } catch (error) {
      if (error instanceof PortalRequestError && [401, 403].includes(error.status) && PROTECTED_MODES.includes(mode)) {
        clearPortalAuth();
        setAuthRequired(true);
        return;
      }
      message.error(error instanceof Error ? error.message : "用户端数据加载失败");
    } finally {
      setLoading(false);
    }
  }

  async function applyForListing(target: MarketListing) {
    if (!hasPortalToken()) {
      message.warning("请先登录或注册后再申请使用资产");
      router.push(`/login?next=${encodeURIComponent(pathname)}`);
      return;
    }
    try {
      let current = account;
      let contextRecords = contexts;
      if (!current || !contextRecords.length) {
        const [accountRecord, records] = await Promise.all([portalApi.account(), portalApi.contexts()]);
        current = accountRecord;
        contextRecords = records;
      }
      setAccount(current);
      setContexts(contextRecords);
      const selectedContext = selectApplicationContext(target, contextRecords);
      if (!selectedContext) {
        throw new Error("当前账号没有可用于申请资产的代表身份");
      }
      const order = await portalApi.createOrder({
        listingId: target.listingId,
        consumerSubjectType: selectedContext.subjectType,
        consumerOrgId: selectedContext.subjectOrgId,
        consumerConnectorId: selectedContext.connectorId,
        applicantAccountId: current.accountId,
        usagePurpose: `${selectedContext.displayName}申请使用：${target.title}`,
        deliveryMode: selectedContext.subjectType === "PERSONAL" ? "MARKET_WORKSPACE" : "OBJECT_STORAGE"
      });
      message.success(`申请已提交：${order.orderId}`);
      if (mode === "detail") {
        await loadData();
      }
    } catch (error) {
      message.error(error instanceof Error ? error.message : "申请提交失败");
    }
  }

  function selectApplicationContext(target: MarketListing, contextRecords: SubjectContext[]) {
    if (target.visibility === "PUBLIC") {
      return contextRecords.find((item) => item.subjectType === "PERSONAL") || contextRecords[0];
    }
    return contextRecords.find((item) => item.subjectType !== "PERSONAL") || contextRecords[0];
  }

  const filteredListings = useMemo(
    () =>
      listings.filter((item) => {
        const keywordMatched = !keyword || [item.title, item.description, item.providerOrgName, item.themeDomain, ...item.tags]
          .join(" ")
          .toLowerCase()
          .includes(keyword.toLowerCase());
        return (
          keywordMatched &&
          (!themeFilter || item.themeDomain === themeFilter) &&
          (!pricingFilter || item.pricingMode === pricingFilter) &&
          (!sensitivityFilter || item.sensitivityLevel === sensitivityFilter)
        );
      }),
    [keyword, listings, pricingFilter, sensitivityFilter, themeFilter]
  );

  if (authRequired) {
    return (
      <PortalShell>
        <LoginRequiredView next={pathname} />
      </PortalShell>
    );
  }

  return (
    <PortalShell>
      {mode === "home" && (
        <HomeView loading={loading} overview={overview} listings={listings} onApply={applyForListing} onSearch={setKeywordAndOpen} />
      )}
      {mode === "datasets" && (
        <DatasetsView
          loading={loading}
          keyword={keyword}
          setKeyword={setKeyword}
          listings={filteredListings}
          allListings={listings}
          themeFilter={themeFilter}
          pricingFilter={pricingFilter}
          sensitivityFilter={sensitivityFilter}
          setThemeFilter={setThemeFilter}
          setPricingFilter={setPricingFilter}
          setSensitivityFilter={setSensitivityFilter}
          reload={() => loadData()}
          onApply={applyForListing}
        />
      )}
      {mode === "detail" && <DatasetDetailView loading={loading} listing={listing} onApply={applyForListing} />}
      {mode === "workspace" && (
        <WorkspaceView
          account={account}
          contexts={contexts}
          orders={orders}
          deliveries={deliveries}
          billing={billing}
          drafts={drafts}
          loading={loading}
        />
      )}
      {mode === "orders" && <OrdersView loading={loading} orders={orders} keyword={keyword} setKeyword={setKeyword} reload={loadData} />}
      {mode === "deliveries" && <DeliveriesView loading={loading} deliveries={deliveries} />}
      {mode === "identity" && (
        <IdentityView loading={loading} credentials={credentials} stsGrants={stsGrants} walletProjections={walletProjections} contexts={contexts} />
      )}
      {mode === "billing" && <BillingView loading={loading} billing={billing} />}
      {mode === "drafts" && <DraftsView loading={loading} drafts={drafts} />}
      {mode === "newDraft" && <NewDraftView contexts={contexts} />}
    </PortalShell>
  );

  function setKeywordAndOpen(value: string) {
    setKeyword(value);
  }
}

function HomeView({
  loading,
  overview,
  listings,
  onApply,
  onSearch
}: {
  loading: boolean;
  overview: Overview | null;
  listings: MarketListing[];
  onApply: (listing: MarketListing) => void;
  onSearch: (value: string) => void;
}) {
  return (
    <Space direction="vertical" size={28} className="portal-stack">
      <section className="portal-hero">
        <div className="hero-copy">
          <Tag color="geekblue">可信数据空间 · 蓝色数据市场</Tag>
          <Typography.Title>发现、申请并使用可信数据资产</Typography.Title>
          <Typography.Paragraph>
            面向个人消费者、企业消费者和企业发布者的 marketplace：公开浏览资产名片，提交使用申请，在工作台查看订单、交付、身份与账单。
          </Typography.Paragraph>
          <div className="hero-search">
            <Input.Search
              size="large"
              placeholder="搜索征信、供应链、能源、设备等数据资产"
              enterButton="搜索资产"
              onSearch={onSearch}
            />
            <Link href="/datasets">
              <Button size="large" type="primary" icon={<ArrowRightOutlined />}>
                浏览资产市场
              </Button>
            </Link>
          </div>
        </div>
        <div className="hero-card">
          <span>Marketplace snapshot</span>
          {(overview?.metrics || []).slice(0, 3).map((item) => (
            <div key={item.label}>
              <strong>{item.value}</strong>
              <small>{item.label}</small>
            </div>
          ))}
        </div>
      </section>

      <Row gutter={[16, 16]}>
        {(overview?.metrics || []).map((item) => (
          <Col xs={24} sm={12} lg={6} key={item.label}>
            <Card className="blue-stat">
              <Statistic title={item.label} value={item.value} />
              <Tag color="blue">{item.trend}</Tag>
            </Card>
          </Col>
        ))}
      </Row>

      <SectionHeader eyebrow="Featured datasets" title="精选数据资产" action={<Link href="/datasets">查看全部</Link>} />
      {loading ? <Skeleton active /> : <DatasetCards records={listings.slice(0, 6)} onApply={onApply} />}

      <SectionHeader eyebrow="Scenarios" title="典型使用场景" />
      <Row gutter={[16, 16]}>
        {[
          ["风控评分", "企业准入、供应链授信和合规调查中的评分资产。", <SafetyCertificateOutlined key="icon" />],
          ["运营增长", "围绕客户、地区、品类和周期的聚合趋势资产。", <ThunderboltOutlined key="icon" />],
          ["工业运维", "设备健康、能耗负载和维护建议等时序资产。", <DatabaseOutlined key="icon" />]
        ].map(([title, desc, icon]) => (
          <Col xs={24} md={8} key={String(title)}>
            <Card className="scenario-card">
              <div className="scenario-icon">{icon}</div>
              <Typography.Title level={4}>{title}</Typography.Title>
              <Typography.Paragraph>{desc}</Typography.Paragraph>
            </Card>
          </Col>
        ))}
      </Row>
    </Space>
  );
}

function DatasetsView({
  loading,
  keyword,
  setKeyword,
  listings,
  allListings,
  themeFilter,
  pricingFilter,
  sensitivityFilter,
  setThemeFilter,
  setPricingFilter,
  setSensitivityFilter,
  reload,
  onApply
}: {
  loading: boolean;
  keyword: string;
  setKeyword: (value: string) => void;
  listings: MarketListing[];
  allListings: MarketListing[];
  themeFilter?: string;
  pricingFilter?: string;
  sensitivityFilter?: string;
  setThemeFilter: (value?: string) => void;
  setPricingFilter: (value?: string) => void;
  setSensitivityFilter: (value?: string) => void;
  reload: () => void;
  onApply: (listing: MarketListing) => void;
}) {
  const domains = unique(allListings.map((item) => item.themeDomain));
  const pricing = unique(allListings.map((item) => item.pricingMode));
  const sensitivity = unique(allListings.map((item) => item.sensitivityLevel));
  return (
    <Space direction="vertical" size={22} className="portal-stack">
      <PageTitle title="资产市场" subtitle="按关键词、主题域、价格模式和敏感级别筛选公开可见数据资产。" />
      <Card className="filter-card">
        <Row gutter={[12, 12]} align="middle">
          <Col xs={24} lg={9}>
            <Input.Search
              prefix={<SearchOutlined />}
              value={keyword}
              allowClear
              placeholder="搜索标题、Provider、标签或描述"
              onChange={(event) => setKeyword(event.target.value)}
              onSearch={reload}
            />
          </Col>
          <Col xs={24} sm={8} lg={5}>
            <Select
              allowClear
              placeholder="主题域"
              value={themeFilter}
              onChange={setThemeFilter}
              options={domains.map((value) => ({ label: value, value }))}
              suffixIcon={<FilterOutlined />}
            />
          </Col>
          <Col xs={24} sm={8} lg={5}>
            <Select
              allowClear
              placeholder="价格模式"
              value={pricingFilter}
              onChange={setPricingFilter}
              options={pricing.map((value) => ({ label: pricingLabel(value), value }))}
            />
          </Col>
          <Col xs={24} sm={8} lg={5}>
            <Select
              allowClear
              placeholder="敏感级别"
              value={sensitivityFilter}
              onChange={setSensitivityFilter}
              options={sensitivity.map((value) => ({ label: value, value }))}
            />
          </Col>
        </Row>
      </Card>
      {loading ? <Skeleton active /> : <DatasetCards records={listings} onApply={onApply} empty="没有匹配的数据资产" />}
    </Space>
  );
}

function DatasetDetailView({ loading, listing, onApply }: { loading: boolean; listing: MarketListing | null; onApply: (listing: MarketListing) => void }) {
  if (loading) return <Skeleton active />;
  if (!listing) return <Empty description="资产不存在或暂不可见" />;
  return (
    <Space direction="vertical" size={22} className="portal-stack">
      <section className="detail-hero">
        <div>
          <Tag color="blue">{listing.themeDomain}</Tag>
          <Typography.Title>{listing.title}</Typography.Title>
          <Typography.Paragraph>{listing.description}</Typography.Paragraph>
          <Space wrap>
            <Tag color="cyan">Provider：{listing.providerOrgName}</Tag>
            <Tag color="purple">{listing.sensitivityLevel}</Tag>
            <Tag color="green">{pricingLabel(listing.pricingMode)}</Tag>
            <Tag color="gold">{deliveryLabel(listing.applyMode)}</Tag>
          </Space>
        </div>
        <Button type="primary" size="large" icon={<SendOutlined />} onClick={() => onApply(listing)}>
          申请使用
        </Button>
      </section>
      <Row gutter={[16, 16]}>
        <Col xs={24} lg={14}>
          <Card title="样本摘要" className="portal-card">
            <Typography.Paragraph>{listing.sampleSummary}</Typography.Paragraph>
            <Table
              size="small"
              pagination={false}
              rowKey={(row) => row.name || row.description || JSON.stringify(row)}
              dataSource={listing.fieldSummary}
              columns={[
                { title: "字段", dataIndex: "name" },
                { title: "类型", dataIndex: "type" },
                { title: "级别", dataIndex: "level", render: (value) => <Tag>{value}</Tag> },
                { title: "说明", dataIndex: "description" }
              ]}
            />
          </Card>
        </Col>
        <Col xs={24} lg={10}>
          <Space direction="vertical" size={16} className="portal-stack">
            <Card title="策略摘要" className="portal-card">
              <Typography.Paragraph>{listing.policySummary}</Typography.Paragraph>
              <Timeline
                items={[
                  { dot: <SearchOutlined />, children: "公开资产名片可浏览" },
                  { dot: <FileTextOutlined />, children: "提交申请并说明用途" },
                  { dot: <CheckCircleOutlined />, children: "审批后获得短期访问授权" },
                  { dot: <CloudDownloadOutlined />, children: "在用户工作台查看交付记录" }
                ]}
              />
            </Card>
            <Card title="定价与交付" className="portal-card">
              <Descriptions column={1} size="small">
                <Descriptions.Item label="价格模式">{pricingLabel(listing.pricingMode)}</Descriptions.Item>
                <Descriptions.Item label="申请方式">{deliveryLabel(listing.applyMode)}</Descriptions.Item>
                <Descriptions.Item label="资产编号">{listing.assetId}</Descriptions.Item>
              </Descriptions>
            </Card>
            {listing.detailSnapshot && (
              <Card title="企业端脱敏详情" className="portal-card">
                <Space direction="vertical" size={12} className="portal-stack">
                  <Descriptions column={1} size="small">
                    <Descriptions.Item label="同步状态">{statusTag(listing.detailSnapshot.syncStatus)}</Descriptions.Item>
                    <Descriptions.Item label="详情来源">企业端脱敏快照（源地址不公开）</Descriptions.Item>
                    <Descriptions.Item label="更新时间">{formatDate(listing.detailSnapshot.updatedAt)}</Descriptions.Item>
                  </Descriptions>
                  {listing.detailSnapshot.sanitizerWarnings?.length > 0 && (
                    <Space wrap>
                      {listing.detailSnapshot.sanitizerWarnings.map((warning) => (
                        <Tag color="orange" key={warning}>{warning}</Tag>
                      ))}
                    </Space>
                  )}
                  {(listing.detailSnapshot.sanitizedSections || []).map((section, index) => (
                    <Descriptions key={index} column={1} size="small" bordered>
                      {Object.entries(section).map(([key, value]) => (
                        <Descriptions.Item label={key} key={key}>
                          {renderDetailValue(value)}
                        </Descriptions.Item>
                      ))}
                    </Descriptions>
                  ))}
                </Space>
              </Card>
            )}
          </Space>
        </Col>
      </Row>
    </Space>
  );
}

function renderDetailValue(value: unknown) {
  if (Array.isArray(value) || (value && typeof value === "object")) {
    return <Typography.Text>{JSON.stringify(value)}</Typography.Text>;
  }
  return <Typography.Text>{String(value ?? "-")}</Typography.Text>;
}

function WorkspaceView({
  account,
  contexts,
  orders,
  deliveries,
  billing,
  drafts,
  loading
}: {
  account: PlatformAccount | null;
  contexts: SubjectContext[];
  orders: MarketOrder[];
  deliveries: MarketOrder[];
  billing: BillingRecord[];
  drafts: PortalDraft[];
  loading: boolean;
}) {
  if (loading) return <Skeleton active />;
  return (
    <Space direction="vertical" size={22} className="portal-stack">
      <PageTitle title="我的工作台" subtitle="聚合当前账号、代表身份、订单、交付、身份、账单和资产草稿。" />
      <Card className="workspace-profile">
        <div>
          <Tag color="blue">{account?.accountType || "PERSONAL"}</Tag>
          <Typography.Title level={2}>{account?.displayName || "市场用户"}</Typography.Title>
          <Typography.Paragraph>可信身份状态：{account?.realNameStatus || "VERIFIED"}</Typography.Paragraph>
        </div>
        <Space wrap>
          {contexts.map((item) => (
            <Tag color="geekblue" key={item.contextId}>{`${item.displayName} · ${item.subjectType}`}</Tag>
          ))}
        </Space>
      </Card>
      <Row gutter={[16, 16]}>
        <QuickStat title="我的订单" value={orders.length} href="/workspace/orders" icon={<FileTextOutlined />} />
        <QuickStat title="交付记录" value={deliveries.length} href="/workspace/deliveries" icon={<CloudDownloadOutlined />} />
        <QuickStat title="账单" value={billing.length} href="/workspace/billing" icon={<WalletOutlined />} />
        <QuickStat title="资产草稿" value={drafts.length} href="/workspace/drafts" icon={<PlusOutlined />} />
      </Row>
      <Card className="portal-card" title="下一步建议">
        <Timeline
          items={[
            { dot: <SearchOutlined />, children: <Link href="/datasets">继续搜索公开数据资产</Link> },
            { dot: <FileTextOutlined />, children: <Link href="/workspace/orders">查看申请状态和短期授权状态</Link> },
            { dot: <PlusOutlined />, children: <Link href="/workspace/drafts/new">提交新的资产草稿，等待平台审核</Link> }
          ]}
        />
      </Card>
    </Space>
  );
}

function LoginRequiredView({ next }: { next: string }) {
  return (
    <Space direction="vertical" size={18} className="portal-stack login-required">
      <LockOutlined />
      <Typography.Title level={2}>请先登录数据资产市场</Typography.Title>
      <Typography.Paragraph>
        资产市场可以公开浏览；我的工作台、订单、交付、身份、账单和资产草稿都只展示当前登录账号的数据。
      </Typography.Paragraph>
      <Space>
        <Link href={`/login?next=${encodeURIComponent(next)}`}>
          <Button type="primary" icon={<LoginOutlined />}>登录</Button>
        </Link>
        <Link href="/register">
          <Button>注册个人账号</Button>
        </Link>
      </Space>
    </Space>
  );
}

function OrdersView({ loading, orders, keyword, setKeyword, reload }: { loading: boolean; orders: MarketOrder[]; keyword: string; setKeyword: (value: string) => void; reload: () => void }) {
  return (
    <Space direction="vertical" size={18} className="portal-stack">
      <PageTitle title="我的订单" subtitle="查看资产申请、审批、交换和短期授权状态。" />
      <Input.Search value={keyword} onChange={(event) => setKeyword(event.target.value)} onSearch={reload} placeholder="搜索订单或资产" allowClear />
      <Table rowKey="orderId" loading={loading} dataSource={orders} columns={orderColumns()} />
    </Space>
  );
}

function DeliveriesView({ loading, deliveries }: { loading: boolean; deliveries: MarketOrder[] }) {
  return (
    <Space direction="vertical" size={18} className="portal-stack">
      <PageTitle title="交付记录" subtitle="查看已完成或进行中的数据资产使用记录。" />
      <Table rowKey="orderId" loading={loading} dataSource={deliveries} columns={orderColumns(true)} />
    </Space>
  );
}

function IdentityView({
  loading,
  credentials,
  stsGrants,
  walletProjections,
  contexts
}: {
  loading: boolean;
  credentials: CredentialSnapshot[];
  stsGrants: StsGrantSnapshot[];
  walletProjections: WalletProjection[];
  contexts: SubjectContext[];
}) {
  return (
    <Space direction="vertical" size={18} className="portal-stack">
      <PageTitle title="我的可信身份" subtitle="查看当前账号和代表身份可用的 VC / STS 摘要。" />
      <Card className="portal-card">
        <Typography.Paragraph>
          这里展示的是当前登录账号相关的 DID/VC 凭证、短期 STS 授权和钱包投影。生产环境中 VC / STS 的权威签发、校验和撤销仍由
          identity-service 承担，钱包余额与清结算以 wallet-service 主账本为准，市场侧只保留可审计的只读业务快照。
        </Typography.Paragraph>
      </Card>
      <Row gutter={[16, 16]}>
        <Col xs={24} lg={8}>
          <Card className="portal-card" title="代表身份">
            {contexts.map((item) => (
              <div className="identity-chip" key={item.contextId}>
                <BankOutlined />
                <span>{item.displayName}</span>
                <Tag>{item.subjectType}</Tag>
              </div>
            ))}
          </Card>
        </Col>
        <Col xs={24} lg={16}>
          <Card className="portal-card" title="凭证摘要">
            <Table
              rowKey="credentialId"
              size="small"
              loading={loading}
              dataSource={credentials}
              pagination={false}
              columns={[
                { title: "类型", dataIndex: "credentialType" },
                { title: "主体", dataIndex: "subjectId" },
                { title: "DID", dataIndex: "did", ellipsis: true },
                { title: "签发方", dataIndex: "issuerDid", ellipsis: true },
                { title: "状态", dataIndex: "credentialStatus", render: statusTag },
                { title: "校验", dataIndex: "verifyStatus", render: statusTag },
                { title: "到期", dataIndex: "expiresAt", render: formatDate }
              ]}
            />
          </Card>
        </Col>
      </Row>
      <Card className="portal-card" title="短期访问授权">
        <Table
          rowKey="grantId"
          loading={loading}
          dataSource={stsGrants}
          columns={[
            { title: "授权", dataIndex: "grantId" },
            { title: "账号", dataIndex: "subjectAccountId" },
            { title: "主体", dataIndex: "subjectOrgId" },
            { title: "资产", dataIndex: "assetId" },
            { title: "Audience", dataIndex: "audience", ellipsis: true },
            { title: "范围", dataIndex: "scope" },
            { title: "指纹", dataIndex: "tokenFingerprint", ellipsis: true },
            { title: "状态", dataIndex: "status", render: statusTag },
            { title: "到期", dataIndex: "expiresAt", render: formatDate }
          ]}
        />
      </Card>
      <Card className="portal-card" title="钱包投影">
        <Table
          rowKey="projectionId"
          loading={loading}
          dataSource={walletProjections}
          columns={[
            { title: "钱包", dataIndex: "walletId" },
            { title: "主体", dataIndex: "subjectId" },
            { title: "主体类型", dataIndex: "subjectType", render: tag },
            { title: "状态", dataIndex: "walletStatus", render: statusTag },
            { title: "余额投影", dataIndex: "balance", render: (value, row) => `${value} ${row.currency}` },
            { title: "清结算说明", dataIndex: "settlementStatus", render: statusTag }
          ]}
        />
      </Card>
    </Space>
  );
}

function BillingView({ loading, billing }: { loading: boolean; billing: BillingRecord[] }) {
  return (
    <Space direction="vertical" size={18} className="portal-stack">
      <PageTitle title="我的账单" subtitle="查看个人或企业代表身份产生的数据资产使用账单。" />
      <Card className="portal-card">
        <Typography.Paragraph>
          市场侧账单是资产订单产生的业务镜像，包含 walletSettlementId 用于对接 wallet-service 主账本。生产环境的余额、充值、分账和最终清结算以
          wallet-service 为准。
        </Typography.Paragraph>
      </Card>
      <Table
        rowKey="billingId"
        loading={loading}
        dataSource={billing}
        columns={[
          { title: "账单", dataIndex: "billingId" },
          { title: "订单", dataIndex: "orderId" },
          { title: "付款账号", dataIndex: "payerAccountId" },
          { title: "付款主体", dataIndex: "payerOrgId" },
          { title: "收款组织", dataIndex: "payeeOrgId" },
          { title: "金额", render: (_, row) => `${row.amount} ${row.currency}` },
          { title: "状态", dataIndex: "billingStatus", render: statusTag },
          { title: "钱包结算", dataIndex: "walletSettlementId", ellipsis: true },
          { title: "时间", dataIndex: "createdAt", render: formatDate }
        ]}
      />
    </Space>
  );
}

function DraftsView({ loading, drafts }: { loading: boolean; drafts: PortalDraft[] }) {
  return (
    <Space direction="vertical" size={18} className="portal-stack">
      <PageTitle
        title="我的资产草稿"
        subtitle="企业发布者可维护草稿并提交审核，平台将完成后续治理评估。"
        action={
          <Link href="/workspace/drafts/new">
            <Button type="primary" icon={<PlusOutlined />}>提交新草稿</Button>
          </Link>
        }
      />
      <Table
        rowKey="draftId"
        loading={loading}
        dataSource={drafts}
        columns={[
          { title: "草稿", dataIndex: "title" },
          { title: "主题域", dataIndex: "themeDomain", render: tag },
          { title: "敏感级别", dataIndex: "sensitivityLevel", render: tag },
          { title: "价格模式", dataIndex: "pricingMode", render: pricingLabel },
          { title: "草稿", dataIndex: "draftStatus", render: statusTag },
          { title: "企业审批", dataIndex: "enterpriseApprovalStatus", render: statusTag },
          { title: "市场审核", dataIndex: "marketReviewStatus", render: statusTag },
          { title: "可信空间", dataIndex: "trustedSpaceStatus", render: statusTag },
          { title: "详情同步", dataIndex: "detailSyncStatus", render: statusTag },
          { title: "更新", dataIndex: "updatedAt", render: formatDate }
        ]}
      />
    </Space>
  );
}

function NewDraftView({ contexts }: { contexts: SubjectContext[] }) {
  const { message } = App.useApp();
  const [form] = Form.useForm();
  const [submitting, setSubmitting] = useState(false);
  const enterpriseContexts = contexts.filter((item) => item.subjectType === "ENTERPRISE");
  async function submit(values: Partial<PortalDraft> & { description: string; policySummary: string }) {
    setSubmitting(true);
    try {
      const draft = await portalApi.submitDraft(values);
      message.success(`草稿已提交：${draft.draftId}`);
      form.resetFields();
    } catch (error) {
      message.error(error instanceof Error ? error.message : "草稿提交失败");
    } finally {
      setSubmitting(false);
    }
  }
  return (
    <Space direction="vertical" size={18} className="portal-stack">
      <PageTitle title="提交资产草稿" subtitle="企业代表身份描述数据样本、字段、策略和定价，提交后等待企业治理审批与市场复核。" />
      <Card className="portal-card">
        {!enterpriseContexts.length ? (
          <Empty description="当前账号没有企业代表身份，不能发布市场资产草稿" />
        ) : (
        <Form form={form} layout="vertical" onFinish={submit} initialValues={{ sensitivityLevel: "L2", pricingMode: "NEGOTIABLE", subjectContextId: enterpriseContexts[0]?.contextId }}>
          <Form.Item label="发布企业身份" name="subjectContextId" rules={[{ required: true, message: "请选择企业代表身份" }]}>
            <Select options={enterpriseContexts.map((item) => ({ label: `${item.displayName} / ${item.subjectOrgId}`, value: item.contextId }))} />
          </Form.Item>
          <Row gutter={16}>
            <Col xs={24} lg={12}>
              <Form.Item label="资产标题" name="title" rules={[{ required: true, message: "请输入资产标题" }]}>
                <Input placeholder="例如：区域产业链景气指数" />
              </Form.Item>
            </Col>
            <Col xs={24} lg={12}>
              <Form.Item label="主题域" name="themeDomain" rules={[{ required: true, message: "请输入主题域" }]}>
                <Input placeholder="供应链 / 能源 / 风控" />
              </Form.Item>
            </Col>
            <Col xs={24} lg={12}>
              <Form.Item label="敏感级别" name="sensitivityLevel">
                <Select options={["L1", "L2", "L3"].map((value) => ({ label: value, value }))} />
              </Form.Item>
            </Col>
            <Col xs={24} lg={12}>
              <Form.Item label="价格模式" name="pricingMode">
                <Select options={["FREE", "PAY_PER_USE", "SUBSCRIPTION", "NEGOTIABLE"].map((value) => ({ label: pricingLabel(value), value }))} />
              </Form.Item>
            </Col>
          </Row>
          <Row gutter={16}>
            <Col xs={24} lg={12}>
              <Form.Item label="企业端详情 URL" name="detailUrl" extra="市场审核通过后由后端抓取并脱敏缓存；生产环境禁止内网/本地地址。">
                <Input placeholder="https://enterprise.example.com/assets/detail/xxx" />
              </Form.Item>
            </Col>
            <Col xs={24} lg={12}>
              <Form.Item label="企业端详情 API" name="detailApi">
                <Input placeholder="/api/assets/detail/xxx" />
              </Form.Item>
            </Col>
          </Row>
          <Form.Item label="样本与字段说明" name="description" rules={[{ required: true, message: "请描述样本与字段" }]}>
            <Input.TextArea rows={4} placeholder="说明样本摘要、字段字典、更新周期和可用场景" />
          </Form.Item>
          <Form.Item label="使用策略摘要" name="policySummary" rules={[{ required: true, message: "请描述使用策略" }]}>
            <Input.TextArea rows={3} placeholder="说明授权对象、使用期限、脱敏规则和交付方式" />
          </Form.Item>
          <Space>
            <Button type="primary" htmlType="submit" loading={submitting} icon={<SendOutlined />}>提交审核</Button>
            <Link href="/workspace/drafts"><Button>返回草稿</Button></Link>
          </Space>
        </Form>
        )}
      </Card>
    </Space>
  );
}

function DatasetCards({ records, onApply, empty = "暂无公开资产" }: { records: MarketListing[]; onApply: (listing: MarketListing) => void; empty?: string }) {
  if (!records.length) return <Empty description={empty} />;
  return (
    <Row gutter={[16, 16]}>
      {records.map((item) => (
        <Col xs={24} md={12} xl={8} key={item.listingId}>
          <Card className="dataset-card" hoverable>
            <Space direction="vertical" size={12} className="portal-stack">
              <Space wrap>
                <Tag color="blue">{item.themeDomain}</Tag>
                <Tag color="purple">{item.sensitivityLevel}</Tag>
                <Tag color="green">{pricingLabel(item.pricingMode)}</Tag>
              </Space>
              <Typography.Title level={4}>{item.title}</Typography.Title>
              <Typography.Paragraph>{item.description}</Typography.Paragraph>
              <div className="provider-row">
                <BankOutlined />
                <span>{item.providerOrgName}</span>
              </div>
              <Space wrap>
                {item.tags.map((tagText) => <Tag key={tagText}>{tagText}</Tag>)}
              </Space>
              <div className="dataset-actions">
                <Link href={`/datasets/${item.listingId}`}><Button>查看详情</Button></Link>
                <Button type="primary" onClick={() => onApply(item)}>申请使用</Button>
              </div>
            </Space>
          </Card>
        </Col>
      ))}
    </Row>
  );
}

function SectionHeader({ eyebrow, title, action }: { eyebrow: string; title: string; action?: ReactNode }) {
  return (
    <div className="section-header">
      <div>
        <span>{eyebrow}</span>
        <Typography.Title level={2}>{title}</Typography.Title>
      </div>
      {action}
    </div>
  );
}

function PageTitle({ title, subtitle, action }: { title: string; subtitle: string; action?: ReactNode }) {
  return (
    <div className="page-title">
      <div>
        <Typography.Title>{title}</Typography.Title>
        <Typography.Paragraph>{subtitle}</Typography.Paragraph>
      </div>
      {action}
    </div>
  );
}

function QuickStat({ title, value, href, icon }: { title: string; value: number; href: string; icon: ReactNode }) {
  return (
    <Col xs={24} sm={12} lg={6}>
      <Link href={href}>
        <Card className="quick-stat" hoverable>
          <div className="scenario-icon">{icon}</div>
          <Statistic title={title} value={value} />
        </Card>
      </Link>
    </Col>
  );
}

function orderColumns(delivery = false): ColumnsType<MarketOrder> {
  return [
    { title: delivery ? "交付资产" : "申请资产", dataIndex: "assetTitle", render: (text, row) => <Entity title={text} subtitle={row.orderId} /> },
    { title: "Provider", dataIndex: "providerOrgId", render: tag },
    { title: "用途", dataIndex: "usagePurpose" },
    { title: "审批", dataIndex: "approvalStatus", render: statusTag },
    { title: "交换", dataIndex: "exchangeStatus", render: statusTag },
    { title: "STS", dataIndex: "stsGrantId", render: (value) => (value ? <Tag color="blue">已授权</Tag> : <Tag>待授权</Tag>) },
    { title: "更新时间", dataIndex: "updatedAt", render: formatDate }
  ];
}

function Entity({ title, subtitle }: { title: string; subtitle: string }) {
  return (
    <div className="entity">
      <strong>{title}</strong>
      <small>{subtitle}</small>
    </div>
  );
}

function unique(values: string[]) {
  return Array.from(new Set(values.filter(Boolean)));
}

function pricingLabel(value: string) {
  const labels: Record<string, string> = {
    FREE: "免费试用",
    PAY_PER_USE: "按次计费",
    SUBSCRIPTION: "订阅",
    NEGOTIABLE: "议价"
  };
  return labels[value] || value;
}

function deliveryLabel(value: string) {
  const labels: Record<string, string> = {
    OPEN: "开放申请",
    APPROVAL_REQUIRED: "需审批"
  };
  return labels[value] || value;
}

function statusTag(value: string) {
  const color = /ACTIVE|VALID|APPROVED|COMPLETED|SETTLED|SUCCESS|SUBMITTED/.test(value) ? "green" : /PENDING|APPROVING|NOT_STARTED|DRAFT/.test(value) ? "gold" : "blue";
  return <Tag color={color}>{value}</Tag>;
}

function tag(value: string) {
  return <Tag color="blue">{value}</Tag>;
}

function formatDate(value?: string) {
  if (!value) return "-";
  return value.replace("T", " ").slice(0, 16);
}
