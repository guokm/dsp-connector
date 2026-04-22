"use client";

import { CheckCircleOutlined, ReloadOutlined, SafetyCertificateOutlined, SyncOutlined } from "@ant-design/icons";
import { App, Button, Card, Col, Descriptions, Row, Space, Spin, Table, Tag } from "antd";
import { useRouter } from "next/navigation";
import type { ReactNode } from "react";
import { useEffect, useState } from "react";
import { ConsoleShell } from "@/components/layout/ConsoleShell";
import { getMeProfile } from "@/lib/api/auth";
import {
  getMyTrustProfile,
  refreshMyTrustProfile,
  requestMyCredentialRenewal,
  verifyMyCredential
} from "@/lib/api/identity-wallet";
import { clearSession, getAccessToken, getProfile, saveProfile } from "@/lib/session";
import { MeProfile, TrustProfile, TrustedCredential } from "@/lib/types";

/**
 * 我的可信身份页面。
 */
export function MyTrustedIdentityPage() {
  const { message } = App.useApp();
  const router = useRouter();
  const [profile, setProfile] = useState<MeProfile | null>(getProfile());
  const [trustProfile, setTrustProfile] = useState<TrustProfile | null>(null);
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
      const [currentProfile, currentTrustProfile] = await Promise.all([
        getMeProfile(),
        getMyTrustProfile()
      ]);
      setProfile(currentProfile);
      saveProfile(currentProfile);
      setTrustProfile(currentTrustProfile);
    } catch (error) {
      clearSession();
      message.error(error instanceof Error ? error.message : "可信身份页面加载失败，请重新登录");
      router.replace("/login");
    } finally {
      setLoading(false);
    }
  }

  async function handleRefresh() {
    setOperating(true);
    try {
      const refreshed = await refreshMyTrustProfile();
      setTrustProfile(refreshed);
      message.success("可信身份已刷新");
    } catch (error) {
      message.error(error instanceof Error ? error.message : "可信身份刷新失败");
    } finally {
      setOperating(false);
    }
  }

  async function handleVerify(credentialId: string) {
    setOperating(true);
    try {
      await verifyMyCredential(credentialId);
      message.success("凭证校验已完成");
      await loadPage();
    } catch (error) {
      message.error(error instanceof Error ? error.message : "凭证校验失败");
    } finally {
      setOperating(false);
    }
  }

  async function handleRenew(credentialId: string) {
    setOperating(true);
    try {
      await requestMyCredentialRenewal(credentialId);
      message.success("续期申请已提交");
    } catch (error) {
      message.error(error instanceof Error ? error.message : "续期申请提交失败");
    } finally {
      setOperating(false);
    }
  }

  if (loading || !trustProfile) {
    return (
      <div style={{ minHeight: "100vh", display: "grid", placeItems: "center", background: "#F5F7FA" }}>
        <Spin size="large" tip="正在装载可信身份..." />
      </div>
    );
  }

  const credentialExpiry = resolveCredentialExpiry(trustProfile.credentials, trustProfile.credentialId);

  return (
    <ConsoleShell
      selectedKey="/identity"
      title="我的可信身份"
      subtitle={trustProfile.statusMessage}
      profile={profile}
    >
      <Row gutter={[16, 16]}>
        <Col xs={24} xl={16}>
          <Card bordered={false} style={{ borderRadius: 12, boxShadow: "0 8px 24px rgba(29, 33, 41, 0.06)" }}>
            <div style={{ display: "flex", justifyContent: "space-between", gap: 16, alignItems: "flex-start" }}>
              <div>
                <div className="section-title">可信主体</div>
                <div className="section-caption">{trustProfile.subjectType === "PARTNER_ORG" ? "伙伴机构 DID / VC / STS 访问授权" : "企业内部 IAM 信任主体"}</div>
              </div>
              <Button type="primary" icon={<ReloadOutlined />} loading={operating} onClick={() => void handleRefresh()}>
                刷新
              </Button>
            </div>
            <Descriptions column={{ xs: 1, md: 2 }} style={{ marginTop: 18 }}>
              <Descriptions.Item label="主体类型">{trustProfile.subjectType}</Descriptions.Item>
              <Descriptions.Item label="机构名称">{trustProfile.orgName || "-"}</Descriptions.Item>
              <Descriptions.Item label="伙伴机构">{trustProfile.partnerOrgId || "-"}</Descriptions.Item>
              <Descriptions.Item label="Participant">{trustProfile.participantId || "-"}</Descriptions.Item>
              <Descriptions.Item label="DID">{trustProfile.did || "-"}</Descriptions.Item>
              <Descriptions.Item label="身份状态">
                <Tag color={identityColor(trustProfile.identityStatus)}>{trustProfile.identityStatus || "未同步"}</Tag>
              </Descriptions.Item>
              <Descriptions.Item label="当前凭证">{trustProfile.credentialId || "-"}</Descriptions.Item>
              <Descriptions.Item label="签发方">{trustProfile.issuerDid || "-"}</Descriptions.Item>
              <Descriptions.Item label="到期提醒">
                <Tag color={credentialExpiry.color}>{credentialExpiry.label}</Tag>
              </Descriptions.Item>
              <Descriptions.Item label="钱包账号">{trustProfile.walletUserId || "-"}</Descriptions.Item>
              <Descriptions.Item label="最近同步">{trustProfile.lastSyncTime || "-"}</Descriptions.Item>
            </Descriptions>
          </Card>
        </Col>
        <Col xs={24} xl={8}>
          <Card bordered={false} style={{ borderRadius: 12, boxShadow: "0 8px 24px rgba(29, 33, 41, 0.06)", minHeight: "100%" }}>
            <Space direction="vertical" size={18} style={{ width: "100%" }}>
              <TrustSignal icon={<SafetyCertificateOutlined />} label="VC 凭证" value={String(trustProfile.credentials.length)} tone="#1677FF" />
              <TrustSignal icon={<CheckCircleOutlined />} label="STS 授权" value={String(trustProfile.stsGrants.length)} tone="#52C41A" />
              <TrustSignal icon={<SafetyCertificateOutlined />} label="凭证到期" value={credentialExpiry.shortLabel} tone={credentialExpiry.tone} />
              <TrustSignal icon={<SyncOutlined />} label="台账来源" value={trustProfile.ledgerSource} tone="#FAAD14" />
            </Space>
          </Card>
        </Col>
      </Row>

      <Card bordered={false} style={{ borderRadius: 12, boxShadow: "0 8px 24px rgba(29, 33, 41, 0.06)", marginTop: 16 }}>
        <div className="section-title">VC 凭证</div>
        <Table
          rowKey="credentialId"
          style={{ marginTop: 16 }}
          pagination={false}
          dataSource={trustProfile.credentials}
          scroll={{ x: 1100 }}
          columns={[
            { title: "凭证编号", dataIndex: "credentialId", width: 190 },
            { title: "凭证类型", dataIndex: "credentialType", width: 210 },
            { title: "DID", dataIndex: "did", width: 240 },
            { title: "状态", dataIndex: "credentialStatus", width: 120, render: (value: string) => <Tag color={credentialColor(value)}>{value}</Tag> },
            { title: "校验", dataIndex: "verifyStatus", width: 120, render: (value: string | null) => <Tag color={verifyColor(value)}>{value || "UNVERIFIED"}</Tag> },
            { title: "过期时间", dataIndex: "expirationDate", width: 180, render: (value: string | null) => value || "-" },
            { title: "到期提醒", dataIndex: "expirationDate", width: 130, render: (value: string | null) => {
              const expiry = formatCredentialExpiry(value);
              return <Tag color={expiry.color}>{expiry.shortLabel}</Tag>;
            } },
            {
              title: "操作",
              key: "actions",
              width: 170,
              render: (_, record: TrustedCredential) => (
                <Space>
                  <Button size="small" onClick={() => void handleVerify(record.credentialId)} loading={operating}>
                    校验
                  </Button>
                  <Button size="small" onClick={() => void handleRenew(record.credentialId)} loading={operating}>
                    续期
                  </Button>
                </Space>
              )
            }
          ]}
        />
      </Card>

      <Card bordered={false} style={{ borderRadius: 12, boxShadow: "0 8px 24px rgba(29, 33, 41, 0.06)", marginTop: 16 }}>
        <div className="section-title">STS 访问授权</div>
        <Table
          rowKey="grantId"
          style={{ marginTop: 16 }}
          pagination={false}
          dataSource={trustProfile.stsGrants}
          scroll={{ x: 980 }}
          columns={[
            { title: "授权编号", dataIndex: "grantId", width: 150 },
            { title: "访问对象", dataIndex: "audience", width: 180 },
            { title: "访问范围", dataIndex: "scope", width: 220 },
            { title: "令牌指纹", dataIndex: "tokenFingerprint", width: 140 },
            { title: "DCP 证明", dataIndex: "dcpProofStatus", width: 120, render: (value: string | null) => <Tag>{value || "-"}</Tag> },
            { title: "状态", dataIndex: "status", width: 100, render: (value: string) => <Tag color={value === "ACTIVE" ? "green" : "default"}>{value}</Tag> },
            { title: "过期时间", dataIndex: "expiresAt", width: 170 }
          ]}
        />
      </Card>
    </ConsoleShell>
  );
}

function TrustSignal({ icon, label, value, tone }: { icon: ReactNode; label: string; value: string; tone: string }) {
  return (
    <div style={{ display: "flex", alignItems: "center", gap: 14 }}>
      <div style={{ display: "grid", placeItems: "center", width: 42, height: 42, borderRadius: 12, background: `${tone}14`, color: tone }}>
        {icon}
      </div>
      <div>
        <div style={{ color: "#86909C", fontSize: 13 }}>{label}</div>
        <div style={{ color: "#1D2129", fontSize: 20, fontWeight: 700, marginTop: 2 }}>{value}</div>
      </div>
    </div>
  );
}

function identityColor(status: string | null) {
  if (!status) {
    return "default";
  }
  if (["SYNCED", "ACTIVE", "READY", "IAM_TRUSTED"].includes(status)) {
    return "green";
  }
  return status === "FAILED" ? "red" : "gold";
}

function credentialColor(status: string) {
  if (["ACTIVE", "VALID", "SYNCED", "ISSUED"].includes(status)) {
    return "green";
  }
  return status?.includes("FAILED") || status?.includes("REVOKED") ? "red" : "gold";
}

function verifyColor(status: string | null) {
  if (!status) {
    return "default";
  }
  if (["VALID", "LOCAL_VALID"].includes(status)) {
    return "green";
  }
  return status.includes("INVALID") || status.includes("REVOKED") ? "red" : "gold";
}

function resolveCredentialExpiry(credentials: TrustedCredential[], credentialId: string | null) {
  const activeCredential = credentials.find((item) => item.credentialId === credentialId)
    ?? credentials.find((item) => ["ACTIVE", "VALID", "SYNCED", "ISSUED"].includes(item.credentialStatus))
    ?? credentials[0];
  return formatCredentialExpiry(activeCredential?.expirationDate ?? null);
}

function formatCredentialExpiry(expirationDate: string | null) {
  if (!expirationDate) {
    return { label: "未配置过期时间", shortLabel: "未配置", color: "default", tone: "#86909C" };
  }
  const expiration = new Date(expirationDate);
  if (Number.isNaN(expiration.getTime())) {
    return { label: "过期时间异常", shortLabel: "异常", color: "red", tone: "#FF4D4F" };
  }
  const today = new Date();
  today.setHours(0, 0, 0, 0);
  expiration.setHours(0, 0, 0, 0);
  const daysLeft = Math.ceil((expiration.getTime() - today.getTime()) / 86_400_000);
  if (daysLeft < 0) {
    return { label: `已过期 ${Math.abs(daysLeft)} 天`, shortLabel: "已过期", color: "red", tone: "#FF4D4F" };
  }
  if (daysLeft <= 7) {
    return { label: `${daysLeft} 天内过期，建议立即续期`, shortLabel: `${daysLeft} 天`, color: "red", tone: "#FF4D4F" };
  }
  if (daysLeft <= 30) {
    return { label: `${daysLeft} 天内过期`, shortLabel: `${daysLeft} 天`, color: "gold", tone: "#FAAD14" };
  }
  return { label: `${daysLeft} 天后过期`, shortLabel: `${daysLeft} 天`, color: "green", tone: "#52C41A" };
}
