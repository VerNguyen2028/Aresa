import React, { createContext, useContext, useEffect, useState } from "react";
import {
  Image,
  KeyboardAvoidingView,
  Platform,
  Pressable,
  ScrollView,
  StyleSheet,
  Text,
  TextInput,
  View,
  type ImageSourcePropType,
  type StyleProp,
  type TextInputProps,
  type ViewStyle,
} from "react-native";
import { SafeAreaView } from "react-native-safe-area-context";
import { router, useSegments } from "expo-router";
import { Ionicons } from "@expo/vector-icons";
import { colors, fontFamily } from "../theme";
import type { Person } from "../types";

const HeaderInset = createContext(0);

export function Icon({
  name,
  size = 22,
  color = colors.ink,
}: {
  name: string;
  size?: number;
  color?: string;
}) {
  const valid = name in Ionicons.glyphMap ? name : "ellipse-outline";
  return (
    <Ionicons
      name={valid as React.ComponentProps<typeof Ionicons>["name"]}
      size={size}
      color={color}
      accessible={false}
      accessibilityElementsHidden
      importantForAccessibility="no-hide-descendants"
    />
  );
}

export function Screen({
  children,
  scroll = true,
  contentStyle,
}: {
  children: React.ReactNode;
  scroll?: boolean;
  contentStyle?: StyleProp<ViewStyle>;
}) {
  const segments = useSegments() as string[];
  const tabs = segments.includes("(tabs)");
  const flatStyle = StyleSheet.flatten(contentStyle);
  const padding = flatStyle?.paddingHorizontal ?? flatStyle?.padding ?? 0;
  const inset = typeof padding === "number" ? padding : 0;
  return (
    <SafeAreaView
      style={s.screen}
      edges={
        tabs ? ["top", "left", "right"] : ["top", "left", "right", "bottom"]
      }
    >
      <HeaderInset.Provider value={inset}>
        {scroll ? (
          <KeyboardAvoidingView
            style={s.fixedContent}
            behavior={Platform.OS === "ios" ? "padding" : undefined}
          >
            <ScrollView
              showsVerticalScrollIndicator={false}
              contentContainerStyle={[s.scrollContent, contentStyle]}
              keyboardShouldPersistTaps="handled"
              keyboardDismissMode="on-drag"
            >
              {children}
            </ScrollView>
          </KeyboardAvoidingView>
        ) : (
          <View style={[s.fixedContent, contentStyle]}>{children}</View>
        )}
      </HeaderInset.Provider>
    </SafeAreaView>
  );
}

export function Brand() {
  return (
    <View style={s.brand} accessibilityRole="header" accessibilityLabel="Aresa">
      <View style={s.brandMark}>
        <Text style={s.brandLetter}>
          a<Text style={s.brandDot}>.</Text>
        </Text>
      </View>
      <Text style={s.brandName}>
        aresa<Text style={{ color: colors.primary }}>.</Text>
      </Text>
    </View>
  );
}

export function Header({
  title,
  subtitle,
  back = false,
  brand = false,
  right,
}: {
  title?: string;
  subtitle?: string;
  back?: boolean;
  brand?: boolean;
  right?: React.ReactNode;
}) {
  const inset = useContext(HeaderInset);
  return (
    <View style={[s.header, { marginHorizontal: -inset }]}>
      {back && (
        <IconButton
          name="arrow-back"
          label="Quay lại"
          onPress={() =>
            router.canGoBack() ? router.back() : router.replace("/(tabs)")
          }
        />
      )}
      <View style={s.headerText}>
        {brand ? (
          <Brand />
        ) : title ? (
          <Text accessibilityRole="header" style={s.headerTitle}>
            {title}
          </Text>
        ) : null}
        {subtitle && <Text style={s.headerSubtitle}>{subtitle}</Text>}
      </View>
      {right}
    </View>
  );
}

export function Card({
  children,
  style,
  onPress,
}: {
  children: React.ReactNode;
  style?: StyleProp<ViewStyle>;
  onPress?: () => void;
}) {
  return onPress ? (
    <Pressable
      onPress={onPress}
      accessible={false}
      focusable={false}
      style={({ pressed }) => [s.card, style, pressed && { opacity: 0.88 }]}
    >
      {children}
    </Pressable>
  ) : (
    <View style={[s.card, style]}>{children}</View>
  );
}

export function Button({
  label,
  onPress,
  variant = "primary",
  icon,
  disabled = false,
  style,
}: {
  label: string;
  onPress: () => void;
  variant?: "primary" | "secondary" | "outline" | "ghost";
  icon?: string;
  disabled?: boolean;
  style?: StyleProp<ViewStyle>;
}) {
  const color = variant === "primary" ? "#fff" : colors.primaryDark;
  return (
    <Pressable
      accessibilityRole="button"
      accessibilityLabel={label}
      accessibilityState={{ disabled }}
      disabled={disabled}
      onPress={(e) => {
        e.stopPropagation();
        onPress();
      }}
      style={({ pressed }) => [
        s.button,
        variant === "primary"
          ? s.primary
          : variant === "secondary"
            ? s.secondary
            : variant === "outline"
              ? s.outline
              : s.ghost,
        style,
        pressed && { opacity: 0.78 },
        disabled && { backgroundColor: colors.border },
      ]}
    >
      {icon && (
        <Icon name={icon} size={19} color={disabled ? colors.muted : color} />
      )}
      <Text style={[s.buttonLabel, { color: disabled ? colors.muted : color }]}>
        {label}
      </Text>
    </Pressable>
  );
}

export function IconButton({
  name,
  onPress,
  label,
  badge,
  active = false,
  style,
}: {
  name: string;
  onPress: () => void;
  label?: string;
  badge?: number;
  active?: boolean;
  style?: StyleProp<ViewStyle>;
}) {
  return (
    <Pressable
      accessibilityRole="button"
      accessibilityLabel={label ?? name}
      onPress={(e) => {
        e.stopPropagation();
        onPress();
      }}
      style={({ pressed }) => [
        s.iconButton,
        active && { backgroundColor: colors.soft },
        style,
        pressed && { opacity: 0.65 },
      ]}
    >
      <Icon
        name={name}
        color={active ? colors.primary : colors.ink}
        size={23}
      />
      {!!badge && badge > 0 && (
        <View style={s.iconBadge}>
          <Text style={s.iconBadgeText}>{badge > 9 ? "9+" : badge}</Text>
        </View>
      )}
    </Pressable>
  );
}

export function Chip({
  label,
  selected = false,
  onPress,
  small = false,
}: {
  label: string;
  selected?: boolean;
  onPress?: () => void;
  small?: boolean;
}) {
  const content = (
    <Text
      style={[
        s.chipText,
        small && { fontSize: 12 },
        selected && { color: colors.primary },
      ]}
    >
      {label}
    </Text>
  );
  const style = [
    s.chip,
    selected && s.chipSelected,
    small && { paddingHorizontal: 9, paddingVertical: 5 },
  ];
  return onPress ? (
    <Pressable
      accessibilityRole="button"
      accessibilityLabel={label}
      accessibilityState={{ selected }}
      onPress={onPress}
      style={({ pressed }) => [
        style,
        { minHeight: 44, justifyContent: "center" },
        pressed && { opacity: 0.7 },
      ]}
    >
      {content}
    </Pressable>
  ) : (
    <View style={style}>{content}</View>
  );
}

export function Avatar({
  person,
  name,
  source,
  size = 44,
}: {
  person?: Person;
  name?: string;
  source?: ImageSourcePropType;
  size?: number;
}) {
  const [failed, setFailed] = useState(false);
  const uri = person?.avatar ?? source;
  useEffect(() => setFailed(false), [uri]);
  const initials = (person?.name ?? name ?? "Aresa")
    .trim()
    .split(/\s+/)
    .slice(-2)
    .map((part) => part.charAt(0))
    .join("");
  return uri && !failed ? (
    <Image
      accessibilityLabel={`Ảnh đại diện ${person?.name ?? name ?? ""}`}
      source={uri}
      style={{
        width: size,
        height: size,
        borderRadius: size / 2,
        backgroundColor: colors.soft,
      }}
      onError={() => setFailed(true)}
    />
  ) : (
    <View
      style={{
        width: size,
        height: size,
        borderRadius: size / 2,
        backgroundColor: colors.soft,
        alignItems: "center",
        justifyContent: "center",
      }}
    >
      <Text
        style={{
          color: colors.primaryDark,
          fontWeight: "700",
          fontSize: size * 0.32,
        }}
      >
        {initials}
      </Text>
    </View>
  );
}

export function CompanyLogo({
  name,
  size = 44,
}: {
  name: string;
  size?: number;
}) {
  if (name === "MB Bank")
    return (
      <View style={[s.logo, { width: size, height: size }]}>
        <Image
          source={require("../../assets/brand/mb-bank.png")}
          style={{ width: size - 8, height: size - 8, resizeMode: "contain" }}
          accessibilityLabel={`Logo ${name}`}
        />
      </View>
    );
  const bg = name.includes("Lumi")
    ? "#0759cf"
    : name.includes("Mono")
      ? "#202024"
      : name.includes("Nova")
        ? "#6b36d8"
        : colors.primary;
  return (
    <View
      style={[s.logo, { width: size, height: size, backgroundColor: bg }]}
      accessibilityLabel={`Logo ${name}`}
    >
      <Text
        style={{
          color: name.includes("Mono") ? "#f8d6b1" : "#fff",
          fontSize: size * 0.58,
          fontWeight: "800",
          lineHeight: size * 0.75,
        }}
      >
        {name.charAt(0).toUpperCase()}
      </Text>
      {name.includes("Lumi") && (
        <View
          style={{
            position: "absolute",
            width: size * 0.15,
            height: size * 0.15,
            backgroundColor: "#65dcd5",
            borderRadius: 6,
            right: size * 0.16,
            top: size * 0.15,
          }}
        />
      )}
    </View>
  );
}

export function Input({
  label,
  icon,
  style,
  ...props
}: TextInputProps & { label?: string; icon?: string }) {
  const [focus, setFocus] = useState(false);
  return (
    <View style={s.inputGroup}>
      {label && <Text style={s.inputLabel}>{label}</Text>}
      <View
        style={[
          s.inputWrap,
          focus && { borderColor: colors.primary },
          props.multiline && { alignItems: "flex-start" },
        ]}
      >
        {icon && (
          <View style={{ paddingTop: props.multiline ? 3 : 0 }}>
            <Icon name={icon} size={20} color={colors.muted} />
          </View>
        )}
        <TextInput
          {...props}
          accessibilityLabel={
            props.accessibilityLabel ?? label ?? props.placeholder
          }
          placeholderTextColor="#606c7a"
          style={[
            s.input,
            props.multiline && { minHeight: 98, textAlignVertical: "top" },
            style,
          ]}
          onFocus={(event) => {
            setFocus(true);
            props.onFocus?.(event);
          }}
          onBlur={(event) => {
            setFocus(false);
            props.onBlur?.(event);
          }}
        />
      </View>
    </View>
  );
}

export function SectionTitle({
  title,
  action,
  onAction,
}: {
  title: string;
  action?: string;
  onAction?: () => void;
}) {
  return (
    <View style={s.sectionTitle}>
      <Text
        accessibilityRole="header"
        {...(Platform.OS === "web" ? { "aria-level": 2 } : {})}
        style={s.sectionHeading}
      >
        {title}
      </Text>
      {action && (
        <Pressable
          onPress={onAction}
          accessibilityRole="button"
          style={{
            minHeight: 44,
            justifyContent: "center",
            paddingVertical: 10,
            paddingLeft: 12,
          }}
        >
          <Text style={s.sectionAction}>{action}</Text>
        </Pressable>
      )}
    </View>
  );
}

export function EmptyState({
  icon = "search-outline",
  title,
  description,
  action,
  onAction,
}: {
  icon?: string;
  title: string;
  description?: string;
  action?: string;
  onAction?: () => void;
}) {
  return (
    <View style={s.empty}>
      <View style={s.emptyIcon}>
        <Icon name={icon} size={30} color={colors.primary} />
      </View>
      <Text style={s.emptyTitle}>{title}</Text>
      {description && <Text style={s.emptyDescription}>{description}</Text>}
      {action && onAction && (
        <Button label={action} onPress={onAction} variant="secondary" />
      )}
    </View>
  );
}

const s = StyleSheet.create({
  screen: { flex: 1, backgroundColor: colors.background },
  scrollContent: { paddingBottom: 24, flexGrow: 1 },
  fixedContent: { flex: 1 },
  header: {
    flexDirection: "row",
    alignItems: "center",
    paddingHorizontal: 20,
    paddingVertical: 12,
    minHeight: 64,
    gap: 10,
    backgroundColor: colors.surface,
  },
  headerText: { flex: 1, minWidth: 0 },
  headerTitle: {
    fontSize: 24,
    lineHeight: 32,
    fontWeight: "700",
    color: colors.ink,
    fontFamily,
    letterSpacing: -0.8,
  },
  headerSubtitle: {
    fontSize: 13,
    lineHeight: 19,
    color: colors.muted,
    marginTop: 3,
  },
  brand: { flexDirection: "row", gap: 8, alignItems: "center" },
  brandMark: {
    width: 33,
    height: 35,
    borderRadius: 9,
    backgroundColor: colors.primary,
    justifyContent: "center",
    alignItems: "center",
  },
  brandLetter: {
    fontSize: 31,
    lineHeight: 35,
    color: "#fff",
    fontWeight: "800",
    letterSpacing: -3,
    paddingRight: 3,
    marginTop: -3,
  },
  brandDot: { color: colors.tint, fontSize: 25 },
  brandName: {
    color: colors.ink,
    fontSize: 29,
    fontWeight: "800",
    letterSpacing: -1.6,
  },
  card: {
    backgroundColor: colors.surface,
    borderRadius: 16,
    borderWidth: 1,
    borderColor: colors.border,
    padding: 18,
  },
  button: {
    minHeight: 46,
    flexDirection: "row",
    alignItems: "center",
    justifyContent: "center",
    paddingHorizontal: 17,
    paddingVertical: 12,
    borderRadius: 10,
    gap: 7,
  },
  primary: { backgroundColor: colors.primary },
  secondary: { backgroundColor: colors.soft },
  outline: {
    borderWidth: 1,
    borderColor: colors.primaryBorder,
    backgroundColor: colors.surface,
  },
  ghost: { backgroundColor: "transparent" },
  buttonLabel: {
    fontSize: 15,
    lineHeight: 21,
    fontWeight: "600",
    fontFamily,
    flexShrink: 1,
    textAlign: "center",
  },
  iconButton: {
    minHeight: 44,
    minWidth: 44,
    borderRadius: 12,
    alignItems: "center",
    justifyContent: "center",
    position: "relative",
  },
  iconBadge: {
    position: "absolute",
    right: 3,
    top: 3,
    backgroundColor: colors.primary,
    minWidth: 16,
    height: 16,
    borderRadius: 8,
    alignItems: "center",
    justifyContent: "center",
    borderWidth: 2,
    borderColor: "#fff",
  },
  iconBadgeText: { color: "#fff", fontWeight: "700", fontSize: 9 },
  chip: {
    alignSelf: "flex-start",
    paddingHorizontal: 14,
    paddingVertical: 9,
    borderRadius: 9,
    backgroundColor: colors.surface,
    borderWidth: 1,
    borderColor: colors.border,
  },
  chipSelected: {
    borderColor: colors.primaryBorder,
    backgroundColor: colors.soft,
  },
  chipText: {
    color: colors.muted,
    fontSize: 14,
    fontWeight: "500",
    lineHeight: 18,
  },
  logo: {
    alignItems: "center",
    justifyContent: "center",
    borderRadius: 11,
    backgroundColor: "#fff",
    borderWidth: 1,
    borderColor: "#edf0f4",
    overflow: "hidden",
  },
  inputGroup: { gap: 8 },
  inputLabel: { fontSize: 14, color: colors.ink, fontWeight: "600" },
  inputWrap: {
    minHeight: 48,
    paddingHorizontal: 14,
    paddingVertical: 12,
    borderRadius: 11,
    borderWidth: 1,
    borderColor: colors.border,
    backgroundColor: "#fff",
    flexDirection: "row",
    alignItems: "center",
    gap: 9,
  },
  input: {
    color: colors.ink,
    fontFamily,
    fontSize: 15,
    lineHeight: 22,
    padding: 0,
    flex: 1,
    minWidth: 0,
  },
  sectionTitle: {
    flexDirection: "row",
    justifyContent: "space-between",
    alignItems: "center",
    gap: 8,
  },
  sectionHeading: {
    color: colors.ink,
    fontSize: 20,
    lineHeight: 27,
    letterSpacing: -0.5,
    fontWeight: "700",
    flex: 1,
  },
  sectionAction: { color: colors.primary, fontSize: 13, fontWeight: "600" },
  empty: {
    alignItems: "center",
    justifyContent: "center",
    gap: 12,
    paddingHorizontal: 26,
    paddingVertical: 34,
  },
  emptyIcon: {
    backgroundColor: colors.soft,
    width: 64,
    height: 64,
    alignItems: "center",
    justifyContent: "center",
    borderRadius: 20,
    marginBottom: 3,
  },
  emptyTitle: {
    color: colors.ink,
    fontSize: 18,
    fontWeight: "600",
    textAlign: "center",
  },
  emptyDescription: {
    color: colors.muted,
    fontSize: 14,
    lineHeight: 22,
    textAlign: "center",
    marginBottom: 5,
  },
});
