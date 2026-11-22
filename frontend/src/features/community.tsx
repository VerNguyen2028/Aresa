"use client";
import Link from "next/link";
import { useRouter, useSearchParams } from "next/navigation";
import { useEffect, useRef, useState } from "react";
import {
  ArrowLeft,
  ArrowRight,
  Bell,
  Briefcase,
  Check,
  Download,
  MoreHorizontal,
  Send,
  Users,
  MessageSquare,
  X,
} from "lucide-react";
import { useApp } from "@/components/provider";
import {
  Avatar,
  Button,
  ButtonLink,
  Card,
  Empty,
  IconButton,
  Modal,
  PageHeading,
  SearchInput,
  Tabs,
} from "@/components/ui";
import { service } from "@/services/aresa-service";
import { companyOwnsConversation } from "@/lib/company-workspaces";
import {
  getInterviewAttachmentError,
  noticeBelongsToSession,
} from "@/lib/interview-invitation";
import { CandidateProfile } from "./candidate-profile";
import "./network.css";
import "./interview-notifications.css";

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
  const router = useRouter();
  const params = useSearchParams();
  const invitations = mode === "invitations";
  const requestedTab = params.get("tab");
  const tab = invitations
    ? requestedTab === "sent"
      ? "Đã gửi"
      : "Đã nhận"
    : requestedTab === "connected"
      ? "Đã kết nối"
      : requestedTab === "following"
        ? "Đang theo dõi"
        : "Gợi ý cho bạn";
  const [search, setSearch] = useState("");
  const [hiddenSuggestions, setHiddenSuggestions] = useState<string[]>([]);
  const peopleHeadingRef = useRef<HTMLHeadingElement>(null);
  const suggestionButtons = useRef(new Map<string, HTMLButtonElement>());
  const tabs = invitations
    ? ["Đã nhận", "Đã gửi"]
    : ["Gợi ý cho bạn", "Đã kết nối", "Đang theo dõi"];
  const receivedCount = data.people.filter(
    (p) => p.relation === "received",
  ).length;
  const sentCount = data.people.filter((p) => p.relation === "sent").length;
  const connectedCount = data.people.filter(
    (p) => p.relation === "connected",
  ).length;
  const followedCount = data.people.filter((p) => p.followed).length;
  const sectionTitles: Record<string, string> = {
    "Gợi ý cho bạn": "Những người bạn có thể biết",
    "Đã kết nối": "Kết nối của bạn",
    "Đang theo dõi": "Những người bạn theo dõi",
    "Đã nhận": "Lời mời đã nhận",
    "Đã gửi": "Lời mời đã gửi",
  };
  const selectTab = (nextTab: string) => {
    const queries: Record<string, string> = {
      "Đã kết nối": "connected",
      "Đang theo dõi": "following",
      "Đã gửi": "sent",
    };
    const query = queries[nextTab];
    router.replace(
      `${invitations ? "/network/invitations" : "/network"}${query ? `?tab=${query}` : ""}`,
      { scroll: false },
    );
  };
  const people = data.people.filter(
    (p) =>
      `${p.name} ${p.headline} ${p.company}`
        .toLowerCase()
        .includes(search.trim().toLowerCase()) &&
      (tab !== "Gợi ý cho bạn" || !hiddenSuggestions.includes(p.id)) &&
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
  const dismissSuggestion = (id: string) => {
    const index = people.findIndex((p) => p.id === id);
    const nextPerson = people[index + 1] ?? people[index - 1];
    setHiddenSuggestions((hidden) => [...hidden, id]);
    if (nextPerson) suggestionButtons.current.get(nextPerson.id)?.focus();
    else peopleHeadingRef.current?.focus();
  };
  return (
    <div className="network-layout">
      <aside
        className="network-overview-column"
        aria-label="Tổng quan mạng lưới"
      >
        <Card className="network-overview">
          <div className="network-overview-heading">
            <Users size={21} aria-hidden="true" />
            <h2>Tổng quan về mạng lưới</h2>
          </div>
          <div className="network-stats">
            <Link
              href="/network/invitations?tab=sent"
              className={`network-stat ${tab === "Đã gửi" ? "is-active" : ""}`}
              aria-label={`Lời mời đã gửi: ${sentCount}`}
            >
              <strong>{sentCount}</strong>
              <span>Đã gửi lời mời</span>
            </Link>
            <Link
              href="/network?tab=connected"
              className={`network-stat ${tab === "Đã kết nối" ? "is-active" : ""}`}
              aria-label={`Kết nối: ${connectedCount}`}
            >
              <strong>{connectedCount}</strong>
              <span>Kết nối</span>
            </Link>
            <Link
              href="/network?tab=following"
              className={`network-stat ${tab === "Đang theo dõi" ? "is-active" : ""}`}
              aria-label={`Đang theo dõi: ${followedCount}`}
            >
              <strong>{followedCount}</strong>
              <span>Đang theo dõi</span>
            </Link>
          </div>
          <Link className="network-overview-link" href="/network/invitations">
            Quản lý lời mời
            <ArrowRight size={17} aria-hidden="true" />
          </Link>
        </Card>
        <p className="network-overview-foot">Aresa · Kết nối để tiến xa</p>
      </aside>

      <section className="network-main" aria-label="Kết nối nghề nghiệp">
        <Card className="network-invitations-bar">
          <div className="network-invitation-title">
            <Users size={21} aria-hidden="true" />
            <h1>
              {invitations
                ? "Lời mời kết nối"
                : receivedCount
                  ? `Bạn có ${receivedCount} lời mời đang chờ`
                  : "Không có lời mời nào đang chờ"}
            </h1>
          </div>
          <Link
            className="network-manage-link"
            href={invitations ? "/network" : "/network/invitations"}
          >
            {invitations ? "Về mạng lưới" : "Quản lý"}
            <ArrowRight size={17} aria-hidden="true" />
          </Link>
        </Card>

        <Card className="network-discovery">
          <div className="network-section-heading">
            <div>
              <h2
                id="network-people-title"
                ref={peopleHeadingRef}
                tabIndex={-1}
              >
                {sectionTitles[tab]}
              </h2>
              <span className="network-result-count" aria-live="polite">
                {people.length} người
              </span>
            </div>
            <div className="network-search">
              <SearchInput
                value={search}
                onChange={setSearch}
                label="Tìm người trong mạng lưới"
                placeholder="Tìm tên, chuyên môn, công ty"
              />
            </div>
          </div>
          {data.session && (
            <Tabs items={tabs} value={tab} onChange={selectTab} />
          )}
          <div
            className="people-grid network-people-grid"
            aria-labelledby="network-people-title"
          >
            {people.map((p) => (
              <Card
                className={`person-card network-person-card ${!data.session ? "guest-person-card" : ""}`}
                key={p.id}
              >
                <div
                  className={`network-person-cover network-cover-${p.color}`}
                  aria-hidden="true"
                />
                {tab === "Gợi ý cho bạn" && (
                  <button
                    type="button"
                    className="network-person-dismiss"
                    aria-label={`Bỏ gợi ý ${p.name}`}
                    ref={(element) => {
                      if (element) suggestionButtons.current.set(p.id, element);
                      else suggestionButtons.current.delete(p.id);
                    }}
                    onClick={() => dismissSuggestion(p.id)}
                  >
                    <X size={17} aria-hidden="true" />
                  </button>
                )}
                <Link
                  className="person-card-profile network-person-profile"
                  href={`/network/profile?id=${encodeURIComponent(p.id)}`}
                  aria-label={`Xem hồ sơ ${p.name}`}
                >
                  <Avatar name={p.name} color={p.color} size="lg" />
                  <div className="network-person-copy">
                    <h3>{p.name}</h3>
                    <p className="network-person-headline">{p.headline}</p>
                    <p className="network-person-company">{p.company}</p>
                    {data.session && (
                      <small className="network-person-mutual">
                        <Users size={14} aria-hidden="true" />
                        {p.mutual} kết nối chung
                      </small>
                    )}
                  </div>
                </Link>
                <div className="network-person-actions">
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
                          run(
                            service.connect(p.id, "accept"),
                            "Đã chấp nhận kết nối",
                          )
                        }
                      >
                        Chấp nhận
                      </Button>
                      <Button
                        variant="ghost"
                        onClick={() =>
                          run(
                            service.connect(p.id, "remove"),
                            "Đã bỏ qua lời mời",
                          )
                        }
                      >
                        Bỏ qua
                      </Button>
                    </div>
                  ) : p.relation === "sent" ? (
                    <Button
                      variant="secondary"
                      onClick={() =>
                        run(
                          service.connect(p.id, "remove"),
                          "Đã thu hồi lời mời",
                        )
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
                        run(
                          service.connect(p.id, "send"),
                          "Đã gửi lời mời kết nối",
                        )
                      }
                    >
                      + Kết nối
                    </Button>
                  )}
                  {(!data.session ||
                    !["received", "sent"].includes(p.relation)) && (
                    <Button
                      variant="ghost"
                      aria-pressed={data.session ? p.followed : false}
                      onClick={() => {
                        if (requireAuth(`/network/profile?id=${p.id}`))
                          run(service.connect(p.id, "follow"));
                      }}
                    >
                      {data.session && p.followed ? "Bỏ theo dõi" : "Theo dõi"}
                    </Button>
                  )}
                </div>
              </Card>
            ))}
          </div>
          {!people.length && (
            <div className="network-empty">
              <Empty
                title="Chưa có kết quả trong mục này"
                description="Thử tìm tên khác hoặc khám phá gợi ý kết nối."
              />
            </div>
          )}
        </Card>
      </section>
    </div>
  );
}

export function PersonProfile() {
  const params = useSearchParams();
  const message = useMessagePerson();
  const personId = params.get("id") ?? "";
  return (
    <CandidateProfile personId={personId} onMessage={() => message(personId)} />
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
      (!business || companyOwnsConversation(data.company, c)) &&
      (tab === "Lưu trữ"
        ? c.archived
        : tab === "Yêu cầu"
          ? c.request && !c.archived
          : !c.archived && !c.request) &&
      c.name.toLowerCase().includes(search.toLowerCase()),
  );
  const thread = data.conversations.find(
    (c) =>
      c.id === selected &&
      c.business === business &&
      (!business || companyOwnsConversation(data.company, c)),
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
        const c = d.conversations.find(
          (c) =>
            c.id === id &&
            c.business === business &&
            (!business || companyOwnsConversation(d.company, c)),
        );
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
        const c = d.conversations.find(
          (c) =>
            c.id === selected &&
            c.business === business &&
            (!business || companyOwnsConversation(d.company, c)),
        );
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
                description={
                  business
                    ? "Các cuộc trò chuyện với ứng viên sẽ xuất hiện tại đây."
                    : "Kết nối với mọi người để bắt đầu."
                }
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
                  Ứng viên đang chờ đội ngũ tuyển dụng hỗ trợ.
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
                  Tin nhắn đang được lưu trên trình duyệt này.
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
  const router = useRouter();
  const params = useSearchParams();
  const [tab, setTab] = useState("Tất cả");
  const ownedNotices = data.notifications.filter((notice) =>
    noticeBelongsToSession(notice, data.session),
  );
  const notices = ownedNotices.filter((n) => tab !== "Chưa đọc" || !n.read);
  const invitationId = params.get("invitation");
  const selected = ownedNotices.find(
    (notice) => notice.id === invitationId && notice.interviewInvitation,
  );
  const invitation = selected?.interviewInvitation;
  const attachment = invitation?.attachment;
  const attachmentError = invitation
    ? getInterviewAttachmentError(attachment)
    : undefined;
  const safeMeetingUrl =
    invitation?.format === "online" &&
    /^https:\/\//i.test(invitation.meetingUrl)
      ? invitation.meetingUrl
      : undefined;
  useEffect(() => {
    if (selected && !selected.read)
      void run(service.notificationAction(selected.id, "read"));
  }, [selected?.id, selected?.read, run]);
  const closeInvitation = () =>
    router.replace("/notifications", { scroll: false });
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
                service.notificationAction("", "read-all"),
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
              onClick={() => {
                if (!n.interviewInvitation)
                  void run(service.notificationAction(n.id, "read"));
              }}
            >
              <h3>{n.title}</h3>
              <p>{n.content}</p>
              <small>{n.time}</small>
            </Link>
            {!n.read && <span className="unread-dot" />}
            <IconButton
              label="Xóa thông báo"
              onClick={() => run(service.notificationAction(n.id, "remove"))}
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
      {invitationId && !invitation && (
        <p role="status">
          Không tìm thấy thư mời phỏng vấn dành cho tài khoản này.
        </p>
      )}
      {invitation && (
        <Modal title="Thư mời phỏng vấn" onClose={closeInvitation}>
          <div className="stack interview-invitation-details">
            <h3>{invitation.subject}</h3>
            <dl className="interview-invitation-summary">
              <div>
                <dt>Doanh nghiệp</dt>
                <dd>{invitation.company}</dd>
              </div>
              <div>
                <dt>Vị trí ứng tuyển</dt>
                <dd>{invitation.jobTitle}</dd>
              </div>
              <div>
                <dt>Ứng viên</dt>
                <dd>{invitation.candidateName}</dd>
              </div>
              <div>
                <dt>Thời gian</dt>
                <dd>
                  {new Date(invitation.startsAt).toLocaleString("vi-VN", {
                    timeZone: "Asia/Ho_Chi_Minh",
                    dateStyle: "full",
                    timeStyle: "short",
                  })}{" "}
                  (giờ Việt Nam)
                </dd>
              </div>
              <div>
                <dt>Hình thức</dt>
                <dd>
                  {invitation.format === "online" ? "Trực tuyến" : "Trực tiếp"}
                </dd>
              </div>
              {invitation.format === "online" ? (
                <div>
                  <dt>Liên kết phỏng vấn</dt>
                  <dd>
                    {safeMeetingUrl ? (
                      <a
                        href={safeMeetingUrl}
                        target="_blank"
                        rel="noopener noreferrer"
                      >
                        {safeMeetingUrl}
                      </a>
                    ) : (
                      "Liên kết không hợp lệ. Vui lòng liên hệ doanh nghiệp."
                    )}
                  </dd>
                </div>
              ) : (
                <div>
                  <dt>Địa điểm</dt>
                  <dd>{invitation.location}</dd>
                </div>
              )}
              <div>
                <dt>Liên hệ</dt>
                <dd>{invitation.contact}</dd>
              </div>
            </dl>
            <section>
              <h3>Nội dung thư mời</h3>
              <p className="pre-line space-top">{invitation.message}</p>
            </section>
            <section className="stack">
              <h3>Tệp thư mời</h3>
              {attachment && (
                <p>
                  {attachment.name} · {Math.ceil(attachment.size / 1024)} KB
                </p>
              )}
              {attachmentError ? (
                <p role="status">{attachmentError}</p>
              ) : (
                attachment && (
                  <a
                    className="btn btn-secondary"
                    href={attachment.dataUrl}
                    download={attachment.name}
                  >
                    <Download size={17} /> Tải thư mời phỏng vấn
                  </a>
                )
              )}
            </section>
            <Button variant="secondary" onClick={closeInvitation}>
              Đóng thư mời
            </Button>
          </div>
        </Modal>
      )}
    </>
  );
}
