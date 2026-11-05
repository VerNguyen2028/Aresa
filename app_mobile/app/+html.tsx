import { ScrollViewStyleReset } from "expo-router/html";
import type { PropsWithChildren } from "react";
import { colors } from "../src/theme";
export default function Html({ children }: PropsWithChildren) {
  return (
    <html lang="vi">
      <head>
        <meta charSet="utf-8" />
        <meta
          name="viewport"
          content="width=device-width, initial-scale=1, viewport-fit=cover"
        />
        <meta name="theme-color" content={colors.primary} />
        <title>Aresa Mobile</title>
        <ScrollViewStyleReset />
        <style
          dangerouslySetInnerHTML={{
            __html: `body{background:${colors.background}}button,input,textarea{-webkit-tap-highlight-color:transparent}button:focus-visible,a:focus-visible{outline:2px solid ${colors.primary};outline-offset:3px}::-webkit-scrollbar{width:0;height:0}`,
          }}
        />
      </head>
      <body>{children}</body>
    </html>
  );
}
