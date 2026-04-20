import { Suspense } from "react";
import { LoginCallbackPage } from "@/components/login/LoginCallbackPage";

export default function LoginCallbackRoute() {
  return (
    <Suspense fallback={null}>
      <LoginCallbackPage />
    </Suspense>
  );
}
