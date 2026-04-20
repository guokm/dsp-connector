"use client";

import {
  ApiOutlined,
  CheckCircleOutlined,
  ReloadOutlined,
  ThunderboltOutlined,
  WalletOutlined
} from "@ant-design/icons";
import { App, Button, Card, Col, Input, Row, Space, Statistic, Table, Tabs, Tag } from "antd";
import type { TabsProps } from "antd";
import { useRouter } from "next/navigation";
import type { ReactNode } from "react";
import { useEffect, useMemo, useState } from "react";
import { ConsoleShell } from "@/components/layout/ConsoleShell";
import { getMeProfile } from "@/lib/api/auth";
import {
  getIntegrationRetryTaskList,
  getWalletSettlementList,
  retryIntegrationTaskNow
} from "@/lib/api/governance";
import { clearSession, getAccessToken, getProfile, saveProfile } from "@/lib/session";
import { IntegrationRetryTask, MeProfile, WalletSettlementRecord } from "@/lib/types";

/**
 * 治理中心页。
 */
export function GovernancePage() {
  const { message } = App.useApp();
  const router = useRouter();
  const [profile, setProfile] = useState<MeProfile | null>(getProfile());
  const [loading, setLoading] = useState(false);
  const [keyword, setKeyword] = useState("");
  const [retryTasks, setRetryTasks] = useState<IntegrationRetryTask[]>([]);
  const [settlements, setSettlements] = useState<WalletSettlementRecord[]>([]);

  useEffect(() => {
    if (!getAccessToken()) {
      router.replace("/login");
      return;
    }
    void loadPage();
  }, []);

  const retryRiskCount = retryTasks.filter((item) => ["PENDING", "FAILED", "PROCESSING"].includes(item.taskStatus)).length;
  const settlementSuccessCount = settlements.filter((item) => ["RECORDED", "SUCCESS", "SETTLED"].includes(item.settlementStatus)).length;
  const settlementFailedCount = settlements.filter((item) => item.settlementStatus === "FAILED").length;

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

  async function loadPage() {
    setLoading(true);
    try {
      const [currentProfile, retryPage, settlementPage] = await Promise.all([
        getMeProfile(),
        getIntegrationRetryTaskList(),
        getWalletSettlementList()
      ]);
      setProfile(currentProfile);
      saveProfile(currentProfile);
      setRetryTasks(retryPage.records);
      setSettlements(settlementPage.records);
    } catch (error) {
      clearSession();
      message.error(error instanceof Error ? error.message : "治理中心加载失败，请重新登录");
      router.replace("/login");
    } finally {
      setLoading(false);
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

  const tabItems: TabsProps["items"] = [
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
        <Card bordered={false} className="governance-panel-card">
          <Table
            rowKey="settlementRecordId"
            loading={loading}
            pagination={{ pageSize: 10 }}
            dataSource={filteredSettlements}
            columns={[
              { title: "台账编号", dataIndex: "settlementRecordId", width: 150 },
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
              { title: "金额", width: 120, render: (_, record: WalletSettlementRecord) => record.amount == null ? "-" : `${record.amount} ${record.currency}` },
              { title: "错误信息", dataIndex: "errorMessage", ellipsis: true },
              { title: "更新时间", dataIndex: "updatedAt", width: 170 }
            ]}
          />
        </Card>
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
        <Col span={6}>
          <MetricCard icon={<ThunderboltOutlined />} title="待关注补偿" value={retryRiskCount} suffix="个" />
        </Col>
        <Col span={6}>
          <MetricCard icon={<WalletOutlined />} title="结算成功" value={settlementSuccessCount} suffix="笔" />
        </Col>
        <Col span={6}>
          <MetricCard icon={<ApiOutlined />} title="结算失败" value={settlementFailedCount} suffix="笔" />
        </Col>
        <Col span={6}>
          <MetricCard icon={<CheckCircleOutlined />} title="台账总数" value={settlements.length} suffix="笔" />
        </Col>
      </Row>

      <Tabs items={tabItems} />
    </ConsoleShell>
  );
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
