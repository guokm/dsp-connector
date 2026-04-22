"use client";

import { CheckCircleOutlined, CloseCircleOutlined, DeleteOutlined, DownloadOutlined, FileDoneOutlined, KeyOutlined, PlusOutlined, ReloadOutlined, SafetyCertificateOutlined } from "@ant-design/icons";
import { App, Button, Card, Descriptions, Form, Input, InputNumber, Modal, Popconfirm, Select, Space, Table, Tabs, Tag } from "antd";
import type { TabsProps } from "antd";
import { useEffect, useState } from "react";
import { useRouter } from "next/navigation";
import { getMeProfile } from "@/lib/api/auth";
import {
  exportPartnerWalletAudit,
  getPartnerIdentityWalletAuditRecords,
  getPartnerTrustProfile,
  getPartnerWallet,
  issuePartnerCredential,
  issuePartnerStsToken,
  reconcilePartnerWallet,
  requestPartnerSettlementReview,
  revokePartnerCredential,
  syncPartnerTrustProfile,
  syncPartnerWallet,
  updatePartnerWalletSettlementRatio,
  verifyPartnerCredential
} from "@/lib/api/identity-wallet";
import {
  acceptPartnerInvite,
  completePartnerCertification,
  deletePartnerUser,
  getPartnerInvitationList,
  getPartnerOrganizationList,
  getPartnerUserList,
  invitePartner,
  resetPartnerUserPassword,
  savePartnerOrganization,
  savePartnerUser,
  updatePartnerOrganization,
  updatePartnerUser
} from "@/lib/api/partner";
import { ConsoleShell } from "@/components/layout/ConsoleShell";
import { clearSession, getAccessToken, getProfile, saveProfile } from "@/lib/session";
import { MeProfile, MyWallet, OperationAuditRecord, PartnerInvitation, PartnerOrganization, PartnerUser, TrustProfile, TrustedCredential, WalletSettlementRecord } from "@/lib/types";

type PartnerTabKey = "organization" | "trust" | "wallet" | "audit" | "invitation" | "user";

/**
 * 伙伴接入管理页。
 */
export function PartnerManagementPage() {
  const { message } = App.useApp();
  const [orgForm] = Form.useForm();
  const [inviteForm] = Form.useForm();
  const [acceptForm] = Form.useForm();
  const [certificationForm] = Form.useForm();
  const [userForm] = Form.useForm();
  const router = useRouter();
  const [profile, setProfile] = useState<MeProfile | null>(getProfile());
  const [activeTab, setActiveTab] = useState<PartnerTabKey>("organization");
  const [loading, setLoading] = useState(false);
  const [saving, setSaving] = useState(false);
  const [organizations, setOrganizations] = useState<PartnerOrganization[]>([]);
  const [invitations, setInvitations] = useState<PartnerInvitation[]>([]);
  const [users, setUsers] = useState<PartnerUser[]>([]);
  const [selectedOrgId, setSelectedOrgId] = useState<string | null>(null);
  const [partnerTrustProfile, setPartnerTrustProfile] = useState<TrustProfile | null>(null);
  const [partnerWallet, setPartnerWallet] = useState<MyWallet | null>(null);
  const [partnerAudits, setPartnerAudits] = useState<OperationAuditRecord[]>([]);
  const [detailLoading, setDetailLoading] = useState(false);
  const [editingOrganization, setEditingOrganization] = useState<PartnerOrganization | null>(null);
  const [editingUser, setEditingUser] = useState<PartnerUser | null>(null);
  const [orgModalOpen, setOrgModalOpen] = useState(false);
  const [inviteModalOpen, setInviteModalOpen] = useState(false);
  const [acceptModalOpen, setAcceptModalOpen] = useState(false);
  const [certificationModalOpen, setCertificationModalOpen] = useState(false);
  const [userModalOpen, setUserModalOpen] = useState(false);
  const [currentInvitation, setCurrentInvitation] = useState<PartnerInvitation | null>(null);
  const [currentOrganization, setCurrentOrganization] = useState<PartnerOrganization | null>(null);

  useEffect(() => {
    if (!getAccessToken()) {
      router.replace("/login");
      return;
    }
    void loadPage();
  }, []);

  async function loadPage() {
    setLoading(true);
    try {
      const [currentProfile, organizationPage, invitationPage, userPage] = await Promise.all([
        getMeProfile(),
        getPartnerOrganizationList(),
        getPartnerInvitationList(),
        getPartnerUserList()
      ]);
      setProfile(currentProfile);
      saveProfile(currentProfile);
      setOrganizations(organizationPage.records);
      setInvitations(invitationPage.records);
      setUsers(userPage.records);
      const nextSelectedOrgId = selectedOrgId || organizationPage.records[0]?.partnerOrgId || null;
      setSelectedOrgId(nextSelectedOrgId);
      if (nextSelectedOrgId) {
        await loadPartnerDetails(nextSelectedOrgId);
      }
    } catch (error) {
      clearSession();
      message.error(error instanceof Error ? error.message : "伙伴接入页面加载失败，请重新登录");
      router.replace("/login");
    } finally {
      setLoading(false);
    }
  }

  async function loadPartnerDetails(partnerOrgId: string) {
    setDetailLoading(true);
    try {
      const [trustProfile, walletProfile, auditPage] = await Promise.all([
        getPartnerTrustProfile(partnerOrgId),
        getPartnerWallet(partnerOrgId),
        getPartnerIdentityWalletAuditRecords(partnerOrgId)
      ]);
      setPartnerTrustProfile(trustProfile);
      setPartnerWallet(walletProfile);
      setPartnerAudits(auditPage.records);
    } catch (error) {
      message.warning(error instanceof Error ? error.message : "伙伴身份/钱包详情加载失败");
      setPartnerTrustProfile(null);
      setPartnerWallet(null);
      setPartnerAudits([]);
    } finally {
      setDetailLoading(false);
    }
  }

  async function handleSelectOrganization(partnerOrgId: string) {
    setSelectedOrgId(partnerOrgId);
    await loadPartnerDetails(partnerOrgId);
  }

  async function handleSyncPartnerTrust() {
    if (!selectedOrgId) {
      return;
    }
    setSaving(true);
    try {
      const refreshed = await syncPartnerTrustProfile(selectedOrgId);
      setPartnerTrustProfile(refreshed);
      message.success("伙伴可信身份已同步");
    } catch (error) {
      message.error(error instanceof Error ? error.message : "伙伴可信身份同步失败");
    } finally {
      setSaving(false);
    }
  }

  async function handleIssuePartnerCredential() {
    if (!selectedOrgId) {
      return;
    }
    setSaving(true);
    try {
      const refreshed = await issuePartnerCredential(selectedOrgId);
      setPartnerTrustProfile(refreshed);
      message.success("伙伴可信身份凭证已发起签发");
    } catch (error) {
      message.error(error instanceof Error ? error.message : "伙伴可信身份凭证签发失败");
    } finally {
      setSaving(false);
    }
  }

  async function handleVerifyPartnerCredential(credentialId: string) {
    if (!selectedOrgId) {
      return;
    }
    setSaving(true);
    try {
      const refreshed = await verifyPartnerCredential(selectedOrgId, credentialId);
      setPartnerTrustProfile(refreshed);
      message.success("伙伴可信身份凭证已校验");
    } catch (error) {
      message.error(error instanceof Error ? error.message : "伙伴可信身份凭证校验失败");
    } finally {
      setSaving(false);
    }
  }

  async function handleRevokePartnerCredential(credentialId: string) {
    if (!selectedOrgId) {
      return;
    }
    setSaving(true);
    try {
      const refreshed = await revokePartnerCredential(selectedOrgId, {
        credentialId,
        reason: "伙伴接入页撤销凭证"
      });
      setPartnerTrustProfile(refreshed);
      message.success("伙伴可信身份凭证已撤销");
    } catch (error) {
      message.error(error instanceof Error ? error.message : "伙伴可信身份凭证撤销失败");
    } finally {
      setSaving(false);
    }
  }

  async function handleIssuePartnerSts(credentialId?: string) {
    if (!selectedOrgId) {
      return;
    }
    setSaving(true);
    try {
      const token = await issuePartnerStsToken(selectedOrgId, {
        credentialId,
        audience: "tds-catalog-api",
        scope: "catalog:read application:create subscription:create exchange:start",
        ttlMinutes: 60
      });
      Modal.success({
        title: "STS 访问授权已签发",
        content: (
          <Space direction="vertical" size={8}>
            <span>授权编号：{token.grantId}</span>
            <span>令牌指纹：{token.tokenFingerprint}</span>
            <span>过期时间：{token.expiresAt}</span>
            <span style={{ wordBreak: "break-all" }}>访问令牌：{token.accessToken}</span>
          </Space>
        )
      });
      await loadPartnerDetails(selectedOrgId);
    } catch (error) {
      message.error(error instanceof Error ? error.message : "STS 访问授权签发失败");
    } finally {
      setSaving(false);
    }
  }

  async function handleSyncPartnerWallet() {
    if (!selectedOrgId) {
      return;
    }
    setSaving(true);
    try {
      const refreshed = await syncPartnerWallet(selectedOrgId);
      setPartnerWallet(refreshed);
      message.success("伙伴钱包已同步");
    } catch (error) {
      message.error(error instanceof Error ? error.message : "伙伴钱包同步失败");
    } finally {
      setSaving(false);
    }
  }

  async function handleReconcilePartnerWallet() {
    if (!selectedOrgId) {
      return;
    }
    setSaving(true);
    try {
      const summary = await reconcilePartnerWallet(selectedOrgId);
      const refreshed = await getPartnerWallet(selectedOrgId);
      setPartnerWallet(refreshed);
      message.success(`伙伴钱包对账完成，异常 ${summary.exceptionRecords} 笔`);
    } catch (error) {
      message.error(error instanceof Error ? error.message : "伙伴钱包对账失败");
    } finally {
      setSaving(false);
    }
  }

  async function handleExportPartnerWallet() {
    if (!selectedOrgId || !partnerWallet) {
      return;
    }
    setSaving(true);
    try {
      await exportPartnerWalletAudit(selectedOrgId);
      downloadPartnerWalletCsv(partnerWallet.recentRecords);
      message.success("伙伴钱包台账已导出");
    } catch (error) {
      message.error(error instanceof Error ? error.message : "伙伴钱包台账导出失败");
    } finally {
      setSaving(false);
    }
  }

  async function handleReviewPartnerSettlement(record: WalletSettlementRecord) {
    if (!selectedOrgId) {
      return;
    }
    setSaving(true);
    try {
      await requestPartnerSettlementReview(selectedOrgId, {
        settlementRecordId: record.settlementRecordId,
        reason: `伙伴机构页复核：${record.settlementStatus}/${record.reconciliationStatus}`
      });
      message.success("伙伴钱包结算复核已提交");
    } catch (error) {
      message.error(error instanceof Error ? error.message : "伙伴钱包结算复核提交失败");
    } finally {
      setSaving(false);
    }
  }

  async function handleUpdateSettlementRatio(value: number | null) {
    if (!selectedOrgId || value == null) {
      return;
    }
    setSaving(true);
    try {
      const refreshed = await updatePartnerWalletSettlementRatio(selectedOrgId, value);
      setPartnerWallet(refreshed);
      message.success("分账比例已更新");
    } catch (error) {
      message.error(error instanceof Error ? error.message : "分账比例更新失败");
    } finally {
      setSaving(false);
    }
  }

  const organizationOptions = organizations.map((item) => ({ label: `${item.name} / ${item.partnerOrgId}`, value: item.partnerOrgId }));

  async function handleSaveOrganization() {
    try {
      const values = await orgForm.validateFields();
      setSaving(true);
      if (editingOrganization?.partnerOrgId) {
        await updatePartnerOrganization({ ...values, partnerOrgId: editingOrganization.partnerOrgId });
      } else {
        await savePartnerOrganization(values);
      }
      message.success("伙伴机构已保存");
      setOrgModalOpen(false);
      setEditingOrganization(null);
      orgForm.resetFields();
      await loadPage();
    } catch (error) {
      if (error instanceof Error) {
        message.error(error.message);
      }
    } finally {
      setSaving(false);
    }
  }

  async function handleInvite() {
    try {
      const values = await inviteForm.validateFields();
      setSaving(true);
      await invitePartner(values);
      message.success("伙伴邀请已发出");
      setInviteModalOpen(false);
      inviteForm.resetFields();
      await loadPage();
    } catch (error) {
      if (error instanceof Error) {
        message.error(error.message);
      }
    } finally {
      setSaving(false);
    }
  }

  async function handleAcceptInvite() {
    try {
      const values = await acceptForm.validateFields();
      if (!currentInvitation) {
        return;
      }
      setSaving(true);
      await acceptPartnerInvite({
        invitationCode: currentInvitation.invitationCode,
        username: values.username,
        displayName: values.displayName,
        password: values.password
      });
      message.success("伙伴邀请已接受");
      setAcceptModalOpen(false);
      setCurrentInvitation(null);
      acceptForm.resetFields();
      await loadPage();
    } catch (error) {
      if (error instanceof Error) {
        message.error(error.message);
      }
    } finally {
      setSaving(false);
    }
  }

  async function handleCompleteCertification() {
    try {
      const values = await certificationForm.validateFields();
      if (!currentOrganization) {
        return;
      }
      setSaving(true);
      await completePartnerCertification({
        partnerOrgId: currentOrganization.partnerOrgId,
        creditCode: values.creditCode,
        legalPerson: values.legalPerson,
        auditRemark: values.auditRemark
      });
      message.success("伙伴认证已完成");
      setCertificationModalOpen(false);
      setCurrentOrganization(null);
      certificationForm.resetFields();
      await loadPage();
    } catch (error) {
      if (error instanceof Error) {
        message.error(error.message);
      }
    } finally {
      setSaving(false);
    }
  }

  async function handleSaveUser() {
    try {
      const values = await userForm.validateFields();
      setSaving(true);
      if (editingUser?.partnerUserId) {
        await updatePartnerUser({ ...values, partnerUserId: editingUser.partnerUserId });
      } else {
        await savePartnerUser(values);
      }
      message.success("伙伴用户已保存");
      setUserModalOpen(false);
      setEditingUser(null);
      userForm.resetFields();
      await loadPage();
    } catch (error) {
      if (error instanceof Error) {
        message.error(error.message);
      }
    } finally {
      setSaving(false);
    }
  }

  async function handleDeleteUser(partnerUserId: string) {
    try {
      await deletePartnerUser(partnerUserId);
      message.success("伙伴用户已删除");
      await loadPage();
    } catch (error) {
      message.error(error instanceof Error ? error.message : "伙伴用户删除失败");
    }
  }

  async function handleResetPassword(partnerUserId: string) {
    try {
      await resetPartnerUserPassword(partnerUserId, "123456");
      message.success("密码已重置为 123456");
    } catch (error) {
      message.error(error instanceof Error ? error.message : "密码重置失败");
    }
  }

  const tabItems: TabsProps["items"] = [
    {
      key: "organization",
      label: "伙伴机构",
      children: (
        <Card bordered={false} style={{ borderRadius: 12, boxShadow: "0 8px 24px rgba(29, 33, 41, 0.06)" }}>
          <div style={{ display: "flex", justifyContent: "space-between", alignItems: "center" }}>
            <div>
              <div className="section-title">伙伴机构管理</div>
              <div className="section-caption">维护伙伴机构、可信认证状态和目录同步状态。</div>
            </div>
            <Button type="primary" icon={<PlusOutlined />} onClick={() => {
              setEditingOrganization(null);
              orgForm.resetFields();
              setOrgModalOpen(true);
            }}>
              新增机构
            </Button>
          </div>
          <Table
            rowKey="partnerOrgId"
            loading={loading}
            pagination={false}
            style={{ marginTop: 16 }}
            dataSource={organizations}
            columns={[
              { title: "伙伴机构编号", dataIndex: "partnerOrgId", width: 160 },
              { title: "机构名称", dataIndex: "name", width: 220 },
              {
                title: "接入状态",
                dataIndex: "status",
                width: 120,
                render: (value: string, record: PartnerOrganization) => (
                  <Tag color={record.color || (value === "ACTIVE" ? "green" : "gold")}>{value}</Tag>
                )
              },
              {
                title: "认证状态",
                dataIndex: "certificationStatus",
                width: 140,
                render: (value: string) => <Tag color={value === "CERTIFIED" ? "green" : "gold"}>{value}</Tag>
              },
              {
                title: "可信身份",
                dataIndex: "identityStatus",
                width: 140,
                render: (value: string | null) => {
                  if (!value) {
                    return <Tag>未同步</Tag>;
                  }
                  return <Tag color={value === "ACTIVE" || value === "SYNCED" ? "green" : value === "FAILED" ? "red" : "gold"}>{value}</Tag>;
                }
              },
              {
                title: "钱包状态",
                dataIndex: "walletStatus",
                width: 140,
                render: (value: string | null) => {
                  if (!value) {
                    return <Tag>未创建</Tag>;
                  }
                  return <Tag color={value === "READY" ? "green" : value === "FAILED" ? "red" : "gold"}>{value}</Tag>;
                }
              },
              {
                title: "主体 DID",
                dataIndex: "did",
                width: 240,
                render: (value: string | null) => value || "-"
              },
              { title: "最近同步", dataIndex: "lastSyncTime", width: 180 },
              {
                title: "操作",
                key: "actions",
                width: 220,
                render: (_, record: PartnerOrganization) => (
                  <Space wrap>
                    <Button
                      size="small"
                      onClick={() => {
                        setEditingOrganization(record);
                        orgForm.setFieldsValue(record);
                        setOrgModalOpen(true);
                      }}
                    >
                      编辑
                    </Button>
                    <Button
                      size="small"
                      type="primary"
                      ghost
                      onClick={() => {
                        setCurrentOrganization(record);
                        certificationForm.resetFields();
                        setCertificationModalOpen(true);
                      }}
                    >
                      完成认证
                    </Button>
                    <Button
                      size="small"
                      onClick={() => {
                        inviteForm.setFieldsValue({ partnerOrgId: record.partnerOrgId });
                        setInviteModalOpen(true);
                      }}
                    >
                      发起邀请
                    </Button>
                  </Space>
                )
              }
            ]}
          />
        </Card>
      )
    },
    {
      key: "trust",
      label: "可信身份",
      children: (
        <Card bordered={false} loading={detailLoading} style={{ borderRadius: 12, boxShadow: "0 8px 24px rgba(29, 33, 41, 0.06)" }}>
          <div style={{ display: "flex", justifyContent: "space-between", gap: 16, alignItems: "flex-start" }}>
            <div>
              <div className="section-title">伙伴可信身份</div>
              <div className="section-caption">查看伙伴 DID、VC 凭证与 STS 授权，不暴露底层私钥和原始令牌。</div>
            </div>
            <Space wrap>
              <Select
                style={{ width: 280 }}
                value={selectedOrgId || undefined}
                options={organizationOptions}
                onChange={(value) => void handleSelectOrganization(value)}
              />
              <Button icon={<ReloadOutlined />} loading={saving} onClick={() => void handleSyncPartnerTrust()}>
                同步
              </Button>
              <Button type="primary" icon={<SafetyCertificateOutlined />} loading={saving} onClick={() => void handleIssuePartnerCredential()}>
                签发凭证
              </Button>
              <Button icon={<KeyOutlined />} loading={saving} onClick={() => void handleIssuePartnerSts(partnerTrustProfile?.credentialId || undefined)}>
                签发 STS
              </Button>
            </Space>
          </div>

          <Descriptions column={{ xs: 1, md: 2 }} style={{ marginTop: 18 }}>
            <Descriptions.Item label="伙伴机构">{partnerTrustProfile?.partnerOrgId || "-"}</Descriptions.Item>
            <Descriptions.Item label="机构名称">{partnerTrustProfile?.orgName || "-"}</Descriptions.Item>
            <Descriptions.Item label="Participant">{partnerTrustProfile?.participantId || "-"}</Descriptions.Item>
            <Descriptions.Item label="主体 DID">{partnerTrustProfile?.did || "-"}</Descriptions.Item>
            <Descriptions.Item label="身份状态">
              <Tag color={partnerTrustProfile?.identityStatus === "SYNCED" || partnerTrustProfile?.identityStatus === "ACTIVE" ? "green" : "gold"}>
                {partnerTrustProfile?.identityStatus || "未同步"}
              </Tag>
            </Descriptions.Item>
            <Descriptions.Item label="当前凭证">{partnerTrustProfile?.credentialId || "-"}</Descriptions.Item>
            <Descriptions.Item label="签发方">{partnerTrustProfile?.issuerDid || "-"}</Descriptions.Item>
            <Descriptions.Item label="最近同步">{partnerTrustProfile?.lastSyncTime || "-"}</Descriptions.Item>
          </Descriptions>

          <Table
            rowKey="credentialId"
            style={{ marginTop: 16 }}
            pagination={false}
            dataSource={partnerTrustProfile?.credentials || []}
            scroll={{ x: 900 }}
            columns={[
              { title: "凭证编号", dataIndex: "credentialId", width: 190 },
              { title: "凭证类型", dataIndex: "credentialType", width: 210 },
              { title: "凭证状态", dataIndex: "credentialStatus", width: 120, render: (value: string) => <Tag color={value === "ACTIVE" || value === "VALID" || value === "ISSUED" ? "green" : "gold"}>{value}</Tag> },
              { title: "校验状态", dataIndex: "verifyStatus", width: 120, render: (value: string | null) => <Tag>{value || "UNVERIFIED"}</Tag> },
              { title: "过期时间", dataIndex: "expirationDate", width: 180, render: (value: string | null) => value || "-" },
              { title: "更新时间", dataIndex: "updatedAt", width: 150 },
              {
                title: "操作",
                key: "actions",
                fixed: "right",
                width: 230,
                render: (_, record: TrustedCredential) => (
                  <Space>
                    <Button size="small" icon={<CheckCircleOutlined />} loading={saving} onClick={() => void handleVerifyPartnerCredential(record.credentialId)}>
                      校验
                    </Button>
                    <Button size="small" icon={<KeyOutlined />} loading={saving} onClick={() => void handleIssuePartnerSts(record.credentialId)}>
                      STS
                    </Button>
                    <Popconfirm
                      title="确认撤销该凭证？"
                      onConfirm={() => void handleRevokePartnerCredential(record.credentialId)}
                    >
                      <Button size="small" danger icon={<CloseCircleOutlined />} loading={saving}>
                        撤销
                      </Button>
                    </Popconfirm>
                  </Space>
                )
              }
            ]}
          />
        </Card>
      )
    },
    {
      key: "wallet",
      label: "机构钱包",
      children: (
        <Card bordered={false} loading={detailLoading} style={{ borderRadius: 12, boxShadow: "0 8px 24px rgba(29, 33, 41, 0.06)" }}>
          <div style={{ display: "flex", justifyContent: "space-between", gap: 16, alignItems: "flex-start" }}>
            <div>
              <div className="section-title">伙伴机构钱包</div>
              <div className="section-caption">{partnerWallet?.ledgerSourceMessage || "按本地结算台账展示机构钱包流水。"}</div>
            </div>
            <Space wrap>
              <Select
                style={{ width: 280 }}
                value={selectedOrgId || undefined}
                options={organizationOptions}
                onChange={(value) => void handleSelectOrganization(value)}
              />
              <InputNumber
                min={0}
                max={10000}
                value={partnerWallet?.settlementRatioBps ?? undefined}
                addonAfter="bps"
                onPressEnter={(event) => void handleUpdateSettlementRatio(Number((event.target as HTMLInputElement).value))}
              />
              <Button icon={<ReloadOutlined />} loading={saving} onClick={() => void handleSyncPartnerWallet()}>
                同步
              </Button>
              <Button icon={<FileDoneOutlined />} loading={saving} onClick={() => void handleReconcilePartnerWallet()}>
                对账
              </Button>
              <Button type="primary" icon={<DownloadOutlined />} loading={saving} onClick={() => void handleExportPartnerWallet()}>
                导出
              </Button>
            </Space>
          </div>

          <Descriptions column={{ xs: 1, md: 2 }} style={{ marginTop: 18 }}>
            <Descriptions.Item label="钱包账号">{partnerWallet?.walletUserId || "-"}</Descriptions.Item>
            <Descriptions.Item label="钱包状态">
              <Tag color={partnerWallet?.walletStatus === "READY" ? "green" : "gold"}>{partnerWallet?.walletStatus || "未创建"}</Tag>
            </Descriptions.Item>
            <Descriptions.Item label="累计结算">{partnerWallet ? `${partnerWallet.totalAmount} ${partnerWallet.currency}` : "-"}</Descriptions.Item>
            <Descriptions.Item label="本地可见余额">{partnerWallet ? `${partnerWallet.balanceAmount} ${partnerWallet.currency}` : "-"}</Descriptions.Item>
            <Descriptions.Item label="异常记录">{partnerWallet?.exceptionRecords ?? 0}</Descriptions.Item>
            <Descriptions.Item label="最近同步">{partnerWallet?.lastSyncTime || "-"}</Descriptions.Item>
          </Descriptions>

          <Table
            rowKey="settlementRecordId"
            style={{ marginTop: 16 }}
            pagination={false}
            dataSource={partnerWallet?.recentRecords || []}
            scroll={{ x: 1050 }}
            columns={[
              { title: "台账编号", dataIndex: "settlementRecordId", width: 150 },
              { title: "业务类型", dataIndex: "businessType", width: 150 },
              { title: "业务编号", dataIndex: "businessId", width: 170 },
              { title: "钱包用户", dataIndex: "walletUserId", width: 180, render: (value: string | null) => value || "-" },
              { title: "金额", dataIndex: "amount", width: 100 },
              { title: "币种", dataIndex: "currency", width: 80 },
              { title: "结算状态", dataIndex: "settlementStatus", width: 120, render: (value: string) => <Tag color={value === "FAILED" ? "red" : value === "SETTLED" ? "green" : "gold"}>{value}</Tag> },
              { title: "对账状态", dataIndex: "reconciliationStatus", width: 120, render: (value: string) => <Tag color={value === "EXCEPTION" ? "red" : value === "MATCHED" ? "green" : "gold"}>{value}</Tag> },
              { title: "更新时间", dataIndex: "updatedAt", width: 150 },
              {
                title: "操作",
                key: "actions",
                fixed: "right",
                width: 110,
                render: (_, record: WalletSettlementRecord) => (
                  <Button size="small" loading={saving} onClick={() => void handleReviewPartnerSettlement(record)}>
                    复核
                  </Button>
                )
              }
            ]}
          />
        </Card>
      )
    },
    {
      key: "audit",
      label: "审计记录",
      children: (
        <Card bordered={false} loading={detailLoading} style={{ borderRadius: 12, boxShadow: "0 8px 24px rgba(29, 33, 41, 0.06)" }}>
          <div style={{ display: "flex", justifyContent: "space-between", gap: 16, alignItems: "flex-start" }}>
            <div>
              <div className="section-title">身份钱包操作审计</div>
              <div className="section-caption">查看当前伙伴机构身份同步、凭证、STS、钱包对账、导出和复核记录。</div>
            </div>
            <Space wrap>
              <Select
                style={{ width: 280 }}
                value={selectedOrgId || undefined}
                options={organizationOptions}
                onChange={(value) => void handleSelectOrganization(value)}
              />
              <Button icon={<ReloadOutlined />} loading={detailLoading} onClick={() => selectedOrgId && void loadPartnerDetails(selectedOrgId)}>
                刷新
              </Button>
            </Space>
          </div>
          <Table
            rowKey="operationId"
            style={{ marginTop: 16 }}
            pagination={false}
            dataSource={partnerAudits}
            scroll={{ x: 980 }}
            columns={[
              { title: "操作编号", dataIndex: "operationId", width: 150 },
              { title: "业务类型", dataIndex: "businessType", width: 170 },
              { title: "操作名称", dataIndex: "operationName", width: 190 },
              { title: "操作人", dataIndex: "operatorName", width: 130 },
              { title: "结果", dataIndex: "resultStatus", width: 100, render: (value: string) => <Tag color={value === "SUCCESS" ? "green" : "red"}>{value}</Tag> },
              { title: "摘要", dataIndex: "detailSummary", width: 260, ellipsis: true },
              { title: "时间", dataIndex: "createdAt", width: 180 }
            ]}
          />
        </Card>
      )
    },
    {
      key: "invitation",
      label: "伙伴邀请",
      children: (
        <Card bordered={false} style={{ borderRadius: 12, boxShadow: "0 8px 24px rgba(29, 33, 41, 0.06)" }}>
          <div style={{ marginBottom: 16 }}>
            <div className="section-title">邀请记录</div>
            <div className="section-caption">跟踪邀请状态、过期时间与接受处理情况。</div>
          </div>
          <Table
            rowKey="invitationCode"
            loading={loading}
            pagination={false}
            dataSource={invitations}
            columns={[
              { title: "邀请编号", dataIndex: "invitationCode", width: 180 },
              { title: "伙伴机构编号", dataIndex: "partnerOrgId", width: 180 },
              { title: "邀请邮箱", dataIndex: "invitedEmail", width: 220 },
              { title: "邀请人", dataIndex: "invitedBy", width: 120 },
              {
                title: "状态",
                dataIndex: "status",
                width: 120,
                render: (value: string) => <Tag color={value === "ACCEPTED" ? "green" : "blue"}>{value}</Tag>
              },
              { title: "失效时间", dataIndex: "expireAt", width: 180 },
              { title: "接受时间", dataIndex: "acceptedAt", width: 180 },
              {
                title: "操作",
                key: "actions",
                width: 120,
                render: (_, record: PartnerInvitation) =>
                  record.status === "PENDING" ? (
                    <Button
                      size="small"
                      type="primary"
                      onClick={() => {
                        setCurrentInvitation(record);
                        acceptForm.resetFields();
                        acceptForm.setFieldsValue({ username: "partner.user", password: "123456" });
                        setAcceptModalOpen(true);
                      }}
                    >
                      接受邀请
                    </Button>
                  ) : (
                    <Tag color="green">已接受</Tag>
                  )
              }
            ]}
          />
        </Card>
      )
    },
    {
      key: "user",
      label: "伙伴用户",
      children: (
        <Card bordered={false} style={{ borderRadius: 12, boxShadow: "0 8px 24px rgba(29, 33, 41, 0.06)" }}>
          <div style={{ display: "flex", justifyContent: "space-between", alignItems: "center" }}>
            <div>
              <div className="section-title">伙伴用户管理</div>
              <div className="section-caption">维护伙伴用户账号、租户映射和角色授权。</div>
            </div>
            <Button
              type="primary"
              icon={<PlusOutlined />}
              onClick={() => {
                setEditingUser(null);
                userForm.resetFields();
                userForm.setFieldsValue({ password: "123456", roleCodes: [] });
                setUserModalOpen(true);
              }}
            >
              新增用户
            </Button>
          </div>
          <Table
            rowKey="partnerUserId"
            loading={loading}
            pagination={false}
            style={{ marginTop: 16 }}
            dataSource={users}
            columns={[
              { title: "伙伴用户编号", dataIndex: "partnerUserId", width: 160 },
              { title: "伙伴机构编号", dataIndex: "partnerOrgId", width: 160 },
              { title: "租户编号", dataIndex: "tenantId", width: 160 },
              { title: "登录账号", dataIndex: "username", width: 140 },
              { title: "展示名称", dataIndex: "displayName", width: 120 },
              {
                title: "角色",
                dataIndex: "roleCodes",
                render: (value: string[]) => (
                  <Space size={[6, 6]} wrap>
                    {value?.map((item) => (
                      <Tag key={item}>{item}</Tag>
                    ))}
                  </Space>
                )
              },
              {
                title: "状态",
                dataIndex: "status",
                width: 100,
                render: (value: string) => <Tag color={value === "ENABLED" ? "green" : "default"}>{value}</Tag>
              },
              {
                title: "操作",
                key: "actions",
                width: 240,
                render: (_, record: PartnerUser) => (
                  <Space wrap>
                    <Button
                      size="small"
                      onClick={() => {
                        setEditingUser(record);
                        userForm.setFieldsValue({ ...record, password: "123456" });
                        setUserModalOpen(true);
                      }}
                    >
                      编辑
                    </Button>
                    <Button size="small" onClick={() => void handleResetPassword(record.partnerUserId)}>
                      重置密码
                    </Button>
                    <Popconfirm title="确认删除当前伙伴用户吗？" onConfirm={() => void handleDeleteUser(record.partnerUserId)}>
                      <Button size="small" danger icon={<DeleteOutlined />}>
                        删除
                      </Button>
                    </Popconfirm>
                  </Space>
                )
              }
            ]}
          />
        </Card>
      )
    }
  ];

  return (
    <ConsoleShell
      selectedKey="/partners"
      title="伙伴接入"
      subtitle="管理伙伴机构、受邀入驻、可信认证与伙伴账号。"
      profile={profile}
    >
      <Tabs activeKey={activeTab} onChange={(value) => setActiveTab(value as PartnerTabKey)} items={tabItems} />

      <Modal
        title={editingOrganization ? "编辑伙伴机构" : "新增伙伴机构"}
        open={orgModalOpen}
        confirmLoading={saving}
        onOk={() => void handleSaveOrganization()}
        onCancel={() => {
          setOrgModalOpen(false);
          setEditingOrganization(null);
          orgForm.resetFields();
        }}
      >
        <Form form={orgForm} layout="vertical">
          <Form.Item name="name" label="机构名称" rules={[{ required: true, message: "请输入机构名称" }]}>
            <Input />
          </Form.Item>
          <Form.Item name="status" label="接入状态">
            <Input placeholder="例如：ACTIVE / PENDING" />
          </Form.Item>
        </Form>
      </Modal>

      <Modal
        title="发起伙伴邀请"
        open={inviteModalOpen}
        confirmLoading={saving}
        onOk={() => void handleInvite()}
        onCancel={() => {
          setInviteModalOpen(false);
          inviteForm.resetFields();
        }}
      >
        <Form form={inviteForm} layout="vertical">
          <Form.Item name="partnerOrgId" label="伙伴机构编号" rules={[{ required: true, message: "请输入伙伴机构编号" }]}>
            <Input />
          </Form.Item>
          <Form.Item name="invitedEmail" label="邀请邮箱" rules={[{ required: true, message: "请输入邀请邮箱" }]}>
            <Input />
          </Form.Item>
        </Form>
      </Modal>

      <Modal
        title={currentInvitation ? `接受邀请 ${currentInvitation.invitationCode}` : "接受邀请"}
        open={acceptModalOpen}
        confirmLoading={saving}
        onOk={() => void handleAcceptInvite()}
        onCancel={() => {
          setAcceptModalOpen(false);
          setCurrentInvitation(null);
          acceptForm.resetFields();
        }}
      >
        <Form form={acceptForm} layout="vertical">
          <Form.Item name="username" label="登录账号" rules={[{ required: true, message: "请输入登录账号" }]}>
            <Input />
          </Form.Item>
          <Form.Item name="displayName" label="展示名称" rules={[{ required: true, message: "请输入展示名称" }]}>
            <Input />
          </Form.Item>
          <Form.Item name="password" label="登录密码" rules={[{ required: true, message: "请输入登录密码" }]}>
            <Input.Password />
          </Form.Item>
        </Form>
      </Modal>

      <Modal
        title={currentOrganization ? `完成认证 ${currentOrganization.name}` : "完成认证"}
        open={certificationModalOpen}
        confirmLoading={saving}
        onOk={() => void handleCompleteCertification()}
        onCancel={() => {
          setCertificationModalOpen(false);
          setCurrentOrganization(null);
          certificationForm.resetFields();
        }}
      >
        {currentOrganization ? (
          <Card
            size="small"
            bordered={false}
            style={{ marginBottom: 16, borderRadius: 12, background: "#F5F7FA", boxShadow: "none" }}
          >
            <div className="section-caption">认证通过后，系统会自动尝试向可信数据空间注册主体 DID 并准备钱包账号。</div>
            <div style={{ marginTop: 8, color: "#4E5969", lineHeight: 1.8 }}>
              当前 DID：{currentOrganization.did || "-"}
              <br />
              当前可信身份状态：{currentOrganization.identityStatus || "未同步"}
              <br />
              当前钱包状态：{currentOrganization.walletStatus || "未创建"}
            </div>
          </Card>
        ) : null}
        <Form form={certificationForm} layout="vertical">
          <Form.Item name="creditCode" label="统一社会信用代码" rules={[{ required: true, message: "请输入统一社会信用代码" }]}>
            <Input />
          </Form.Item>
          <Form.Item name="legalPerson" label="法人" rules={[{ required: true, message: "请输入法人姓名" }]}>
            <Input />
          </Form.Item>
          <Form.Item name="auditRemark" label="审核说明">
            <Input.TextArea rows={4} />
          </Form.Item>
        </Form>
      </Modal>

      <Modal
        title={editingUser ? "编辑伙伴用户" : "新增伙伴用户"}
        open={userModalOpen}
        confirmLoading={saving}
        onOk={() => void handleSaveUser()}
        onCancel={() => {
          setUserModalOpen(false);
          setEditingUser(null);
          userForm.resetFields();
        }}
        width={640}
      >
        <Form form={userForm} layout="vertical">
          <Form.Item name="partnerOrgId" label="伙伴机构编号" rules={[{ required: true, message: "请输入伙伴机构编号" }]}>
            <Input />
          </Form.Item>
          <Form.Item name="tenantId" label="租户编号" rules={[{ required: true, message: "请输入租户编号" }]}>
            <Input />
          </Form.Item>
          <Form.Item name="username" label="登录账号" rules={[{ required: true, message: "请输入登录账号" }]}>
            <Input />
          </Form.Item>
          <Form.Item name="password" label="登录密码" rules={[{ required: true, message: "请输入登录密码" }]}>
            <Input.Password />
          </Form.Item>
          <Form.Item name="displayName" label="展示名称" rules={[{ required: true, message: "请输入展示名称" }]}>
            <Input />
          </Form.Item>
          <Form.Item name="roleCodes" label="角色编码">
            <Select mode="tags" tokenSeparators={[","]} />
          </Form.Item>
        </Form>
      </Modal>
    </ConsoleShell>
  );
}

function downloadPartnerWalletCsv(records: WalletSettlementRecord[]) {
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
  link.download = "partner-wallet-settlements.csv";
  link.click();
  URL.revokeObjectURL(url);
}
