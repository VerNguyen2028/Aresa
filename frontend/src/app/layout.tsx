import type { Metadata } from "next";
import { Provider } from "@/components/provider";
import "./globals.css";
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
    <html lang="vi">
      <body>
        <Provider>{children}</Provider>
      </body>
    </html>
  );
}
