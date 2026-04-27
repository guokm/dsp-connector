"use client";

import { LoginOutlined, SafetyCertificateOutlined } from "@ant-design/icons";
import { App, Button, Card, Form, Input, Space, Tag, Typography } from "antd";
import { useRouter } from "next/navigation";
import { useEffect, useState } from "react";
import { marketApi } from "@/lib/api/market";
import { clearAdminAuth, hasAdminToken, safeNextPath, saveAdminAuth } from "@/lib/auth";

type AdminLoginForm = {
  loginName: string;
  password: string;
  verificationCode: string;
};

function todayCode() {
  const now = new Date();
  const year = String(now.getFullYear()).slice(-2);
  const month = String(now.getMonth() + 1).padStart(2, "0");
  const day = String(now.getDate()).padStart(2, "0");
  return `${year}${month}${day}`;
}

export default function AdminLoginPage() {
  const { message } = App.useApp();
  const router = useRouter();
  const [next, setNext] = useState("/dashboard");
  const [loading, setLoading] = useState(false);

  useEffect(() => {
    const target = safeNextPath(new URLSearchParams(window.location.search).get("next"));
    setNext(target);
    if (hasAdminToken()) {
      router.replace(target);
    }
  }, [router]);

  async function submit(values: AdminLoginForm) {
    setLoading(true);
    try {
      const payload = await marketApi.login({
        loginName: values.loginName,
        password: values.password,
        verificationCode: values.verificationCode,
        loginChannel: "ADMIN"
      });
      saveAdminAuth(payload);
      await marketApi.overview();
      message.success("后台管理登录成功");
      router.replace(next);
    } catch (error) {
      clearAdminAuth();
      message.error(error instanceof Error ? error.message : "管理员登录失败");
    } finally {
      setLoading(false);
    }
  }

  return (
    <main className="admin-login-page">
      <Card className="admin-login-card">
        <Space direction="vertical" size={18} className="market-stack">
          <div className="login-mark">
            <SafetyCertificateOutlined />
          </div>
          <div>
            <Tag color="success">Admin Console</Tag>
            <Typography.Title level={1}>数据市场后台登录</Typography.Title>
            <Typography.Paragraph>
              使用超级管理员账号进入组织、Connector、资产治理、身份签发、钱包结算和审计管理。
            </Typography.Paragraph>
          </div>
          <Form
            layout="vertical"
            onFinish={submit}
            initialValues={{ loginName: "market-admin", verificationCode: todayCode() }}
          >
            <Form.Item label="登录名" name="loginName" rules={[{ required: true, message: "请输入超级管理员登录名" }]}>
              <Input size="large" placeholder="market-admin" autoComplete="username" />
            </Form.Item>
            <Form.Item label="密码" name="password" rules={[{ required: true, message: "请输入超级管理员密码" }]}>
              <Input.Password size="large" placeholder="请输入超级管理员密码" autoComplete="current-password" />
            </Form.Item>
            <Form.Item label="验证码" name="verificationCode" rules={[{ required: true, message: "请输入验证码" }]}>
              <Input size="large" placeholder={todayCode()} maxLength={6} autoComplete="one-time-code" />
            </Form.Item>
            <Button block size="large" type="primary" htmlType="submit" icon={<LoginOutlined />} loading={loading}>
              登录管理端
            </Button>
          </Form>
        </Space>
      </Card>
    </main>
  );
}
