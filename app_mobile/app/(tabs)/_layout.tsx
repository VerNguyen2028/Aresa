import { Tabs } from "expo-router";
import { useEffect, useRef } from "react";
import { AccessibilityInfo, Animated, Platform } from "react-native";
import { useSafeAreaInsets } from "react-native-safe-area-context";
import { Icon } from "../../src/components/ui";
import { useDemo } from "../../src/state/DemoProvider";
import { colors } from "../../src/theme";

function TabIcon({ name, focused }: { name: string; focused: boolean }) {
  const scale = useRef(new Animated.Value(1)).current;
  useEffect(() => {
    let active = true;
    AccessibilityInfo.isReduceMotionEnabled().then((reduced) => {
      if (!active) return;
      if (reduced) scale.setValue(1);
      else
        Animated.spring(scale, {
          toValue: focused ? 1 : 0.92,
          friction: 5,
          useNativeDriver: Platform.OS !== "web",
        }).start();
    });
    return () => {
      active = false;
      scale.stopAnimation();
    };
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
        backgroundColor: "transparent",
      }}
    >
      <Icon
        name={name}
        color={focused ? colors.primary : colors.muted}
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
        tabBarInactiveTintColor: colors.muted,
        tabBarStyle: {
          height: 72 + inset.bottom,
          paddingTop: 6,
          paddingBottom: Math.max(8, inset.bottom),
          borderTopColor: colors.border,
          backgroundColor: "#fff",
          elevation: 0,
        },
        tabBarLabelStyle: {
          fontSize: 12,
          lineHeight: 16,
          fontWeight: "600",
          marginTop: 2,
          flexShrink: 0,
          maxWidth: "120%",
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
