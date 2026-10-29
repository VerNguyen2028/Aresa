import React, { useRef, useState } from "react";
import {
  KeyboardAvoidingView,
  Modal,
  Platform,
  Pressable,
  ScrollView,
  StyleSheet,
  Text,
  TextInput,
  View,
} from "react-native";
import { router, useLocalSearchParams } from "expo-router";
import {
  Avatar,
  Button,
  Card,
  Chip,
  CompanyLogo,
  EmptyState,
  Header,
  Icon,
  IconButton,
  Input,
  Screen,
  SectionTitle,
} from "../components/ui";
import { colors } from "../theme";
import { useDemo } from "../state/DemoProvider";

type VerificationStatus = "unsubmitted" | "pending" | "approved" | "rejected";
const verificationLabels: Record<VerificationStatus, string> = {
  unsubmitted: "Chưa gửi xác minh",
  pending: "Đang chờ xét duyệt",
  approved: "Đã duyệt xác minh",
  rejected: "Cần bổ sung hồ sơ",
};

function StatusBadge({ status }: { status: VerificationStatus }) {
  const tone =
    status === "approved"
      ? colors.success
      : status === "pending"
        ? colors.warning
        : colors.primary;
  return (
    <View
      style={[
        s.statusBadge,
        {
          backgroundColor:
            status === "approved"
              ? "#eaf6ef"
              : status === "pending"
                ? "#fff6e5"
                : colors.soft,
        },
      ]}
    >
      <Icon
        name={
          status === "approved"
            ? "shield-checkmark-outline"
            : status === "pending"
              ? "time-outline"
              : "shield-outline"
        }
        color={tone}
        size={15}
      />
      <Text style={[s.statusText, { color: tone }]}>
        {verificationLabels[status]}
      </Text>
    </View>
  );
}

function Sheet({
  title,
  visible,
  onClose,
  children,
}: {
  title: string;
  visible: boolean;
  onClose: () => void;
  children: React.ReactNode;
}) {
  return (
    <Modal
      animationType="slide"
      transparent
      visible={visible}
      onRequestClose={onClose}
    >
      <KeyboardAvoidingView
        style={s.overlay}
        behavior={Platform.OS === "ios" ? "padding" : undefined}
      >
        <Pressable
          style={StyleSheet.absoluteFill}
          onPress={onClose}
          accessibilityRole="button"
          accessibilityLabel="Đóng cửa sổ"
        />
        <View style={s.sheet}>
          <View style={s.sheetHandle} />
          <View style={s.between}>
            <Text style={s.sectionHeading}>{title}</Text>
            <IconButton name="close" onPress={onClose} label="Đóng" />
          </View>
          <ScrollView
            keyboardShouldPersistTaps="handled"
            contentContainerStyle={s.sheetContent}
            showsVerticalScrollIndicator={false}
          >
            {children}
          </ScrollView>
        </View>
      </KeyboardAvoidingView>
    </Modal>
  );
}

function Stat({ value, label }: { value: string; label: string }) {
  return (
    <View style={s.stat}>
      <Text style={s.statValue}>{value}</Text>
      <Text style={s.statLabel}>{label}</Text>
    </View>
  );
}

function MenuRow({
  icon,
  title,
  subtitle,
  onPress,
  danger = false,
}: {
  icon: React.ComponentProps<typeof Icon>["name"];
  title: string;
  subtitle?: string;
  onPress: () => void;
  danger?: boolean;
}) {
  return (
    <Pressable
      style={({ pressed }) => [s.menuRow, pressed && s.pressed]}
      onPress={onPress}
      accessibilityRole="button"
    >
      <View style={[s.menuIcon, danger && { backgroundColor: colors.soft }]}>
        <Icon
          name={icon}
          color={danger ? colors.primary : colors.ink}
          size={21}
        />
      </View>
      <View style={s.grow}>
        <Text style={[s.menuTitle, danger && { color: colors.primary }]}>
          {title}
        </Text>
        {subtitle && <Text style={s.caption}>{subtitle}</Text>}
      </View>
      <Icon name="chevron-forward" size={18} color={colors.muted} />
    </Pressable>
  );
}

export function ProfileScreen() {
  const { profile, updateProfile, showToast } = useDemo();
  const [edit, setEdit] = useState(false);
  const [name, setName] = useState(profile.name);
  const [headline, setHeadline] = useState(profile.headline);
  const [about, setAbout] = useState(profile.about);
  const [resume, setResume] = useState(false);
  const openEditor = () => {
    setName(profile.name);
    setHeadline(profile.headline);
    setAbout(profile.about);
    setEdit(true);
  };
  return (
    <Screen contentStyle={s.page}>
      <Header
        title="Hồ sơ"
        right={
          <IconButton
            name="settings-outline"
            label="Tùy chọn tài khoản"
            onPress={() => router.push("/auth")}
          />
        }
      />
      <View style={s.profileHero}>
        <View style={s.profileCover}>
          <View style={s.coverCircleOne} />
          <View style={s.coverCircleTwo} />
          <Text style={s.coverWord}>Make your next move.</Text>
        </View>
        <View style={s.profileBody}>
          <View style={s.profileAvatarRow}>
            <View style={s.profileAvatar}>
              <Avatar person={profile} size={88} />
            </View>
            <View style={s.openWork}>
              <View style={s.onlineDot} />
              <Text style={s.openWorkText}>Sẵn sàng cơ hội mới</Text>
            </View>
          </View>
          <Text style={s.profileName}>{profile.name}</Text>
          <Text style={s.headline}>{profile.headline}</Text>
          <View style={s.inline}>
            <Icon name="location-outline" size={16} color={colors.muted} />
            <Text style={s.caption}>{profile.location}</Text>
          </View>
          <View style={s.profileStats}>
            <Stat value="156" label="Kết nối" />
            <View style={s.statDivider} />
            <Stat value="284" label="Người theo dõi" />
            <View style={s.statDivider} />
            <Stat value="32" label="Lượt xem" />
          </View>
          <Button
            label="Chỉnh sửa hồ sơ"
            icon="create-outline"
            onPress={openEditor}
          />
        </View>
      </View>
      <Card style={s.cardContent}>
        <View style={s.between}>
          <SectionTitle title="Giới thiệu" />
          <IconButton
            name="create-outline"
            label="Sửa giới thiệu"
            onPress={openEditor}
          />
        </View>
        <Text style={s.paragraph}>
          {profile.about ||
            "Chia sẻ đôi nét về kinh nghiệm, điều bạn quan tâm và cơ hội bạn đang tìm kiếm."}
        </Text>
      </Card>
      <Card style={s.cardContent}>
        <SectionTitle title="Kinh nghiệm" />
        <View style={s.experienceRow}>
          <CompanyLogo name={profile.company || "Lumi Technology"} size={44} />
          <View style={s.grow}>
            <Text style={s.bodyStrong}>Frontend Developer</Text>
            <Text style={s.body}>{profile.company || "Lumi Technology"}</Text>
            <Text style={s.caption}>2024 – Hiện tại · Toàn thời gian</Text>
            <Text style={[s.paragraph, { marginTop: 10 }]}>
              Xây dựng trải nghiệm web rõ ràng, dễ sử dụng cùng React và
              TypeScript.
            </Text>
          </View>
        </View>
      </Card>
      <Card style={s.cardContent}>
        <SectionTitle title="Kỹ năng" />
        <View style={s.wrap}>
          {profile.skills.map((skill) => (
            <Chip key={skill} label={skill} />
          ))}
        </View>
      </Card>
      <Card style={{ overflow: "hidden" }}>
        <MenuRow
          icon="document-text-outline"
          title="CV của tôi"
          subtitle="Hồ sơ ứng tuyển của bạn"
          onPress={() => setResume(true)}
        />
        <MenuRow
          icon="bookmark-outline"
          title="Việc làm đã lưu"
          subtitle="Tiếp tục tìm hiểu cơ hội yêu thích"
          onPress={() => router.push("/applications")}
        />
        <MenuRow
          icon="notifications-outline"
          title="Thông báo"
          onPress={() => router.push("/notifications")}
        />
        <MenuRow
          icon="business-outline"
          title="Dành cho doanh nghiệp"
          subtitle="Khám phá giao diện nhà tuyển dụng"
          onPress={() =>
            router.push({ pathname: "/auth", params: { role: "company" } })
          }
        />
      </Card>
      <Text style={s.footnote}>Aresa · Kết nối hôm nay, mở lối ngày mai.</Text>
      <Sheet
        title="Chỉnh sửa hồ sơ"
        visible={edit}
        onClose={() => setEdit(false)}
      >
        <Input
          label="Họ và tên"
          value={name}
          onChangeText={setName}
          autoCapitalize="words"
          maxLength={80}
        />
        <Input
          label="Chức danh / chuyên môn"
          value={headline}
          onChangeText={setHeadline}
          maxLength={160}
        />
        <Input
          label="Giới thiệu"
          value={about}
          onChangeText={setAbout}
          multiline
          numberOfLines={5}
          style={s.multiline}
          maxLength={1000}
        />
        <Button
          label="Lưu bản xem trước"
          onPress={() => {
            if (!name.trim() || !headline.trim()) {
              showToast("Hãy nhập tên và chuyên môn của bạn.");
              return;
            }
            updateProfile({
              name: name.trim(),
              headline: headline.trim(),
              about: about.trim(),
            });
            setEdit(false);
            showToast("Đã cập nhật hồ sơ trong bản xem trước.");
          }}
        />
      </Sheet>
      <Sheet
        title="CV của tôi"
        visible={resume}
        onClose={() => setResume(false)}
      >
        <View style={s.documentTile}>
          <View style={s.documentIcon}>
            <Icon
              name="document-text-outline"
              size={28}
              color={colors.primary}
            />
          </View>
          <View style={s.grow}>
            <Text style={s.bodyStrong}>CV – {profile.name}</Text>
            <Text style={s.caption}>Frontend Developer · Mẫu giao diện</Text>
          </View>
          <Icon name="checkmark-circle" color={colors.success} size={22} />
        </View>
        <Text style={s.paragraph}>
          Một hồ sơ rõ ràng giúp nhà tuyển dụng hiểu hơn về kinh nghiệm và mục
          tiêu nghề nghiệp của bạn.
        </Text>
        <View style={s.resumePreview}>
          <Text style={s.resumeName}>{profile.name}</Text>
          <Text style={s.body}>{profile.headline}</Text>
          <View style={s.resumeLine} />
          <Text style={s.tinyHeading}>GIỚI THIỆU</Text>
          <Text style={s.paragraph}>{profile.about}</Text>
          <Text style={s.tinyHeading}>KỸ NĂNG</Text>
          <Text style={s.paragraph}>{profile.skills.join(" · ")}</Text>
        </View>
        <Text style={s.caption}>
          Đây là khung xem trước CV, chưa tải lên hay tạo tệp PDF.
        </Text>
      </Sheet>
    </Screen>
  );
}

export function MessagesScreen() {
  const { threads } = useDemo();
  const [search, setSearch] = useState("");
  const [unreadOnly, setUnreadOnly] = useState(false);
  const list = threads.filter(
    (thread) =>
      (!unreadOnly || thread.unread > 0) &&
      `${thread.name} ${thread.headline}`
        .toLowerCase()
        .includes(search.toLowerCase()),
  );
  const unread = threads.reduce((total, thread) => total + thread.unread, 0);
  return (
    <Screen contentStyle={s.page}>
      <Header
        title="Tin nhắn"
        subtitle="Những cuộc trò chuyện mở ra cơ hội."
        right={
          <IconButton
            name="create-outline"
            label="Tìm người để nhắn tin"
            onPress={() => router.push("/(tabs)/network")}
          />
        }
      />
      <Input
        icon="search-outline"
        placeholder="Tìm người hoặc cuộc trò chuyện"
        accessibilityLabel="Tìm cuộc trò chuyện"
        value={search}
        onChangeText={setSearch}
      />
      <View style={s.inline}>
        <Chip
          label="Tất cả"
          selected={!unreadOnly}
          onPress={() => setUnreadOnly(false)}
        />
        <Chip
          label={`Chưa đọc${unread ? ` (${unread})` : ""}`}
          selected={unreadOnly}
          onPress={() => setUnreadOnly(true)}
        />
      </View>
      <Card style={{ overflow: "hidden" }}>
        {list.map((thread, index) => (
          <Pressable
            key={thread.id}
            onPress={() =>
              router.push({
                pathname: "/conversation/[id]",
                params: { id: thread.id },
              })
            }
            style={({ pressed }) => [
              s.threadRow,
              index < list.length - 1 && s.rowBorder,
              pressed && s.pressed,
            ]}
            accessibilityRole="button"
            accessibilityLabel={`Nhắn tin với ${thread.name}`}
          >
            <View>
              <Avatar name={thread.name} source={thread.avatar} size={53} />
              {thread.online && <View style={s.avatarOnline} />}
            </View>
            <View style={s.grow}>
              <View style={s.between}>
                <Text
                  style={[
                    s.threadName,
                    thread.unread > 0 && { fontWeight: "700" },
                  ]}
                  numberOfLines={1}
                >
                  {thread.name}
                </Text>
                <Text style={s.threadTime}>
                  {thread.messages.at(-1)?.time || "Mới"}
                </Text>
              </View>
              <Text numberOfLines={1} style={s.threadHeadline}>
                {thread.headline}
              </Text>
              <View style={s.inline}>
                <Text
                  style={[
                    s.threadPreview,
                    thread.unread > 0 && { color: colors.ink },
                  ]}
                  numberOfLines={1}
                >
                  {thread.messages.at(-1)?.own ? "Bạn: " : ""}
                  {thread.messages.at(-1)?.text || "Bắt đầu cuộc trò chuyện"}
                </Text>
                {thread.unread > 0 && (
                  <View style={s.unreadBadge}>
                    <Text style={s.unreadText}>{thread.unread}</Text>
                  </View>
                )}
              </View>
            </View>
          </Pressable>
        ))}
        {!list.length && (
          <EmptyState
            icon="chatbubble-ellipses-outline"
            title="Chưa có cuộc trò chuyện phù hợp"
            description="Thử tìm tên khác hoặc bắt đầu từ một kết nối mới."
            action="Khám phá mạng lưới"
            onAction={() => router.push("/(tabs)/network")}
          />
        )}
      </Card>
      <View style={s.messageTip}>
        <View style={s.tipIcon}>
          <Icon name="sparkles-outline" size={22} color={colors.primary} />
        </View>
        <View style={s.grow}>
          <Text style={s.bodyStrong}>Một lời chào có thể mở ra cơ hội</Text>
          <Text style={[s.caption, { marginTop: 5 }]}>
            Giới thiệu ngắn gọn về bạn và điều bạn muốn trao đổi.
          </Text>
        </View>
      </View>
    </Screen>
  );
}

export function ConversationScreen() {
  const { id } = useLocalSearchParams<{ id: string }>();
  const { threads, people, sendMessage, showToast } = useDemo();
  const thread = threads.find((item) => item.id === id);
  const person = people.find((item) => item.id === id);
  const [text, setText] = useState("");
  const messages = useRef<ScrollView>(null);
  const contact = thread ?? person;
  const submit = () => {
    if (!text.trim() || !contact) return;
    sendMessage(id, text.trim());
    setText("");
  };
  if (!contact)
    return (
      <Screen contentStyle={s.page}>
        <Header title="Tin nhắn" back />
        <EmptyState
          icon="chatbubble-outline"
          title="Không tìm thấy cuộc trò chuyện"
          action="Về tin nhắn"
          onAction={() => router.replace("/(tabs)/messages")}
        />
      </Screen>
    );
  return (
    <Screen scroll={false} contentStyle={s.chatScreen}>
      <Header
        title={contact.name}
        subtitle={thread?.online ? "Đang hoạt động" : contact.headline}
        back
        right={
          <IconButton
            name="ellipsis-horizontal"
            label="Thông tin cuộc trò chuyện"
            onPress={() =>
              showToast(
                "Cuộc trò chuyện mẫu. Tin nhắn chỉ hiển thị trong bản xem trước.",
              )
            }
          />
        }
      />
      <View style={s.chatNotice}>
        <Icon
          name="information-circle-outline"
          size={15}
          color={colors.muted}
        />
        <Text style={s.chatNoticeText}>
          Tin nhắn mẫu · Không gửi ra bên ngoài
        </Text>
      </View>
      <KeyboardAvoidingView
        style={s.chatBody}
        behavior={Platform.OS === "ios" ? "padding" : undefined}
        keyboardVerticalOffset={88}
      >
        <ScrollView
          ref={messages}
          keyboardShouldPersistTaps="handled"
          contentContainerStyle={s.bubbles}
          showsVerticalScrollIndicator={false}
          onContentSizeChange={() =>
            messages.current?.scrollToEnd({ animated: true })
          }
        >
          <Text style={s.dayLabel}>HÔM NAY</Text>
          <View style={s.contactIntro}>
            <Avatar name={contact.name} source={contact.avatar} size={70} />
            <Text style={s.sectionHeading}>{contact.name}</Text>
            <Text style={[s.caption, { textAlign: "center" }]}>
              {contact.headline}
            </Text>
          </View>
          {(thread?.messages ?? []).map((message) => (
            <View
              key={message.id}
              style={[s.bubbleWrap, message.own && s.ownWrap]}
            >
              {!message.own && (
                <Avatar name={contact.name} source={contact.avatar} size={30} />
              )}
              <View style={s.bubbleColumn}>
                <View style={[s.bubble, message.own && s.ownBubble]}>
                  <Text style={[s.bubbleText, message.own && s.ownBubbleText]}>
                    {message.text}
                  </Text>
                </View>
                <Text
                  style={[s.messageTime, message.own && { textAlign: "right" }]}
                >
                  {message.time}
                </Text>
              </View>
            </View>
          ))}
          {!thread?.messages.length && (
            <Text style={[s.caption, { textAlign: "center" }]}>
              Gửi lời chào để bắt đầu cuộc trò chuyện.
            </Text>
          )}
        </ScrollView>
        <View style={s.composer}>
          <IconButton
            name="add-outline"
            label="Thêm nội dung"
            onPress={() =>
              showToast("Bạn có thể nhập tin nhắn để thử giao diện trò chuyện.")
            }
          />
          <TextInput
            accessibilityLabel="Nội dung tin nhắn"
            placeholder="Nhập tin nhắn..."
            placeholderTextColor={colors.muted}
            value={text}
            onChangeText={setText}
            multiline
            maxLength={2000}
            style={s.chatInput}
          />
          <Pressable
            accessibilityRole="button"
            accessibilityLabel="Gửi tin nhắn mẫu"
            accessibilityState={{ disabled: !text.trim() }}
            onPress={submit}
            disabled={!text.trim()}
            style={({ pressed }) => [
              s.sendButton,
              !text.trim() && s.disabled,
              pressed && s.pressed,
            ]}
          >
            <Icon name="send" size={19} color="#fff" />
          </Pressable>
        </View>
      </KeyboardAvoidingView>
    </Screen>
  );
}

export function AuthScreen() {
  const params = useLocalSearchParams<{ role?: string }>();
  const { enterAs, showToast } = useDemo();
  const [role, setRole] = useState<"member" | "company">(
    params.role === "company" ? "company" : "member",
  );
  const [register, setRegister] = useState(false);
  const [name, setName] = useState("");
  const [email, setEmail] = useState("");
  const [password, setPassword] = useState("");
  const [companyName, setCompanyName] = useState("");
  const [visiblePassword, setVisiblePassword] = useState(false);
  const continuePreview = () => {
    if (register && !name.trim()) {
      showToast("Hãy nhập tên người sử dụng tài khoản.");
      return;
    }
    if (register && role === "company" && !companyName.trim()) {
      showToast("Hãy nhập tên doanh nghiệp.");
      return;
    }
    if (email.trim() && !/^[^\s@]+@[^\s@]+\.[^\s@]+$/.test(email.trim())) {
      showToast("Email chưa đúng định dạng.");
      return;
    }
    enterAs(
      role,
      name.trim() || undefined,
      register && role === "company" ? companyName.trim() : undefined,
    );
    router.replace(
      role === "company"
        ? register
          ? "/company/verification"
          : "/company"
        : "/(tabs)/profile",
    );
  };
  return (
    <Screen contentStyle={s.authPage}>
      <Header back right={<Chip label="Bản xem trước" small />} />
      <View style={s.authBrand}>
        <View style={s.brandMark}>
          <Text style={s.brandMarkText}>a.</Text>
        </View>
        <Text style={s.brandName}>
          aresa<Text style={{ color: colors.primary }}>.</Text>
        </Text>
      </View>
      <Text style={s.authTitle}>
        {register
          ? role === "company"
            ? "Bắt đầu cùng\ndoanh nghiệp của bạn."
            : "Bước tiếp theo\nbắt đầu từ bạn."
          : "Chào mừng\nbạn trở lại."}
      </Text>
      <Text style={s.authSubtitle}>
        Kết nối đúng người. Tìm cơ hội phù hợp.
      </Text>
      <View style={s.authSegment}>
        <Pressable
          onPress={() => setRegister(false)}
          style={[s.authSegmentItem, !register && s.authSegmentActive]}
          accessibilityRole="button"
          accessibilityState={{ selected: !register }}
        >
          <Text style={[s.authSegmentText, !register && { color: colors.ink }]}>
            Đăng nhập
          </Text>
        </Pressable>
        <Pressable
          onPress={() => setRegister(true)}
          style={[s.authSegmentItem, register && s.authSegmentActive]}
          accessibilityRole="button"
          accessibilityState={{ selected: register }}
        >
          <Text style={[s.authSegmentText, register && { color: colors.ink }]}>
            Đăng ký
          </Text>
        </Pressable>
      </View>
      <View style={s.roleOptions}>
        {(
          [
            {
              value: "member",
              title: "Ứng viên",
              icon: "person-outline",
              subtitle: "Tìm việc & kết nối",
            },
            {
              value: "company",
              title: "Doanh nghiệp",
              icon: "business-outline",
              subtitle: "Tuyển dụng nhân tài",
            },
          ] as const
        ).map((item) => (
          <Pressable
            key={item.value}
            accessibilityRole="radio"
            aria-checked={role === item.value}
            accessibilityLabel={item.title}
            accessibilityState={{
              selected: role === item.value,
              checked: role === item.value,
            }}
            onPress={() => setRole(item.value)}
            style={[s.roleOption, role === item.value && s.selectedRole]}
          >
            <Icon
              name={item.icon}
              size={24}
              color={role === item.value ? colors.primary : colors.muted}
            />
            <Text
              style={[
                s.bodyStrong,
                role === item.value && { color: colors.primary },
              ]}
            >
              {item.title}
            </Text>
            <Text style={s.smallCaption}>{item.subtitle}</Text>
            <View style={[s.radio, role === item.value && s.radioSelected]}>
              {role === item.value && <View style={s.radioDot} />}
            </View>
          </Pressable>
        ))}
      </View>
      {register && (
        <Input
          label={role === "company" ? "Họ tên người đại diện" : "Họ và tên"}
          placeholder="Nhập họ và tên"
          value={name}
          onChangeText={setName}
          autoCapitalize="words"
          maxLength={80}
        />
      )}
      {register && role === "company" && (
        <Input
          label="Tên doanh nghiệp"
          placeholder="Nhập tên doanh nghiệp"
          value={companyName}
          onChangeText={setCompanyName}
          maxLength={120}
        />
      )}
      <Input
        label="Email"
        icon="mail-outline"
        placeholder="ban@example.com"
        value={email}
        onChangeText={setEmail}
        autoCapitalize="none"
        keyboardType="email-address"
        autoComplete="email"
      />
      <View style={s.passwordField}>
        <Input
          label="Mật khẩu"
          icon="lock-closed-outline"
          placeholder="Nhập mật khẩu"
          value={password}
          onChangeText={setPassword}
          secureTextEntry={!visiblePassword}
          autoComplete={register ? "new-password" : "current-password"}
          style={{ paddingRight: 44 }}
        />
        <View style={s.passwordEye}>
          <IconButton
            name={visiblePassword ? "eye-off-outline" : "eye-outline"}
            label={visiblePassword ? "Ẩn mật khẩu" : "Hiện mật khẩu"}
            onPress={() => setVisiblePassword((value) => !value)}
          />
        </View>
      </View>
      {!register && (
        <Pressable
          onPress={() =>
            showToast(
              "Khung khôi phục mật khẩu sẽ được kết nối cùng tài khoản sau.",
            )
          }
          style={s.forgotButton}
          accessibilityRole="button"
        >
          <Text style={s.textLink}>Quên mật khẩu?</Text>
        </Pressable>
      )}
      <Button
        label={`Xem giao diện ${role === "company" ? "doanh nghiệp" : "ứng viên"}`}
        icon="arrow-forward"
        onPress={continuePreview}
      />
      <View style={s.authNote}>
        <Icon
          name="information-circle-outline"
          size={18}
          color={colors.muted}
        />
        <Text style={s.noteText}>
          Biểu mẫu đang ở chế độ xem trước, chưa đăng nhập hay tạo tài khoản
          thật.
        </Text>
      </View>
      {role === "company" && register && (
        <View style={s.verificationHint}>
          <Icon
            name="shield-checkmark-outline"
            color={colors.primary}
            size={23}
          />
          <Text style={s.noteText}>
            Doanh nghiệp mới cần bổ sung thông tin và gửi hồ sơ xác minh trước
            khi sử dụng tính năng tuyển dụng.
          </Text>
        </View>
      )}
    </Screen>
  );
}

export function CompanyScreen() {
  const { company, showToast } = useDemo();
  const approved = company.verification === "approved";
  const [tool, setTool] = useState<
    "job" | "post" | "candidates" | "inbox" | null
  >(null);
  const [title, setTitle] = useState("");
  const [content, setContent] = useState("");
  const [localJobs, setLocalJobs] = useState<string[]>(
    company.name === "Lumi Technology"
      ? ["Frontend Developer", "UI/UX Designer"]
      : [],
  );
  const [localPosts, setLocalPosts] = useState<string[]>([]);
  const openTool = (next: typeof tool) => {
    if (!approved) {
      router.push("/company/verification");
      return;
    }
    setTool(next);
    setTitle("");
    setContent("");
  };
  return (
    <Screen contentStyle={s.page}>
      <Header
        brand
        right={
          <IconButton
            name="person-circle-outline"
            label="Đổi giao diện tài khoản"
            onPress={() => router.push("/auth")}
          />
        }
      />
      <View style={s.companyEyebrow}>
        <View style={s.companyEyebrowLine} />
        <Text style={s.tinyHeading}>KHÔNG GIAN DOANH NGHIỆP</Text>
      </View>
      <View style={s.between}>
        <Text style={s.companyGreeting}>
          Cùng xây dựng
          <Text style={{ color: colors.muted }}>\nđội ngũ của bạn.</Text>
        </Text>
        <View style={s.companyGreetingIcon}>
          <Icon name="business-outline" size={31} color={colors.primary} />
        </View>
      </View>
      <Card style={s.cardContent}>
        <View style={s.experienceRow}>
          <CompanyLogo name={company.name} size={54} />
          <View style={s.grow}>
            <Text style={s.companyName}>{company.name}</Text>
            <Text style={s.caption}>
              {company.industry || "Hoàn thiện thông tin doanh nghiệp"}
            </Text>
          </View>
        </View>
        <StatusBadge status={company.verification} />
        <Button
          label="Thông tin & xác minh"
          icon="shield-checkmark-outline"
          variant="outline"
          onPress={() => router.push("/company/verification")}
        />
      </Card>
      {!approved ? (
        <View style={s.lockedHero}>
          <View style={s.lockedIcon}>
            <Icon name="lock-closed-outline" size={28} color={colors.primary} />
          </View>
          <Text style={s.lockedTitle}>
            {company.verification === "pending"
              ? "Hồ sơ đang được xét duyệt"
              : "Sẵn sàng cho hành trình tuyển dụng"}
          </Text>
          <Text style={s.lockedDescription}>
            {company.verification === "pending"
              ? "Bạn có thể cập nhật thông tin và theo dõi trạng thái hồ sơ. Các công cụ tuyển dụng sẽ mở sau khi doanh nghiệp được duyệt."
              : "Hoàn thiện thông tin và gửi hồ sơ xác minh để đăng tin, chia sẻ bài viết và kết nối với ứng viên."}
          </Text>
          <Button
            label={
              company.verification === "pending"
                ? "Xem hồ sơ xác minh"
                : "Hoàn thiện xác minh"
            }
            icon="arrow-forward"
            onPress={() => router.push("/company/verification")}
          />
        </View>
      ) : (
        <View style={s.companyStats}>
          <Card style={s.companyStat}>
            <Text style={s.caption}>Tin đăng mẫu</Text>
            <Text style={s.companyStatValue}>{localJobs.length}</Text>
          </Card>
          <Card style={s.companyStat}>
            <Text style={s.caption}>Hồ sơ mẫu</Text>
            <Text style={s.companyStatValue}>7</Text>
          </Card>
          <Card style={s.companyStat}>
            <Text style={s.caption}>Bài viết mẫu</Text>
            <Text style={s.companyStatValue}>{localPosts.length}</Text>
          </Card>
        </View>
      )}
      <SectionTitle title="Công cụ tuyển dụng" />
      <View style={s.toolGrid}>
        {(
          [
            {
              key: "job",
              icon: "briefcase-outline",
              label: "Đăng tin tuyển dụng",
              description: "Tìm người phù hợp",
            },
            {
              key: "post",
              icon: "create-outline",
              label: "Bài viết doanh nghiệp",
              description: "Kể chuyện đội ngũ",
            },
            {
              key: "candidates",
              icon: "people-outline",
              label: "Quản lý ứng viên",
              description: "Theo dõi hồ sơ",
            },
            {
              key: "inbox",
              icon: "chatbubbles-outline",
              label: "Hộp thư doanh nghiệp",
              description: "Trao đổi cùng ứng viên",
            },
          ] as const
        ).map((item) => (
          <Pressable
            key={item.key}
            onPress={() => openTool(item.key)}
            accessibilityRole="button"
            accessibilityLabel={
              approved ? item.label : `${item.label}, cần xác minh`
            }
            style={({ pressed }) => [
              s.toolCard,
              !approved && { backgroundColor: "#fafafb" },
              pressed && s.pressed,
            ]}
          >
            <View style={s.between}>
              <View style={s.toolIcon}>
                <Icon
                  name={item.icon}
                  size={24}
                  color={approved ? colors.primary : colors.muted}
                />
              </View>
              <Icon
                name={approved ? "open-outline" : "lock-closed-outline"}
                size={16}
                color={colors.muted}
              />
            </View>
            <Text style={s.toolTitle}>{item.label}</Text>
            <Text style={s.smallCaption}>{item.description}</Text>
          </Pressable>
        ))}
      </View>
      {approved && (
        <Card style={s.cardContent}>
          <SectionTitle
            title="Tin tuyển dụng mẫu"
            action="Tạo mới"
            onAction={() => openTool("job")}
          />
          {localJobs.map((job, index) => (
            <View
              key={`${job}-${index}`}
              style={[
                s.jobPreview,
                index !== localJobs.length - 1 && s.rowBorder,
              ]}
            >
              <View style={s.grow}>
                <Text style={s.bodyStrong}>{job}</Text>
                <Text style={s.caption}>
                  {company.location || "Đà Nẵng"} · Toàn thời gian
                </Text>
              </View>
              <View style={s.previewBadge}>
                <Text style={s.previewBadgeText}>Mẫu</Text>
              </View>
            </View>
          ))}
          {!localJobs.length && (
            <EmptyState
              icon="briefcase-outline"
              title="Chưa có tin tuyển dụng mẫu"
              description="Tạo một tin để xem bố cục quản lý tuyển dụng của doanh nghiệp."
            />
          )}
        </Card>
      )}
      <Button
        label="Chuyển giao diện tài khoản"
        variant="ghost"
        onPress={() => router.push("/auth")}
      />
      <Sheet
        title={
          tool === "job"
            ? "Tạo tin tuyển dụng mẫu"
            : tool === "post"
              ? "Bài viết doanh nghiệp"
              : tool === "candidates"
                ? "Hồ sơ ứng viên mẫu"
                : "Hộp thư doanh nghiệp mẫu"
        }
        visible={tool !== null}
        onClose={() => setTool(null)}
      >
        {tool === "job" && (
          <>
            <Input
              label="Vị trí tuyển dụng"
              value={title}
              onChangeText={setTitle}
              placeholder="Ví dụ: Frontend Developer"
              maxLength={120}
            />
            <Input
              label="Mô tả công việc"
              value={content}
              onChangeText={setContent}
              placeholder="Mô tả ngắn về vị trí và đội ngũ"
              multiline
              style={s.multiline}
            />
            <Button
              label="Thêm vào bản xem trước"
              onPress={() => {
                if (!title.trim()) {
                  showToast("Hãy nhập vị trí tuyển dụng.");
                  return;
                }
                setLocalJobs((items) => [title.trim(), ...items]);
                setTool(null);
                showToast(
                  "Đã thêm tin vào giao diện mẫu, chưa đăng tuyển thật.",
                );
              }}
            />
          </>
        )}
        {tool === "post" && (
          <>
            <View style={s.experienceRow}>
              <CompanyLogo name={company.name} size={42} />
              <View>
                <Text style={s.bodyStrong}>{company.name}</Text>
                <Text style={s.caption}>Bài viết công khai · Mẫu</Text>
              </View>
            </View>
            <Input
              label="Nội dung bài viết"
              value={content}
              onChangeText={setContent}
              placeholder="Chia sẻ câu chuyện hoặc hoạt động của đội ngũ..."
              multiline
              style={s.multiline}
              maxLength={2000}
            />
            <Button
              label="Lưu bản xem trước"
              onPress={() => {
                if (!content.trim()) {
                  showToast("Hãy nhập nội dung bài viết.");
                  return;
                }
                setLocalPosts((items) => [content.trim(), ...items]);
                setTool(null);
                showToast("Đã lưu bản xem trước, chưa xuất bản bài viết thật.");
              }}
            />
            {localPosts.map((post, index) => (
              <View key={index} style={s.samplePost}>
                <Text style={s.paragraph}>{post}</Text>
              </View>
            ))}
          </>
        )}
        {tool === "candidates" && (
          <>
            <Text style={s.caption}>
              Các hồ sơ dưới đây dùng để xem bố cục quản lý ứng viên.
            </Text>
            {[
              {
                name: "Đỗ Thảo Vy",
                role: "Frontend Developer",
                status: "Đang xem xét",
              },
              {
                name: "Nguyễn Đức Huy",
                role: "Software Engineer",
                status: "Phỏng vấn",
              },
            ].map((candidate) => (
              <View key={candidate.name} style={s.candidatePreview}>
                <Avatar name={candidate.name} size={44} />
                <View style={s.grow}>
                  <Text style={s.bodyStrong}>{candidate.name}</Text>
                  <Text style={s.caption}>{candidate.role}</Text>
                  <Text style={s.candidateStatus}>{candidate.status}</Text>
                </View>
              </View>
            ))}
          </>
        )}
        {tool === "inbox" && (
          <>
            <Text style={s.caption}>
              Khung trao đổi dành riêng cho doanh nghiệp và ứng viên.
            </Text>
            <View style={s.samplePost}>
              <Text style={s.bodyStrong}>Đỗ Thảo Vy</Text>
              <Text style={[s.paragraph, { marginTop: 8 }]}>
                Chào anh/chị, em muốn tìm hiểu thêm về lịch làm việc và vị trí
                Frontend Developer.
              </Text>
              <Text style={s.caption}>10:15 · Tin nhắn minh họa</Text>
            </View>
            <Input
              label="Soạn câu trả lời mẫu"
              placeholder="Nhập nội dung trao đổi..."
              value={content}
              onChangeText={setContent}
              multiline
              style={s.multiline}
            />
            <Button
              label="Xem trước câu trả lời"
              onPress={() => {
                if (!content.trim()) {
                  showToast("Hãy nhập nội dung câu trả lời.");
                  return;
                }
                showToast(
                  "Đã xem trước nội dung. Chưa gửi tin nhắn ra bên ngoài.",
                );
              }}
            />
          </>
        )}
      </Sheet>
    </Screen>
  );
}

export function VerificationScreen() {
  const { company, updateCompany, setVerification, showToast } = useDemo();
  const [name, setName] = useState(company.name);
  const [industry, setIndustry] = useState(company.industry);
  const [location, setLocation] = useState(company.location);
  const [tax, setTax] = useState("");
  const [document, setDocument] = useState(false);
  const [previewStates, setPreviewStates] = useState(false);
  const status = company.verification;
  const editable = status === "unsubmitted" || status === "rejected";
  const submit = () => {
    if (!name.trim() || !industry.trim() || !location.trim()) {
      showToast("Hãy điền tên, lĩnh vực và địa chỉ doanh nghiệp.");
      return;
    }
    if (!/^\d{10,13}$/.test(tax.trim())) {
      showToast("Nhập mã số thuế mẫu gồm 10–13 chữ số.");
      return;
    }
    if (!document) {
      showToast("Hãy chọn tài liệu mẫu để xem bước gửi hồ sơ.");
      return;
    }
    updateCompany({
      name: name.trim(),
      industry: industry.trim(),
      location: location.trim(),
    });
    setVerification("pending");
    showToast("Đã chuyển sang bước chờ duyệt trong bản xem trước.");
  };
  return (
    <Screen contentStyle={s.page}>
      <Header title="Xác minh doanh nghiệp" back />
      <View style={s.verificationIntro}>
        <View
          style={[
            s.verificationSymbol,
            status === "approved" && { backgroundColor: "#eaf6ef" },
          ]}
        >
          <Icon
            name={
              status === "approved"
                ? "shield-checkmark-outline"
                : status === "pending"
                  ? "time-outline"
                  : "business-outline"
            }
            size={35}
            color={status === "approved" ? colors.success : colors.primary}
          />
        </View>
        <StatusBadge status={status} />
        <Text style={s.verificationTitle}>
          {status === "approved"
            ? "Doanh nghiệp đã được duyệt"
            : status === "pending"
              ? "Hồ sơ đang được xét duyệt"
              : status === "rejected"
                ? "Bổ sung thông tin để tiếp tục"
                : "Xây dựng sự tin cậy\ncho doanh nghiệp"}
        </Text>
        <Text style={s.verificationDescription}>
          {status === "approved"
            ? "Khám phá các công cụ tuyển dụng, bài viết và quản lý ứng viên trong giao diện doanh nghiệp."
            : status === "pending"
              ? "Bạn có thể theo dõi thông tin đã gửi. Các tính năng tuyển dụng sẽ mở khi quản trị viên phê duyệt."
              : "Cung cấp thông tin và giấy đăng ký để hoàn thiện hồ sơ xác minh doanh nghiệp."}
        </Text>
      </View>
      {status === "rejected" && (
        <View style={s.rejection}>
          <Icon name="alert-circle-outline" size={22} color={colors.primary} />
          <View style={s.grow}>
            <Text style={s.bodyStrong}>Lý do cần bổ sung</Text>
            <Text style={[s.paragraph, { marginTop: 5 }]}>
              {company.reason ||
                "Giấy đăng ký chưa hiển thị rõ mã số thuế. Vui lòng bổ sung tài liệu đầy đủ."}
            </Text>
          </View>
        </View>
      )}
      {editable && (
        <Card style={s.cardContent}>
          <SectionTitle title="Thông tin xác minh" />
          <Input
            label="Tên doanh nghiệp"
            placeholder="Tên trên giấy đăng ký"
            value={name}
            onChangeText={setName}
            maxLength={120}
          />
          <Input
            label="Lĩnh vực"
            placeholder="Ví dụ: Công nghệ thông tin"
            value={industry}
            onChangeText={setIndustry}
            maxLength={120}
          />
          <Input
            label="Địa chỉ doanh nghiệp"
            placeholder="Tỉnh/thành phố, địa chỉ văn phòng"
            value={location}
            onChangeText={setLocation}
            maxLength={180}
          />
          <Input
            label="Mã số thuế mẫu"
            placeholder="Nhập 10–13 chữ số"
            value={tax}
            onChangeText={setTax}
            keyboardType="number-pad"
            maxLength={13}
          />
          <Text style={s.fieldLabel}>Giấy đăng ký doanh nghiệp</Text>
          <Pressable
            onPress={() => setDocument((value) => !value)}
            accessibilityRole="button"
            accessibilityLabel={
              document ? "Bỏ tài liệu mẫu" : "Chọn tài liệu mẫu"
            }
            style={[
              s.uploadArea,
              document && {
                borderColor: colors.success,
                backgroundColor: "#f1faf5",
              },
            ]}
          >
            <View style={s.uploadIcon}>
              <Icon
                name={
                  document ? "document-text-outline" : "cloud-upload-outline"
                }
                size={28}
                color={document ? colors.success : colors.primary}
              />
            </View>
            <Text style={s.bodyStrong}>
              {document ? "Giay-dang-ky-doanh-nghiep.pdf" : "Chọn tài liệu mẫu"}
            </Text>
            <Text style={s.caption}>
              {document
                ? "Đã chọn để xem trước · Chạm để bỏ"
                : "Mô phỏng chọn giấy đăng ký PDF"}
            </Text>
          </Pressable>
          <Text style={s.noteText}>
            Tài liệu chỉ là tên tệp minh họa, chưa chọn hay tải tệp thật lên máy
            chủ.
          </Text>
          <Button
            label={
              status === "rejected"
                ? "Xem bước gửi lại hồ sơ"
                : "Xem bước gửi hồ sơ"
            }
            icon="arrow-forward"
            onPress={submit}
          />
        </Card>
      )}
      {status === "pending" && (
        <Card style={s.cardContent}>
          <SectionTitle title="Hồ sơ đã gửi" />
          <View style={s.receiptRow}>
            <Text style={s.caption}>Doanh nghiệp</Text>
            <Text style={s.receiptValue}>{company.name}</Text>
          </View>
          <View style={s.receiptRow}>
            <Text style={s.caption}>Lĩnh vực</Text>
            <Text style={s.receiptValue}>
              {company.industry || "Công nghệ thông tin"}
            </Text>
          </View>
          <View style={s.receiptRow}>
            <Text style={s.caption}>Địa chỉ</Text>
            <Text style={s.receiptValue}>
              {company.location || "Đà Nẵng, Việt Nam"}
            </Text>
          </View>
          <View style={s.documentTile}>
            <Icon
              name="document-text-outline"
              size={25}
              color={colors.primary}
            />
            <View style={s.grow}>
              <Text style={s.bodyStrong}>Giấy đăng ký doanh nghiệp</Text>
              <Text style={s.caption}>Tài liệu minh họa · PDF</Text>
            </View>
            <Icon name="checkmark-circle" size={22} color={colors.success} />
          </View>
          <View style={s.pendingNote}>
            <Icon name="time-outline" size={19} color={colors.warning} />
            <Text style={s.noteText}>
              Không cần gửi lại khi hồ sơ đang chờ xét duyệt.
            </Text>
          </View>
        </Card>
      )}
      {status === "approved" && (
        <Card style={s.cardContent}>
          <View style={s.approvedSummary}>
            <Icon name="checkmark-circle" size={26} color={colors.success} />
            <Text style={[s.bodyStrong, { flex: 1 }]}>
              Các công cụ tuyển dụng đã được mở trong bản xem trước.
            </Text>
          </View>
          <Button
            label="Về không gian doanh nghiệp"
            icon="arrow-forward"
            onPress={() => router.replace("/company")}
          />
        </Card>
      )}
      <Card style={s.cardContent}>
        <SectionTitle title="Quy trình xác minh" />
        {[
          {
            title: "Hoàn thiện thông tin",
            description: "Tên, lĩnh vực và địa chỉ doanh nghiệp.",
          },
          {
            title: "Gửi hồ sơ xác minh",
            description: "Mã số thuế và giấy đăng ký doanh nghiệp.",
          },
          {
            title: "Quản trị viên xét duyệt",
            description: "Doanh nghiệp được duyệt mới sử dụng tính năng.",
          },
        ].map((step, index) => (
          <View style={s.step} key={step.title}>
            <View
              style={[
                s.stepNumber,
                ((status === "pending" && index < 2) ||
                  status === "approved") &&
                  s.stepDone,
              ]}
            >
              {(status === "pending" && index < 2) || status === "approved" ? (
                <Icon name="checkmark" color={colors.success} size={17} />
              ) : (
                <Text style={s.stepNumberText}>{index + 1}</Text>
              )}
            </View>
            <View style={s.grow}>
              <Text style={s.bodyStrong}>{step.title}</Text>
              <Text style={[s.caption, { marginTop: 4 }]}>
                {step.description}
              </Text>
            </View>
          </View>
        ))}
      </Card>
      <View style={s.statePreview}>
        <Pressable
          onPress={() => setPreviewStates((value) => !value)}
          style={s.previewToggle}
          accessibilityRole="button"
          accessibilityState={{ expanded: previewStates }}
        >
          <View style={s.inline}>
            <Icon name="layers-outline" color={colors.muted} size={18} />
            <Text style={s.previewToggleText}>Mẫu trạng thái giao diện</Text>
          </View>
          <Icon
            name={previewStates ? "chevron-up" : "chevron-down"}
            size={17}
            color={colors.muted}
          />
        </Pressable>
        {previewStates && (
          <View style={s.previewStatesContent}>
            <Text style={s.caption}>
              Chỉ đổi trạng thái để xem thiết kế. Đây không phải thao tác xét
              duyệt thật.
            </Text>
            <View style={s.wrap}>
              {(
                [
                  { status: "unsubmitted", label: "Chưa gửi" },
                  { status: "pending", label: "Chờ duyệt" },
                  { status: "approved", label: "Đã duyệt" },
                  { status: "rejected", label: "Cần bổ sung" },
                ] as const
              ).map((item) => (
                <Chip
                  key={item.status}
                  label={item.label}
                  selected={status === item.status}
                  onPress={() => {
                    setVerification(item.status);
                    showToast("Đã đổi trạng thái mẫu để xem giao diện.");
                  }}
                />
              ))}
            </View>
          </View>
        )}
      </View>
      <Button
        label="Về doanh nghiệp"
        variant="ghost"
        onPress={() => router.replace("/company")}
      />
    </Screen>
  );
}

const s = StyleSheet.create({
  page: { paddingHorizontal: 20, paddingBottom: 28, gap: 18 },
  grow: { flex: 1, minWidth: 0 },
  inline: { flexDirection: "row", alignItems: "center", gap: 8 },
  between: {
    flexDirection: "row",
    alignItems: "center",
    justifyContent: "space-between",
    gap: 12,
  },
  wrap: { flexDirection: "row", flexWrap: "wrap", gap: 8 },
  pressed: { opacity: 0.76 },
  disabled: { opacity: 0.35 },
  body: { color: colors.ink, fontSize: 15, lineHeight: 23 },
  bodyStrong: {
    color: colors.ink,
    fontSize: 15,
    lineHeight: 22,
    fontWeight: "600",
  },
  paragraph: { color: "#525762", fontSize: 15, lineHeight: 24 },
  caption: { color: colors.muted, fontSize: 13, lineHeight: 20 },
  smallCaption: { color: colors.muted, fontSize: 12, lineHeight: 18 },
  noteText: { color: colors.muted, fontSize: 13, lineHeight: 21, flex: 1 },
  tinyHeading: {
    fontSize: 11,
    fontWeight: "700",
    letterSpacing: 1.1,
    color: colors.muted,
  },
  sectionHeading: {
    color: colors.ink,
    fontWeight: "700",
    fontSize: 20,
    lineHeight: 27,
  },
  cardContent: { padding: 18, gap: 16 },
  profileHero: {
    borderRadius: 14,
    backgroundColor: colors.surface,
    borderWidth: 1,
    borderColor: colors.border,
    overflow: "hidden",
  },
  profileCover: {
    height: 114,
    backgroundColor: "#f9dfe4",
    overflow: "hidden",
    justifyContent: "center",
    alignItems: "flex-end",
    paddingRight: 18,
  },
  coverCircleOne: {
    width: 200,
    height: 200,
    position: "absolute",
    backgroundColor: "#efbec9",
    borderRadius: 100,
    right: -42,
    top: -55,
  },
  coverCircleTwo: {
    width: 170,
    height: 170,
    position: "absolute",
    borderWidth: 28,
    borderColor: "#f9d0d8",
    borderRadius: 100,
    right: 66,
    top: -72,
  },
  coverWord: {
    color: "#a22b43",
    fontSize: 13,
    fontWeight: "600",
    width: 106,
    lineHeight: 19,
  },
  profileBody: { paddingHorizontal: 18, paddingBottom: 20 },
  profileAvatarRow: {
    flexDirection: "row",
    alignItems: "center",
    justifyContent: "space-between",
    minHeight: 65,
    gap: 8,
  },
  profileAvatar: {
    marginTop: -42,
    borderWidth: 4,
    borderColor: "#fff",
    borderRadius: 52,
  },
  openWork: {
    flexDirection: "row",
    alignItems: "center",
    gap: 5,
    paddingVertical: 5,
    paddingHorizontal: 7,
    borderRadius: 6,
    backgroundColor: "#edf8f1",
    flexShrink: 1,
    marginTop: -5,
  },
  onlineDot: {
    width: 5,
    height: 5,
    borderRadius: 4,
    backgroundColor: colors.success,
  },
  openWorkText: { fontSize: 10, color: colors.success, fontWeight: "600" },
  profileName: {
    color: colors.ink,
    fontWeight: "700",
    fontSize: 25,
    lineHeight: 33,
    marginBottom: 5,
  },
  headline: { color: "#424854", fontSize: 15, lineHeight: 23, marginBottom: 8 },
  profileStats: {
    flexDirection: "row",
    alignItems: "center",
    marginVertical: 22,
  },
  stat: { flex: 1, alignItems: "center", gap: 4 },
  statValue: {
    color: colors.ink,
    fontWeight: "700",
    fontSize: 20,
    lineHeight: 26,
  },
  statLabel: { color: colors.muted, fontSize: 11, lineHeight: 17 },
  statDivider: { width: 1, height: 31, backgroundColor: colors.border },
  experienceRow: { flexDirection: "row", gap: 12, alignItems: "flex-start" },
  menuRow: {
    flexDirection: "row",
    alignItems: "center",
    gap: 12,
    minHeight: 70,
    padding: 15,
    borderBottomWidth: 1,
    borderBottomColor: "#f2f3f5",
  },
  menuIcon: {
    height: 37,
    width: 37,
    backgroundColor: "#f5f6f8",
    borderRadius: 9,
    alignItems: "center",
    justifyContent: "center",
  },
  menuTitle: {
    color: colors.ink,
    fontSize: 15,
    fontWeight: "600",
    lineHeight: 23,
  },
  footnote: {
    textAlign: "center",
    color: "#8c919a",
    fontSize: 12,
    lineHeight: 20,
  },
  overlay: {
    flex: 1,
    backgroundColor: "#14172166",
    justifyContent: "flex-end",
  },
  sheet: {
    maxHeight: "88%",
    paddingHorizontal: 20,
    paddingTop: 10,
    paddingBottom: 26,
    backgroundColor: "#fff",
    borderTopLeftRadius: 22,
    borderTopRightRadius: 22,
  },
  sheetHandle: {
    height: 4,
    width: 35,
    borderRadius: 5,
    backgroundColor: "#d6d9df",
    alignSelf: "center",
    marginBottom: 14,
  },
  sheetContent: { gap: 17, paddingTop: 12, paddingBottom: 10 },
  multiline: { minHeight: 110, textAlignVertical: "top", paddingTop: 12 },
  documentTile: {
    padding: 14,
    borderRadius: 10,
    backgroundColor: "#f7f8fa",
    flexDirection: "row",
    alignItems: "center",
    gap: 12,
  },
  documentIcon: {
    height: 42,
    width: 38,
    backgroundColor: colors.soft,
    borderRadius: 7,
    justifyContent: "center",
    alignItems: "center",
  },
  resumePreview: {
    borderWidth: 1,
    borderColor: colors.border,
    padding: 20,
    gap: 16,
    backgroundColor: "#fff",
    borderRadius: 8,
  },
  resumeName: { color: colors.ink, fontSize: 25, fontWeight: "700" },
  resumeLine: { height: 3, width: 55, backgroundColor: colors.primary },
  threadRow: {
    flexDirection: "row",
    padding: 16,
    gap: 12,
    alignItems: "center",
  },
  rowBorder: { borderBottomWidth: 1, borderBottomColor: colors.border },
  avatarOnline: {
    width: 12,
    height: 12,
    borderRadius: 7,
    backgroundColor: colors.success,
    borderWidth: 2,
    borderColor: "#fff",
    position: "absolute",
    bottom: 1,
    right: 1,
  },
  threadName: { fontSize: 15, color: colors.ink, fontWeight: "600", flex: 1 },
  threadTime: { fontSize: 11, color: colors.muted },
  threadHeadline: {
    color: colors.muted,
    fontSize: 12,
    lineHeight: 19,
    marginTop: 2,
    marginBottom: 4,
  },
  threadPreview: { color: colors.muted, fontSize: 13, lineHeight: 19, flex: 1 },
  unreadBadge: {
    minWidth: 18,
    height: 18,
    borderRadius: 9,
    backgroundColor: colors.primary,
    alignItems: "center",
    justifyContent: "center",
    paddingHorizontal: 4,
  },
  unreadText: { color: "#fff", fontSize: 10, fontWeight: "700" },
  messageTip: {
    flexDirection: "row",
    gap: 13,
    alignItems: "flex-start",
    padding: 17,
    backgroundColor: "#fff",
    borderWidth: 1,
    borderColor: colors.border,
    borderRadius: 12,
  },
  tipIcon: {
    height: 38,
    width: 38,
    borderRadius: 10,
    backgroundColor: colors.soft,
    justifyContent: "center",
    alignItems: "center",
  },
  chatScreen: {
    flex: 1,
    paddingHorizontal: 0,
    paddingBottom: 0,
    backgroundColor: "#fff",
  },
  chatBody: { flex: 1 },
  chatNotice: {
    backgroundColor: "#f8f8fa",
    paddingVertical: 9,
    paddingHorizontal: 18,
    flexDirection: "row",
    alignItems: "center",
    justifyContent: "center",
    gap: 6,
    borderBottomWidth: 1,
    borderBottomColor: colors.border,
  },
  chatNoticeText: { color: colors.muted, fontSize: 11, lineHeight: 17 },
  bubbles: {
    paddingHorizontal: 18,
    paddingTop: 22,
    paddingBottom: 22,
    gap: 18,
  },
  dayLabel: {
    textAlign: "center",
    color: "#9a9da4",
    fontSize: 10,
    fontWeight: "600",
    letterSpacing: 1,
  },
  contactIntro: {
    alignItems: "center",
    gap: 8,
    paddingHorizontal: 30,
    paddingVertical: 8,
    marginBottom: 8,
  },
  bubbleWrap: {
    flexDirection: "row",
    alignItems: "flex-end",
    gap: 8,
    paddingRight: 27,
  },
  ownWrap: { justifyContent: "flex-end", paddingRight: 0, paddingLeft: 45 },
  bubbleColumn: { flexShrink: 1, gap: 5 },
  bubble: {
    backgroundColor: "#f0f1f4",
    borderRadius: 15,
    borderBottomLeftRadius: 4,
    paddingHorizontal: 14,
    paddingVertical: 11,
  },
  ownBubble: {
    backgroundColor: colors.primary,
    borderBottomLeftRadius: 15,
    borderBottomRightRadius: 4,
  },
  bubbleText: { fontSize: 15, lineHeight: 22, color: colors.ink },
  ownBubbleText: { color: "#fff" },
  messageTime: { color: "#90949d", fontSize: 10, paddingHorizontal: 2 },
  composer: {
    flexDirection: "row",
    gap: 7,
    alignItems: "flex-end",
    padding: 12,
    borderTopWidth: 1,
    borderTopColor: colors.border,
    backgroundColor: "#fff",
  },
  chatInput: {
    flex: 1,
    minHeight: 44,
    maxHeight: 114,
    color: colors.ink,
    backgroundColor: "#f4f5f7",
    borderRadius: 21,
    paddingHorizontal: 15,
    paddingVertical: 11,
    fontSize: 15,
    lineHeight: 22,
    ...Platform.select({ web: { outlineStyle: "none" as never } }),
  },
  sendButton: {
    height: 44,
    width: 44,
    backgroundColor: colors.primary,
    borderRadius: 22,
    alignItems: "center",
    justifyContent: "center",
  },
  authPage: {
    paddingHorizontal: 24,
    paddingBottom: 40,
    gap: 19,
    backgroundColor: "#fff",
  },
  authBrand: {
    flexDirection: "row",
    gap: 9,
    alignItems: "center",
    marginTop: 10,
    marginBottom: 8,
  },
  brandMark: {
    height: 39,
    width: 39,
    borderRadius: 10,
    backgroundColor: colors.primary,
    alignItems: "center",
    justifyContent: "center",
  },
  brandMarkText: {
    color: "#fff",
    fontSize: 32,
    fontWeight: "800",
    lineHeight: 39,
    letterSpacing: -2,
  },
  brandName: {
    fontSize: 29,
    fontWeight: "800",
    color: colors.ink,
    letterSpacing: -1.4,
  },
  authTitle: {
    color: colors.ink,
    fontWeight: "700",
    fontSize: 32,
    lineHeight: 39,
    letterSpacing: -0.8,
  },
  authSubtitle: {
    color: colors.muted,
    fontSize: 15,
    lineHeight: 23,
    marginTop: -6,
  },
  authSegment: {
    flexDirection: "row",
    padding: 4,
    borderRadius: 10,
    backgroundColor: "#f3f4f6",
    marginTop: 5,
  },
  authSegmentItem: {
    flex: 1,
    alignItems: "center",
    justifyContent: "center",
    minHeight: 42,
    borderRadius: 7,
  },
  authSegmentActive: {
    backgroundColor: "#fff",
    shadowColor: "#121826",
    shadowOpacity: 0.05,
    shadowRadius: 3,
    shadowOffset: { width: 0, height: 1 },
    elevation: 1,
  },
  authSegmentText: {
    fontSize: 14,
    lineHeight: 20,
    fontWeight: "600",
    color: colors.muted,
  },
  roleOptions: { flexDirection: "row", gap: 11 },
  roleOption: {
    flex: 1,
    borderWidth: 1,
    borderColor: colors.border,
    borderRadius: 10,
    padding: 14,
    gap: 6,
  },
  selectedRole: { backgroundColor: colors.soft, borderColor: colors.primary },
  radio: {
    position: "absolute",
    right: 12,
    top: 14,
    height: 15,
    width: 15,
    borderWidth: 1,
    borderColor: "#c1c5ce",
    borderRadius: 8,
    justifyContent: "center",
    alignItems: "center",
  },
  radioSelected: { borderColor: colors.primary },
  radioDot: {
    height: 7,
    width: 7,
    borderRadius: 4,
    backgroundColor: colors.primary,
  },
  passwordField: { position: "relative" },
  passwordEye: { position: "absolute", right: 3, bottom: 3 },
  forgotButton: {
    minHeight: 36,
    alignSelf: "flex-end",
    justifyContent: "center",
    marginTop: -11,
  },
  textLink: { color: colors.primary, fontSize: 13, fontWeight: "600" },
  authNote: { flexDirection: "row", alignItems: "flex-start", gap: 8 },
  verificationHint: {
    padding: 14,
    backgroundColor: colors.soft,
    borderRadius: 10,
    flexDirection: "row",
    alignItems: "flex-start",
    gap: 10,
  },
  companyEyebrow: { flexDirection: "row", alignItems: "center", gap: 7 },
  companyEyebrowLine: { backgroundColor: colors.primary, width: 15, height: 2 },
  companyGreeting: {
    color: colors.ink,
    fontSize: 25,
    lineHeight: 34,
    fontWeight: "700",
    flex: 1,
    letterSpacing: -0.5,
  },
  companyGreetingIcon: {
    width: 64,
    height: 64,
    borderRadius: 18,
    backgroundColor: colors.soft,
    justifyContent: "center",
    alignItems: "center",
  },
  companyName: {
    fontSize: 19,
    color: colors.ink,
    fontWeight: "700",
    lineHeight: 26,
    marginBottom: 4,
  },
  statusBadge: {
    flexDirection: "row",
    alignItems: "center",
    alignSelf: "flex-start",
    gap: 6,
    borderRadius: 6,
    paddingHorizontal: 9,
    paddingVertical: 6,
  },
  statusText: { fontSize: 12, fontWeight: "600", lineHeight: 17 },
  lockedHero: {
    borderRadius: 14,
    padding: 22,
    gap: 15,
    backgroundColor: colors.soft,
    borderWidth: 1,
    borderColor: "#f4d7de",
  },
  lockedIcon: {
    width: 55,
    height: 55,
    borderRadius: 14,
    backgroundColor: "#fff",
    justifyContent: "center",
    alignItems: "center",
  },
  lockedTitle: {
    fontWeight: "700",
    fontSize: 23,
    lineHeight: 31,
    color: colors.ink,
  },
  lockedDescription: { color: "#6d5560", fontSize: 14, lineHeight: 23 },
  companyStats: { flexDirection: "row", gap: 9 },
  companyStat: { flex: 1, padding: 13, gap: 10 },
  companyStatValue: { color: colors.ink, fontSize: 27, fontWeight: "700" },
  toolGrid: { flexDirection: "row", flexWrap: "wrap", gap: 12 },
  toolCard: {
    width: "48%",
    flexGrow: 1,
    padding: 15,
    backgroundColor: "#fff",
    borderRadius: 12,
    borderWidth: 1,
    borderColor: colors.border,
    gap: 10,
  },
  toolIcon: {
    width: 39,
    height: 39,
    borderRadius: 10,
    backgroundColor: colors.soft,
    justifyContent: "center",
    alignItems: "center",
  },
  toolTitle: {
    color: colors.ink,
    fontSize: 15,
    fontWeight: "600",
    lineHeight: 23,
  },
  jobPreview: {
    flexDirection: "row",
    alignItems: "center",
    gap: 10,
    paddingVertical: 13,
  },
  previewBadge: {
    backgroundColor: "#f4f5f7",
    paddingHorizontal: 7,
    paddingVertical: 4,
    borderRadius: 5,
  },
  previewBadgeText: { fontSize: 10, fontWeight: "600", color: colors.muted },
  samplePost: {
    backgroundColor: "#f8f9fb",
    borderWidth: 1,
    borderColor: colors.border,
    borderRadius: 10,
    padding: 15,
    gap: 9,
  },
  candidatePreview: {
    flexDirection: "row",
    alignItems: "center",
    gap: 12,
    paddingVertical: 14,
    borderBottomWidth: 1,
    borderBottomColor: colors.border,
  },
  candidateStatus: {
    color: colors.primary,
    fontWeight: "600",
    fontSize: 12,
    lineHeight: 18,
    marginTop: 6,
  },
  verificationIntro: { alignItems: "center", gap: 15, paddingVertical: 12 },
  verificationSymbol: {
    height: 76,
    width: 76,
    borderRadius: 22,
    backgroundColor: colors.soft,
    alignItems: "center",
    justifyContent: "center",
  },
  verificationTitle: {
    color: colors.ink,
    fontSize: 26,
    lineHeight: 34,
    fontWeight: "700",
    textAlign: "center",
    letterSpacing: -0.5,
  },
  verificationDescription: {
    color: colors.muted,
    fontSize: 14,
    lineHeight: 23,
    textAlign: "center",
    paddingHorizontal: 8,
  },
  fieldLabel: {
    color: colors.ink,
    fontSize: 14,
    lineHeight: 21,
    fontWeight: "600",
    marginBottom: -6,
  },
  uploadArea: {
    alignItems: "center",
    paddingVertical: 22,
    paddingHorizontal: 12,
    gap: 7,
    borderWidth: 1,
    borderStyle: "dashed",
    borderColor: "#e6bdc5",
    backgroundColor: "#fff8fa",
    borderRadius: 10,
  },
  uploadIcon: {
    width: 50,
    height: 50,
    borderRadius: 12,
    backgroundColor: "#fff",
    justifyContent: "center",
    alignItems: "center",
    marginBottom: 4,
  },
  receiptRow: {
    gap: 5,
    paddingBottom: 14,
    borderBottomWidth: 1,
    borderBottomColor: colors.border,
  },
  receiptValue: {
    color: colors.ink,
    fontSize: 15,
    lineHeight: 23,
    fontWeight: "600",
  },
  pendingNote: {
    backgroundColor: "#fff7e8",
    borderRadius: 8,
    padding: 12,
    flexDirection: "row",
    alignItems: "flex-start",
    gap: 8,
  },
  approvedSummary: { flexDirection: "row", alignItems: "flex-start", gap: 10 },
  rejection: {
    backgroundColor: colors.soft,
    padding: 16,
    borderWidth: 1,
    borderColor: "#f4ced6",
    borderRadius: 11,
    flexDirection: "row",
    gap: 11,
  },
  step: {
    flexDirection: "row",
    gap: 12,
    alignItems: "flex-start",
    paddingVertical: 6,
  },
  stepNumber: {
    height: 29,
    width: 29,
    borderRadius: 15,
    borderWidth: 1,
    borderColor: colors.border,
    backgroundColor: "#f8f9fb",
    alignItems: "center",
    justifyContent: "center",
  },
  stepDone: { backgroundColor: "#eaf6ef", borderColor: "#c4e6d6" },
  stepNumberText: { color: colors.muted, fontSize: 12, fontWeight: "600" },
  statePreview: {
    backgroundColor: "#fff",
    borderWidth: 1,
    borderColor: colors.border,
    borderRadius: 10,
  },
  previewToggle: {
    flexDirection: "row",
    alignItems: "center",
    justifyContent: "space-between",
    paddingHorizontal: 15,
    minHeight: 50,
  },
  previewToggleText: { color: colors.muted, fontSize: 13, fontWeight: "600" },
  previewStatesContent: { paddingHorizontal: 15, paddingBottom: 17, gap: 14 },
});
