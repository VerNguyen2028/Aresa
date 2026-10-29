import { Tabs } from "expo-router";
import { useEffect, useRef } from "react";
import { Animated, Platform, View } from "react-native";
import { useSafeAreaInsets } from "react-native-safe-area-context";
import { Icon } from "../../src/components/ui";
import { useDemo } from "../../src/state/DemoProvider";
import { colors } from "../../src/theme";

function TabIcon({ name, focused }: { name: string; focused: boolean }) {
  const scale = useRef(new Animated.Value(1)).current;
  useEffect(() => {
    Animated.spring(scale, {
      toValue: focused ? 1 : 0.92,
      friction: 5,
      useNativeDriver: Platform.OS !== "web",
    }).start();
  }, [focused, scale]);
  return (
    <Animated.View
      style={{
        transform: [{ scale }],
        width: 46,
        height: 29,
        alignItems: "center",
        justifyContent: "center",
        borderRadius: 10,
        backgroundColor: focused ? colors.soft : "transparent",
      }}
    >
      <Icon
        name={name}
        color={focused ? colors.primary : "#969aa5"}
        size={23}
      />
    </Animated.View>
  );
}

export default function TabLayout() {
  const inset = useSafeAreaInsets();
  const { threads } = useDemo();
  const unread = threads.reduce((sum, thread) => sum + thread.unread, 0);
  return (
    <Tabs
      screenOptions={{
        headerShown: false,
        tabBarActiveTintColor: colors.primary,
        tabBarInactiveTintColor: "#747b89",
        tabBarStyle: {
          height: 76 + inset.bottom,
          paddingTop: 10,
          paddingBottom: Math.max(12, inset.bottom),
          borderTopColor: colors.border,
          backgroundColor: "#fff",
          elevation: 0,
        },
        tabBarLabelStyle: {
          fontSize: 11,
          lineHeight: 16,
          fontWeight: "600",
          marginTop: 2,
        },
        tabBarBadgeStyle: {
          backgroundColor: colors.primary,
          color: "#fff",
          fontSize: 9,
          minWidth: 15,
          height: 15,
          lineHeight: 15,
        },
      }}
    >
      <Tabs.Screen
        name="index"
        options={{
          title: "Bảng tin",
          tabBarIcon: ({ focused }) => (
            <TabIcon
              name={focused ? "home" : "home-outline"}
              focused={focused}
            />
          ),
        }}
      />
      <Tabs.Screen
        name="network"
        options={{
          title: "Mạng lưới",
          tabBarIcon: ({ focused }) => (
            <TabIcon
              name={focused ? "people" : "people-outline"}
              focused={focused}
            />
          ),
        }}
      />
      <Tabs.Screen
        name="jobs"
        options={{
          title: "Việc làm",
          tabBarIcon: ({ focused }) => (
            <TabIcon
              name={focused ? "briefcase" : "briefcase-outline"}
              focused={focused}
            />
          ),
        }}
      />
      <Tabs.Screen
        name="messages"
        options={{
          title: "Tin nhắn",
          tabBarBadge: unread || undefined,
          tabBarIcon: ({ focused }) => (
            <TabIcon
              name={
                focused ? "chatbubble-ellipses" : "chatbubble-ellipses-outline"
              }
              focused={focused}
            />
          ),
        }}
      />
      <Tabs.Screen
        name="profile"
        options={{
          title: "Cá nhân",
          tabBarIcon: ({ focused }) => (
            <TabIcon
              name={focused ? "person-circle" : "person-circle-outline"}
              focused={focused}
            />
          ),
        }}
      />
    </Tabs>
  );
}
