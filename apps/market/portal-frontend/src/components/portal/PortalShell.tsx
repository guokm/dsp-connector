"use client";

import {
  AppstoreOutlined,
  CreditCardOutlined,
  FileDoneOutlined,
  HomeOutlined,
  IdcardOutlined,
  InboxOutlined,
  LoginOutlined,
  ProfileOutlined,
  RocketOutlined,
  SearchOutlined,
  UserAddOutlined
} from "@ant-design/icons";
import { App, Avatar, Badge, Button, Layout, Space, Tag } from "antd";
import Link from "next/link";
import { usePathname } from "next/navigation";
import { useRouter } from "next/navigation";
import { PropsWithChildren, ReactNode } from "react";
import { useEffect, useState } from "react";
import { clearPortalAuth, storedPortalAccount } from "@/lib/auth";
import { portalApi } from "@/lib/api/portal";
import { PlatformAccount } from "@/lib/types";

const NAVIGATION: Array<{ href: string; label: string; icon: ReactNode }> = [
  { href: "/", label: "首页", icon: <HomeOutlined /> },
  { href: "/datasets", label: "资产市场", icon: <SearchOutlined /> },
  { href: "/workspace", label: "我的工作台", icon: <AppstoreOutlined /> },
  { href: "/workspace/orders", label: "我的订单", icon: <FileDoneOutlined /> },
  { href: "/workspace/deliveries", label: "交付记录", icon: <InboxOutlined /> },
  { href: "/workspace/identity", label: "可信身份", icon: <IdcardOutlined /> },
  { href: "/workspace/billing", label: "我的账单", icon: <CreditCardOutlined /> },
  { href: "/workspace/drafts", label: "资产草稿", icon: <ProfileOutlined /> }
];

type PortalShellProps = PropsWithChildren<{
  cta?: ReactNode;
}>;

export function PortalShell({ children, cta }: PortalShellProps) {
  const { message } = App.useApp();
  const pathname = usePathname();
  const router = useRouter();
  const [account, setAccount] = useState<PlatformAccount | null>(null);
  const [canPublishDrafts, setCanPublishDrafts] = useState(false);

  useEffect(() => {
    const nextAccount = storedPortalAccount();
    setAccount(nextAccount);
    if (!nextAccount) {
      setCanPublishDrafts(false);
      return;
    }
    portalApi.contexts()
      .then((contexts) => setCanPublishDrafts(contexts.some((item) => item.subjectType === "ENTERPRISE")))
      .catch(() => setCanPublishDrafts(false));
  }, [pathname]);

  async function logout() {
    try {
      await portalApi.logout();
    } catch {
      // Local sign-out still clears expired or already-revoked sessions.
    } finally {
      clearPortalAuth();
      setAccount(null);
      message.success("已退出数据资产市场");
      router.push("/");
    }
  }

  return (
    <Layout className="portal-shell">
      <header className="portal-header">
        <Link href="/" className="portal-brand" aria-label="TDS 数据资产市场用户端首页">
          <span className="portal-brand-mark">TDS</span>
          <span>
            <strong>数据资产市场用户端</strong>
            <small>Blue Data Marketplace</small>
          </span>
        </Link>
        <nav className="portal-nav" aria-label="用户端导航">
          {NAVIGATION.filter((item) => item.href !== "/workspace/drafts" || canPublishDrafts).map((item) => {
            const active = item.href === "/" ? pathname === "/" : pathname.startsWith(item.href);
            return (
              <Link key={item.href} href={item.href} className={active ? "active" : ""}>
                {item.icon}
                {item.label}
              </Link>
            );
          })}
        </nav>
        <Space className="portal-account" size={12}>
          {account ? (
            <>
              <Tag color="blue">{account.accountType}</Tag>
              <Badge dot>
                <Avatar className="portal-avatar">{account.displayName?.slice(0, 1) || "用"}</Avatar>
              </Badge>
              <Button onClick={logout}>退出</Button>
            </>
          ) : (
            <>
              <Link href="/login">
                <Button icon={<LoginOutlined />}>登录</Button>
              </Link>
              <Link href="/register">
                <Button type="primary" icon={<UserAddOutlined />}>注册</Button>
              </Link>
            </>
          )}
          <Link href="/datasets">
            <Button type={account ? "primary" : "default"} icon={<RocketOutlined />}>
              进入市场
            </Button>
          </Link>
        </Space>
      </header>
      <Layout.Content className="portal-content">{children}</Layout.Content>
      <footer className="portal-footer">
        <span>TDS 数据资产市场</span>
        <span>公开发现 · 可信申请 · 安全交付 · 用户工作台</span>
        {cta}
      </footer>
    </Layout>
  );
}
