"use client";

import { App, Button, Card, Space, Table, Tabs, Tag } from "antd";
import type { TabsProps } from "antd";
import type { ReactNode } from "react";
import { useEffect, useState } from "react";
import { useRouter } from "next/navigation";
import { getMeProfile } from "@/lib/api/auth";
import {
  getIntegrationAuditList,
  getLoginAuditList,
  getNotificationList,
  getOperationAuditList,
  markNotificationRead
} from "@/lib/api/audit";
import { ConsoleShell } from "@/components/layout/ConsoleShell";
import { clearSession, getAccessToken, getProfile, saveProfile } from "@/lib/session";
import {
  IntegrationAuditRecord,
  LoginAuditRecord,
  MeProfile,
  NotificationRecord,
  OperationAuditRecord
} from "@/lib/types";

/**
 * 审计中心页。
 */
export function AuditPage() {
  const { message } = App.useApp();
  const router = useRouter();
  const [profile, setProfile] = useState<MeProfile | null>(getProfile());
  const [loading, setLoading] = useState(false);
  const [loginAudits, setLoginAudits] = useState<LoginAuditRecord[]>([]);
  const [operationAudits, setOperationAudits] = useState<OperationAuditRecord[]>([]);
  const [integrationAudits, setIntegrationAudits] = useState<IntegrationAuditRecord[]>([]);
  const [notifications, setNotifications] = useState<NotificationRecord[]>([]);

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
      const [currentProfile, loginPage, operationPage, integrationPage, notificationPage] = await Promise.all([
        getMeProfile(),
        getLoginAuditList(),
        getOperationAuditList(),
        getIntegrationAuditList(),
        getNotificationList()
      ]);
      setProfile(currentProfile);
      saveProfile(currentProfile);
      setLoginAudits(loginPage.records);
      setOperationAudits(operationPage.records);
      setIntegrationAudits(integrationPage.records);
      setNotifications(notificationPage.records);
    } catch (error) {
      clearSession();
      message.error(error instanceof Error ? error.message : "审计中心加载失败，请重新登录");
      router.replace("/login");
    } finally {
      setLoading(false);
    }
  }

  async function handleMarkRead(notificationId: string) {
    try {
      await markNotificationRead(notificationId);
      setNotifications((current) =>
        current.map((item) => (item.notificationId === notificationId ? { ...item, readFlag: true } : item))
      );
      message.success("通知已标记为已读");
    } catch (error) {
      message.error(error instanceof Error ? error.message : "通知更新失败");
    }
  }

  const tabItems: TabsProps["items"] = [
    {
      key: "notification",
      label: "通知中心",
      children: (
        <Card bordered={false} style={{ borderRadius: 12, boxShadow: "0 8px 24px rgba(29, 33, 41, 0.06)" }}>
          <div style={{ marginBottom: 16 }}>
            <div className="section-title">通知中心</div>
            <div className="section-caption">查看审批、订阅和协同相关消息，并支持手工已读。</div>
          </div>
          <Table
            rowKey="notificationId"
            loading={loading}
            pagination={false}
            dataSource={notifications}
            columns={[
              { title: "通知编号", dataIndex: "notificationId", width: 180 },
              { title: "接收人", dataIndex: "recipient", width: 120 },
              { title: "标题", dataIndex: "title", width: 200 },
              { title: "内容", dataIndex: "content" },
              {
                title: "状态",
                dataIndex: "readFlag",
                width: 100,
                render: (value: boolean) => <Tag color={value ? "green" : "blue"}>{value ? "已读" : "未读"}</Tag>
              },
              { title: "创建时间", dataIndex: "createdAt", width: 180 },
              {
                title: "操作",
                key: "actions",
                width: 120,
                render: (_, record: NotificationRecord) =>
                  record.readFlag ? (
                    <Tag color="green">已读</Tag>
                  ) : (
                    <Button type="link" onClick={() => void handleMarkRead(record.notificationId)}>
                      标记已读
                    </Button>
                  )
              }
            ]}
          />
        </Card>
      )
    },
    {
      key: "login",
      label: "登录审计",
      children: (
        <AuditCard title="登录审计" caption="记录内部员工与伙伴登录成功、失败和异常信息。">
          <Table
            rowKey="id"
            loading={loading}
            pagination={false}
            dataSource={loginAudits}
            columns={[
              { title: "租户编号", dataIndex: "tenantId", width: 160 },
              { title: "登录账号", dataIndex: "username", width: 160 },
              { title: "用户类型", dataIndex: "userType", width: 120 },
              {
                title: "结果",
                dataIndex: "successFlag",
                width: 100,
                render: (value: boolean) => <Tag color={value ? "green" : "red"}>{value ? "成功" : "失败"}</Tag>
              },
              {
                title: "失败原因",
                dataIndex: "failureReasonCode",
                width: 140,
                render: (value: string | null) => <Tag color={value === "ACCOUNT_LOCKED" ? "red" : "gold"}>{value || "-"}</Tag>
              },
              { title: "锁定至", dataIndex: "lockedUntil", width: 180, render: (value: string | null) => value || "-" },
              { title: "错误信息", dataIndex: "errorMessage" },
              { title: "时间", dataIndex: "createdAt", width: 180 }
            ]}
          />
        </AuditCard>
      )
    },
    {
      key: "operation",
      label: "操作审计",
      children: (
        <AuditCard title="操作审计" caption="记录审批、发布、申请、订阅等关键动作的处理结果。">
          <Table
            rowKey="operationId"
            loading={loading}
            pagination={false}
            dataSource={operationAudits}
            columns={[
              { title: "操作编号", dataIndex: "operationId", width: 160 },
              { title: "业务类型", dataIndex: "businessType", width: 140 },
              { title: "业务编号", dataIndex: "businessId", width: 180 },
              { title: "操作名称", dataIndex: "operationName", width: 160 },
              { title: "处理人", dataIndex: "operatorName", width: 120 },
              {
                title: "结果",
                dataIndex: "resultStatus",
                width: 100,
                render: (value: string) => <Tag color={value === "SUCCESS" ? "green" : "red"}>{value}</Tag>
              },
              { title: "摘要", dataIndex: "detailSummary" },
              { title: "时间", dataIndex: "createdAt", width: 180 }
            ]}
          />
        </AuditCard>
      )
    },
    {
      key: "integration",
      label: "集成审计",
      children: (
        <AuditCard title="集成审计" caption="记录应用层与可信数据空间底座交互时的调用结果。">
          <Table
            rowKey="requestId"
            loading={loading}
            pagination={false}
            dataSource={integrationAudits}
            columns={[
              { title: "请求编号", dataIndex: "requestId", width: 180 },
              { title: "业务类型", dataIndex: "businessType", width: 140 },
              { title: "业务编号", dataIndex: "businessId", width: 180 },
              { title: "目标服务", dataIndex: "integrationTarget", width: 180 },
              { title: "操作名称", dataIndex: "operationName", width: 160 },
              {
                title: "结果",
                dataIndex: "successFlag",
                width: 100,
                render: (value: boolean) => <Tag color={value ? "green" : "red"}>{value ? "成功" : "失败"}</Tag>
              },
              { title: "耗时(ms)", dataIndex: "durationMs", width: 100 },
              { title: "请求摘要", dataIndex: "requestSummary", width: 220 },
              { title: "响应摘要", dataIndex: "responseSummary", width: 220 },
              { title: "时间", dataIndex: "createdAt", width: 180 }
            ]}
          />
        </AuditCard>
      )
    }
  ];

  return (
    <ConsoleShell
      selectedKey="/audit"
      title="审计中心"
      subtitle="集中查看登录、操作、集成留痕和消息通知。"
      profile={profile}
    >
      <Tabs items={tabItems} />
    </ConsoleShell>
  );
}

function AuditCard({
  title,
  caption,
  children
}: {
  title: string;
  caption: string;
  children: ReactNode;
}) {
  return (
    <Card bordered={false} style={{ borderRadius: 12, boxShadow: "0 8px 24px rgba(29, 33, 41, 0.06)" }}>
      <Space direction="vertical" size={4} style={{ width: "100%", marginBottom: 16 }}>
        <div className="section-title">{title}</div>
        <div className="section-caption">{caption}</div>
      </Space>
      {children}
    </Card>
  );
}
