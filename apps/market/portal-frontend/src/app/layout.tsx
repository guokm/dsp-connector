import type { Metadata } from "next";
import { PropsWithChildren } from "react";
import { PortalProviders } from "@/app/providers";
import "./globals.css";

export const metadata: Metadata = {
  title: "TDS 数据资产市场用户端",
  description: "蓝色数据资产 marketplace 与个人/企业用户工作台"
};

export default function RootLayout({ children }: PropsWithChildren) {
  return (
    <html lang="zh-CN">
      <body>
        <PortalProviders>{children}</PortalProviders>
      </body>
    </html>
  );
}
