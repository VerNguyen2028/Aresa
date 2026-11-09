import React, { useEffect, useRef, useState } from "react";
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
      <View
        style={[s.menuIcon, danger && { backgroundColor: colors.dangerSoft }]}
      >
        <Icon
          name={icon}
          color={danger ? colors.danger : colors.ink}
          size={21}
        />
      </View>
      <View style={s.grow}>
        <Text style={[s.menuTitle, danger && { color: colors.danger }]}>
          {title}
        </Text>
        {subtitle && <Text style={s.caption}>{subtitle}</Text>}
      </View>
      <Icon name="chevron-forward" size={18} color={colors.muted} />
    </Pressable>
  );
}

export function ProfileScreen() {
  const { profile, people, updateProfile, showToast, signOut } = useDemo();
  const connected = people.filter((person) => person.connected).length;
  const following = people.filter((person) => person.following).length;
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
            name="log-out-outline"
            label="Đăng xuất"
            onPress={signOut}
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
            <Stat value={String(connected)} label="Kết nối" />
            <View style={s.statDivider} />
            <Stat value={String(following)} label="Đang theo dõi" />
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
          <Text style={s.tinyHeading}>Giới thiệu</Text>
          <Text style={s.paragraph}>{profile.about}</Text>
          <Text style={s.tinyHeading}>Kỹ năng</Text>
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
  const { threads, people, sendMessage, markThreadRead, showToast } = useDemo();
  const thread = threads.find((item) => item.id === id || item.personId === id);
  const person = people.find((item) => item.id === id);
  const threadId = thread?.id;
  useEffect(() => {
    if (threadId) markThreadRead(threadId);
  }, [threadId, markThreadRead]);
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
          <Text style={s.dayLabel}>Hôm nay</Text>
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
  const { enterCandidate, showToast } = useDemo();
  const [register, setRegister] = useState(false);
  const [name, setName] = useState("");
  const [email, setEmail] = useState("");
  const [password, setPassword] = useState("");
  const [visiblePassword, setVisiblePassword] = useState(false);
  const continuePreview = () => {
    if (register && !name.trim()) {
      showToast("Hãy nhập họ và tên của bạn.");
      return;
    }
    if (!/^[^\s@]+@[^\s@]+\.[^\s@]+$/.test(email.trim())) {
      showToast("Email chưa đúng định dạng.");
      return;
    }
    if (!password.trim() || password.length < 8) {
      showToast("Hãy nhập mật khẩu có ít nhất 8 ký tự.");
      return;
    }
    enterCandidate(name.trim() || undefined);
    router.replace("/(tabs)");
  };
  return (
    <Screen contentStyle={s.authPage}>
      <Header right={<Chip label="Bản xem trước" small />} />
      <View style={s.authBrand}>
        <View style={s.brandMark}>
          <Text style={s.brandMarkText}>a.</Text>
        </View>
        <Text style={s.brandName}>
          aresa<Text style={{ color: colors.primary }}>.</Text>
        </Text>
      </View>
      <Text accessibilityRole="header" style={s.authTitle}>
        {register
          ? "Bước tiếp theo\nbắt đầu từ bạn."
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
      {register && (
        <Input
          label="Họ và tên"
          placeholder="Nhập họ và tên"
          value={name}
          onChangeText={setName}
          autoCapitalize="words"
          maxLength={80}
        />
      )}
      <Input
        label="Email"
        icon="mail-outline"
        placeholder="Nhập địa chỉ email"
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
        label={register ? "Tạo tài khoản" : "Đăng nhập"}
        icon="arrow-forward"
        onPress={continuePreview}
      />
      <Text style={s.caption}>
        Ứng dụng dành cho ứng viên. Doanh nghiệp và quản trị viên sử dụng Aresa
        trên web.
      </Text>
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
  noteText: { color: colors.muted, fontSize: 13, lineHeight: 21, flex: 1 },
  tinyHeading: {
    fontSize: 12,
    fontWeight: "700",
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
    backgroundColor: colors.tint,
    overflow: "hidden",
    justifyContent: "center",
    alignItems: "flex-end",
    paddingRight: 18,
  },
  coverCircleOne: {
    width: 200,
    height: 200,
    position: "absolute",
    backgroundColor: colors.cover,
    borderRadius: 100,
    right: -42,
    top: -55,
  },
  coverCircleTwo: {
    width: 170,
    height: 170,
    position: "absolute",
    borderWidth: 28,
    borderColor: colors.primaryBorder,
    borderRadius: 100,
    right: 66,
    top: -72,
  },
  coverWord: {
    color: colors.primaryDark,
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
  openWorkText: {
    fontSize: 12,
    color: colors.success,
    fontWeight: "600",
    flexShrink: 1,
  },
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
  statLabel: { color: colors.muted, fontSize: 12, lineHeight: 18 },
  statDivider: { width: 1, height: 31, backgroundColor: colors.border },
  experienceRow: { flexDirection: "row", gap: 12, alignItems: "flex-start" },
  menuRow: {
    flexDirection: "row",
    alignItems: "center",
    gap: 12,
    minHeight: 70,
    padding: 15,
    borderBottomWidth: 1,
    borderBottomColor: colors.border,
  },
  menuIcon: {
    height: 37,
    width: 37,
    backgroundColor: colors.background,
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
  threadTime: { fontSize: 12, color: colors.muted },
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
  chatNoticeText: {
    color: colors.muted,
    fontSize: 12,
    lineHeight: 18,
    flexShrink: 1,
  },
  bubbles: {
    paddingHorizontal: 18,
    paddingTop: 22,
    paddingBottom: 22,
    gap: 18,
  },
  dayLabel: {
    textAlign: "center",
    color: colors.muted,
    fontSize: 12,
    fontWeight: "600",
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
  messageTime: { color: colors.muted, fontSize: 12, paddingHorizontal: 2 },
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
  },
  authSegmentText: {
    fontSize: 14,
    lineHeight: 20,
    fontWeight: "600",
    color: colors.muted,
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
});
