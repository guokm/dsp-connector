"use client";

import {
  ArrowRightOutlined,
  LinkOutlined,
  LockOutlined,
  SafetyCertificateOutlined,
  TeamOutlined,
  UserOutlined
} from "@ant-design/icons";
import { App, Button, Card, Checkbox, Col, Form, Input, Radio, Row, Segmented, Space, Spin, Tag, Typography } from "antd";
import Link from "next/link";
import { useEffect, useMemo, useState } from "react";
import { useRouter } from "next/navigation";
import { authorizeIdentitySource, createMfaChallenge, getIdentitySources, login } from "@/lib/api/auth";
import { saveSession } from "@/lib/session";
import { IdentitySource, MfaChallenge } from "@/lib/types";

type LoginMode = "internal" | "partner";
type LoginFormValues = {
  tenantCode: string;
  username: string;
  password: string;
  mfaChallengeId?: string;
  mfaCode?: string;
};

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

/**
 * 登录页组件。
 */
export function LoginPage() {
  const { message } = App.useApp();
  const router = useRouter();
  const [form] = Form.useForm<LoginFormValues>();
  const tenantCode = Form.useWatch("tenantCode", form);
  const [mode, setMode] = useState<LoginMode>("internal");
  const [identitySources, setIdentitySources] = useState<IdentitySource[]>([]);
  const [identityLoading, setIdentityLoading] = useState(false);
  const [submitting, setSubmitting] = useState(false);
  const [mfaChallenge, setMfaChallenge] = useState<MfaChallenge | null>(null);
  const [mfaLoading, setMfaLoading] = useState(false);
  const [redirectSubmittingIdp, setRedirectSubmittingIdp] = useState<string | null>(null);
  const [selectedPasswordIdp, setSelectedPasswordIdp] = useState<string | undefined>();
  const submitLabel = useMemo(
    () => (mode === "internal" ? "进入员工工作台" : "进入伙伴工作台"),
    [mode]
  );
  const passwordIdentitySources = useMemo(
    () => identitySources.filter((item) => item.enabledFlag && item.loginMode === "PASSWORD"),
    [identitySources]
  );
  const redirectIdentitySources = useMemo(
    () => identitySources.filter((item) => item.enabledFlag && item.loginMode === "REDIRECT"),
    [identitySources]
  );

  useEffect(() => {
    // 根据登录入口类型自动带出演示账号，便于当前阶段直接体验联调效果。
    form.setFieldsValue({
      tenantCode: mode === "internal" ? "tenant-platform" : "tenant-partner-a",
      username: mode === "internal" ? "admin" : "partner.admin",
      password: "123456",
      mfaChallengeId: undefined,
      mfaCode: undefined
    });
    setMfaChallenge(null);
  }, [form, mode]);

  useEffect(() => {
    if (!tenantCode) {
      setIdentitySources([]);
      setSelectedPasswordIdp(undefined);
      return;
    }
    void loadIdentitySources(tenantCode);
  }, [tenantCode]);

  useEffect(() => {
    setSelectedPasswordIdp(passwordIdentitySources[0]?.idpCode);
  }, [passwordIdentitySources]);

  async function handleSubmit(values: LoginFormValues) {
    setSubmitting(true);
    try {
      const session = await login({
        ...values,
        userType: mode === "internal" ? "INTERNAL" : "PARTNER",
        idpCode: selectedPasswordIdp
      });
      saveSession(session);
      message.success(`欢迎回来，${session.displayName}`);
      router.replace(session.redirectPath || "/home");
    } catch (error) {
      message.error(error instanceof Error ? error.message : "登录失败，请稍后重试");
    } finally {
      setSubmitting(false);
    }
  }

  async function handleCreateMfaChallenge() {
    const tenantValue = form.getFieldValue("tenantCode");
    const usernameValue = form.getFieldValue("username");
    if (!tenantValue || !usernameValue) {
      message.warning("请先填写租户编码和登录账号");
      return;
    }
    setMfaLoading(true);
    try {
      const challenge = await createMfaChallenge({
        tenantCode: tenantValue,
        username: usernameValue,
        userType: mode === "internal" ? "INTERNAL" : "PARTNER"
      });
      setMfaChallenge(challenge);
      form.setFieldsValue({
        mfaChallengeId: challenge.challengeId,
        mfaCode: challenge.demoCode
      });
      message.success("MFA 挑战已创建，演示验证码已自动填入");
    } catch (error) {
      message.error(error instanceof Error ? error.message : "MFA 挑战创建失败");
    } finally {
      setMfaLoading(false);
    }
  }

  async function handleIdentitySourceLogin(identitySource: IdentitySource) {
    if (!tenantCode) {
      message.warning("请先输入租户编码");
      return;
    }
    setRedirectSubmittingIdp(identitySource.idpCode);
    try {
      const ticket = await authorizeIdentitySource({
        tenantCode,
        idpCode: identitySource.idpCode,
        userType: mode === "internal" ? "INTERNAL" : "PARTNER",
        redirectUri: "/home"
      });
      if (ticket.authorizationUrl) {
        // 生产身份源返回标准授权地址时，浏览器直接跳转到企业 IdP。
        window.location.assign(ticket.authorizationUrl);
        return;
      }
      const search = new URLSearchParams({
        ticketNo: ticket.ticketNo,
        externalUserCode: ticket.mockExternalUserCode,
        displayName: ticket.mockDisplayName
      });
      router.push(`${ticket.callbackPath}?${search.toString()}`);
    } catch (error) {
      message.error(error instanceof Error ? error.message : "身份源登录发起失败");
    } finally {
      setRedirectSubmittingIdp(null);
    }
  }

  async function loadIdentitySources(tenantId: string) {
    try {
      setIdentityLoading(true);
      const sources = await getIdentitySources(tenantId);
      setIdentitySources(sources);
    } catch {
      setIdentitySources([]);
    } finally {
      setIdentityLoading(false);
    }
  }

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

          <Form
            form={form}
            layout="vertical"
            requiredMark={false}
            style={{ marginTop: 24 }}
            onFinish={(values) => {
              void handleSubmit(values);
            }}
          >
            <Form.Item label="租户编码" name="tenantCode" rules={[{ required: true, message: "请输入租户编码" }]}>
              <Input placeholder={mode === "internal" ? "请输入企业租户编码" : "请输入伙伴租户编码"} />
            </Form.Item>
            <div
              style={{
                marginTop: -8,
                marginBottom: 16,
                padding: 12,
                border: "1px solid #E5E6EB",
                borderRadius: 12,
                background: "#F8FAFD"
              }}
            >
              <div style={{ fontWeight: 600, color: "#1D2129" }}>统一身份入口</div>
              <div className="section-caption" style={{ marginTop: 4 }}>
                当前租户已配置的身份源会显示在这里，支持账号密码模式和外部跳转模式。
              </div>
              <div style={{ marginTop: 10 }}>
                {identityLoading ? (
                  <Spin size="small" />
                ) : identitySources.length > 0 ? (
                  <Space size={[8, 8]} wrap>
                    {identitySources.map((item) => (
                      <Tag key={item.idpCode} color={item.enabledFlag ? "blue" : "default"}>
                        {item.displayName} / {item.idpType} / {item.loginMode}
                      </Tag>
                    ))}
                  </Space>
                ) : (
                  <Typography.Text style={{ color: "#86909C", fontSize: 12 }}>
                    当前租户暂无可展示的身份源配置。
                  </Typography.Text>
                )}
              </div>
            </div>
            {passwordIdentitySources.length > 0 ? (
              <Form.Item label="账号密码身份源">
                <Radio.Group
                  value={selectedPasswordIdp}
                  onChange={(event) => setSelectedPasswordIdp(event.target.value)}
                >
                  <Space direction="vertical">
                    {passwordIdentitySources.map((item) => (
                      <Radio key={item.idpCode} value={item.idpCode}>
                        {item.displayName} / {item.idpType}
                      </Radio>
                    ))}
                  </Space>
                </Radio.Group>
              </Form.Item>
            ) : null}
            <Form.Item label={mode === "internal" ? "员工账号" : "伙伴账号"} name="username" rules={[{ required: true, message: "请输入登录账号" }]}>
              <Input prefix={<UserOutlined />} placeholder="请输入账号" />
            </Form.Item>
            <Form.Item label="登录密码" name="password" rules={[{ required: true, message: "请输入登录密码" }]}>
              <Input.Password prefix={<LockOutlined />} placeholder="请输入密码" />
            </Form.Item>

            <div
              style={{
                marginTop: -4,
                marginBottom: 16,
                padding: 12,
                border: "1px solid #E5E6EB",
                borderRadius: 12,
                background: "#F8FAFD"
              }}
            >
              <div style={{ display: "flex", justifyContent: "space-between", gap: 12, alignItems: "center" }}>
                <div>
                  <div style={{ fontWeight: 600, color: "#1D2129" }}>MFA 二次校验</div>
                  <div className="section-caption" style={{ marginTop: 4 }}>
                    生产可切换短信、邮件或 TOTP；本地演示返回一次性验证码，便于接口闭环验证。
                  </div>
                </div>
                <Button loading={mfaLoading} onClick={() => void handleCreateMfaChallenge()}>
                  获取验证码
                </Button>
              </div>
              <Row gutter={12} style={{ marginTop: 12 }}>
                <Col span={12}>
                  <Form.Item name="mfaChallengeId" style={{ marginBottom: 0 }}>
                    <Input placeholder="挑战编号，未启用 MFA 可留空" />
                  </Form.Item>
                </Col>
                <Col span={12}>
                  <Form.Item name="mfaCode" style={{ marginBottom: 0 }}>
                    <Input placeholder="验证码，未启用 MFA 可留空" />
                  </Form.Item>
                </Col>
              </Row>
              {mfaChallenge ? (
                <div className="section-caption" style={{ marginTop: 8 }}>
                  已创建 {mfaChallenge.deliveryChannel} 挑战，目标 {mfaChallenge.maskedTarget}，过期时间 {mfaChallenge.expireAt}。
                </div>
              ) : null}
            </div>

            <div
              style={{
                marginBottom: 20,
                display: "flex",
                alignItems: "center",
                justifyContent: "space-between"
              }}
            >
              <Checkbox defaultChecked>记住我的租户与账号</Checkbox>
              <Link href="http://localhost:8096/swagger-ui.html" target="_blank" style={{ color: "#1677FF", fontSize: 12 }}>
                查看后端 Swagger
              </Link>
            </div>

            <Button
              type="primary"
              block
              size="large"
              icon={<ArrowRightOutlined />}
              htmlType="submit"
              loading={submitting}
            >
              {submitLabel}
            </Button>

            <Button block size="large" style={{ marginTop: 12 }} href="http://localhost:8096/swagger-ui.html" target="_blank">
              查看身份与接口调试入口
            </Button>

            {redirectIdentitySources.length > 0 ? (
              <div
                style={{
                  marginTop: 16,
                  paddingTop: 16,
                  borderTop: "1px solid #E5E6EB"
                }}
              >
                <div style={{ fontWeight: 600, color: "#1D2129" }}>外部身份源登录</div>
                <div className="section-caption" style={{ marginTop: 4 }}>
                  OIDC / OAuth2 等跳转型身份源优先走真实授权地址；未配置真实端点时保留本地模拟回调。
                </div>
                <Space direction="vertical" size={12} style={{ marginTop: 12, width: "100%" }}>
                  {redirectIdentitySources.map((item) => (
                    <Button
                      key={item.idpCode}
                      block
                      icon={<LinkOutlined />}
                      loading={redirectSubmittingIdp === item.idpCode}
                      onClick={() => {
                        void handleIdentitySourceLogin(item);
                      }}
                    >
                      通过 {item.displayName} 登录
                    </Button>
                  ))}
                </Space>
              </div>
            ) : null}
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
