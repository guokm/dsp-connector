"use client";

import {
  ArrowRightOutlined,
  LockOutlined,
  SafetyCertificateOutlined,
  TeamOutlined,
  UserOutlined
} from "@ant-design/icons";
import { Button, Card, Checkbox, Col, Form, Input, Row, Segmented, Space, Tag, Typography } from "antd";
import Link from "next/link";
import { useMemo, useState } from "react";

type LoginMode = "internal" | "partner";

const loginHighlights = [
  { label: "接入资产", value: "1,248", hint: "覆盖风控、供应链、经营分析三大主题域" },
  { label: "协同机构", value: "36", hint: "已接入供应商、渠道商与生态伙伴" },
  { label: "平均审批时效", value: "2.4h", hint: "申请流转、审批、交换状态全链路可追踪" }
];

const featureCards = [
  {
    icon: <SafetyCertificateOutlined />,
    title: "统一身份接入",
    text: "支持内部员工与外部伙伴双入口登录，账号与租户边界清晰。"
  },
  {
    icon: <TeamOutlined />,
    title: "审批与协同",
    text: "把资产发布、数据申请、订阅回执收敛在同一工作台里处理。"
  }
];

export function LoginPage() {
  const [mode, setMode] = useState<LoginMode>("internal");
  const submitLabel = useMemo(
    () => (mode === "internal" ? "进入员工工作台" : "进入伙伴工作台"),
    [mode]
  );

  return (
    <div className="login-shell">
      <div className="login-brand-panel soft-grid-bg">
        <div
          style={{
            position: "relative",
            zIndex: 1,
            display: "flex",
            height: "100%",
            flexDirection: "column",
            justifyContent: "space-between",
            padding: "56px 56px 48px"
          }}
        >
          <div>
            <Space size={14} align="center">
              <div
                style={{
                  display: "grid",
                  placeItems: "center",
                  width: 52,
                  height: 52,
                  borderRadius: 14,
                  background: "#1677FF",
                  color: "#FFFFFF",
                  fontSize: 20,
                  fontWeight: 700,
                  boxShadow: "0 10px 20px rgba(22, 119, 255, 0.18)"
                }}
              >
                ES
              </div>
              <div>
                <Typography.Title level={3} style={{ margin: 0, color: "#1D2129" }}>
                  企业数据协同空间
                </Typography.Title>
                <Typography.Text style={{ color: "#4E5969" }}>
                  Unified Identity · Trusted Collaboration · Data Exchange
                </Typography.Text>
              </div>
            </Space>

            <div style={{ marginTop: 40, maxWidth: 560 }}>
              <h1 className="page-title" style={{ maxWidth: 520 }}>
                在一个工作台里完成统一身份登录、资产协同发布与可信数据交换。
              </h1>
              <p
                style={{
                  marginTop: 16,
                  marginBottom: 0,
                  maxWidth: 520,
                  color: "#4E5969",
                  fontSize: 14,
                  lineHeight: 1.8
                }}
              >
                面向企业员工、平台运营与外部伙伴，统一处理目录检索、审批流转、订阅回执和交换进度，
                让底层可信数据空间能力以业务语言被真正使用。
              </p>
            </div>
          </div>

          <div>
            <Row gutter={[16, 16]}>
              {loginHighlights.map((item) => (
                <Col xs={24} sm={8} key={item.label}>
                  <Card
                    bordered={false}
                    style={{
                      height: "100%",
                      borderRadius: 12,
                      boxShadow: "0 8px 24px rgba(29, 33, 41, 0.06)"
                    }}
                  >
                    <div style={{ color: "#86909C", fontSize: 12 }}>{item.label}</div>
                    <div className="data-number" style={{ marginTop: 8 }}>
                      {item.value}
                    </div>
                    <div style={{ marginTop: 8, color: "#4E5969", lineHeight: 1.7 }}>{item.hint}</div>
                  </Card>
                </Col>
              ))}
            </Row>

            <Row gutter={[16, 16]} style={{ marginTop: 16 }}>
              {featureCards.map((item) => (
                <Col xs={24} sm={12} key={item.title}>
                  <Card
                    bordered={false}
                    style={{
                      borderRadius: 12,
                      boxShadow: "0 8px 24px rgba(29, 33, 41, 0.06)"
                    }}
                  >
                    <Space align="start" size={12}>
                      <div
                        style={{
                          display: "grid",
                          placeItems: "center",
                          width: 36,
                          height: 36,
                          borderRadius: 10,
                          background: "#E8F3FF",
                          color: "#0958D9",
                          fontSize: 18
                        }}
                      >
                        {item.icon}
                      </div>
                      <div>
                        <div style={{ fontSize: 16, fontWeight: 600, color: "#1D2129" }}>{item.title}</div>
                        <div style={{ marginTop: 6, color: "#4E5969", lineHeight: 1.7 }}>{item.text}</div>
                      </div>
                    </Space>
                  </Card>
                </Col>
              ))}
            </Row>
          </div>
        </div>
      </div>

      <div
        style={{
          display: "flex",
          alignItems: "center",
          justifyContent: "center",
          padding: "32px 24px"
        }}
      >
        <Card
          bordered={false}
          style={{
            width: "100%",
            maxWidth: 460,
            borderRadius: 12,
            boxShadow: "0 12px 32px rgba(29, 33, 41, 0.08)"
          }}
        >
          <Space direction="vertical" size={10} style={{ width: "100%" }}>
            <Tag
              bordered={false}
              style={{
                alignSelf: "flex-start",
                margin: 0,
                borderRadius: 999,
                background: "#E8F3FF",
                color: "#0958D9",
                paddingInline: 10,
                lineHeight: "28px"
              }}
            >
              安全登录入口
            </Tag>

            <Typography.Title level={3} style={{ margin: 0 }}>
              欢迎进入企业协同空间
            </Typography.Title>
            <Typography.Text style={{ color: "#86909C" }}>
              请选择身份入口并完成登录，后续将根据租户和角色自动装配工作台权限。
            </Typography.Text>
          </Space>

          <div style={{ marginTop: 24 }}>
            <Segmented<LoginMode>
              block
              value={mode}
              options={[
                { label: "内部员工", value: "internal" },
                { label: "外部伙伴", value: "partner" }
              ]}
              onChange={(value) => setMode(value)}
            />
          </div>

          <Form layout="vertical" requiredMark={false} style={{ marginTop: 24 }}>
            <Form.Item label="租户编码">
              <Input placeholder={mode === "internal" ? "请输入企业租户编码" : "请输入伙伴租户编码"} />
            </Form.Item>
            <Form.Item label={mode === "internal" ? "员工账号" : "伙伴账号"}>
              <Input prefix={<UserOutlined />} placeholder="请输入账号" />
            </Form.Item>
            <Form.Item label="登录密码">
              <Input.Password prefix={<LockOutlined />} placeholder="请输入密码" />
            </Form.Item>

            <div
              style={{
                marginBottom: 20,
                display: "flex",
                alignItems: "center",
                justifyContent: "space-between"
              }}
            >
              <Checkbox defaultChecked>记住我的租户与账号</Checkbox>
              <Link href="/home" style={{ color: "#1677FF", fontSize: 12 }}>
                忘记密码或联系管理员
              </Link>
            </div>

            <Button type="primary" block size="large" icon={<ArrowRightOutlined />} href="/home">
              {submitLabel}
            </Button>

            <Button block size="large" style={{ marginTop: 12 }}>
              使用统一身份源登录
            </Button>
          </Form>

          <Card
            size="small"
            style={{
              marginTop: 20,
              borderRadius: 12,
              border: "1px solid #E5E6EB",
              background: "#F8FAFD",
              boxShadow: "none"
            }}
          >
            <div style={{ color: "#1D2129", fontWeight: 600 }}>登录说明</div>
            <div style={{ marginTop: 8, color: "#4E5969", lineHeight: 1.8 }}>
              内部员工默认走企业统一身份体系，外部伙伴走受邀接入模型。进入工作台后，目录、
              申请、审批与订阅权限会按租户和角色自动过滤。
            </div>
          </Card>
        </Card>
      </div>
    </div>
  );
}
