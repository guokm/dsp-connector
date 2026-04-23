import type { Metadata } from "next";
import { PropsWithChildren } from "react";
import { MarketProviders } from "@/app/providers";
import "./globals.css";

export const metadata: Metadata = {
  title: "TDS 数据市场后台管理",
  description: "面向平台运营人员的数据市场管理控制台"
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
