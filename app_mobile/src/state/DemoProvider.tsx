import React, {
  createContext,
  useContext,
  useEffect,
  useRef,
  useState,
} from "react";
import {
  Animated,
  Platform,
  Pressable,
  StyleSheet,
  Text,
  View,
} from "react-native";
import {
  demoCompany,
  demoJobs,
  demoNotices,
  demoPeople,
  demoPosts,
  demoProfile,
  demoThreads,
} from "../data/demo";
import { colors, fontFamily } from "../theme";
import type { Company, Person, Role, VerificationStatus } from "../types";

function useDemoState() {
  const [profile, setProfile] = useState(demoProfile);
  const [role, setRole] = useState<Role>("member");
  const [posts, setPosts] = useState(demoPosts);
  const [people, setPeople] = useState(demoPeople);
  const [jobs, setJobs] = useState(demoJobs);
  const [threads, setThreads] = useState(demoThreads);
  const [notices, setNotices] = useState(demoNotices);
  const [company, setCompany] = useState(demoCompany);
  const [appliedJobs, setAppliedJobs] = useState<string[]>([]);
  const [notice, setNotice] = useState<{ id: number; text: string } | null>(
    null,
  );

  const showToast = (text: string) => setNotice({ id: Date.now(), text });
  useEffect(() => {
    if (!notice) return;
    const timer = setTimeout(() => setNotice(null), 3600);
    return () => clearTimeout(timer);
  }, [notice]);

  return {
    profile,
    role,
    posts,
    people,
    jobs,
    threads,
    notices,
    company,
    appliedJobs,
    notice,
    showToast,
    dismissToast: () => setNotice(null),
    toggleLike: (id: string) =>
      setPosts((items) =>
        items.map((p) =>
          p.id === id
            ? { ...p, liked: !p.liked, likes: p.likes + (p.liked ? -1 : 1) }
            : p,
        ),
      ),
    toggleSavePost: (id: string) =>
      setPosts((items) =>
        items.map((p) => (p.id === id ? { ...p, saved: !p.saved } : p)),
      ),
    toggleSaveJob: (id: string) =>
      setJobs((items) =>
        items.map((j) => (j.id === id ? { ...j, saved: !j.saved } : j)),
      ),
    toggleConnect: (id: string) =>
      setPeople((items) =>
        items.map((p) => (p.id === id ? { ...p, connected: !p.connected } : p)),
      ),
    toggleFollow: (id: string) =>
      setPeople((items) =>
        items.map((p) => (p.id === id ? { ...p, following: !p.following } : p)),
      ),
    addPost: (content: string, audience = "Công khai") => {
      if (!content.trim()) return;
      setPosts((items) => [
        {
          id: `local-${Date.now()}`,
          authorId: "me",
          author: role === "company" ? company.name : profile.name,
          company: role === "company",
          avatar: role === "company" ? undefined : profile.avatar,
          headline: role === "company" ? company.industry : profile.headline,
          time: "Vừa xong",
          content: content.trim(),
          audience,
          likes: 0,
          comments: 0,
          liked: false,
          saved: false,
        },
        ...items,
      ]);
      showToast("Đã thêm bài viết vào bản xem thử.");
    },
    markNoticeRead: (id: string) =>
      setNotices((items) =>
        items.map((n) => (n.id === id ? { ...n, read: true } : n)),
      ),
    markAllNoticesRead: () =>
      setNotices((items) => items.map((n) => ({ ...n, read: true }))),
    applyJob: (id: string) => {
      setAppliedJobs((ids) => (ids.includes(id) ? ids : [...ids, id]));
      showToast("Đã lưu bản xem thử ứng tuyển. Chưa gửi hồ sơ.");
    },
    updateProfile: (patch: Partial<Person>) => {
      setProfile((p) => ({ ...p, ...patch }));
      showToast("Đã cập nhật hồ sơ trong bản xem thử.");
    },
    enterAs: (nextRole: Role, name?: string, companyName?: string) => {
      setRole(nextRole);
      if (nextRole === "member" && name?.trim())
        setProfile((p) => ({ ...p, name: name.trim() }));
      if (nextRole === "company" && companyName?.trim())
        setCompany({
          ...demoCompany,
          name: companyName.trim(),
          industry: "",
          location: "",
          about: "",
          verification: "unsubmitted",
        });
    },
    signOut: () => {
      setRole("member");
      showToast("Đã trở về giao diện ứng viên mẫu.");
    },
    updateCompany: (patch: Partial<Company>) =>
      setCompany((c) => ({ ...c, ...patch })),
    setVerification: (verification: VerificationStatus) =>
      setCompany((c) => ({ ...c, verification })),
    sendMessage: (id: string, text: string) => {
      if (!text.trim()) return;
      const message = {
        id: `local-${Date.now()}`,
        text: text.trim(),
        own: true,
        time: new Date().toLocaleTimeString("vi-VN", {
          hour: "2-digit",
          minute: "2-digit",
        }),
      };
      setThreads((items) => {
        if (items.some((t) => t.id === id))
          return items.map((t) =>
            t.id === id
              ? { ...t, unread: 0, messages: [...t.messages, message] }
              : t,
          );
        const person = people.find((p) => p.id === id);
        if (!person) return items;
        return [
          {
            id,
            name: person.name,
            headline: person.headline,
            avatar: person.avatar,
            unread: 0,
            online: false,
            messages: [message],
          },
          ...items,
        ];
      });
    },
  };
}

type DemoState = ReturnType<typeof useDemoState>;
const DemoContext = createContext<DemoState | null>(null);

export function DemoProvider({ children }: { children: React.ReactNode }) {
  const state = useDemoState();
  const fade = useRef(new Animated.Value(0)).current;
  useEffect(() => {
    Animated.timing(fade, {
      toValue: state.notice ? 1 : 0,
      duration: 160,
      useNativeDriver: Platform.OS !== "web",
    }).start();
  }, [state.notice, fade]);
  return (
    <DemoContext.Provider value={state}>
      {children}
      {state.notice && (
        <View pointerEvents="box-none" style={styles.toastContainer}>
          <Animated.View style={[styles.toast, { opacity: fade }]}>
            <Pressable
              onPress={state.dismissToast}
              accessibilityRole="button"
              accessibilityLabel="Đóng thông báo"
            >
              <Text style={styles.toastText} accessibilityRole="alert">
                {state.notice.text}
              </Text>
            </Pressable>
          </Animated.View>
        </View>
      )}
    </DemoContext.Provider>
  );
}

export function useDemo() {
  const context = useContext(DemoContext);
  if (!context) throw new Error("DemoProvider is required.");
  return context;
}

const styles = StyleSheet.create({
  toastContainer: {
    position: "absolute",
    left: 20,
    right: 20,
    bottom: 98,
    alignItems: "center",
    zIndex: 100,
  },
  toast: {
    backgroundColor: colors.ink,
    maxWidth: 420,
    borderRadius: 12,
    paddingVertical: 15,
    paddingHorizontal: 19,
    shadowColor: "#000",
    shadowOpacity: 0.15,
    shadowRadius: 10,
    elevation: 8,
  },
  toastText: {
    color: "#fff",
    fontSize: 14,
    lineHeight: 21,
    fontFamily,
    textAlign: "center",
  },
});
