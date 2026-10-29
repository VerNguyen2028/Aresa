import { useMemo, useState } from "react";
import {
  Image,
  KeyboardAvoidingView,
  Modal,
  Platform,
  Pressable,
  StyleSheet,
  Text,
  TextInput,
  View,
} from "react-native";
import { router, useLocalSearchParams } from "expo-router";
import { colors } from "../theme";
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
import { useDemo } from "../state/DemoProvider";

type DemoPost = ReturnType<typeof useDemo>["posts"][number];

function AuthorAvatar({ post, size = 44 }: { post: DemoPost; size?: number }) {
  return post.company ? (
    <CompanyLogo name={post.author} size={size} />
  ) : (
    <Avatar name={post.author} source={post.avatar} size={size} />
  );
}

function PostCard({ post, onHide }: { post: DemoPost; onHide: () => void }) {
  const { profile, toggleLike, toggleSavePost, showToast } = useDemo();
  const [expanded, setExpanded] = useState(false);
  const [options, setOptions] = useState(false);
  const [commentsOpen, setCommentsOpen] = useState(false);
  const [comment, setComment] = useState("");
  const [comments, setComments] = useState<string[]>([]);
  const openAuthor = () => {
    if (post.authorId === profile.id) router.push("/(tabs)/profile");
    else if (post.authorId)
      router.push({ pathname: "/people/[id]", params: { id: post.authorId } });
  };
  return (
    <Card style={styles.postCard}>
      <View style={styles.postHeader}>
        <Pressable
          onPress={openAuthor}
          accessibilityRole={post.authorId ? "button" : undefined}
          accessibilityLabel={`Xem hồ sơ ${post.author}`}
          style={styles.authorAvatar}
          disabled={!post.authorId}
        >
          <AuthorAvatar post={post} />
        </Pressable>
        <Pressable
          style={styles.authorText}
          onPress={openAuthor}
          disabled={!post.authorId}
          accessibilityRole={post.authorId ? "button" : undefined}
        >
          <View style={styles.inline}>
            <Text style={styles.authorName} numberOfLines={1}>
              {post.author}
            </Text>
            {post.company && (
              <Icon name="business-outline" size={14} color={colors.primary} />
            )}
          </View>
          <Text style={styles.authorHeadline} numberOfLines={1}>
            {post.headline}
          </Text>
          <View style={[styles.inline, styles.tinyGap]}>
            <Text style={styles.postTime}>{post.time} ·</Text>
            <Icon
              name={
                post.audience === "Mạng lưới của bạn"
                  ? "people-outline"
                  : "globe-outline"
              }
              size={12}
              color={colors.muted}
            />
          </View>
        </Pressable>
        <IconButton
          name="ellipsis-horizontal"
          label={`Tùy chọn bài viết của ${post.author}`}
          onPress={() => setOptions(true)}
        />
      </View>

      <View style={styles.postCopy}>
        <Text style={styles.postBody} numberOfLines={expanded ? undefined : 4}>
          {post.content}
        </Text>
        {post.content.length > 170 && (
          <Pressable
            onPress={() => setExpanded(!expanded)}
            hitSlop={8}
            accessibilityRole="button"
          >
            <Text style={styles.readMore}>
              {expanded ? "Thu gọn" : "Xem thêm"}
            </Text>
          </Pressable>
        )}
        {!!post.tag && <Text style={styles.hashtag}>{post.tag}</Text>}
      </View>
      {post.image && (
        <Image
          source={post.image}
          style={styles.postImage}
          resizeMode="cover"
          accessibilityLabel={`Ảnh minh họa bài viết của ${post.author}`}
        />
      )}
      <View style={styles.engagement}>
        <View style={[styles.inline, styles.tinyGap]}>
          <View style={styles.likeBubble}>
            <Icon name="heart" size={11} color="#fff" />
          </View>
          <Text style={styles.engagementText}>{post.likes} lượt thích</Text>
        </View>
        <Pressable
          onPress={() => setCommentsOpen(true)}
          accessibilityRole="button"
        >
          <Text style={styles.engagementText}>
            {post.comments + comments.length} bình luận
          </Text>
        </Pressable>
      </View>
      <View style={styles.postActions}>
        <Pressable
          onPress={() => toggleLike(post.id)}
          style={styles.postAction}
          accessibilityRole="button"
          accessibilityLabel={
            post.liked ? "Bỏ thích bài viết" : "Thích bài viết"
          }
          accessibilityState={{ selected: post.liked }}
        >
          <Icon
            name={post.liked ? "heart" : "heart-outline"}
            size={20}
            color={post.liked ? colors.primary : colors.muted}
          />
          <Text style={[styles.actionText, post.liked && styles.redText]}>
            Thích
          </Text>
        </Pressable>
        <Pressable
          onPress={() => setCommentsOpen(true)}
          style={styles.postAction}
          accessibilityRole="button"
          accessibilityLabel="Bình luận bài viết"
        >
          <Icon name="chatbubble-outline" size={19} color={colors.muted} />
          <Text style={styles.actionText}>Bình luận</Text>
        </Pressable>
        <Pressable
          onPress={() => toggleSavePost(post.id)}
          style={styles.postAction}
          accessibilityRole="button"
          accessibilityLabel={post.saved ? "Bỏ lưu bài viết" : "Lưu bài viết"}
          accessibilityState={{ selected: post.saved }}
        >
          <Icon
            name={post.saved ? "bookmark" : "bookmark-outline"}
            size={19}
            color={post.saved ? colors.primary : colors.muted}
          />
          <Text style={[styles.actionText, post.saved && styles.redText]}>
            {post.saved ? "Đã lưu" : "Lưu"}
          </Text>
        </Pressable>
      </View>

      <Modal
        visible={options}
        transparent
        animationType="fade"
        onRequestClose={() => setOptions(false)}
      >
        <Pressable
          style={styles.modalBackdrop}
          onPress={() => setOptions(false)}
          accessibilityLabel="Đóng tùy chọn"
        >
          <Pressable style={styles.bottomSheet} onPress={() => {}}>
            <View style={styles.sheetHandle} />
            <Text style={styles.sheetTitle}>Tùy chọn bài viết</Text>
            <Pressable
              style={styles.optionRow}
              onPress={() => {
                toggleSavePost(post.id);
                setOptions(false);
              }}
              accessibilityRole="button"
            >
              <Icon
                name={post.saved ? "bookmark" : "bookmark-outline"}
                size={23}
              />
              <Text style={styles.optionText}>
                {post.saved ? "Bỏ lưu bài viết" : "Lưu để đọc sau"}
              </Text>
            </Pressable>
            <Pressable
              style={styles.optionRow}
              onPress={() => {
                setOptions(false);
                onHide();
                showToast("Đã ẩn bài viết khỏi bảng tin này.");
              }}
              accessibilityRole="button"
            >
              <Icon name="eye-off-outline" size={23} />
              <Text style={styles.optionText}>Ẩn bài viết này</Text>
            </Pressable>
            <Button
              label="Đóng"
              variant="secondary"
              onPress={() => setOptions(false)}
            />
          </Pressable>
        </Pressable>
      </Modal>
      <Modal
        visible={commentsOpen}
        transparent
        animationType="slide"
        onRequestClose={() => setCommentsOpen(false)}
      >
        <KeyboardAvoidingView
          style={styles.modalBackdrop}
          behavior={Platform.OS === "ios" ? "padding" : undefined}
        >
          <Pressable
            style={styles.modalDismiss}
            onPress={() => setCommentsOpen(false)}
            accessibilityLabel="Đóng bình luận"
          />
          <View style={styles.bottomSheet}>
            <View style={styles.sheetHandle} />
            <View style={styles.between}>
              <Text style={styles.sheetTitle}>Cùng trò chuyện</Text>
              <IconButton
                name="close"
                label="Đóng bình luận"
                onPress={() => setCommentsOpen(false)}
              />
            </View>
            <Text style={styles.commentContext} numberOfLines={2}>
              {post.content}
            </Text>
            {comments.length ? (
              comments.slice(-3).map((text, index) => (
                <View key={`${index}-${text}`} style={styles.commentRow}>
                  <Avatar person={profile} size={34} />
                  <View style={styles.commentBubble}>
                    <Text style={styles.commentName}>{profile.name}</Text>
                    <Text style={styles.commentCopy}>{text}</Text>
                  </View>
                </View>
              ))
            ) : (
              <Text style={styles.commentPrompt}>
                Bạn có góc nhìn nào muốn chia sẻ?
              </Text>
            )}
            <View style={styles.commentComposer}>
              <View style={styles.flex}>
                <Input
                  value={comment}
                  onChangeText={setComment}
                  placeholder="Viết bình luận của bạn..."
                  accessibilityLabel="Nội dung bình luận"
                  multiline
                  maxLength={500}
                />
              </View>
              <IconButton
                name="arrow-up-circle"
                label="Gửi bình luận mẫu"
                active={!!comment.trim()}
                onPress={() => {
                  if (!comment.trim()) return;
                  setComments((items) => [...items, comment.trim()]);
                  setComment("");
                }}
              />
            </View>
          </View>
        </KeyboardAvoidingView>
      </Modal>
    </Card>
  );
}

export function FeedScreen() {
  const { profile, posts, people, notices } = useDemo();
  const [filter, setFilter] = useState("Dành cho bạn");
  const [hidden, setHidden] = useState<string[]>([]);
  const unread = notices.filter((notice) => !notice.read).length;
  const visible = posts.filter(
    (post) =>
      !hidden.includes(post.id) &&
      (filter === "Dành cho bạn" ||
        post.company ||
        post.authorId === profile.id ||
        people.some(
          (person) => person.id === post.authorId && person.following,
        )),
  );
  return (
    <Screen contentStyle={styles.screenContent}>
      <Header
        brand
        right={
          <View style={styles.inline}>
            <IconButton
              name="notifications-outline"
              label="Thông báo"
              badge={unread}
              onPress={() => router.push("/notifications")}
            />
            <Pressable
              onPress={() => router.push("/(tabs)/profile")}
              accessibilityRole="button"
              accessibilityLabel="Mở hồ sơ của bạn"
            >
              <Avatar person={profile} size={36} />
            </Pressable>
          </View>
        }
      />
      <Card style={styles.greetingCard}>
        <View style={styles.between}>
          <Text style={styles.eyebrow}>MỖI NGÀY MỘT BƯỚC TIẾN</Text>
          <View style={styles.greetingIcon}>
            <Icon name="sparkles" size={20} color={colors.primary} />
          </View>
        </View>
        <Text style={styles.greetingTitle}>
          Kết nối hôm nay.{`\n`}Mở lối ngày mai.
        </Text>
        <Pressable
          onPress={() => router.push("/(tabs)/jobs")}
          style={styles.greetingLink}
          accessibilityRole="button"
        >
          <Text style={styles.greetingLinkText}>
            Khám phá cơ hội dành cho bạn
          </Text>
          <Icon name="arrow-forward" size={17} color={colors.primary} />
        </Pressable>
      </Card>
      <Card style={styles.composerCard}>
        <Pressable
          style={styles.composerTop}
          onPress={() => router.push("/compose")}
          accessibilityRole="button"
          accessibilityLabel="Tạo bài viết mới"
        >
          <Avatar person={profile} size={42} />
          <View style={styles.composerPlaceholder}>
            <Text style={styles.composerPlaceholderText}>
              Bạn đang nghĩ về điều gì?
            </Text>
            <Icon name="create-outline" size={21} color={colors.muted} />
          </View>
        </Pressable>
        <View style={styles.composerBottom}>
          <Pressable
            style={styles.composerShortcut}
            onPress={() => router.push("/compose")}
            accessibilityRole="button"
          >
            <Icon name="image-outline" size={18} color={colors.success} />
            <Text style={styles.composerShortcutText}>Chia sẻ câu chuyện</Text>
          </Pressable>
          <View style={styles.shortcutDivider} />
          <Pressable
            style={styles.composerShortcut}
            onPress={() => router.push("/(tabs)/jobs")}
            accessibilityRole="button"
          >
            <Icon name="briefcase-outline" size={18} color={colors.primary} />
            <Text style={styles.composerShortcutText}>Tìm cơ hội mới</Text>
          </Pressable>
        </View>
      </Card>
      <View style={styles.feedTabs}>
        {["Dành cho bạn", "Đang theo dõi"].map((label) => (
          <Chip
            key={label}
            label={label}
            selected={filter === label}
            onPress={() => setFilter(label)}
          />
        ))}
      </View>
      {visible.map((post) => (
        <PostCard
          key={post.id}
          post={post}
          onHide={() => setHidden((items) => [...items, post.id])}
        />
      ))}
      {!visible.length && (
        <EmptyState
          icon="newspaper-outline"
          title="Một khoảng trống để bắt đầu"
          description="Kết nối và theo dõi mọi người để khám phá thêm câu chuyện."
          action="Khám phá mạng lưới"
          onAction={() => router.push("/(tabs)/network")}
        />
      )}
      {!!visible.length && (
        <View style={styles.feedEnd}>
          <Icon
            name="checkmark-circle-outline"
            size={21}
            color={colors.success}
          />
          <Text style={styles.feedEndText}>
            Bạn đã xem những câu chuyện mới nhất
          </Text>
        </View>
      )}
    </Screen>
  );
}

export function NetworkScreen() {
  const { people, toggleConnect } = useDemo();
  const [query, setQuery] = useState("");
  const [filter, setFilter] = useState("Gợi ý cho bạn");
  const connected = people.filter((person) => person.connected).length;
  const following = people.filter((person) => person.following).length;
  const list = useMemo(
    () =>
      people.filter(
        (person) =>
          `${person.name} ${person.headline} ${person.company}`
            .toLocaleLowerCase("vi")
            .includes(query.toLocaleLowerCase("vi")) &&
          (filter === "Đã kết nối"
            ? person.connected
            : filter === "Đang theo dõi"
              ? person.following
              : !person.connected),
      ),
    [people, query, filter],
  );
  return (
    <Screen contentStyle={styles.screenContent}>
      <Header
        title="Mạng lưới"
        subtitle="Cùng học hỏi. Cùng tiến xa."
        right={
          <IconButton
            name="person-add-outline"
            label="Xem gợi ý kết nối"
            onPress={() => setFilter("Gợi ý cho bạn")}
          />
        }
      />
      <Card style={styles.networkSummary}>
        <View style={styles.networkSummaryIcon}>
          <Icon name="people" size={25} color={colors.primary} />
        </View>
        <View style={styles.summaryCount}>
          <Text style={styles.summaryNumber}>{connected}</Text>
          <Text style={styles.summaryLabel}>Kết nối</Text>
        </View>
        <View style={styles.summaryDivider} />
        <View style={styles.summaryCount}>
          <Text style={styles.summaryNumber}>{following}</Text>
          <Text style={styles.summaryLabel}>Đang theo dõi</Text>
        </View>
      </Card>
      <Input
        icon="search-outline"
        placeholder="Tìm người, chuyên môn, công ty..."
        value={query}
        onChangeText={setQuery}
        accessibilityLabel="Tìm kiếm người trong mạng lưới"
      />
      <View style={styles.networkTabs}>
        {["Gợi ý cho bạn", "Đã kết nối", "Đang theo dõi"].map((label) => (
          <Chip
            key={label}
            label={label}
            small
            selected={filter === label}
            onPress={() => setFilter(label)}
          />
        ))}
      </View>
      <View style={styles.between}>
        <Text style={styles.sectionHeading}>
          {filter === "Gợi ý cho bạn" ? "Những người bạn có thể biết" : filter}
        </Text>
        <Text style={styles.resultCount}>{list.length} người</Text>
      </View>
      <View style={styles.peopleGrid}>
        {list.map((person, index) => (
          <Card key={person.id} style={styles.personCard}>
            <Pressable
              onPress={() =>
                router.push({
                  pathname: "/people/[id]",
                  params: { id: person.id },
                })
              }
              accessibilityRole="button"
              accessibilityLabel={`Xem hồ sơ ${person.name}`}
            >
              <View
                style={[
                  styles.personCover,
                  index % 3 === 1 && styles.personCoverBlue,
                  index % 3 === 2 && styles.personCoverGreen,
                ]}
              >
                <View style={styles.coverCircle} />
              </View>
              <View style={styles.personCardAvatar}>
                <Avatar person={person} size={62} />
              </View>
              <View style={styles.personIdentity}>
                <Text style={styles.personName} numberOfLines={2}>
                  {person.name}
                </Text>
                <Text style={styles.personHeadline} numberOfLines={2}>
                  {person.headline}
                </Text>
                <Text style={styles.personCompany} numberOfLines={1}>
                  {person.company}
                </Text>
              </View>
            </Pressable>
            <View style={styles.personFooter}>
              <View style={[styles.inline, styles.tinyGap]}>
                <Icon name="people-outline" size={13} color={colors.muted} />
                <Text style={styles.mutualText}>
                  {person.mutual} kết nối chung
                </Text>
              </View>
              <Button
                label={person.connected ? "Đã kết nối" : "Kết nối"}
                icon={person.connected ? "checkmark" : "add"}
                variant={person.connected ? "secondary" : "outline"}
                onPress={() => toggleConnect(person.id)}
                style={styles.connectButton}
              />
            </View>
          </Card>
        ))}
      </View>
      {!list.length && (
        <EmptyState
          icon="people-outline"
          title={
            query
              ? "Chưa tìm thấy người phù hợp"
              : "Những kết nối mới đang chờ bạn"
          }
          description={
            query
              ? "Thử tìm bằng tên hoặc chuyên môn khác."
              : "Khám phá những gương mặt mới và mở rộng mạng lưới của bạn."
          }
          action={query ? "Xóa tìm kiếm" : "Xem gợi ý"}
          onAction={() => {
            setQuery("");
            setFilter("Gợi ý cho bạn");
          }}
        />
      )}
    </Screen>
  );
}

export function PersonScreen() {
  const { id } = useLocalSearchParams<{ id: string }>();
  const { people, profile, toggleConnect, toggleFollow, posts } = useDemo();
  const person =
    people.find((item) => item.id === id) ??
    (profile.id === id ? profile : undefined);
  if (!person)
    return (
      <Screen>
        <Header title="Hồ sơ" back />
        <EmptyState
          icon="person-outline"
          title="Không tìm thấy hồ sơ"
          description="Trở lại mạng lưới để khám phá những kết nối khác."
          action="Về mạng lưới"
          onAction={() => router.replace("/(tabs)/network")}
        />
      </Screen>
    );
  const personPosts = posts.filter((post) => post.authorId === person.id);
  const own = person.id === profile.id;
  return (
    <Screen contentStyle={styles.screenContent}>
      <Header title="Hồ sơ cá nhân" back />
      <Card style={styles.profileCard}>
        <View style={styles.profileCover}>
          <View style={styles.profileCoverRing} />
          <View style={styles.profileCoverRingSmall} />
          <Text style={styles.coverWordmark}>KẾT NỐI ĐỂ TIẾN XA</Text>
        </View>
        <View style={styles.profileIdentity}>
          <View style={styles.profileAvatar}>
            <Avatar person={person} size={90} />
          </View>
          <View style={styles.profileIdentityBadge}>
            <Icon
              name="shield-checkmark-outline"
              size={16}
              color={colors.primary}
            />
            <Text style={styles.profileIdentityBadgeText}>
              Thành viên Aresa
            </Text>
          </View>
          <Text style={styles.profileName}>{person.name}</Text>
          <Text style={styles.profileHeadline}>{person.headline}</Text>
          <Text style={styles.profileCompany}>{person.company}</Text>
          <View style={[styles.inline, styles.profileLocation]}>
            <Icon name="location-outline" size={15} color={colors.muted} />
            <Text style={styles.profileLocationText}>{person.location}</Text>
          </View>
          <View style={[styles.inline, styles.profileMutual]}>
            <Icon name="people-outline" size={16} color={colors.primary} />
            <Text style={styles.profileMutualText}>
              {person.mutual} kết nối chung
            </Text>
          </View>
          {own ? (
            <Button
              label="Xem hồ sơ của bạn"
              icon="person-outline"
              onPress={() => router.push("/(tabs)/profile")}
            />
          ) : (
            <>
              <View style={styles.profileActions}>
                <Button
                  label={person.connected ? "Đã kết nối" : "Kết nối"}
                  icon={person.connected ? "checkmark" : "add"}
                  onPress={() => toggleConnect(person.id)}
                  variant={person.connected ? "secondary" : "primary"}
                  style={styles.flex}
                />
                <Button
                  label="Nhắn tin"
                  icon="chatbubble-outline"
                  variant="outline"
                  onPress={() =>
                    router.push({
                      pathname: "/conversation/[id]",
                      params: { id: person.id },
                    })
                  }
                  style={styles.flex}
                />
              </View>
              <Pressable
                style={styles.followLink}
                accessibilityRole="button"
                accessibilityState={{ selected: person.following }}
                onPress={() => toggleFollow(person.id)}
              >
                <Icon
                  name={
                    person.following
                      ? "checkmark-circle-outline"
                      : "add-circle-outline"
                  }
                  size={17}
                  color={colors.muted}
                />
                <Text style={styles.followText}>
                  {person.following ? "Đang theo dõi" : "Theo dõi hoạt động"}
                </Text>
              </Pressable>
            </>
          )}
        </View>
      </Card>
      <Card>
        <SectionTitle title="Giới thiệu" />
        <Text style={styles.aboutCopy}>{person.about}</Text>
      </Card>
      <Card>
        <SectionTitle title="Kỹ năng nổi bật" />
        <View style={styles.skillList}>
          {person.skills.map((skill) => (
            <Chip label={skill} key={skill} />
          ))}
        </View>
      </Card>
      <Card>
        <SectionTitle title="Kinh nghiệm" />
        <View style={styles.experienceRow}>
          <CompanyLogo name={person.company} size={44} />
          <View style={styles.flex}>
            <Text style={styles.experienceTitle}>{person.headline}</Text>
            <Text style={styles.experienceCompany}>{person.company}</Text>
            <Text style={styles.experienceTime}>2024 – Hiện tại</Text>
            <Text style={styles.experienceDescription}>
              Cùng đội ngũ xây dựng sản phẩm và chia sẻ kinh nghiệm chuyên môn
              mỗi ngày.
            </Text>
          </View>
        </View>
      </Card>
      <SectionTitle title="Hoạt động gần đây" />
      {personPosts.length ? (
        personPosts.slice(0, 2).map((post) => (
          <Card key={post.id}>
            <Text style={styles.activityTime}>{post.time} · Bài viết</Text>
            <Text style={styles.activityCopy} numberOfLines={4}>
              {post.content}
            </Text>
            {post.image && (
              <Image
                source={post.image}
                style={styles.activityImage}
                resizeMode="cover"
                accessibilityLabel={`Ảnh trong bài đăng của ${person.name}`}
              />
            )}
            <View style={[styles.inline, styles.tinyGap]}>
              <Icon name="heart-outline" size={14} color={colors.muted} />
              <Text style={styles.activityTime}>
                {post.likes} lượt thích · {post.comments} bình luận
              </Text>
            </View>
          </Card>
        ))
      ) : (
        <Card>
          <View style={styles.quietActivity}>
            <Icon name="newspaper-outline" size={24} color={colors.muted} />
            <Text style={styles.quietActivityTitle}>
              Những câu chuyện sẽ sớm xuất hiện
            </Text>
            <Text style={styles.quietActivityCopy}>
              Theo dõi để xem các chia sẻ mới từ {person.name}.
            </Text>
          </View>
        </Card>
      )}
    </Screen>
  );
}

export function ComposeScreen() {
  const { profile, addPost, showToast } = useDemo();
  const [content, setContent] = useState("");
  const [audience, setAudience] = useState("Công khai");
  const [preview, setPreview] = useState(false);
  const [audienceOpen, setAudienceOpen] = useState(false);
  const publish = () => {
    if (!content.trim()) return;
    addPost(content.trim(), audience);
    showToast("Đã thêm bài viết vào bảng tin mẫu.");
    router.replace("/(tabs)");
  };
  return (
    <Screen contentStyle={styles.screenContent}>
      <Header
        title="Chia sẻ bài viết"
        back
        right={
          <Button
            label="Đăng"
            onPress={publish}
            disabled={!content.trim()}
            style={styles.publishButton}
          />
        }
      />
      <View style={styles.composeIdentity}>
        <Avatar person={profile} size={48} />
        <View style={styles.flex}>
          <Text style={styles.composeName}>{profile.name}</Text>
          <Pressable
            onPress={() => setAudienceOpen(true)}
            style={styles.audienceButton}
            accessibilityRole="button"
            accessibilityLabel="Chọn đối tượng xem bài viết"
          >
            <Icon
              name={
                audience === "Công khai" ? "globe-outline" : "people-outline"
              }
              size={13}
              color={colors.muted}
            />
            <Text style={styles.audienceText}>{audience}</Text>
            <Icon name="chevron-down" size={12} color={colors.muted} />
          </Pressable>
        </View>
      </View>
      <TextInput
        value={content}
        onChangeText={setContent}
        style={styles.composeInput}
        placeholder="Một câu chuyện, một góc nhìn hay một cơ hội mới..."
        placeholderTextColor="#969ba5"
        multiline
        maxLength={3000}
        textAlignVertical="top"
        accessibilityLabel="Nội dung bài viết"
        autoFocus={false}
      />
      <View style={styles.between}>
        <Text style={styles.composeHint}>
          Câu chuyện của bạn có thể truyền cảm hứng.
        </Text>
        <Text style={styles.characterCount}>{content.length}/3000</Text>
      </View>
      <View style={styles.composeDivider} />
      <Card style={styles.writingPrompt}>
        <View style={styles.inline}>
          <Icon name="bulb-outline" size={20} color={colors.warning} />
          <Text style={styles.writingPromptTitle}>
            Chưa biết bắt đầu từ đâu?
          </Text>
        </View>
        <Text style={styles.writingPromptCopy}>
          Một điều bạn vừa học được. Một người đồng đội đáng quý. Một trải
          nghiệm muốn chia sẻ.
        </Text>
      </Card>
      <Button
        label={preview ? "Tiếp tục chỉnh sửa" : "Xem trước bài viết"}
        icon={preview ? "create-outline" : "eye-outline"}
        variant="outline"
        onPress={() => setPreview(!preview)}
        disabled={!content.trim()}
      />
      {preview && (
        <Card>
          <View style={styles.composeIdentity}>
            <Avatar person={profile} size={40} />
            <View style={styles.flex}>
              <Text style={styles.composeName}>{profile.name}</Text>
              <Text style={styles.postTime}>Vừa xong · {audience}</Text>
            </View>
          </View>
          <Text style={styles.previewCopy}>{content}</Text>
        </Card>
      )}
      <Modal
        visible={audienceOpen}
        transparent
        animationType="fade"
        onRequestClose={() => setAudienceOpen(false)}
      >
        <Pressable
          style={styles.modalBackdrop}
          onPress={() => setAudienceOpen(false)}
        >
          <Pressable style={styles.bottomSheet} onPress={() => {}}>
            <View style={styles.sheetHandle} />
            <Text style={styles.sheetTitle}>Ai có thể xem bài viết?</Text>
            {["Công khai", "Mạng lưới của bạn"].map((label) => (
              <Pressable
                key={label}
                onPress={() => {
                  setAudience(label);
                  setAudienceOpen(false);
                }}
                style={styles.optionRow}
                accessibilityRole="radio"
                accessibilityState={{ checked: audience === label }}
              >
                <Icon
                  name={
                    label === "Công khai" ? "globe-outline" : "people-outline"
                  }
                  size={23}
                />
                <Text style={[styles.optionText, styles.flex]}>{label}</Text>
                <Icon
                  name={
                    audience === label ? "radio-button-on" : "radio-button-off"
                  }
                  size={22}
                  color={audience === label ? colors.primary : colors.muted}
                />
              </Pressable>
            ))}
          </Pressable>
        </Pressable>
      </Modal>
    </Screen>
  );
}

export function NotificationsScreen() {
  const { notices, markNoticeRead, markAllNoticesRead } = useDemo();
  const [filter, setFilter] = useState("Tất cả");
  const unread = notices.filter((notice) => !notice.read).length;
  const visible = notices.filter(
    (notice) => filter === "Tất cả" || !notice.read,
  );
  return (
    <Screen contentStyle={styles.screenContent}>
      <Header
        title="Thông báo"
        subtitle={
          unread
            ? `${unread} cập nhật đang chờ bạn`
            : "Bạn đã xem tất cả cập nhật"
        }
        back
        right={
          <IconButton
            name="checkmark-done-outline"
            label="Đánh dấu tất cả đã đọc"
            onPress={markAllNoticesRead}
          />
        }
      />
      <View style={styles.feedTabs}>
        {["Tất cả", "Chưa đọc"].map((label) => (
          <Chip
            label={label}
            key={label}
            selected={filter === label}
            onPress={() => setFilter(label)}
          />
        ))}
      </View>
      {!!visible.length && (
        <Text style={styles.noticeGroupLabel}>CẬP NHẬT GẦN ĐÂY</Text>
      )}
      <View style={styles.noticeList}>
        {visible.map((notice, index) => (
          <Pressable
            key={notice.id}
            style={[styles.noticeCard, !notice.read && styles.noticeUnread]}
            onPress={() => markNoticeRead(notice.id)}
            accessibilityRole="button"
            accessibilityLabel={`${notice.title}. ${notice.read ? "Đã đọc" : "Chưa đọc"}`}
          >
            <View
              style={[
                styles.noticeIcon,
                index % 3 === 1 && styles.noticeIconBlue,
                index % 3 === 2 && styles.noticeIconGreen,
              ]}
            >
              <Icon
                name={
                  index % 3 === 0
                    ? "briefcase-outline"
                    : index % 3 === 1
                      ? "people-outline"
                      : "chatbubble-outline"
                }
                size={23}
                color={
                  index % 3 === 0
                    ? colors.primary
                    : index % 3 === 1
                      ? "#3b68ad"
                      : colors.success
                }
              />
            </View>
            <View style={styles.flex}>
              <Text
                style={[
                  styles.noticeTitle,
                  !notice.read && styles.noticeTitleUnread,
                ]}
              >
                {notice.title}
              </Text>
              <Text style={styles.noticeDescription}>{notice.description}</Text>
              <Text style={styles.noticeTime}>{notice.time}</Text>
            </View>
            {!notice.read && <View style={styles.unreadDot} />}
          </Pressable>
        ))}
      </View>
      {!visible.length && (
        <EmptyState
          icon="notifications-off-outline"
          title="Bạn đã cập nhật hết rồi"
          description="Những kết nối, tin nhắn và cơ hội mới sẽ xuất hiện tại đây."
        />
      )}
    </Screen>
  );
}

const styles = StyleSheet.create({
  screenContent: { gap: 18, paddingHorizontal: 16, paddingBottom: 24 },
  flex: { flex: 1, minWidth: 0 },
  inline: { flexDirection: "row", alignItems: "center", gap: 8 },
  tinyGap: { gap: 4 },
  between: {
    flexDirection: "row",
    alignItems: "center",
    justifyContent: "space-between",
    gap: 8,
  },
  redText: { color: colors.primary },
  greetingCard: {
    backgroundColor: colors.soft,
    borderColor: "#ffe0e5",
    padding: 19,
    gap: 11,
  },
  eyebrow: {
    fontSize: 10,
    letterSpacing: 1.35,
    fontWeight: "700",
    color: colors.primaryDark,
  },
  greetingIcon: {
    width: 34,
    height: 34,
    borderRadius: 11,
    backgroundColor: "#fff",
    alignItems: "center",
    justifyContent: "center",
  },
  greetingTitle: {
    color: colors.ink,
    fontSize: 27,
    fontWeight: "800",
    letterSpacing: -0.75,
    lineHeight: 34,
  },
  greetingLink: {
    flexDirection: "row",
    alignItems: "center",
    gap: 7,
    paddingTop: 3,
  },
  greetingLinkText: {
    color: colors.primaryDark,
    fontSize: 12,
    fontWeight: "600",
    flexShrink: 1,
  },
  composerCard: { padding: 14, gap: 13 },
  composerTop: { flexDirection: "row", gap: 10, alignItems: "center" },
  composerPlaceholder: {
    flex: 1,
    minWidth: 0,
    minHeight: 44,
    borderRadius: 10,
    paddingHorizontal: 12,
    backgroundColor: colors.background,
    flexDirection: "row",
    alignItems: "center",
    justifyContent: "space-between",
    gap: 5,
  },
  composerPlaceholderText: { fontSize: 13, color: colors.muted, flexShrink: 1 },
  composerBottom: {
    flexDirection: "row",
    justifyContent: "space-between",
    alignItems: "center",
    gap: 10,
    borderTopWidth: 1,
    borderTopColor: colors.border,
    paddingTop: 11,
  },
  composerShortcut: {
    flexDirection: "row",
    gap: 6,
    alignItems: "center",
    flexShrink: 1,
    minHeight: 28,
  },
  composerShortcutText: {
    fontSize: 12,
    fontWeight: "500",
    color: colors.muted,
    flexShrink: 1,
  },
  shortcutDivider: { width: 1, height: 18, backgroundColor: colors.border },
  feedTabs: { flexDirection: "row", gap: 8 },
  postCard: { padding: 0, overflow: "hidden" },
  postHeader: {
    flexDirection: "row",
    alignItems: "flex-start",
    padding: 15,
    gap: 10,
  },
  authorAvatar: { paddingTop: 2 },
  authorText: { flex: 1, minWidth: 0, gap: 3 },
  authorName: {
    fontSize: 14,
    fontWeight: "700",
    color: colors.ink,
    flexShrink: 1,
    lineHeight: 19,
  },
  authorHeadline: { fontSize: 12, color: colors.muted, lineHeight: 17 },
  postTime: { fontSize: 11, color: colors.muted, lineHeight: 16 },
  postCopy: { paddingHorizontal: 15, paddingBottom: 13, gap: 5 },
  postBody: { color: colors.ink, fontSize: 15, lineHeight: 23 },
  readMore: {
    color: colors.muted,
    fontSize: 12,
    fontWeight: "600",
    paddingTop: 2,
  },
  hashtag: {
    color: colors.primaryDark,
    fontSize: 12,
    fontWeight: "500",
    paddingTop: 5,
  },
  postImage: {
    width: "100%",
    aspectRatio: 1.55,
    backgroundColor: colors.background,
  },
  engagement: {
    paddingHorizontal: 15,
    paddingVertical: 12,
    flexDirection: "row",
    alignItems: "center",
    justifyContent: "space-between",
    gap: 8,
  },
  likeBubble: {
    backgroundColor: colors.primary,
    width: 19,
    height: 19,
    borderRadius: 10,
    justifyContent: "center",
    alignItems: "center",
    marginRight: 2,
  },
  engagementText: { fontSize: 12, color: colors.muted },
  postActions: {
    borderTopWidth: 1,
    borderTopColor: colors.border,
    flexDirection: "row",
    alignItems: "center",
    paddingHorizontal: 6,
    paddingVertical: 4,
  },
  postAction: {
    flex: 1,
    alignItems: "center",
    justifyContent: "center",
    flexDirection: "row",
    gap: 6,
    paddingVertical: 12,
    minHeight: 44,
  },
  actionText: { fontSize: 12, fontWeight: "600", color: colors.muted },
  feedEnd: {
    flexDirection: "row",
    alignItems: "center",
    justifyContent: "center",
    gap: 8,
    paddingVertical: 15,
  },
  feedEndText: { color: colors.muted, fontSize: 11, flexShrink: 1 },
  modalBackdrop: {
    flex: 1,
    backgroundColor: "#10132180",
    justifyContent: "flex-end",
  },
  modalDismiss: { flex: 1 },
  bottomSheet: {
    backgroundColor: colors.surface,
    paddingHorizontal: 22,
    paddingTop: 12,
    paddingBottom: 30,
    borderTopLeftRadius: 24,
    borderTopRightRadius: 24,
    gap: 16,
    width: "100%",
    maxWidth: 520,
    alignSelf: "center",
  },
  sheetHandle: {
    width: 36,
    height: 4,
    backgroundColor: "#d5d8df",
    borderRadius: 2,
    alignSelf: "center",
    marginBottom: 4,
  },
  sheetTitle: {
    color: colors.ink,
    fontSize: 19,
    fontWeight: "700",
    flexShrink: 1,
  },
  optionRow: {
    flexDirection: "row",
    alignItems: "center",
    gap: 13,
    paddingVertical: 13,
  },
  optionText: { color: colors.ink, fontSize: 15, fontWeight: "500" },
  commentContext: {
    color: colors.muted,
    fontSize: 13,
    lineHeight: 20,
    padding: 13,
    backgroundColor: colors.background,
    borderRadius: 10,
  },
  commentRow: { flexDirection: "row", alignItems: "flex-start", gap: 9 },
  commentBubble: {
    flex: 1,
    borderRadius: 11,
    padding: 11,
    gap: 5,
    backgroundColor: colors.background,
  },
  commentName: { color: colors.ink, fontSize: 12, fontWeight: "700" },
  commentCopy: { color: colors.ink, fontSize: 14, lineHeight: 21 },
  commentPrompt: { color: colors.muted, fontSize: 13, paddingVertical: 6 },
  commentComposer: { flexDirection: "row", gap: 6, alignItems: "center" },
  networkSummary: {
    flexDirection: "row",
    alignItems: "center",
    gap: 11,
    padding: 17,
  },
  networkSummaryIcon: {
    width: 45,
    height: 45,
    backgroundColor: colors.soft,
    borderRadius: 12,
    justifyContent: "center",
    alignItems: "center",
  },
  summaryCount: { flex: 1, alignItems: "center", gap: 3 },
  summaryNumber: {
    color: colors.ink,
    fontSize: 24,
    fontWeight: "700",
    letterSpacing: -0.6,
  },
  summaryLabel: { color: colors.muted, fontSize: 11 },
  summaryDivider: { height: 32, width: 1, backgroundColor: colors.border },
  networkTabs: { flexDirection: "row", flexWrap: "wrap", gap: 6 },
  sectionHeading: {
    color: colors.ink,
    fontSize: 17,
    fontWeight: "700",
    letterSpacing: -0.4,
    flex: 1,
  },
  resultCount: { fontSize: 11, color: colors.muted },
  peopleGrid: { flexDirection: "row", flexWrap: "wrap", gap: 12 },
  personCard: {
    width: "48%",
    flexGrow: 1,
    maxWidth: "49%",
    padding: 0,
    overflow: "hidden",
    gap: 0,
  },
  personCover: { height: 51, backgroundColor: "#f5dce1", overflow: "hidden" },
  personCoverBlue: { backgroundColor: "#dde6f2" },
  personCoverGreen: { backgroundColor: "#dce9e4" },
  coverCircle: {
    width: 100,
    height: 100,
    borderRadius: 50,
    borderWidth: 15,
    borderColor: "#ffffff55",
    position: "absolute",
    right: -17,
    top: -33,
  },
  personCardAvatar: {
    marginTop: -25,
    marginLeft: 12,
    alignSelf: "flex-start",
    backgroundColor: "#fff",
    borderWidth: 3,
    borderColor: "#fff",
    borderRadius: 38,
  },
  personIdentity: {
    paddingHorizontal: 12,
    paddingTop: 8,
    gap: 5,
    minHeight: 97,
  },
  personName: {
    color: colors.ink,
    fontSize: 15,
    lineHeight: 20,
    fontWeight: "700",
  },
  personHeadline: {
    color: colors.muted,
    fontSize: 12,
    lineHeight: 17,
    minHeight: 34,
  },
  personCompany: { color: colors.muted, fontSize: 11, lineHeight: 16 },
  personFooter: { padding: 12, gap: 11 },
  mutualText: { color: colors.muted, fontSize: 10, flexShrink: 1 },
  connectButton: { minHeight: 44, paddingHorizontal: 8, paddingVertical: 8 },
  profileCard: { padding: 0, overflow: "hidden" },
  profileCover: {
    height: 116,
    backgroundColor: "#f1cbd2",
    position: "relative",
    overflow: "hidden",
  },
  profileCoverRing: {
    width: 170,
    height: 170,
    borderRadius: 90,
    borderWidth: 26,
    borderColor: "#ffffff50",
    position: "absolute",
    right: -18,
    top: -29,
  },
  profileCoverRingSmall: {
    width: 105,
    height: 105,
    borderRadius: 60,
    borderWidth: 16,
    borderColor: "#ffffff35",
    position: "absolute",
    right: 116,
    top: -72,
  },
  coverWordmark: {
    fontSize: 8,
    letterSpacing: 1.9,
    color: "#ab5366",
    fontWeight: "700",
    position: "absolute",
    top: 29,
    left: 22,
  },
  profileIdentity: { paddingHorizontal: 18, paddingBottom: 18, gap: 7 },
  profileAvatar: {
    borderColor: "#fff",
    borderWidth: 5,
    borderRadius: 55,
    alignSelf: "flex-start",
    marginTop: -43,
    marginBottom: 3,
  },
  profileIdentityBadge: {
    flexDirection: "row",
    alignItems: "center",
    gap: 5,
    position: "absolute",
    top: 13,
    right: 18,
  },
  profileIdentityBadgeText: {
    color: colors.primaryDark,
    fontSize: 9,
    fontWeight: "600",
  },
  profileName: {
    fontSize: 25,
    fontWeight: "800",
    letterSpacing: -0.7,
    lineHeight: 32,
    color: colors.ink,
  },
  profileHeadline: { color: colors.ink, fontSize: 15, lineHeight: 22 },
  profileCompany: { color: colors.muted, fontSize: 13, lineHeight: 19 },
  profileLocation: { gap: 5, paddingTop: 2 },
  profileLocationText: { color: colors.muted, fontSize: 12, flexShrink: 1 },
  profileMutual: { paddingTop: 5, paddingBottom: 10 },
  profileMutualText: {
    color: colors.primaryDark,
    fontSize: 12,
    fontWeight: "600",
  },
  profileActions: { flexDirection: "row", gap: 9 },
  followLink: {
    flexDirection: "row",
    alignItems: "center",
    justifyContent: "center",
    gap: 6,
    paddingVertical: 10,
  },
  followText: { color: colors.muted, fontSize: 12, fontWeight: "600" },
  aboutCopy: {
    fontSize: 14,
    color: colors.muted,
    lineHeight: 23,
    paddingTop: 11,
  },
  skillList: { flexDirection: "row", flexWrap: "wrap", gap: 7, paddingTop: 12 },
  experienceRow: { flexDirection: "row", gap: 12, paddingTop: 16 },
  experienceTitle: {
    fontSize: 14,
    color: colors.ink,
    lineHeight: 20,
    fontWeight: "700",
  },
  experienceCompany: { fontSize: 13, color: colors.muted, lineHeight: 21 },
  experienceTime: { fontSize: 11, color: colors.muted, lineHeight: 19 },
  experienceDescription: {
    fontSize: 12,
    lineHeight: 20,
    color: colors.muted,
    paddingTop: 7,
  },
  activityTime: { fontSize: 11, color: colors.muted, lineHeight: 17 },
  activityCopy: {
    color: colors.ink,
    fontSize: 13,
    lineHeight: 21,
    paddingVertical: 11,
  },
  activityImage: {
    width: "100%",
    aspectRatio: 1.7,
    borderRadius: 9,
    marginBottom: 11,
    backgroundColor: colors.background,
  },
  quietActivity: { alignItems: "center", gap: 10, paddingVertical: 12 },
  quietActivityTitle: {
    color: colors.ink,
    fontSize: 14,
    fontWeight: "600",
    textAlign: "center",
  },
  quietActivityCopy: {
    color: colors.muted,
    fontSize: 12,
    lineHeight: 20,
    textAlign: "center",
  },
  composeIdentity: { flexDirection: "row", alignItems: "center", gap: 12 },
  composeName: {
    color: colors.ink,
    fontSize: 15,
    fontWeight: "700",
    lineHeight: 23,
  },
  audienceButton: {
    flexDirection: "row",
    alignItems: "center",
    gap: 5,
    borderWidth: 1,
    borderColor: colors.border,
    borderRadius: 6,
    paddingHorizontal: 8,
    paddingVertical: 5,
    alignSelf: "flex-start",
    marginTop: 5,
  },
  audienceText: { fontSize: 11, color: colors.muted },
  composeInput: {
    minHeight: 240,
    paddingVertical: 15,
    color: colors.ink,
    fontSize: 18,
    lineHeight: 29,
    borderWidth: 0,
  },
  composeHint: { fontSize: 11, color: colors.muted, flexShrink: 1 },
  characterCount: { color: colors.muted, fontSize: 11 },
  composeDivider: { height: 1, backgroundColor: colors.border },
  writingPrompt: {
    backgroundColor: "#fffcf3",
    borderColor: "#f3e7c7",
    gap: 9,
    padding: 16,
  },
  writingPromptTitle: {
    fontSize: 13,
    fontWeight: "700",
    color: colors.ink,
    flexShrink: 1,
  },
  writingPromptCopy: { fontSize: 12, color: colors.muted, lineHeight: 21 },
  publishButton: { minHeight: 36, paddingHorizontal: 16, paddingVertical: 8 },
  previewCopy: {
    color: colors.ink,
    fontSize: 14,
    lineHeight: 23,
    paddingTop: 17,
  },
  noticeGroupLabel: {
    color: colors.muted,
    fontSize: 10,
    fontWeight: "700",
    letterSpacing: 1.4,
    paddingTop: 2,
  },
  noticeList: { gap: 10 },
  noticeCard: {
    flexDirection: "row",
    alignItems: "flex-start",
    gap: 12,
    backgroundColor: "#fff",
    borderRadius: 12,
    padding: 15,
    borderWidth: 1,
    borderColor: colors.border,
  },
  noticeUnread: { backgroundColor: "#fff4f5", borderColor: "#f7dbe0" },
  noticeIcon: {
    width: 43,
    height: 43,
    borderRadius: 12,
    backgroundColor: "#ffe6eb",
    alignItems: "center",
    justifyContent: "center",
  },
  noticeIconBlue: { backgroundColor: "#eaf0fc" },
  noticeIconGreen: { backgroundColor: "#e6f2ec" },
  noticeTitle: {
    color: colors.ink,
    fontSize: 14,
    fontWeight: "500",
    lineHeight: 20,
  },
  noticeTitleUnread: { fontWeight: "700" },
  noticeDescription: {
    color: colors.muted,
    fontSize: 13,
    lineHeight: 19,
    paddingTop: 4,
  },
  noticeTime: { color: colors.muted, fontSize: 11, paddingTop: 9 },
  unreadDot: {
    width: 6,
    height: 6,
    borderRadius: 3,
    marginTop: 7,
    backgroundColor: colors.primary,
  },
});
