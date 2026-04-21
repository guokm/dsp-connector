"use client";

import { App, Button, Card, Col, Row, Space, Spin, Table, Tag } from "antd";
import Link from "next/link";
import { useRouter } from "next/navigation";
import { useEffect, useState } from "react";
import { ConsoleShell } from "@/components/layout/ConsoleShell";
import { getMeProfile } from "@/lib/api/auth";
import { getWorkspaceDashboard } from "@/lib/api/workspace";
import { clearSession, getAccessToken, getProfile, saveProfile } from "@/lib/session";
import { MeProfile, WorkspaceDashboard as WorkspaceDashboardVO } from "@/lib/types";

const TREND_COLORS = ["#1677FF", "#52C41A", "#FAAD14", "#0958D9"];
const THEME_COLORS = ["#1677FF", "#52C41A", "#FAAD14", "#0958D9"];

type TrendItem = WorkspaceDashboardVO["trendItems"][number];
type ThemeDistribution = WorkspaceDashboardVO["themeDistributions"][number];

function LightweightLineChart({ data }: { data: TrendItem[] }) {
  const width = 720;
  const height = 300;
  const padding = { top: 28, right: 28, bottom: 42, left: 44 };
  const plotWidth = width - padding.left - padding.right;
  const plotHeight = height - padding.top - padding.bottom;
  const days = Array.from(new Set(data.map((item) => item.day)));
  const series = Array.from(new Set(data.map((item) => item.type)));
  const maxValue = Math.max(1, ...data.map((item) => item.value));
  const yTicks = [0, Math.ceil(maxValue / 2), maxValue];

  const resolvePoint = (item: TrendItem) => {
    const xIndex = Math.max(0, days.indexOf(item.day));
    const x = padding.left + (days.length <= 1 ? plotWidth / 2 : (xIndex / (days.length - 1)) * plotWidth);
    const y = padding.top + plotHeight - (item.value / maxValue) * plotHeight;
    return { x, y };
  };

  return (
    <div style={{ width: "100%", overflow: "hidden" }}>
      <svg viewBox={`0 0 ${width} ${height}`} role="img" aria-label="近 7 日申请与审批趋势" style={{ width: "100%", height: 300 }}>
        {yTicks.map((tick) => {
          const y = padding.top + plotHeight - (tick / maxValue) * plotHeight;
          return (
            <g key={tick}>
              <line x1={padding.left} x2={width - padding.right} y1={y} y2={y} stroke="#EEF2F7" />
              <text x={padding.left - 10} y={y + 4} textAnchor="end" fontSize="12" fill="#86909C">
                {tick}
              </text>
            </g>
          );
        })}
        {days.map((day, index) => {
          const x = padding.left + (days.length <= 1 ? plotWidth / 2 : (index / (days.length - 1)) * plotWidth);
          return (
            <text key={day} x={x} y={height - 16} textAnchor="middle" fontSize="12" fill="#86909C">
              {day}
            </text>
          );
        })}
        {series.map((type, seriesIndex) => {
          const points = data
            .filter((item) => item.type === type)
            .map(resolvePoint);
          const path = points.map((point, index) => `${index === 0 ? "M" : "L"} ${point.x} ${point.y}`).join(" ");
          const color = TREND_COLORS[seriesIndex % TREND_COLORS.length];
          return (
            <g key={type}>
              <path d={path} fill="none" stroke={color} strokeWidth="3" strokeLinecap="round" strokeLinejoin="round" />
              {points.map((point, index) => (
                <circle key={`${type}-${index}`} cx={point.x} cy={point.y} r="4" fill="#FFFFFF" stroke={color} strokeWidth="2" />
              ))}
            </g>
          );
        })}
      </svg>
      <Space size={16} wrap>
        {series.map((type, index) => (
          <Space key={type} size={6}>
            <span style={{ width: 10, height: 10, borderRadius: 999, background: TREND_COLORS[index % TREND_COLORS.length], display: "inline-block" }} />
            <span style={{ color: "#4E5969", fontSize: 12 }}>{type}</span>
          </Space>
        ))}
      </Space>
    </div>
  );
}

function LightweightDonutChart({ data }: { data: ThemeDistribution[] }) {
  const total = data.reduce((sum, item) => sum + item.value, 0) || 1;
  const radius = 70;
  const circumference = 2 * Math.PI * radius;
  let offset = 0;

  return (
    <div style={{ minHeight: 300, display: "grid", gridTemplateColumns: "minmax(160px, 1fr) minmax(140px, 1fr)", alignItems: "center", gap: 18 }}>
      <svg viewBox="0 0 180 180" role="img" aria-label="资产主题分布" style={{ width: "100%", maxWidth: 220, justifySelf: "center" }}>
        <circle cx="90" cy="90" r={radius} fill="none" stroke="#EEF2F7" strokeWidth="22" />
        {data.map((item, index) => {
          const dash = (item.value / total) * circumference;
          const segment = (
            <circle
              key={item.type}
              cx="90"
              cy="90"
              r={radius}
              fill="none"
              stroke={THEME_COLORS[index % THEME_COLORS.length]}
              strokeWidth="22"
              strokeLinecap="round"
              strokeDasharray={`${dash} ${circumference - dash}`}
              strokeDashoffset={-offset}
              transform="rotate(-90 90 90)"
            />
          );
          offset += dash;
          return segment;
        })}
        <text x="90" y="86" textAnchor="middle" fontSize="24" fontWeight="700" fill="#1D2129">
          {total}
        </text>
        <text x="90" y="108" textAnchor="middle" fontSize="12" fill="#86909C">
          资产主题
        </text>
      </svg>
      <Space direction="vertical" size={12} style={{ width: "100%" }}>
        {data.map((item, index) => {
          const percent = Math.round((item.value / total) * 100);
          const color = THEME_COLORS[index % THEME_COLORS.length];
          return (
            <div key={item.type}>
              <div style={{ display: "flex", justifyContent: "space-between", gap: 12, color: "#4E5969", fontSize: 13 }}>
                <Space size={8}>
                  <span style={{ width: 9, height: 9, borderRadius: 999, background: color, display: "inline-block" }} />
                  <span>{item.type}</span>
                </Space>
                <strong style={{ color: "#1D2129" }}>{percent}%</strong>
              </div>
              <div style={{ height: 6, borderRadius: 999, background: "#EEF2F7", marginTop: 6, overflow: "hidden" }}>
                <div style={{ width: `${percent}%`, height: "100%", borderRadius: 999, background: color }} />
              </div>
            </div>
          );
        })}
      </Space>
    </div>
  );
}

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
          <Card
            title={<span className="section-title">近 7 日申请与审批趋势</span>}
            extra={<span className="section-caption">申请与审批完成数同步观察</span>}
            bordered={false}
            style={{ borderRadius: 12, boxShadow: "0 8px 24px rgba(29, 33, 41, 0.06)" }}
          >
            <LightweightLineChart data={dashboard.trendItems} />
          </Card>
        </Col>
        <Col xs={24} xl={8}>
          <Card
            title={<span className="section-title">资产主题分布</span>}
            extra={<span className="section-caption">当前目录可申请资产结构</span>}
            bordered={false}
            style={{ borderRadius: 12, boxShadow: "0 8px 24px rgba(29, 33, 41, 0.06)" }}
          >
            <LightweightDonutChart data={dashboard.themeDistributions} />
          </Card>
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
