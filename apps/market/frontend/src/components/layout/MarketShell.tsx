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
  WalletOutlined
} from "@ant-design/icons";
import { Avatar, Badge, Button, Layout, Menu, Select, Space, Tag, Typography } from "antd";
import type { ItemType } from "antd/es/menu/interface";
import Link from "next/link";
import { usePathname } from "next/navigation";
import { PropsWithChildren, ReactNode, useEffect, useMemo, useState } from "react";
import { marketApi } from "@/lib/api/market";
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
  const pathname = usePathname();
  const [account, setAccount] = useState<PlatformAccount | null>(null);
  const [contexts, setContexts] = useState<SubjectContext[]>([]);
  const [contextId, setContextId] = useState<string>();

  useEffect(() => {
    void loadIdentity();
  }, []);

  async function loadIdentity() {
    const current = await marketApi.me();
    setAccount(current);
    const records = await marketApi.contexts(current.accountId);
    setContexts(records);
    setContextId(records[0]?.contextId);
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
            <Button>平台账号</Button>
          </Space>
        </Layout.Header>
        <Layout.Content className="market-content">{children}</Layout.Content>
      </Layout>
    </Layout>
  );
}
