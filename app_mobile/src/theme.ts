import { Platform } from "react-native";

export const colors = {
  primary: "#e11d36",
  primaryDark: "#b9142a",
  soft: "#fff0f2",
  ink: "#191a20",
  muted: "#6b7280",
  background: "#f5f6f8",
  surface: "#ffffff",
  border: "#e9eaee",
  success: "#18805b",
  warning: "#b7791f",
};

export const fontFamily = Platform.select({
  ios: "System",
  android: "sans-serif",
  default: 'Inter, -apple-system, BlinkMacSystemFont, "Segoe UI", sans-serif',
});

export const shadow = {
  shadowColor: "#182033",
  shadowOffset: { width: 0, height: 3 },
  shadowOpacity: 0.04,
  shadowRadius: 14,
  elevation: 1,
};
