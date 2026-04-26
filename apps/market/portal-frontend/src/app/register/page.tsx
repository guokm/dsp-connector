"use client";

import { SafetyCertificateOutlined, UserAddOutlined } from "@ant-design/icons";
import { App, Button, Card, Form, Input, Space, Tag, Typography } from "antd";
import Link from "next/link";
import { useRouter } from "next/navigation";
import { useState } from "react";
import { PortalShell } from "@/components/portal/PortalShell";
import { portalApi } from "@/lib/api/portal";
import { savePortalAuth } from "@/lib/auth";
import { RegisterAccountRequest } from "@/lib/types";

export default function PortalRegisterPage() {
  const { message } = App.useApp();
  const router = useRouter();
  const [loading, setLoading] = useState(false);

  async function submit(values: RegisterAccountRequest) {
    setLoading(true);
    try {
      const payload = await portalApi.register({ ...values, accountType: "PERSONAL" });
      savePortalAuth(payload);
      message.success("个人市场账号已注册");
      router.replace("/workspace");
    } catch (error) {
      message.error(error instanceof Error ? error.message : "注册失败");
    } finally {
      setLoading(false);
    }
  }

  return (
    <PortalShell>
      <main className="portal-auth-page">
        <Card className="portal-auth-card wide">
          <Space direction="vertical" size={18} className="portal-stack">
            <div className="portal-auth-mark">
              <SafetyCertificateOutlined />
            </div>
            <div>
              <Tag color="geekblue">Personal Registration</Tag>
              <Typography.Title level={1}>注册个人市场账号</Typography.Title>
              <Typography.Paragraph>
                公开注册只创建个人数据市场账号。企业员工、伙伴机构和发布者权限必须由企业协同空间授权开户、邀请或同步。
              </Typography.Paragraph>
            </div>
            <Form layout="vertical" onFinish={submit}>
              <div className="portal-auth-grid">
                <Form.Item label="登录名" name="loginName" rules={[{ required: true, message: "请输入登录名" }]}>
                  <Input size="large" placeholder="例如 wangwu" autoComplete="username" />
                </Form.Item>
                <Form.Item label="展示名称" name="displayName" rules={[{ required: true, message: "请输入展示名称" }]}>
                  <Input size="large" placeholder="例如 王五" />
                </Form.Item>
                <Form.Item label="手机号" name="phone" rules={[{ required: true, message: "请输入手机号" }]}>
                  <Input size="large" placeholder="13800000003" autoComplete="tel" />
                </Form.Item>
                <Form.Item label="邮箱" name="email" rules={[{ required: true, message: "请输入邮箱" }]}>
                  <Input size="large" placeholder="wangwu@example.com" autoComplete="email" />
                </Form.Item>
              </div>
              <Form.Item
                label="手机验证码"
                name="verificationCode"
                extra="本地演示环境默认使用当前日期 yyMMdd，例如 2026-04-26 为 260426。生产环境接入短信验证码后不允许默认通过。"
                rules={[{ required: true, message: "请输入手机验证码" }]}
              >
                <Input size="large" placeholder="yyMMdd" />
              </Form.Item>
              <Button block size="large" type="primary" htmlType="submit" icon={<UserAddOutlined />} loading={loading}>
                注册并进入工作台
              </Button>
            </Form>
            <Typography.Text type="secondary">
              已有账号？<Link href="/login">去登录</Link>
            </Typography.Text>
          </Space>
        </Card>
      </main>
    </PortalShell>
  );
}
