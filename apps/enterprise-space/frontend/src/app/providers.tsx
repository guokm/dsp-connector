"use client";

import { AntdRegistry } from "@ant-design/nextjs-registry";
import { App, ConfigProvider } from "antd";
import { ReactNode } from "react";
import { enterpriseTheme } from "@/lib/theme";

type ProvidersProps = {
  children: ReactNode;
};

export function Providers({ children }: ProvidersProps) {
  return (
    <AntdRegistry>
      <ConfigProvider theme={enterpriseTheme}>
        <App>{children}</App>
      </ConfigProvider>
    </AntdRegistry>
  );
}
