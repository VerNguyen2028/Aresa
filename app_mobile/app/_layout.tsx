import { Stack } from "expo-router";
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
  const { isSignedIn } = useDemo();
  return (
    <>
      <StatusBar style="dark" />
      <View
        style={{
          flex: 1,
          width: "100%",
          maxWidth: 620,
          alignSelf: "center",
          backgroundColor: colors.background,
        }}
      >
        <Stack
          initialRouteName="auth"
          screenOptions={{
            headerShown: false,
            contentStyle: { backgroundColor: colors.background },
            animation: "slide_from_right",
          }}
        >
          <Stack.Screen name="auth" />
          <Stack.Protected guard={isSignedIn}>
            <Stack.Screen name="(tabs)" />
            <Stack.Screen
              name="compose"
              options={{ presentation: "modal", animation: "slide_from_bottom" }}
            />
            <Stack.Screen name="applications" />
            <Stack.Screen name="notifications" />
            <Stack.Screen name="people/[id]" />
            <Stack.Screen name="jobs/[id]" />
            <Stack.Screen name="conversation/[id]" />
          </Stack.Protected>
        </Stack>
      </View>
    </>
  );
}
