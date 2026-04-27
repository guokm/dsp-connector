import path from "node:path";
import type { NextConfig } from "next";

const basePath = process.env.NEXT_BASE_PATH || "";

const nextConfig: NextConfig = {
  basePath,
  reactStrictMode: true,
  outputFileTracingRoot: path.join(__dirname, "..", "..")
};

export default nextConfig;
