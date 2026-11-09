import React, {
  createContext,
  useCallback,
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
  demoJobs,
  demoNotices,
  demoPeople,
  demoPosts,
  demoProfile,
  demoThreads,
} from "../data/demo";
import { colors, fontFamily } from "../theme";
import type { Person } from "../types";

function useDemoState() {
  // shortcut: local preview session; replace with IAM validation when its API is connected.
  const [isSignedIn, setSignedIn] = useState(false);
  const [profile, setProfile] = useState(demoProfile);
  const [posts, setPosts] = useState(demoPosts);
  const [people, setPeople] = useState(demoPeople);
  const [jobs, setJobs] = useState(demoJobs);
  const [threads, setThreads] = useState(demoThreads);
  const [notices, setNotices] = useState(demoNotices);
  const [appliedJobs, setAppliedJobs] = useState<string[]>([]);
  const [notice, setNotice] = useState<{ id: number; text: string } | null>(
    null,
  );

  const showToast = (text: string) => setNotice({ id: Date.now(), text });
  const markThreadRead = useCallback((id: string) => {
    setThreads((items) =>
      items.some(
        (thread) =>
          (thread.id === id || thread.personId === id) && thread.unread > 0,
      )
        ? items.map((thread) =>
            thread.id === id || thread.personId === id
              ? { ...thread, unread: 0 }
              : thread,
          )
        : items,
    );
  }, []);
  useEffect(() => {
    if (!notice) return;
    const timer = setTimeout(() => setNotice(null), 3600);
    return () => clearTimeout(timer);
  }, [notice]);

  return {
    isSignedIn,
    profile,
    posts,
    people,
    jobs,
    threads,
    notices,
    appliedJobs,
    notice,
    showToast,
    markThreadRead,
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
          authorId: profile.id,
          author: profile.name,
          company: false,
          avatar: profile.avatar,
          headline: profile.headline,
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
    enterCandidate: (name?: string) => {
      if (name?.trim()) setProfile((p) => ({ ...p, name: name.trim() }));
      setSignedIn(true);
    },
    signOut: () => {
      setSignedIn(false);
      setProfile(demoProfile);
      setPosts(demoPosts);
      setPeople(demoPeople);
      setJobs(demoJobs);
      setThreads(demoThreads);
      setNotices(demoNotices);
      setAppliedJobs([]);
      setNotice(null);
    },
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
        if (items.some((t) => t.id === id || t.personId === id))
          return items.map((t) =>
            t.id === id || t.personId === id
              ? { ...t, unread: 0, messages: [...t.messages, message] }
              : t,
          );
        const person = people.find((p) => p.id === id);
        if (!person) return items;
        return [
          {
            id,
            personId: person.id,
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
