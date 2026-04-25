"use client";

import {
  ApartmentOutlined,
  AuditOutlined,
  BankOutlined,
  ClusterOutlined,
  ControlOutlined,
  DatabaseOutlined,
  FileSearchOutlined,
  SafetyCertificateOutlined,
  ShoppingCartOutlined,
  LogoutOutlined,
  WalletOutlined
} from "@ant-design/icons";
import { App, Avatar, Badge, Button, Layout, Menu, Select, Space, Spin, Tag, Typography } from "antd";
import type { ItemType } from "antd/es/menu/interface";
import Link from "next/link";
import { usePathname } from "next/navigation";
import { useRouter } from "next/navigation";
import { PropsWithChildren, ReactNode, useEffect, useMemo, useState } from "react";
import { marketApi } from "@/lib/api/market";
import { clearAdminAuth, hasAdminToken, storedAdminAccount } from "@/lib/auth";
import { MarketRequestError } from "@/lib/request";
import { PlatformAccount, SubjectContext } from "@/lib/types";

const NAVIGATION: Array<{ key: string; title: string; icon: ReactNode }> = [
  { key: "/dashboard", title: "管理控制台", icon: <ClusterOutlined /> },
  { key: "/listings", title: "资产治理", icon: <DatabaseOutlined /> },
  { key: "/connectors", title: "Connector 运维", icon: <ControlOutlined /> },
  { key: "/organizations", title: "入驻企业", icon: <BankOutlined /> },
  { key: "/orders", title: "订单监管", icon: <ShoppingCartOutlined /> },
  { key: "/identity", title: "可信身份", icon: <SafetyCertificateOutlined /> },
  { key: "/billing", title: "平台结算", icon: <WalletOutlined /> },
  { key: "/audit", title: "全局审计", icon: <AuditOutlined /> }
];

type MarketShellProps = PropsWithChildren<{
  title: string;
  subtitle: string;
}>;

export function MarketShell({ title, subtitle, children }: MarketShellProps) {
  const { message } = App.useApp();
  const pathname = usePathname();
  const router = useRouter();
  const [account, setAccount] = useState<PlatformAccount | null>(() => storedAdminAccount());
  const [contexts, setContexts] = useState<SubjectContext[]>([]);
  const [contextId, setContextId] = useState<string>();
  const [checkingAuth, setCheckingAuth] = useState(true);

  useEffect(() => {
    void loadIdentity();
  }, []);

  async function loadIdentity() {
    if (!hasAdminToken()) {
      router.replace(`/login?next=${encodeURIComponent(pathname)}`);
      return;
    }
    try {
      const current = await marketApi.me();
      setAccount(current);
      const records = await marketApi.contexts();
      setContexts(records);
      setContextId(records[0]?.contextId);
    } catch (error) {
      if (error instanceof MarketRequestError && [401, 403].includes(error.status)) {
        clearAdminAuth();
        router.replace(`/login?next=${encodeURIComponent(pathname)}`);
        return;
      }
      message.error(error instanceof Error ? error.message : "管理员身份加载失败");
    } finally {
      setCheckingAuth(false);
    }
  }

  async function logout() {
    try {
      await marketApi.logout();
    } catch {
      // Local sign-out must still clear the browser session if the token is already expired.
    } finally {
      clearAdminAuth();
      router.replace("/login");
    }
  }

  const menuItems = useMemo<ItemType[]>(
    () =>
      NAVIGATION.map((item) => ({
        key: item.key,
        icon: item.icon,
        label: <Link href={item.key}>{item.title}</Link>
      })),
    []
  );

  const selectedContext = contexts.find((item) => item.contextId === contextId) || contexts[0];

  return (
    <Layout className="market-shell">
      <Layout.Sider width={248} className="market-sider">
        <div className="market-brand">
          <div className="brand-mark">TDS</div>
          <div>
            <div className="brand-title">数据市场后台管理</div>
            <div className="brand-caption">Admin Console V3.0</div>
          </div>
        </div>
        <Menu className="market-menu" selectedKeys={[pathname]} mode="inline" items={menuItems} />
        <div className="market-sider-footer">
          <Tag color="success">4 个 Connector 在线</Tag>
          <Tag color="processing">多企业目录聚合</Tag>
        </div>
      </Layout.Sider>
      <Layout className="market-main">
        <Layout.Header className="market-header">
          <div className="page-heading">
            <div className="page-kicker">
              <FileSearchOutlined />
              数据市场管理控制台
            </div>
            <Typography.Title level={2}>{title}</Typography.Title>
            <Typography.Text>{subtitle}</Typography.Text>
          </div>
          <Space size={16} align="center">
            <Select
              className="context-select"
              value={selectedContext?.contextId}
              onChange={setContextId}
              options={contexts.map((item) => ({
                label: `${item.displayName} / ${item.subjectType}`,
                value: item.contextId
              }))}
            />
            <Badge dot>
              <Avatar className="market-avatar">{account?.displayName?.slice(0, 1) || "市"}</Avatar>
            </Badge>
            <div className="account-block">
              <div>{account?.displayName || "平台用户"}</div>
              <span>{account?.accountType || "PLATFORM"}</span>
            </div>
            <Button icon={<LogoutOutlined />} onClick={logout}>
              退出
            </Button>
          </Space>
        </Layout.Header>
        <Layout.Content className="market-content">
          {checkingAuth ? (
            <div className="auth-checking">
              <Spin />
              <span>正在校验管理员登录态</span>
            </div>
          ) : (
            children
          )}
        </Layout.Content>
      </Layout>
    </Layout>
  );
}
