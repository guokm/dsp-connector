"use client";

import { AntdRegistry } from "@ant-design/nextjs-registry";
import { App, ConfigProvider } from "antd";
import zhCN from "antd/locale/zh_CN";
import { PropsWithChildren } from "react";

export function PortalProviders({ children }: PropsWithChildren) {
  return (
    <AntdRegistry>
      <ConfigProvider
        locale={zhCN}
        theme={{
          token: {
            colorPrimary: "#1d6bff",
            colorSuccess: "#11a36a",
            colorWarning: "#f59e0b",
            colorError: "#e11d48",
            borderRadius: 16,
            fontFamily: "Inter, Avenir Next, PingFang SC, Microsoft YaHei, sans-serif"
          },
          components: {
            Button: { borderRadius: 999 },
            Card: { borderRadiusLG: 20 },
            Tag: { borderRadiusSM: 999 }
          }
        }}
      >
        <App>{children}</App>
      </ConfigProvider>
    </AntdRegistry>
  );
}
