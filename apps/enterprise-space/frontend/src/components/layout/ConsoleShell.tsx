"use client";

import { BellOutlined, LogoutOutlined } from "@ant-design/icons";
import { App, Avatar, Badge, Button, Drawer, Input, Layout, List, Menu, Space, Tag, Typography } from "antd";
import type { ItemType } from "antd/es/menu/interface";
import Link from "next/link";
import { PropsWithChildren, useEffect, useMemo, useState } from "react";
import { useRouter } from "next/navigation";
import { getMeMenus, logout } from "@/lib/api/auth";
import { getNotificationList, markNotificationRead } from "@/lib/api/audit";
import { getNavigationIcon, NAVIGATION_TITLE_MAP } from "@/lib/navigation";
import { clearSession } from "@/lib/session";
import { MeProfile, MenuItem, NotificationRecord } from "@/lib/types";

type ConsoleShellProps = PropsWithChildren<{
  selectedKey: string;
  title: string;
  subtitle: string;
  profile: MeProfile | null;
}>;

const DEFAULT_ROUTE_ORDER = [
  "/home",
  "/catalog",
  "/applications",
  "/publish",
  "/approvals",
  "/tenant",
  "/partners",
  "/identity",
  "/wallet",
  "/subscriptions",
  "/governance",
  "/audit"
];

const SHELL_CACHE_TTL_MS = 5 * 60 * 1000;
const MENU_CACHE_KEY = "enterprise-space-shell-menus";
const NOTIFICATION_CACHE_KEY = "enterprise-space-shell-notifications";

type ShellCachePayload<T> = {
  userId: string;
  expiresAt: number;
  data: T;
};

type WindowWithIdleCallback = Window & {
  requestIdleCallback?: (callback: IdleRequestCallback, options?: IdleRequestOptions) => number;
  cancelIdleCallback?: (handle: number) => void;
};

function readShellCache<T>(key: string, userId: string) {
  if (typeof window === "undefined") {
    return null;
  }
  const raw = window.sessionStorage.getItem(key);
  if (!raw) {
    return null;
  }
  try {
    const payload = JSON.parse(raw) as ShellCachePayload<T>;
    if (payload.userId !== userId || payload.expiresAt <= Date.now()) {
      window.sessionStorage.removeItem(key);
      return null;
    }
    return payload.data;
  } catch {
    window.sessionStorage.removeItem(key);
    return null;
  }
}

function writeShellCache<T>(key: string, userId: string, data: T) {
  if (typeof window === "undefined") {
    return;
  }
  const payload: ShellCachePayload<T> = {
    userId,
    expiresAt: Date.now() + SHELL_CACHE_TTL_MS,
    data
  };
  window.sessionStorage.setItem(key, JSON.stringify(payload));
}

/**
 * 控制台统一壳层。
 */
export function ConsoleShell({ selectedKey, title, subtitle, profile, children }: ConsoleShellProps) {
  const { message } = App.useApp();
  const router = useRouter();
  const [menuItems, setMenuItems] = useState<MenuItem[]>([]);
  const [notifications, setNotifications] = useState<NotificationRecord[]>([]);
  const [notificationOpen, setNotificationOpen] = useState(false);

  useEffect(() => {
    if (!profile) {
      return;
    }
    const cachedMenus = readShellCache<MenuItem[]>(MENU_CACHE_KEY, profile.userId);
    if (cachedMenus) {
      setMenuItems(cachedMenus);
    } else {
      void loadMenus(profile.userId);
    }

    const cachedNotifications = readShellCache<NotificationRecord[]>(NOTIFICATION_CACHE_KEY, profile.userId);
    if (cachedNotifications) {
      setNotifications(cachedNotifications);
    } else {
      void loadNotifications(profile.userId);
    }
  }, [profile?.userId]);

  const navigationRecords = useMemo(
    () =>
      menuItems.length > 0
        ? menuItems
        : DEFAULT_ROUTE_ORDER.map((routePath, index) => ({
            permissionCode: routePath,
            permissionName: NAVIGATION_TITLE_MAP[routePath] || routePath,
            routePath,
            parentCode: null,
            sortOrder: index + 1
          })),
    [menuItems]
  );

  const routePaths = useMemo(() => navigationRecords.map((item) => item.routePath), [navigationRecords]);

  useEffect(() => {
    if (!profile?.userId || routePaths.length === 0) {
      return;
    }

    const prefetchRoutes = () => {
      routePaths
        .filter((routePath) => routePath && routePath !== selectedKey)
        .forEach((routePath) => {
          router.prefetch(routePath);
        });
    };

    const idleWindow = window as WindowWithIdleCallback;
    if (idleWindow.requestIdleCallback) {
      const idleHandle = idleWindow.requestIdleCallback(prefetchRoutes, { timeout: 1500 });
      return () => idleWindow.cancelIdleCallback?.(idleHandle);
    }

    const timeoutHandle = window.setTimeout(prefetchRoutes, 600);
    return () => window.clearTimeout(timeoutHandle);
  }, [profile?.userId, routePaths, router, selectedKey]);

  const mergedMenuItems = useMemo(() => {
    return navigationRecords.map(
      (item): ItemType => ({
        key: item.routePath,
        icon: getNavigationIcon(item.routePath),
        label: (
          <Link href={item.routePath} prefetch>
            {item.permissionName}
          </Link>
        )
      })
    );
  }, [navigationRecords]);

  const unreadCount = notifications.filter((item) => !item.readFlag).length;

  async function loadMenus(userId: string) {
    try {
      const records = await getMeMenus();
      writeShellCache(MENU_CACHE_KEY, userId, records);
      setMenuItems(records);
    } catch (error) {
      message.warning(error instanceof Error ? error.message : "菜单加载失败，已使用默认导航");
    }
  }

  async function loadNotifications(userId: string) {
    try {
      const page = await getNotificationList();
      writeShellCache(NOTIFICATION_CACHE_KEY, userId, page.records);
      setNotifications(page.records);
    } catch (error) {
      message.warning(error instanceof Error ? error.message : "通知加载失败");
    }
  }

  async function handleLogout() {
    try {
      await logout();
    } catch {
      // 登出接口失败时仍然清理本地会话，避免用户被卡住。
    } finally {
      clearSession();
      router.replace("/login");
    }
  }

  async function handleMarkRead(notificationId: string) {
    try {
      await markNotificationRead(notificationId);
      setNotifications((current) => {
        const next = current.map((item) => (item.notificationId === notificationId ? { ...item, readFlag: true } : item));
        if (profile?.userId) {
          writeShellCache(NOTIFICATION_CACHE_KEY, profile.userId, next);
        }
        return next;
      });
      message.success("通知已标记为已读");
    } catch (error) {
      message.error(error instanceof Error ? error.message : "通知处理失败");
    }
  }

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
          selectedKeys={[selectedKey]}
          items={mergedMenuItems}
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
            <h1 className="page-title">{title}</h1>
            <div className="section-caption">{subtitle}</div>
          </div>

          <Space size={16}>
            <Input.Search placeholder="搜索资产、申请单、机构" style={{ width: 280 }} />
            <Badge count={unreadCount}>
              <Button icon={<BellOutlined />} onClick={() => setNotificationOpen(true)} />
            </Badge>
            <Space size={10}>
              <Avatar style={{ background: "#E8F3FF", color: "#0958D9" }}>
                {profile?.displayName?.slice(0, 1) || "访"}
              </Avatar>
              <div>
                <div style={{ fontWeight: 600, color: "#1D2129" }}>{profile?.displayName || "未登录"}</div>
                <div className="section-caption">
                  {profile ? `${profile.tenantId} / ${profile.orgId}` : "请先登录"}
                </div>
              </div>
            </Space>
            <Button icon={<LogoutOutlined />} onClick={() => void handleLogout()}>
              退出
            </Button>
          </Space>
        </Layout.Header>

        <Layout.Content style={{ padding: 24 }}>{children}</Layout.Content>
      </Layout>

      <Drawer
        title="消息中心"
        open={notificationOpen}
        width={420}
        onClose={() => setNotificationOpen(false)}
      >
        <List
          dataSource={notifications}
          locale={{ emptyText: "暂无消息通知" }}
          renderItem={(item) => (
            <List.Item
              actions={[
                item.readFlag ? (
                  <Tag key="read" color="green">
                    已读
                  </Tag>
                ) : (
                  <Button key="mark-read" type="link" onClick={() => void handleMarkRead(item.notificationId)}>
                    标记已读
                  </Button>
                )
              ]}
            >
              <List.Item.Meta
                title={
                  <Space size={8}>
                    <Typography.Text strong>{item.title}</Typography.Text>
                    {!item.readFlag && <Tag color="blue">未读</Tag>}
                  </Space>
                }
                description={
                  <Space direction="vertical" size={4}>
                    <Typography.Text style={{ color: "#4E5969" }}>{item.content}</Typography.Text>
                    <Typography.Text type="secondary" style={{ fontSize: 12 }}>
                      {item.createdAt}
                    </Typography.Text>
                  </Space>
                }
              />
            </List.Item>
          )}
        />
      </Drawer>
    </Layout>
  );
}
