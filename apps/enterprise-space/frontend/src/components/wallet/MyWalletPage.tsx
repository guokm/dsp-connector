"use client";

import { DownloadOutlined, ReloadOutlined, SafetyCertificateOutlined, WalletOutlined } from "@ant-design/icons";
import { App, Button, Card, Col, Descriptions, Input, Row, Select, Space, Spin, Statistic, Table, Tag } from "antd";
import { useRouter } from "next/navigation";
import type { ReactNode } from "react";
import { useEffect, useState } from "react";
import { ConsoleShell } from "@/components/layout/ConsoleShell";
import { getMeProfile } from "@/lib/api/auth";
import {
  exportMyWalletAudit,
  getMyWallet,
  getMyWalletSettlements,
  reconcileMyWallet,
  requestMySettlementAppeal,
  requestMySettlementReview,
  syncMyWallet
} from "@/lib/api/identity-wallet";
import { clearSession, getAccessToken, getProfile, saveProfile } from "@/lib/session";
import { MeProfile, MyWallet, WalletSettlementRecord } from "@/lib/types";

/**
 * 我的钱包页面。
 */
export function MyWalletPage() {
  const { message } = App.useApp();
  const router = useRouter();
  const [profile, setProfile] = useState<MeProfile | null>(getProfile());
  const [wallet, setWallet] = useState<MyWallet | null>(null);
  const [settlements, setSettlements] = useState<WalletSettlementRecord[]>([]);
  const [settlementKeyword, setSettlementKeyword] = useState("");
  const [settlementStatus, setSettlementStatus] = useState<string | undefined>();
  const [loading, setLoading] = useState(true);
  const [operating, setOperating] = useState(false);

  useEffect(() => {
    if (!getAccessToken()) {
      router.replace("/login");
      return;
    }
    void loadPage();
  }, [router]);

  async function loadPage() {
    setLoading(true);
    try {
      const [currentProfile, currentWallet, settlementPage] = await Promise.all([
        getMeProfile(),
        getMyWallet(),
        getMyWalletSettlements({ keyword: settlementKeyword, status: settlementStatus })
      ]);
      setProfile(currentProfile);
      saveProfile(currentProfile);
      setWallet(currentWallet);
      setSettlements(settlementPage.records);
    } catch (error) {
      clearSession();
      message.error(error instanceof Error ? error.message : "钱包页面加载失败，请重新登录");
      router.replace("/login");
    } finally {
      setLoading(false);
    }
  }

  async function handleSync() {
    setOperating(true);
    try {
      const synced = await syncMyWallet();
      const settlementPage = await getMyWalletSettlements({ keyword: settlementKeyword, status: settlementStatus });
      setWallet(synced);
      setSettlements(settlementPage.records);
      message.success("钱包已同步");
    } catch (error) {
      message.error(error instanceof Error ? error.message : "钱包同步失败");
    } finally {
      setOperating(false);
    }
  }

  async function handleExport() {
    setOperating(true);
    try {
      await exportMyWalletAudit();
      downloadSettlementsCsv(settlements);
      message.success("钱包台账已导出");
    } catch (error) {
      message.error(error instanceof Error ? error.message : "钱包台账导出失败");
    } finally {
      setOperating(false);
    }
  }

  async function handleReconcile() {
    setOperating(true);
    try {
      const summary = await reconcileMyWallet();
      const [currentWallet, settlementPage] = await Promise.all([
        getMyWallet(),
        getMyWalletSettlements({ keyword: settlementKeyword, status: settlementStatus })
      ]);
      setWallet(currentWallet);
      setSettlements(settlementPage.records);
      message.success(`钱包对账完成，异常 ${summary.exceptionRecords} 笔`);
    } catch (error) {
      message.error(error instanceof Error ? error.message : "钱包对账失败");
    } finally {
      setOperating(false);
    }
  }

  async function handleReview(record: WalletSettlementRecord) {
    setOperating(true);
    try {
      await requestMySettlementReview({
        settlementRecordId: record.settlementRecordId,
        reason: `用户侧申请复核：${record.settlementStatus}/${record.reconciliationStatus}`
      });
      message.success("结算复核申请已提交");
    } catch (error) {
      message.error(error instanceof Error ? error.message : "复核申请提交失败");
    } finally {
      setOperating(false);
    }
  }

  async function handleAppeal(record: WalletSettlementRecord) {
    setOperating(true);
    try {
      await requestMySettlementAppeal({
        settlementRecordId: record.settlementRecordId,
        reason: `用户侧异常申诉：${record.settlementStatus}/${record.reconciliationStatus}`
      });
      message.success("结算异常申诉已提交");
      await loadPage();
    } catch (error) {
      message.error(error instanceof Error ? error.message : "申诉提交失败");
    } finally {
      setOperating(false);
    }
  }

  if (loading || !wallet) {
    return (
      <div style={{ minHeight: "100vh", display: "grid", placeItems: "center", background: "#F5F7FA" }}>
        <Spin size="large" tip="正在装载钱包..." />
      </div>
    );
  }

  return (
    <ConsoleShell
      selectedKey="/wallet"
      title="我的钱包"
      subtitle={wallet.ledgerSourceMessage}
      profile={profile}
    >
      <Row gutter={[16, 16]}>
        <Col xs={24} md={12} xl={6}>
          <MetricCard title="本地可见余额" value={wallet.balanceAmount} suffix={wallet.currency} tone="#1677FF" />
        </Col>
        <Col xs={24} md={12} xl={6}>
          <MetricCard title="累计结算" value={wallet.totalAmount} suffix={wallet.currency} tone="#52C41A" />
        </Col>
        <Col xs={24} md={12} xl={6}>
          <MetricCard title="待处理" value={wallet.pendingAmount} suffix={wallet.currency} tone="#FAAD14" />
        </Col>
        <Col xs={24} md={12} xl={6}>
          <MetricCard title="异常金额" value={wallet.exceptionAmount} suffix={wallet.currency} tone="#FF4D4F" />
        </Col>
      </Row>

      <Row gutter={[16, 16]} style={{ marginTop: 16 }}>
        <Col xs={24} xl={9}>
          <Card bordered={false} style={{ borderRadius: 12, boxShadow: "0 8px 24px rgba(29, 33, 41, 0.06)", minHeight: "100%" }}>
            <div style={{ display: "flex", justifyContent: "space-between", gap: 12, alignItems: "flex-start" }}>
              <div>
                <div className="section-title">钱包主档</div>
                <div className="section-caption">{wallet.subjectType === "PARTNER_ORG" ? "机构钱包账号与分账比例" : "个人申请相关结算视图"}</div>
              </div>
              <Tag color="blue">{wallet.ledgerSource}</Tag>
            </div>
            <Descriptions column={1} style={{ marginTop: 18 }}>
              <Descriptions.Item label="主体类型">{wallet.subjectType}</Descriptions.Item>
              <Descriptions.Item label="机构">{wallet.organizationName || wallet.orgName || "-"}</Descriptions.Item>
              <Descriptions.Item label="伙伴机构">{wallet.partnerOrgId || "-"}</Descriptions.Item>
              <Descriptions.Item label="钱包账号">{wallet.walletUserId || "-"}</Descriptions.Item>
              <Descriptions.Item label="钱包状态">
                <Tag color={wallet.walletStatus === "READY" ? "green" : "gold"}>{wallet.walletStatus || "未创建"}</Tag>
              </Descriptions.Item>
              <Descriptions.Item label="分账比例">{wallet.settlementRatioBps == null ? "-" : `${wallet.settlementRatioBps / 100}%`}</Descriptions.Item>
              <Descriptions.Item label="最近同步">{wallet.lastSyncTime || "-"}</Descriptions.Item>
            </Descriptions>
          </Card>
        </Col>
        <Col xs={24} xl={15}>
          <Card bordered={false} style={{ borderRadius: 12, boxShadow: "0 8px 24px rgba(29, 33, 41, 0.06)", minHeight: "100%" }}>
            <div style={{ display: "flex", justifyContent: "space-between", gap: 16, alignItems: "flex-start", marginBottom: 16 }}>
              <div>
                <div className="section-title">对账概览</div>
                <div className="section-caption">总流水 {wallet.totalRecords} 笔，已匹配 {wallet.reconciledRecords} 笔，异常 {wallet.exceptionRecords} 笔。</div>
              </div>
              <Space>
                <Button icon={<ReloadOutlined />} loading={operating} onClick={() => void handleSync()}>
                  同步
                </Button>
                {canReconcileWallet(profile) ? (
                  <Button icon={<SafetyCertificateOutlined />} loading={operating} onClick={() => void handleReconcile()}>
                    对账
                  </Button>
                ) : null}
                <Button type="primary" icon={<DownloadOutlined />} loading={operating} onClick={() => void handleExport()}>
                  导出
                </Button>
              </Space>
            </div>
            <Row gutter={[12, 12]}>
              <Col xs={24} md={8}>
                <StatusCard icon={<WalletOutlined />} title="已匹配" value={wallet.reconciledRecords} tone="#52C41A" />
              </Col>
              <Col xs={24} md={8}>
                <StatusCard icon={<SafetyCertificateOutlined />} title="异常" value={wallet.exceptionRecords} tone="#FF4D4F" />
              </Col>
              <Col xs={24} md={8}>
                <StatusCard icon={<ReloadOutlined />} title="状态数" value={Object.keys(wallet.statusCounts || {}).length} tone="#1677FF" />
              </Col>
            </Row>
          </Card>
        </Col>
      </Row>

      <Card bordered={false} style={{ borderRadius: 12, boxShadow: "0 8px 24px rgba(29, 33, 41, 0.06)", marginTop: 16 }}>
        <div style={{ display: "flex", justifyContent: "space-between", gap: 12, alignItems: "center" }}>
          <div className="section-title">结算流水</div>
          <Space wrap>
            <Input.Search
              allowClear
              placeholder="业务编号 / 结算编号"
              value={settlementKeyword}
              onChange={(event) => setSettlementKeyword(event.target.value)}
              onSearch={() => void loadPage()}
              style={{ width: 220 }}
            />
            <Select
              allowClear
              placeholder="结算状态"
              value={settlementStatus}
              onChange={(value) => setSettlementStatus(value)}
              options={[
                { label: "已结算", value: "SETTLED" },
                { label: "失败", value: "FAILED" },
                { label: "待处理", value: "PENDING" }
              ]}
              style={{ width: 128 }}
            />
            <Button onClick={() => void loadPage()}>筛选</Button>
          </Space>
        </div>
        <Table
          rowKey="settlementRecordId"
          style={{ marginTop: 16 }}
          pagination={false}
          dataSource={settlements}
          scroll={{ x: 1150 }}
          columns={[
            { title: "台账编号", dataIndex: "settlementRecordId", width: 150 },
            { title: "业务类型", dataIndex: "businessType", width: 160 },
            { title: "业务编号", dataIndex: "businessId", width: 170 },
            { title: "钱包用户", dataIndex: "walletUserId", width: 180, render: (value: string | null) => value || "-" },
            { title: "金额", dataIndex: "amount", width: 120, render: (value: number | null) => value ?? "-" },
            { title: "币种", dataIndex: "currency", width: 90 },
            { title: "结算状态", dataIndex: "settlementStatus", width: 120, render: (value: string) => <Tag color={settlementColor(value)}>{value}</Tag> },
            { title: "奖励状态", dataIndex: "rewardStatus", width: 140, render: (value: string | null) => value || "-" },
            { title: "对账", dataIndex: "reconciliationStatus", width: 120, render: (value: string) => <Tag color={reconcileColor(value)}>{value}</Tag> },
            { title: "更新时间", dataIndex: "updatedAt", width: 150 },
            {
              title: "操作",
              key: "actions",
              width: 170,
              render: (_, record: WalletSettlementRecord) => (
                <Space>
                  <Button size="small" loading={operating} onClick={() => void handleReview(record)}>
                    复核
                  </Button>
                  <Button size="small" danger loading={operating} onClick={() => void handleAppeal(record)}>
                    申诉
                  </Button>
                </Space>
              )
            }
          ]}
        />
      </Card>
    </ConsoleShell>
  );
}

function MetricCard({ title, value, suffix, tone }: { title: string; value: number; suffix: string; tone: string }) {
  return (
    <Card bordered={false} style={{ borderRadius: 12, boxShadow: "0 8px 24px rgba(29, 33, 41, 0.06)" }}>
      <Statistic title={title} value={value} precision={2} suffix={suffix} valueStyle={{ color: tone, fontWeight: 700 }} />
    </Card>
  );
}

function StatusCard({ icon, title, value, tone }: { icon: ReactNode; title: string; value: number; tone: string }) {
  return (
    <div style={{ display: "flex", alignItems: "center", gap: 12, padding: 16, borderRadius: 12, background: "#F5F7FA" }}>
      <div style={{ display: "grid", placeItems: "center", width: 38, height: 38, borderRadius: 10, background: `${tone}14`, color: tone }}>
        {icon}
      </div>
      <div>
        <div style={{ color: "#86909C", fontSize: 13 }}>{title}</div>
        <div style={{ color: "#1D2129", fontSize: 20, fontWeight: 700 }}>{value}</div>
      </div>
    </div>
  );
}

function settlementColor(status: string) {
  if (["SETTLED", "SUCCESS", "RECORDED"].includes(status)) {
    return "green";
  }
  return status === "FAILED" ? "red" : "gold";
}

function reconcileColor(status: string) {
  if (status === "MATCHED") {
    return "green";
  }
  return status === "EXCEPTION" ? "red" : "gold";
}

function canReconcileWallet(profile: MeProfile | null) {
  const roles = profile?.roleCodes || [];
  return roles.some((role) => [
    "ROLE_PLATFORM_ADMIN",
    "ROLE_PARTNER_ADMIN",
    "ROLE_GOVERNANCE_MANAGER",
    "ROLE_WALLET_MANAGER",
    "ROLE_FINANCE_OPERATOR"
  ].includes(role));
}

function downloadSettlementsCsv(records: WalletSettlementRecord[]) {
  const header = [
    "settlementRecordId",
    "businessType",
    "businessId",
    "partnerOrgId",
    "walletUserId",
    "settlementId",
    "settlementStatus",
    "rewardStatus",
    "amount",
    "currency",
    "billPeriod",
    "reconciliationStatus",
    "updatedAt"
  ];
  const rows = records.map((record) =>
    header
      .map((key) => {
        const value = String((record as unknown as Record<string, unknown>)[key] ?? "");
        return `"${value.replaceAll("\"", "\"\"")}"`;
      })
      .join(",")
  );
  const blob = new Blob([[header.join(","), ...rows].join("\n")], { type: "text/csv;charset=utf-8" });
  const url = URL.createObjectURL(blob);
  const link = document.createElement("a");
  link.href = url;
  link.download = "wallet-settlements.csv";
  link.click();
  URL.revokeObjectURL(url);
}
