"use client";

import {
  BellOutlined,
  CheckCircleOutlined,
  ClusterOutlined,
  DatabaseOutlined,
  FileSearchOutlined,
  TeamOutlined
} from "@ant-design/icons";
import { ProCard } from "@ant-design/pro-components";
import { Avatar, Badge, Button, Card, Col, Input, Layout, Menu, Row, Space, Table, Tag } from "antd";
import { ItemType } from "antd/es/menu/interface";
import dynamic from "next/dynamic";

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

const menuItems: ItemType[] = [
  { key: "home", icon: <ClusterOutlined />, label: "首页" },
  { key: "catalog", icon: <DatabaseOutlined />, label: "数据目录" },
  { key: "publish", icon: <FileSearchOutlined />, label: "资产发布" },
  { key: "approval", icon: <CheckCircleOutlined />, label: "待我审批" },
  { key: "partners", icon: <TeamOutlined />, label: "伙伴接入" }
];

const metricCards = [
  { title: "今日申请数", value: "128", delta: "+16.8%", tone: "#1677FF" },
  { title: "待我审批", value: "23", delta: "较昨日 +4", tone: "#FAAD14" },
  { title: "成功交换", value: "92", delta: "成功率 97.6%", tone: "#52C41A" },
  { title: "活跃伙伴", value: "36", delta: "本周新增 3 家", tone: "#0958D9" }
];

const trendData = [
  { day: "04-13", type: "申请单", value: 42 },
  { day: "04-14", type: "申请单", value: 48 },
  { day: "04-15", type: "申请单", value: 50 },
  { day: "04-16", type: "申请单", value: 61 },
  { day: "04-17", type: "申请单", value: 58 },
  { day: "04-18", type: "申请单", value: 72 },
  { day: "04-19", type: "申请单", value: 68 },
  { day: "04-13", type: "审批完成", value: 36 },
  { day: "04-14", type: "审批完成", value: 44 },
  { day: "04-15", type: "审批完成", value: 46 },
  { day: "04-16", type: "审批完成", value: 56 },
  { day: "04-17", type: "审批完成", value: 55 },
  { day: "04-18", type: "审批完成", value: 64 },
  { day: "04-19", type: "审批完成", value: 62 }
];

const pieData = [
  { type: "经营分析", value: 38 },
  { type: "供应链协同", value: 27 },
  { type: "风险控制", value: 21 },
  { type: "财务洞察", value: 14 }
];

const todoData = [
  { key: "1", orderNo: "APP-20260419-001", assetName: "供应商履约画像", stage: "数据运营审批", applicant: "陈晓岚", priority: "高" },
  { key: "2", orderNo: "APP-20260419-002", assetName: "仓网时效数据集", stage: "部门审批", applicant: "李元洲", priority: "中" },
  { key: "3", orderNo: "APP-20260419-003", assetName: "区域销量快照", stage: "合规补充材料", applicant: "王越", priority: "低" }
];

const hotAssets = [
  { key: "1", assetName: "客户经营评分标签", provider: "经营分析中心", status: "可申请", heat: "1,286" },
  { key: "2", assetName: "供应商账期表现", provider: "供应链运营部", status: "审批中", heat: "942" },
  { key: "3", assetName: "门店交易时段分布", provider: "零售数据中台", status: "可申请", heat: "865" }
];

const partnerStates = [
  { name: "华东供应商联盟", status: "身份已校验", color: "#52C41A" },
  { name: "远海物流网络", status: "待补充资质", color: "#FAAD14" },
  { name: "联合风控实验室", status: "待发布资产", color: "#1677FF" }
];

export function HomeDashboard() {
  return (
    <Layout className="dashboard-shell">
      <Layout.Sider
        width={236}
        style={{
          borderRight: "1px solid #E5E6EB",
          boxShadow: "0 1px 2px rgba(29, 33, 41, 0.02)"
        }}
      >
        <div style={{ padding: 24 }}>
          <Space size={12} align="center">
            <div
              style={{
                display: "grid",
                placeItems: "center",
                width: 42,
                height: 42,
                borderRadius: 12,
                background: "#1677FF",
                color: "#FFFFFF",
                fontWeight: 700
              }}
            >
              ES
            </div>
            <div>
              <div style={{ fontSize: 16, fontWeight: 600, color: "#1D2129" }}>企业协同空间</div>
              <div style={{ color: "#86909C", fontSize: 12 }}>Enterprise Space Console</div>
            </div>
          </Space>
        </div>
        <Menu
          mode="inline"
          defaultSelectedKeys={["home"]}
          items={menuItems}
          style={{ borderInlineEnd: "none", paddingInline: 12 }}
        />
      </Layout.Sider>

      <Layout>
        <Layout.Header
          style={{
            display: "flex",
            alignItems: "center",
            justifyContent: "space-between",
            paddingInline: 24,
            borderBottom: "1px solid #E5E6EB"
          }}
        >
          <div>
            <h1 className="page-title">首页工作台</h1>
            <div className="section-caption">统一身份、资产协同、审批流转和交换状态在同一视图里汇总。</div>
          </div>

          <Space size={16}>
            <Input.Search placeholder="搜索资产、申请单、机构" style={{ width: 280 }} />
            <Badge count={5}>
              <Button icon={<BellOutlined />} />
            </Badge>
            <Space size={10}>
              <Avatar style={{ background: "#E8F3FF", color: "#0958D9" }}>管</Avatar>
              <div>
                <div style={{ fontWeight: 600, color: "#1D2129" }}>平台管理员</div>
                <div className="section-caption">tenant-platform / org-ops</div>
              </div>
            </Space>
          </Space>
        </Layout.Header>

        <Layout.Content style={{ padding: 24 }}>
          <Row gutter={[16, 16]}>
            {metricCards.map((item) => (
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
                  data={trendData}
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
                  data={pieData}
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
                  <Button>查看全部</Button>
                </div>
                <Table
                  rowKey="key"
                  size="middle"
                  pagination={false}
                  dataSource={todoData}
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
                  <Button type="link" style={{ paddingInline: 0 }}>
                    查看目录
                  </Button>
                </div>
                <Space direction="vertical" size={14} style={{ width: "100%", marginTop: 18 }}>
                  {hotAssets.map((item) => (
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
                  {partnerStates.map((item) => (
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
                  <Col span={8}>
                    <Card size="small" style={{ borderRadius: 12, background: "#F8FAFD", boxShadow: "none" }}>
                      <div style={{ color: "#86909C", fontSize: 12 }}>目录同步</div>
                      <div style={{ marginTop: 8, fontSize: 20, fontWeight: 600 }}>09:20</div>
                      <div className="section-caption" style={{ marginTop: 6 }}>
                        最近一次同步完成
                      </div>
                    </Card>
                  </Col>
                  <Col span={8}>
                    <Card size="small" style={{ borderRadius: 12, background: "#F8FAFD", boxShadow: "none" }}>
                      <div style={{ color: "#86909C", fontSize: 12 }}>交换成功率</div>
                      <div style={{ marginTop: 8, fontSize: 20, fontWeight: 600 }}>97.6%</div>
                      <div className="section-caption" style={{ marginTop: 6 }}>
                        今日累计 92 笔
                      </div>
                    </Card>
                  </Col>
                  <Col span={8}>
                    <Card size="small" style={{ borderRadius: 12, background: "#F8FAFD", boxShadow: "none" }}>
                      <div style={{ color: "#86909C", fontSize: 12 }}>回调重试</div>
                      <div style={{ marginTop: 8, fontSize: 20, fontWeight: 600 }}>3</div>
                      <div className="section-caption" style={{ marginTop: 6 }}>
                        待人工确认
                      </div>
                    </Card>
                  </Col>
                </Row>
              </Card>
            </Col>
          </Row>
        </Layout.Content>
      </Layout>
    </Layout>
  );
}
