"use client";

import { AntdRegistry } from "@ant-design/nextjs-registry";
import { App, ConfigProvider } from "antd";
import zhCN from "antd/locale/zh_CN";
import { PropsWithChildren } from "react";

export function MarketProviders({ children }: PropsWithChildren) {
  return (
    <AntdRegistry>
      <ConfigProvider
        locale={zhCN}
        theme={{
          token: {
            colorPrimary: "#0f8f78",
            colorSuccess: "#27824c",
            colorWarning: "#c7821f",
            colorError: "#c44949",
            borderRadius: 8,
            fontFamily: "Avenir Next, PingFang SC, Microsoft YaHei, sans-serif"
          },
          components: {
            Card: {
              borderRadiusLG: 8
            },
            Button: {
              borderRadius: 8
            },
            Table: {
              headerBg: "#f4f7f4"
            }
          }
        }}
      >
        <App>{children}</App>
      </ConfigProvider>
    </AntdRegistry>
  );
}
