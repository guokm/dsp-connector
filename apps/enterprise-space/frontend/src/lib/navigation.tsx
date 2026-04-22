"use client";

import {
  AuditOutlined,
  CheckCircleOutlined,
  ClusterOutlined,
  DatabaseOutlined,
  FileSearchOutlined,
  FundProjectionScreenOutlined,
  IdcardOutlined,
  SafetyCertificateOutlined,
  SettingOutlined,
  TeamOutlined,
  WalletOutlined
} from "@ant-design/icons";
import type { ReactNode } from "react";

/**
 * 导航图标映射。
 */
const NAVIGATION_ICON_MAP: Record<string, ReactNode> = {
  "/home": <ClusterOutlined />,
  "/catalog": <DatabaseOutlined />,
  "/applications": <AuditOutlined />,
  "/publish": <FileSearchOutlined />,
  "/approvals": <CheckCircleOutlined />,
  "/tenant": <SettingOutlined />,
  "/partners": <TeamOutlined />,
  "/identity": <IdcardOutlined />,
  "/wallet": <WalletOutlined />,
  "/subscriptions": <SafetyCertificateOutlined />,
  "/governance": <FundProjectionScreenOutlined />,
  "/audit": <AuditOutlined />
};

/**
 * 导航标题兜底映射。
 */
export const NAVIGATION_TITLE_MAP: Record<string, string> = {
  "/home": "首页工作台",
  "/catalog": "数据目录",
  "/applications": "数据申请",
  "/publish": "资产发布",
  "/approvals": "待我审批",
  "/tenant": "租户组织",
  "/partners": "伙伴接入",
  "/identity": "我的可信身份",
  "/wallet": "我的钱包",
  "/subscriptions": "订阅管理",
  "/governance": "治理中心",
  "/audit": "审计中心"
};

/**
 * 读取路由图标。
 */
export function getNavigationIcon(routePath: string) {
  return NAVIGATION_ICON_MAP[routePath] || <DatabaseOutlined />;
}
