"use client";
import Link from "next/link";
import { useRouter, useSearchParams } from "next/navigation";
import { useEffect, useRef, useState } from "react";
import {
  ArrowLeft,
  Bell,
  Briefcase,
  Check,
  MoreHorizontal,
  Send,
  Users,
  MessageSquare,
} from "lucide-react";
import { useApp } from "@/components/provider";
import {
  Avatar,
  Badge,
  Button,
  ButtonLink,
  Card,
  Empty,
  IconButton,
  PageHeading,
  SearchInput,
  Tabs,
} from "@/components/ui";
import { service } from "@/services/aresa-service";
import { PostCard } from "./feed";

function useMessagePerson() {
  const { data, run, requireAuth } = useApp();
  const router = useRouter();
  return async (id: string) => {
    if (!requireAuth(`/network/profile?id=${id}`)) return;
    const person = data.people.find((p) => p.id === id);
    if (!person) return;
    const existing = data.conversations.find(
      (c) => c.name === person.name && !c.business,
    );
    if (existing) {
      router.push(`/messages?id=${existing.id}`);
      return;
    }
    const newId = crypto.randomUUID();
    if (
      await run(
        service.update((d) => {
          d.conversations.unshift({
            id: newId,
            name: person.name,
            headline: person.headline,
            initials: person.initials,
            color: person.color,
            unread: false,
            archived: false,
            muted: false,
            request: false,
            business: false,
            handoff: false,
            messages: [],
          });
        }),
      )
    )
      router.push(`/messages?id=${newId}`);
  };
}

export function Network({ mode }: { mode?: string }) {
  const { data, run, requireAuth } = useApp();
  const message = useMessagePerson();
  const [tab, setTab] = useState(
    mode === "invitations" ? "Đã nhận" : "Gợi ý cho bạn",
  );
  const [search, setSearch] = useState("");
  const tabs =
    mode === "invitations"
      ? ["Đã nhận", "Đã gửi"]
      : ["Gợi ý cho bạn", "Đã kết nối", "Đang theo dõi"];
  const people = data.people.filter(
    (p) =>
      `${p.name} ${p.headline} ${p.company}`
        .toLowerCase()
        .includes(search.toLowerCase()) &&
      (!data.session ||
        (tab === "Gợi ý cho bạn"
          ? p.relation === "suggested"
          : tab === "Đã kết nối"
            ? p.relation === "connected"
            : tab === "Đang theo dõi"
              ? p.followed
              : tab === "Đã nhận"
                ? p.relation === "received"
                : p.relation === "sent")),
  );
  return (
    <>
      <PageHeading
        title={
          mode === "invitations" ? "Lời mời kết nối" : "Cùng nhau phát triển"
        }
        description="Kết nối với những người cùng chia sẻ mối quan tâm nghề nghiệp."
        action={
          data.session ? (
            <ButtonLink
              variant="secondary"
              href={
                mode === "invitations" ? "/network" : "/network/invitations"
              }
            >
              {mode === "invitations"
                ? "Về mạng lưới"
                : `Lời mời (${data.people.filter((p) => p.relation === "received").length})`}
            </ButtonLink>
          ) : undefined
        }
      />
      {data.session && <Tabs items={tabs} value={tab} onChange={setTab} />}
      <div className="filter-bar">
        <SearchInput
          value={search}
          onChange={setSearch}
          placeholder="Tìm người theo tên hoặc chuyên môn"
        />
      </div>
      <div className="people-grid">
        {people.map((p) => (
          <Card
            className={`person-card ${!data.session ? "guest-person-card" : ""}`}
            key={p.id}
          >
            <Link
              className="person-card-profile"
              href={`/network/profile?id=${encodeURIComponent(p.id)}`}
              aria-label={`Xem hồ sơ ${p.name}`}
            >
              <Avatar name={p.name} color={p.color} size="lg" />
              <h3>{p.name}</h3>
              <p>
                {p.headline}
                <br />
                {p.company}
              </p>
              {data.session && <small>{p.mutual} kết nối chung</small>}
            </Link>
            {!data.session ? (
              <Button
                variant="secondary"
                onClick={() => requireAuth(`/network/profile?id=${p.id}`)}
              >
                + Kết nối
              </Button>
            ) : p.relation === "received" ? (
              <div className="stack-sm">
                <Button
                  onClick={() =>
                    run(service.connect(p.id, "accept"), "Đã chấp nhận kết nối")
                  }
                >
                  Chấp nhận
                </Button>
                <Button
                  variant="ghost"
                  onClick={() =>
                    run(service.connect(p.id, "remove"), "Đã bỏ qua lời mời")
                  }
                >
                  Bỏ qua
                </Button>
              </div>
            ) : p.relation === "sent" ? (
              <Button
                variant="secondary"
                onClick={() =>
                  run(service.connect(p.id, "remove"), "Đã thu hồi lời mời")
                }
              >
                Thu hồi lời mời
              </Button>
            ) : p.relation === "connected" ? (
              <Button variant="secondary" onClick={() => message(p.id)}>
                <MessageSquare size={14} />
                Nhắn tin
              </Button>
            ) : (
              <Button
                variant="secondary"
                onClick={() =>
                  run(service.connect(p.id, "send"), "Đã gửi lời mời kết nối")
                }
              >
                + Kết nối
              </Button>
            )}
            {(!data.session || !["received", "sent"].includes(p.relation)) && (
              <Button
                variant="ghost"
                onClick={() => {
                  if (requireAuth(`/network/profile?id=${p.id}`))
                    run(service.connect(p.id, "follow"));
                }}
              >
                {data.session && p.followed ? "Bỏ theo dõi" : "Theo dõi"}
              </Button>
            )}
          </Card>
        ))}
      </div>
      {!people.length && (
        <Card>
          <Empty
            title="Chưa có kết quả trong mục này"
            description="Thử tìm tên khác hoặc khám phá gợi ý kết nối."
          />
        </Card>
      )}
    </>
  );
}

export function PersonProfile() {
  const { data, run, requireAuth } = useApp();
  const params = useSearchParams();
  const message = useMessagePerson();
  const [tab, setTab] = useState("Giới thiệu");
  const person = data.people.find((p) => p.id === params.get("id"));

  if (!person) {
    return (
      <>
        <PageHeading title="Hồ sơ cá nhân" back="/network" />
        <Card>
          <Empty
            title="Không tìm thấy hồ sơ"
            description="Người này có thể không còn trong mạng lưới của bạn."
            action={<ButtonLink href="/network">Về mạng lưới</ButtonLink>}
          />
        </Card>
      </>
    );
  }

  const posts = data.posts.filter(
    (post) =>
      post.author === person.name &&
      (post.audience === undefined || post.audience === "Công khai"),
  );

  return (
    <>
      <PageHeading title="Hồ sơ cá nhân" back="/network" />
      <div className="stack">
        <Card className="profile-hero person-profile-hero">
          <div className="large-banner" />
          <div className="profile-info">
            <Avatar name={person.name} color={person.color} size="xl" />
            <h1>{person.name}</h1>
            <p>{person.headline}</p>
            <p>{person.company}</p>
            {data.session && (
              <div className="person-profile-meta">
                <strong>{person.mutual} kết nối chung</strong>
                {person.relation === "connected" && (
                  <Badge tone="green">Đã kết nối</Badge>
                )}
                {person.relation === "sent" && (
                  <Badge tone="amber">Đã gửi lời mời</Badge>
                )}
                {person.relation === "received" && (
                  <Badge tone="amber">Đã nhận lời mời</Badge>
                )}
              </div>
            )}
            <div className="person-profile-actions">
              {!data.session ? (
                <Button onClick={() => requireAuth()}>+ Kết nối</Button>
              ) : person.relation === "received" ? (
                <>
                  <Button
                    onClick={() =>
                      run(
                        service.connect(person.id, "accept"),
                        "Đã chấp nhận kết nối",
                      )
                    }
                  >
                    Chấp nhận kết nối
                  </Button>
                  <Button
                    variant="secondary"
                    onClick={() =>
                      run(
                        service.connect(person.id, "remove"),
                        "Đã bỏ qua lời mời",
                      )
                    }
                  >
                    Bỏ qua
                  </Button>
                </>
              ) : person.relation === "sent" ? (
                <Button
                  variant="secondary"
                  onClick={() =>
                    run(
                      service.connect(person.id, "remove"),
                      "Đã thu hồi lời mời",
                    )
                  }
                >
                  Thu hồi lời mời
                </Button>
              ) : person.relation === "connected" ? (
                <Button onClick={() => message(person.id)}>
                  <MessageSquare size={16} /> Nhắn tin
                </Button>
              ) : (
                <Button
                  onClick={() =>
                    run(
                      service.connect(person.id, "send"),
                      "Đã gửi lời mời kết nối",
                    )
                  }
                >
                  + Kết nối
                </Button>
              )}
              {(!data.session ||
                !["received", "sent"].includes(person.relation)) && (
                <Button
                  variant="secondary"
                  onClick={() => {
                    if (requireAuth())
                      run(service.connect(person.id, "follow"));
                  }}
                >
                  {data.session && person.followed ? "Bỏ theo dõi" : "Theo dõi"}
                </Button>
              )}
            </div>
          </div>
        </Card>
        <Tabs
          items={["Giới thiệu", "Hoạt động"]}
          value={tab}
          onChange={setTab}
        />
        {tab === "Giới thiệu" ? (
          <Card>
            <h2>Thông tin nghề nghiệp</h2>
            <dl className="person-profile-details">
              <div>
                <dt>Chuyên môn</dt>
                <dd>{person.headline}</dd>
              </div>
              <div>
                <dt>Đơn vị</dt>
                <dd>{person.company}</dd>
              </div>
              {data.session && (
                <div>
                  <dt>Kết nối chung</dt>
                  <dd>{person.mutual} người</dd>
                </div>
              )}
            </dl>
          </Card>
        ) : posts.length ? (
          posts.map((post) => <PostCard post={post} key={post.id} />)
        ) : (
          <Card>
            <Empty title="Chưa có bài viết công khai" />
          </Card>
        )}
      </div>
    </>
  );
}
export function Messages({ mode }: { mode?: string }) {
  const { data, run } = useApp();
  const params = useSearchParams();
  const business = mode === "business";
  const [selected, setSelected] = useState<string | null>(params.get("id"));
  const [tab, setTab] = useState("Hộp thư");
  const [search, setSearch] = useState("");
  const [text, setText] = useState("");
  const [options, setOptions] = useState(false);
  const bottom = useRef<HTMLDivElement>(null);
  const threads = data.conversations.filter(
    (c) =>
      c.business === business &&
      (tab === "Lưu trữ"
        ? c.archived
        : tab === "Yêu cầu"
          ? c.request && !c.archived
          : !c.archived && !c.request) &&
      c.name.toLowerCase().includes(search.toLowerCase()),
  );
  const thread = data.conversations.find(
    (c) => c.id === selected && c.business === business,
  );
  useEffect(() => {
    bottom.current?.scrollIntoView({ block: "nearest" });
  }, [thread?.messages.length, selected]);
  const select = (id: string) => {
    setSelected(id);
    setText("");
    setOptions(false);
    run(
      service.update((d) => {
        const c = d.conversations.find((c) => c.id === id);
        if (c) c.unread = false;
      }),
    );
  };
  const update = (
    change: (c: (typeof data.conversations)[number]) => void,
    message?: string,
  ) =>
    run(
      service.update((d) => {
        const c = d.conversations.find((c) => c.id === selected);
        if (c) change(c);
      }),
      message,
    );
  return (
    <>
      <PageHeading
        title={business ? "Hộp thư doanh nghiệp" : "Tin nhắn"}
        description={
          business
            ? "Trao đổi cùng ứng viên, trong một nơi."
            : "Những cuộc trò chuyện mở ra cơ hội mới."
        }
      />
      <Card className={`inbox ${thread ? "has-chat" : ""}`}>
        <aside className="thread-list">
          <div className="thread-tools">
            <SearchInput
              value={search}
              onChange={setSearch}
              placeholder="Tìm cuộc trò chuyện"
            />
            <Tabs
              items={["Hộp thư", "Yêu cầu", "Lưu trữ"]}
              value={tab}
              onChange={setTab}
            />
          </div>
          <div className="threads">
            {threads.map((c) => (
              <button
                className={`thread-item ${c.id === selected ? "active" : ""}`}
                key={c.id}
                onClick={() => select(c.id)}
              >
                <Avatar name={c.name} color={c.color} />
                <div className="grow">
                  <strong>{c.name}</strong>
                  <p>
                    {c.messages.at(-1)?.recalled
                      ? "Tin nhắn đã thu hồi"
                      : (c.messages.at(-1)?.content ?? "Bắt đầu trò chuyện")}
                  </p>
                </div>
                {c.unread && <i />}
              </button>
            ))}
            {!threads.length && (
              <Empty
                title="Chưa có cuộc trò chuyện"
                description="Kết nối với mọi người để bắt đầu."
              />
            )}
          </div>
        </aside>
        <section className="chat">
          {thread ? (
            <>
              <div className="chat-header">
                <button
                  className="icon-btn mobile-back"
                  aria-label="Về danh sách tin nhắn"
                  onClick={() => setSelected(null)}
                >
                  <ArrowLeft size={19} />
                </button>
                <Avatar name={thread.name} color={thread.color} />
                <div className="grow">
                  <strong>{thread.name}</strong>
                  <p>{thread.headline}</p>
                </div>
                <IconButton
                  label="Tùy chọn cuộc trò chuyện"
                  onClick={() => setOptions(!options)}
                >
                  <MoreHorizontal size={20} />
                </IconButton>
              </div>
              {options && (
                <div className="chat-options">
                  <Button
                    variant="ghost"
                    onClick={() =>
                      update(
                        (c) => {
                          c.muted = !c.muted;
                        },
                        thread.muted ? "Đã bật thông báo" : "Đã tắt thông báo",
                      )
                    }
                  >
                    {thread.muted ? "Bật thông báo" : "Tắt thông báo"}
                  </Button>
                  <Button
                    variant="ghost"
                    onClick={() => {
                      update(
                        (c) => {
                          c.archived = !c.archived;
                        },
                        thread.archived ? "Đã khôi phục" : "Đã lưu trữ",
                      );
                      setSelected(null);
                    }}
                  >
                    {thread.archived ? "Khôi phục" : "Lưu trữ"}
                  </Button>
                </div>
              )}
              {business && thread.handoff && (
                <div className="notice-box" style={{ margin: 14 }}>
                  Ứng viên đang chờ người phụ trách.
                  <Button
                    variant="ghost"
                    onClick={() =>
                      update((c) => {
                        c.handoff = false;
                      }, "Đã nhận cuộc trò chuyện")
                    }
                  >
                    Nhận hỗ trợ
                  </Button>
                </div>
              )}
              <div className="chat-messages">
                <p className="text-center small muted">
                  Cuộc trò chuyện mẫu · Không gửi ra bên ngoài
                </p>
                {thread.messages.map((m) => (
                  <div
                    className={`bubble-wrap ${m.own ? "own" : ""}`}
                    key={m.id}
                  >
                    <div className="bubble">
                      {m.recalled ? (
                        <em>Tin nhắn đã được thu hồi</em>
                      ) : (
                        m.content
                      )}
                    </div>
                    <small>
                      {m.time}
                      {m.own && !m.recalled && (
                        <button
                          aria-label="Thu hồi tin nhắn"
                          className="icon-btn"
                          style={{ width: 22, height: 20, fontSize: 10 }}
                          onClick={() =>
                            update((c) => {
                              const message = c.messages.find(
                                (x) => x.id === m.id,
                              );
                              if (message) message.recalled = true;
                            })
                          }
                        >
                          ↶
                        </button>
                      )}
                    </small>
                  </div>
                ))}
                <div ref={bottom} />
              </div>
              {thread.request ? (
                <div className="chat-composer">
                  <Button
                    className="full"
                    onClick={() =>
                      update((c) => {
                        c.request = false;
                      }, "Đã chấp nhận cuộc trò chuyện")
                    }
                  >
                    Chấp nhận yêu cầu
                  </Button>
                </div>
              ) : (
                <form
                  className="chat-composer"
                  onSubmit={async (e) => {
                    e.preventDefault();
                    if (await run(service.sendMessage(thread.id, text)))
                      setText("");
                  }}
                >
                  <textarea
                    aria-label="Nội dung tin nhắn"
                    placeholder="Viết tin nhắn…"
                    rows={1}
                    value={text}
                    onChange={(e) => setText(e.target.value)}
                    maxLength={3000}
                    onKeyDown={(e) => {
                      if (
                        e.key === "Enter" &&
                        !e.shiftKey &&
                        !e.nativeEvent.isComposing
                      ) {
                        e.preventDefault();
                        e.currentTarget.form?.requestSubmit();
                      }
                    }}
                  />
                  <Button
                    type="submit"
                    aria-label="Gửi tin nhắn"
                    disabled={!text.trim()}
                  >
                    <Send size={18} />
                  </Button>
                </form>
              )}
            </>
          ) : (
            <Empty
              title="Bắt đầu một cuộc trò chuyện"
              description="Chọn một người ở bên trái để xem tin nhắn."
            />
          )}
        </section>
      </Card>
    </>
  );
}
export function Notifications() {
  const { data, run } = useApp();
  const [tab, setTab] = useState("Tất cả");
  const notices = data.notifications.filter(
    (n) => tab !== "Chưa đọc" || !n.read,
  );
  return (
    <>
      <PageHeading
        title="Thông báo"
        description="Những cập nhật quan trọng dành cho bạn."
        action={
          <Button
            variant="secondary"
            onClick={() =>
              run(
                service.update((d) => {
                  d.notifications.forEach((n) => (n.read = true));
                }),
                "Đã đánh dấu tất cả là đã đọc",
              )
            }
          >
            <Check size={15} />
            Đọc tất cả
          </Button>
        }
      />
      <Tabs items={["Tất cả", "Chưa đọc"]} value={tab} onChange={setTab} />
      <Card className="no-padding">
        {notices.map((n) => (
          <div className={`notification ${n.read ? "" : "unread"}`} key={n.id}>
            <Avatar
              name={
                n.type === "job" ? "VL" : n.type === "network" ? "KN" : "TN"
              }
              color={n.type === "network" ? "peach" : "blue"}
            />
            <Link
              className="grow"
              href={n.href}
              onClick={() =>
                run(
                  service.update((d) => {
                    const item = d.notifications.find((x) => x.id === n.id);
                    if (item) item.read = true;
                  }),
                )
              }
            >
              <h3>{n.title}</h3>
              <p>{n.content}</p>
              <small>{n.time}</small>
            </Link>
            {!n.read && <span className="unread-dot" />}
            <IconButton
              label="Xóa thông báo"
              onClick={() =>
                run(
                  service.update((d) => {
                    d.notifications = d.notifications.filter(
                      (x) => x.id !== n.id,
                    );
                  }),
                )
              }
            >
              <span>×</span>
            </IconButton>
          </div>
        ))}
        {!notices.length && (
          <Empty
            title="Bạn đã xem hết thông báo"
            description="Khi có cập nhật mới, bạn sẽ thấy tại đây."
          />
        )}
      </Card>
    </>
  );
}
