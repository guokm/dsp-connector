import type { ThemeConfig } from "antd";

export const enterpriseTheme: ThemeConfig = {
  token: {
    colorPrimary: "#1677FF",
    colorSuccess: "#52C41A",
    colorWarning: "#FAAD14",
    colorError: "#FF4D4F",
    colorBgLayout: "#F5F7FA",
    colorBgContainer: "#FFFFFF",
    colorBorder: "#E5E6EB",
    colorText: "#1D2129",
    colorTextSecondary: "#4E5969",
    colorTextTertiary: "#86909C",
    borderRadius: 12,
    fontSize: 14,
    boxShadowSecondary: "0 8px 24px rgba(29, 33, 41, 0.06)"
  },
  components: {
    Button: {
      borderRadius: 8,
      controlHeight: 40,
      fontWeight: 600
    },
    Input: {
      borderRadius: 8,
      controlHeight: 40
    },
    InputNumber: {
      borderRadius: 8,
      controlHeight: 40
    },
    Select: {
      borderRadius: 8,
      controlHeight: 40
    },
    Card: {
      borderRadiusLG: 12
    },
    Layout: {
      bodyBg: "#F5F7FA",
      siderBg: "#FFFFFF",
      headerBg: "#FFFFFF"
    },
    Menu: {
      itemBorderRadius: 8,
      itemSelectedBg: "#E8F3FF",
      itemSelectedColor: "#0958D9"
    },
    Tabs: {
      itemActiveColor: "#0958D9",
      itemSelectedColor: "#0958D9",
      inkBarColor: "#1677FF"
    }
  }
};
