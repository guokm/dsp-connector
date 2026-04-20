"use client";

import { App, Card, Spin, Typography } from "antd";
import { useRouter, useSearchParams } from "next/navigation";
import { useEffect } from "react";
import { completeIdentitySourceCallback, completeIdentitySourceMockCallback } from "@/lib/api/auth";
import { saveSession } from "@/lib/session";

/**
 * 外部身份源回调页。
 */
export function LoginCallbackPage() {
  const { message } = App.useApp();
  const router = useRouter();
  const searchParams = useSearchParams();

  useEffect(() => {
    const state = searchParams.get("state");
    const code = searchParams.get("code") || undefined;
    const idpError = searchParams.get("error") || undefined;
    const errorDescription = searchParams.get("error_description") || searchParams.get("errorDescription") || undefined;
    const ticketNo = searchParams.get("ticketNo");
    const externalUserCode = searchParams.get("externalUserCode") || undefined;
    const displayName = searchParams.get("displayName") || undefined;
    if (!state && !ticketNo) {
      message.error("缺少登录票据，无法完成身份源登录");
      router.replace("/login");
      return;
    }

    void (async () => {
      try {
        // 真实 IdP 回调使用 state/code；本地演示链路继续兼容 ticketNo 参数。
        const session = state
          ? await completeIdentitySourceCallback({
              state,
              code,
              error: idpError,
              errorDescription
            })
          : await completeIdentitySourceMockCallback({
              ticketNo: ticketNo as string,
              externalUserCode,
              displayName
            });
        saveSession(session);
        message.success(`身份源登录成功，欢迎回来，${session.displayName}`);
        router.replace(session.redirectPath || "/home");
      } catch (error) {
        message.error(error instanceof Error ? error.message : "身份源登录失败");
        router.replace("/login");
      }
    })();
  }, [message, router, searchParams]);

  return (
    <div
      style={{
        minHeight: "100vh",
        display: "flex",
        alignItems: "center",
        justifyContent: "center",
        background: "#F5F7FA",
        padding: 24
      }}
    >
      <Card
        bordered={false}
        style={{
          width: "100%",
          maxWidth: 420,
          borderRadius: 12,
          boxShadow: "0 12px 32px rgba(29, 33, 41, 0.08)",
          textAlign: "center"
        }}
      >
        <Spin size="large" />
        <Typography.Title level={4} style={{ marginTop: 24, marginBottom: 8 }}>
          正在完成统一身份登录
        </Typography.Title>
        <Typography.Text style={{ color: "#4E5969" }}>
          系统正在根据身份源票据换取应用会话，请稍候。
        </Typography.Text>
      </Card>
    </div>
  );
}
