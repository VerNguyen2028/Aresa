import { router, Stack, useSegments } from "expo-router";
import { useEffect } from "react";
import { StatusBar } from "expo-status-bar";
import { useFonts } from "expo-font";
import { Ionicons } from "@expo/vector-icons";
import { View } from "react-native";
import { DemoProvider, useDemo } from "../src/state/DemoProvider";
import { colors } from "../src/theme";

export default function RootLayout() {
  const [loaded, error] = useFonts(Ionicons.font);
  if (!loaded && !error)
    return <View style={{ flex: 1, backgroundColor: colors.background }} />;
  return (
    <DemoProvider>
      <AppNavigator />
    </DemoProvider>
  );
}

function AppNavigator() {
  const { role } = useDemo();
  const segments = useSegments() as string[];
  useEffect(() => {
    if (
      role === "company" &&
      segments.length > 0 &&
      !["company", "auth"].includes(segments[0] ?? "")
    )
      router.replace("/company");
  }, [role, segments]);
  return (
    <>
      <StatusBar style="dark" />
      <View
        style={{ flex: 1, width: "100%", maxWidth: 620, alignSelf: "center" }}
      >
        <Stack
          screenOptions={{
            headerShown: false,
            contentStyle: { backgroundColor: colors.background },
            animation: "slide_from_right",
          }}
        >
          <Stack.Screen name="(tabs)" />
          <Stack.Screen
            name="compose"
            options={{ presentation: "modal", animation: "slide_from_bottom" }}
          />
          <Stack.Screen
            name="auth"
            options={{ presentation: "modal", animation: "slide_from_bottom" }}
          />
        </Stack>
      </View>
    </>
  );
}
