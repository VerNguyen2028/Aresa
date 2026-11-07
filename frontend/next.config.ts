import type { NextConfig } from "next";
const nextConfig: NextConfig = {
  poweredByHeader: false,
  devIndicators: false,
  distDir: process.env.ARESA_API_TESTS === "1" ? ".next-api" : ".next-web",
};
export default nextConfig;
