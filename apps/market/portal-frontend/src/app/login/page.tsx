"use client";

import { LoginOutlined, SafetyCertificateOutlined } from "@ant-design/icons";
import { App, Button, Card, Form, Input, Space, Tag, Typography } from "antd";
import Link from "next/link";
import { useRouter } from "next/navigation";
import { useEffect, useState } from "react";
import { PortalShell } from "@/components/portal/PortalShell";
import { portalApi } from "@/lib/api/portal";
import { hasPortalToken, safeNextPath, savePortalAuth } from "@/lib/auth";

export default function PortalLoginPage() {
  const { message } = App.useApp();
  const router = useRouter();
  const [next, setNext] = useState("/workspace");
  const [loading, setLoading] = useState(false);

  useEffect(() => {
    const target = safeNextPath(new URLSearchParams(window.location.search).get("next"));
    setNext(target);
    if (hasPortalToken()) {
      router.replace(target);
    }
  }, [router]);

  async function submit(values: { loginName: string }) {
    setLoading(true);
    try {
      const payload = await portalApi.login(values.loginName);
      savePortalAuth(payload);
      message.success("登录成功");
      router.replace(next);
    } catch (error) {
      message.error(error instanceof Error ? error.message : "登录失败");
    } finally {
      setLoading(false);
    }
  }

  return (
    <PortalShell>
      <main className="portal-auth-page">
        <Card className="portal-auth-card">
          <Space direction="vertical" size={18} className="portal-stack">
            <div className="portal-auth-mark">
              <SafetyCertificateOutlined />
            </div>
            <div>
              <Tag color="blue">Market Account</Tag>
              <Typography.Title level={1}>登录数据资产市场</Typography.Title>
              <Typography.Paragraph>登录后可申请资产，并查看只属于当前账号的订单、交付、身份和账单记录。</Typography.Paragraph>
            </div>
            <Form layout="vertical" onFinish={submit} initialValues={{ loginName: "lisi" }}>
              <Form.Item label="登录名" name="loginName" rules={[{ required: true, message: "请输入登录名" }]}>
                <Input size="large" placeholder="lisi" autoComplete="username" />
              </Form.Item>
              <Button block size="large" type="primary" htmlType="submit" icon={<LoginOutlined />} loading={loading}>
                登录
              </Button>
            </Form>
            <Typography.Text type="secondary">
              没有账号？<Link href="/register">注册个人市场账号</Link>
            </Typography.Text>
          </Space>
        </Card>
      </main>
    </PortalShell>
  );
}
