import type { NextConfig } from "next";
import path from "path";

const basePath = process.env.NEXT_BASE_PATH || "";

const nextConfig: NextConfig = {
  basePath,
  output: "standalone",
  outputFileTracingRoot: path.resolve(__dirname),
  reactStrictMode: true
};

export default nextConfig;
