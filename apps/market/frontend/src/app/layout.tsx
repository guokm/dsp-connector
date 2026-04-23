import type { Metadata } from "next";
import { PropsWithChildren } from "react";
import { MarketProviders } from "@/app/providers";
import "./globals.css";

export const metadata: Metadata = {
  title: "TDS 数据市场平台",
  description: "多企业 Connector 资产市场、统一账号、可信身份和跨 Connector 交易工作台"
};

export default function RootLayout({ children }: PropsWithChildren) {
  return (
    <html lang="zh-CN">
      <body>
        <MarketProviders>{children}</MarketProviders>
      </body>
    </html>
  );
}
