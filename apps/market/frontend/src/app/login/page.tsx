"use client";

import { LoginOutlined, SafetyCertificateOutlined } from "@ant-design/icons";
import { App, Button, Card, Form, Input, Space, Tag, Typography } from "antd";
import { useRouter } from "next/navigation";
import { useEffect, useState } from "react";
import { marketApi } from "@/lib/api/market";
import { clearAdminAuth, hasAdminToken, safeNextPath, saveAdminAuth } from "@/lib/auth";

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

  async function submit(values: { loginName: string }) {
    setLoading(true);
    try {
      const payload = await marketApi.login(values.loginName);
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
              使用平台运营账号进入组织、Connector、资产治理、身份签发、钱包结算和审计管理。
            </Typography.Paragraph>
          </div>
          <Form layout="vertical" onFinish={submit} initialValues={{ loginName: "market-admin" }}>
            <Form.Item label="登录名" name="loginName" rules={[{ required: true, message: "请输入管理员登录名" }]}>
              <Input size="large" placeholder="market-admin" autoComplete="username" />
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
