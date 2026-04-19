"use client";

import { ProCard } from "@ant-design/pro-components";
import { App, Button, Card, Col, Row, Space, Spin, Table, Tag } from "antd";
import dynamic from "next/dynamic";
import Link from "next/link";
import { useRouter } from "next/navigation";
import { useEffect, useState } from "react";
import { ConsoleShell } from "@/components/layout/ConsoleShell";
import { getMeProfile } from "@/lib/api/auth";
import { getWorkspaceDashboard } from "@/lib/api/workspace";
import { clearSession, getAccessToken, getProfile, saveProfile } from "@/lib/session";
import { MeProfile, WorkspaceDashboard as WorkspaceDashboardVO } from "@/lib/types";

const LineChart = dynamic(
  async () => {
    const mod = await import("@ant-design/charts");
    return mod.Line;
  },
  { ssr: false }
);

const PieChart = dynamic(
  async () => {
    const mod = await import("@ant-design/charts");
    return mod.Pie;
  },
  { ssr: false }
);

/**
 * 首页工作台组件。
 */
export function HomeDashboard() {
  const { message } = App.useApp();
  const router = useRouter();
  const [profile, setProfile] = useState<MeProfile | null>(getProfile());
  const [dashboard, setDashboard] = useState<WorkspaceDashboardVO | null>(null);
  const [loading, setLoading] = useState(true);

  useEffect(() => {
    // 首页必须依赖登录态，缺少 token 时直接回登录页。
    if (!getAccessToken()) {
      router.replace("/login");
      return;
    }
    void loadPage();
  }, [router]);

  async function loadPage() {
    setLoading(true);
    try {
      const [currentProfile, currentDashboard] = await Promise.all([
        getMeProfile(),
        getWorkspaceDashboard()
      ]);
      setProfile(currentProfile);
      saveProfile(currentProfile);
      setDashboard(currentDashboard);
    } catch (error) {
      clearSession();
      message.error(error instanceof Error ? error.message : "工作台加载失败，请重新登录");
      router.replace("/login");
    } finally {
      setLoading(false);
    }
  }

  if (loading || !dashboard) {
    return (
      <div
        style={{
          minHeight: "100vh",
          display: "grid",
          placeItems: "center",
          background: "#F5F7FA"
        }}
      >
        <Spin size="large" tip="正在装载首页工作台..." />
      </div>
    );
  }

  return (
    <ConsoleShell
      selectedKey="/home"
      title="首页工作台"
      subtitle={dashboard.greeting}
      profile={profile}
    >
      <Row gutter={[16, 16]}>
        {dashboard.metricCards.map((item) => (
          <Col xs={24} sm={12} xl={6} key={item.title}>
            <Card
              bordered={false}
              style={{
                borderRadius: 12,
                boxShadow: "0 8px 24px rgba(29, 33, 41, 0.06)"
              }}
            >
              <div style={{ color: "#4E5969", fontSize: 14 }}>{item.title}</div>
              <div className="data-number" style={{ marginTop: 10 }}>
                {item.value}
              </div>
              <Tag
                bordered={false}
                style={{
                  marginTop: 12,
                  marginInlineEnd: 0,
                  borderRadius: 999,
                  background: `${item.tone}14`,
                  color: item.tone
                }}
              >
                {item.delta}
              </Tag>
            </Card>
          </Col>
        ))}
      </Row>

      <Row gutter={[16, 16]} style={{ marginTop: 4 }}>
        <Col xs={24} xl={16}>
          <ProCard
            title={<span className="section-title">近 7 日申请与审批趋势</span>}
            extra={<span className="section-caption">申请与审批完成数同步观察</span>}
            style={{ borderRadius: 12, boxShadow: "0 8px 24px rgba(29, 33, 41, 0.06)" }}
          >
            <LineChart
              height={300}
              data={dashboard.trendItems}
              xField="day"
              yField="value"
              seriesField="type"
              color={["#1677FF", "#52C41A"]}
              smooth
              point={{ size: 4, shape: "circle" }}
              legend={{ position: "top-left" }}
              xAxis={{ label: { style: { fill: "#86909C" } } }}
              yAxis={{ label: { style: { fill: "#86909C" } } }}
            />
          </ProCard>
        </Col>
        <Col xs={24} xl={8}>
          <ProCard
            title={<span className="section-title">资产主题分布</span>}
            extra={<span className="section-caption">当前目录可申请资产结构</span>}
            style={{ borderRadius: 12, boxShadow: "0 8px 24px rgba(29, 33, 41, 0.06)" }}
          >
            <PieChart
              height={300}
              data={dashboard.themeDistributions}
              angleField="value"
              colorField="type"
              innerRadius={0.65}
              legend={{ position: "bottom" }}
              color={["#1677FF", "#52C41A", "#FAAD14", "#0958D9"]}
              labels={[
                {
                  type: "inner",
                  formatter: ({ percent = 0 }) => `${Math.round(percent * 100)}%`,
                  style: { fill: "#FFFFFF", fontWeight: 600 }
                }
              ]}
            />
          </ProCard>
        </Col>
      </Row>

      <Row gutter={[16, 16]} style={{ marginTop: 4 }}>
        <Col xs={24} xl={14}>
          <Card
            bordered={false}
            style={{
              borderRadius: 12,
              boxShadow: "0 8px 24px rgba(29, 33, 41, 0.06)"
            }}
          >
            <div style={{ display: "flex", justifyContent: "space-between", alignItems: "center", marginBottom: 16 }}>
              <div>
                <div className="section-title">待我处理</div>
                <div className="section-caption">聚焦需要尽快处理的申请与补件事项</div>
              </div>
              <Link href="/approvals">
                <Button>查看全部</Button>
              </Link>
            </div>
            <Table
              rowKey="key"
              size="middle"
              pagination={false}
              dataSource={dashboard.todoItems}
              columns={[
                { title: "申请单号", dataIndex: "orderNo", width: 180 },
                { title: "资产名称", dataIndex: "assetName" },
                { title: "审批阶段", dataIndex: "stage", width: 140 },
                { title: "申请人", dataIndex: "applicant", width: 100 },
                {
                  title: "优先级",
                  dataIndex: "priority",
                  width: 90,
                  render: (_, record) => {
                    const color =
                      record.priority === "高" ? "#FF4D4F" : record.priority === "中" ? "#FAAD14" : "#86909C";
                    return (
                      <Tag bordered={false} style={{ background: `${color}14`, color }}>
                        {record.priority}
                      </Tag>
                    );
                  }
                }
              ]}
            />
          </Card>
        </Col>
        <Col xs={24} xl={10}>
          <Card
            bordered={false}
            style={{
              borderRadius: 12,
              boxShadow: "0 8px 24px rgba(29, 33, 41, 0.06)"
            }}
          >
            <div style={{ display: "flex", justifyContent: "space-between", alignItems: "center" }}>
              <div>
                <div className="section-title">热门目录</div>
                <div className="section-caption">按最近 7 日访问热度排序</div>
              </div>
              <Link href="/catalog">
                <Button type="link" style={{ paddingInline: 0 }}>
                  查看目录
                </Button>
              </Link>
            </div>
            <Space direction="vertical" size={14} style={{ width: "100%", marginTop: 18 }}>
              {dashboard.hotAssets.map((item) => (
                <div
                  key={item.assetName}
                  style={{
                    padding: 14,
                    border: "1px solid #E5E6EB",
                    borderRadius: 12,
                    background: "#FFFFFF"
                  }}
                >
                  <div style={{ display: "flex", justifyContent: "space-between", gap: 12 }}>
                    <div>
                      <div style={{ fontWeight: 600, color: "#1D2129" }}>{item.assetName}</div>
                      <div style={{ marginTop: 6, color: "#86909C", fontSize: 12 }}>{item.provider}</div>
                    </div>
                    <Tag color={item.status === "可申请" ? "blue" : "gold"}>{item.status}</Tag>
                  </div>
                  <div style={{ marginTop: 10, color: "#4E5969" }}>热度指数 {item.heat}</div>
                </div>
              ))}
            </Space>
          </Card>
        </Col>
      </Row>

      <Row gutter={[16, 16]} style={{ marginTop: 4 }}>
        <Col xs={24} xl={10}>
          <Card
            bordered={false}
            style={{
              borderRadius: 12,
              boxShadow: "0 8px 24px rgba(29, 33, 41, 0.06)"
            }}
          >
            <div className="section-title">伙伴接入状态</div>
            <div className="section-caption" style={{ marginTop: 4 }}>
              重点伙伴的可信身份与资产接入进度
            </div>
            <Space direction="vertical" size={16} style={{ width: "100%", marginTop: 18 }}>
              {dashboard.partnerStatuses.map((item) => (
                <div
                  key={item.name}
                  style={{
                    display: "flex",
                    alignItems: "center",
                    justifyContent: "space-between",
                    paddingBottom: 12,
                    borderBottom: "1px solid #F0F2F5"
                  }}
                >
                  <div>
                    <div style={{ fontWeight: 600, color: "#1D2129" }}>{item.name}</div>
                    <div className="section-caption" style={{ marginTop: 4 }}>
                      最近同步于今天 09:30
                    </div>
                  </div>
                  <Tag bordered={false} style={{ background: `${item.color}14`, color: item.color }}>
                    {item.status}
                  </Tag>
                </div>
              ))}
            </Space>
          </Card>
        </Col>
        <Col xs={24} xl={14}>
          <Card
            bordered={false}
            style={{
              borderRadius: 12,
              boxShadow: "0 8px 24px rgba(29, 33, 41, 0.06)"
            }}
          >
            <div style={{ display: "flex", justifyContent: "space-between", alignItems: "center" }}>
              <div>
                <div className="section-title">平台运行摘要</div>
                <div className="section-caption">统一身份、目录、交换与回调关键状态</div>
              </div>
              <Tag color="green">运行正常</Tag>
            </div>

            <Row gutter={[16, 16]} style={{ marginTop: 18 }}>
              {dashboard.platformSummaries.map((item) => (
                <Col span={8} key={item.title}>
                  <Card size="small" style={{ borderRadius: 12, background: "#F8FAFD", boxShadow: "none" }}>
                    <div style={{ color: "#86909C", fontSize: 12 }}>{item.title}</div>
                    <div style={{ marginTop: 8, fontSize: 20, fontWeight: 600 }}>{item.value}</div>
                    <div className="section-caption" style={{ marginTop: 6 }}>
                      {item.description}
                    </div>
                  </Card>
                </Col>
              ))}
            </Row>
          </Card>
        </Col>
      </Row>
    </ConsoleShell>
  );
}
