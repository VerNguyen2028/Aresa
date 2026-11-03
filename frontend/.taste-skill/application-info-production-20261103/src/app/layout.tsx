import type { Metadata } from "next";
import localFont from "next/font/local";
import { Provider } from "@/components/provider";
import "./globals.css";

const inter = localFont({
  src: "./fonts/InterVariable.woff2",
  variable: "--font-inter",
  weight: "100 900",
  style: "normal",
  display: "swap",
  fallback: ["Arial", "sans-serif"],
  adjustFontFallback: "Arial",
});
export const metadata: Metadata = {
  title: { default: "Aresa — Kết nối để tiến xa", template: "%s | Aresa" },
  description:
    "Mạng xã hội nghề nghiệp và tuyển dụng. Kết nối, chia sẻ và tìm cơ hội tiếp theo của bạn.",
  robots: { index: false, follow: false },
};
export default function RootLayout({
  children,
}: Readonly<{ children: React.ReactNode }>) {
  return (
    <html lang="vi" className={inter.variable}>
      <body>
        <Provider>{children}</Provider>
      </body>
    </html>
  );
}
