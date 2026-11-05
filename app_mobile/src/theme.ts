import { Platform } from "react-native";

export const colors = {
  primary: "#0b6bcb",
  primaryDark: "#084f9e",
  soft: "#eef6ff",
  tint: "#dcecff",
  primaryBorder: "#a9cbee",
  cover: "#c5ddf5",
  ink: "#151515",
  muted: "#3d3d3d",
  background: "#f5f9ff",
  surface: "#ffffff",
  border: "#d7e6f5",
  danger: "#b3132b",
  dangerSoft: "#fff1f0",
  dangerBorder: "#f2bdc5",
  success: "#18805b",
  warning: "#b7791f",
};

export const fontFamily = Platform.select({
  ios: "System",
  android: "sans-serif",
  default: '-apple-system, BlinkMacSystemFont, "Segoe UI", sans-serif',
});
