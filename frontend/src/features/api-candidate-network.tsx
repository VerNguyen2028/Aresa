"use client";

import { useCallback, useEffect, useMemo, useState } from "react";
import { useRouter, useSearchParams } from "next/navigation";
import { useApp } from "@/components/provider";
import { Avatar, Badge, Button, ButtonLink, Card, Empty, Modal, PageHeading, SearchInput, Tabs } from "@/components/ui";
import { apiRequest, envoyUrl, getCurrentAccountId } from "@/services/backend-api";
import { messagingApi } from "@/services/messaging-api";
import "./network.css";

type Candidate = {
  accountId: string;
  name: string;
  headline: string | null;
  location: string | null;
  company: string | null;
  summary: string | null;
  skills: string[];
  featured: boolean;
};
type Relationship = {
  targetUserId: string;
  connected: boolean;
  blocked: boolean;
  following: boolean;
  version: number | null;
};
type Invitation = {
  id: string;
  senderId: string;
  receiverId: string;
  message: string | null;
  status: string;
  version: number;
  createdAt: string;
};
type NetConnection = {
  id: string;
  userLowId: string;
  userHighId: string;
  connectedAt?: string;
};
type NetworkOverview = { pendingSent: number; connections: number; following: number };
type Career = {
  experience: { title: string; company: string; description: string; startDate: string; endDate: string | null }[];
  education: { school: string; degree: string; major: string; startYear: number; endYear: number }[];
};

const tabs = ["Gợi ý cho bạn", "Tất cả thành viên", "Đã kết nối", "Đang theo dõi", "Lời mời kết nối"];
const portrait = (id: string) =>
  envoyUrl(`/svc/pro/api/v1/candidate-directory/${encodeURIComponent(id)}/portrait`);

function tabFromParams(tabParam: string | null, mode?: string): string {
  if (mode === "invitations" || tabParam === "invitations") return tabs[4];
  if (tabParam === "following") return tabs[3];
  if (tabParam === "connected") return tabs[2];
  if (tabParam === "all") return tabs[1];
  return tabs[0];
}

export default function ApiCandidateNetwork({ mode }: { mode?: string }) {
  const router = useRouter();
  const { data: app, toast } = useApp();
  const params = useSearchParams();
  const me = getCurrentAccountId();
  const [people, setPeople] = useState<Candidate[] | null>(null);
  const [relations, setRelations] = useState<Relationship[]>([]);
  const [receivedInvitations, setReceivedInvitations] = useState<Invitation[]>([]);
  const [sentInvitations, setSentInvitations] = useState<Invitation[]>([]);
  const [connections, setConnections] = useState<NetConnection[]>([]);
  const [relationsReady, setRelationsReady] = useState(false);
  const tab = tabFromParams(params.get("tab"), mode);
  const requestedProfileId = params.get("id");
  const [search, setSearch] = useState("");
  const [error, setError] = useState("");
  const [busy, setBusy] = useState("");
  const [selected, setSelected] = useState<Candidate | null>(null);
  const [retry, setRetry] = useState(0);
  const [overview, setOverview] = useState<NetworkOverview | null>(null);
  const [overviewError, setOverviewError] = useState(false);

  const reloadOverview = useCallback(async (signal?: AbortSignal) => {
    setOverviewError(false);
    try {
      const { data } = await apiRequest<{ data: NetworkOverview }>("net", "/network/overview", { signal });
      if (!signal?.aborted) setOverview(data);
    } catch {
      if (!signal?.aborted) {
        setOverview(null);
        setOverviewError(true);
      }
    }
  }, []);

  const loadAll = useCallback(async (signal?: AbortSignal) => {
    setError("");
    setRelationsReady(false);
    try {
      const [dirRes, recRes, sentRes, connRes] = await Promise.all([
        apiRequest<{ data: Candidate[] }>("pro", "/candidate-directory", { signal }),
        apiRequest<{ data: Invitation[] }>("net", "/connections/invitations/received", { signal }),
        apiRequest<{ data: Invitation[] }>("net", "/connections/invitations/sent", { signal }),
        apiRequest<{ data: NetConnection[] }>("net", "/connections", { signal }),
      ]);
      if (signal?.aborted) return;

      const filteredPeople = (dirRes.data ?? []).filter((person) => !me || person.accountId !== me);
      setPeople(filteredPeople);
      setReceivedInvitations(recRes.data ?? []);
      setSentInvitations(sentRes.data ?? []);
      setConnections(connRes.data ?? []);

      if (filteredPeople.length) {
        const targetIds = filteredPeople.map((person) => person.accountId).slice(0, 100);
        const relRes = await apiRequest<{ data: { items: Relationship[] } }>("net", "/network/relationships/batch", {
          method: "POST",
          body: JSON.stringify({ targetIds }),
          signal,
        });
        if (signal?.aborted) return;
        setRelations(relRes.data?.items ?? []);
      } else {
        setRelations([]);
      }
      setRelationsReady(true);
    } catch (cause) {
      if (!signal?.aborted) {
        setError(cause instanceof Error ? cause.message : "Chưa tải được mạng lưới thành viên.");
      }
    }
  }, [me]);

  useEffect(() => {
    const controller = new AbortController();
    void reloadOverview(controller.signal);
    void loadAll(controller.signal);
    return () => controller.abort();
  }, [retry, loadAll, reloadOverview]);

  useEffect(() => {
    if (!requestedProfileId || !people) return;
    const match = people.find((person) => person.accountId === requestedProfileId);
    if (match) setSelected(match);
  }, [requestedProfileId, people]);

  const peopleById = useMemo(
    () => new Map((people ?? []).map((person) => [person.accountId, person])),
    [people],
  );
  const relationById = useMemo(
    () => new Map(relations.map((item) => [item.targetUserId, item])),
    [relations],
  );
  const receivedBySender = useMemo(
    () => new Map(receivedInvitations.map((inv) => [inv.senderId, inv])),
    [receivedInvitations],
  );
  const sentByReceiver = useMemo(
    () => new Map(sentInvitations.map((inv) => [inv.receiverId, inv])),
    [sentInvitations],
  );
  const connectionByPeer = useMemo(() => {
    const map = new Map<string, NetConnection>();
    for (const conn of connections) {
      const peerId = me && conn.userLowId === me ? conn.userHighId : conn.userLowId;
      map.set(peerId, conn);
    }
    return map;
  }, [connections, me]);

  const refresh = () => setRetry((value) => value + 1);

  const sendInvitation = async (person: Candidate) => {
    setBusy(person.accountId);
    setError("");
    try {
      await apiRequest("net", "/connections/invitations", {
        method: "POST",
        headers: { "Idempotency-Key": crypto.randomUUID() },
        body: JSON.stringify({
          targetId: person.accountId,
          message: "Rất vui được kết nối với bạn trên Aresa!",
        }),
      });
      toast(`Đã gửi lời mời kết nối tới ${person.name}.`);
      refresh();
    } catch (cause) {
      setError(cause instanceof Error ? cause.message : "Không thể gửi lời mời kết nối.");
    } finally {
      setBusy("");
    }
  };

  const acceptInvitation = async (inv: Invitation) => {
    setBusy(inv.id);
    setError("");
    try {
      await apiRequest(
        "net",
        `/connections/invitations/${encodeURIComponent(inv.id)}/accept?expectedVersion=${encodeURIComponent(String(inv.version))}`,
        { method: "POST", body: "{}" },
      );
      toast("Đã chấp nhận lời mời kết nối.");
      refresh();
    } catch (cause) {
      setError(cause instanceof Error ? cause.message : "Không thể chấp nhận lời mời.");
    } finally {
      setBusy("");
    }
  };

  const rejectInvitation = async (inv: Invitation) => {
    setBusy(inv.id);
    setError("");
    try {
      await apiRequest(
        "net",
        `/connections/invitations/${encodeURIComponent(inv.id)}/reject?expectedVersion=${encodeURIComponent(String(inv.version))}`,
        { method: "POST", body: "{}" },
      );
      toast("Đã từ chối lời mời kết nối.");
      refresh();
    } catch (cause) {
      setError(cause instanceof Error ? cause.message : "Không thể từ chối lời mời.");
    } finally {
      setBusy("");
    }
  };

  const withdrawInvitation = async (inv: Invitation) => {
    setBusy(inv.id);
    setError("");
    try {
      await apiRequest(
        "net",
        `/connections/invitations/${encodeURIComponent(inv.id)}/withdraw?expectedVersion=${encodeURIComponent(String(inv.version))}`,
        { method: "POST", body: "{}" },
      );
      toast("Đã thu hồi lời mời kết nối.");
      refresh();
    } catch (cause) {
      setError(cause instanceof Error ? cause.message : "Không thể thu hồi lời mời.");
    } finally {
      setBusy("");
    }
  };

  const removeConnection = async (person: Candidate, connectionId: string) => {
    setBusy(person.accountId);
    setError("");
    try {
      await apiRequest("net", `/connections/${encodeURIComponent(connectionId)}`, {
        method: "DELETE",
        body: "{}",
      });
      toast(`Đã hủy kết nối với ${person.name}.`);
      refresh();
    } catch (cause) {
      setError(cause instanceof Error ? cause.message : "Không thể hủy kết nối.");
    } finally {
      setBusy("");
    }
  };

  const toggleFollow = async (person: Candidate, following: boolean) => {
    setBusy(person.accountId);
    setError("");
    try {
      const { data } = await apiRequest<{ data: { following: boolean } }>(
        "net",
        `/follows/USER/${encodeURIComponent(person.accountId)}`,
        { method: following ? "DELETE" : "PUT", body: "{}" },
      );
      setRelations((current) => {
        const exists = current.some((item) => item.targetUserId === person.accountId);
        if (!exists) {
          return [
            ...current,
            { targetUserId: person.accountId, connected: false, blocked: false, following: data.following, version: null },
          ];
        }
        return current.map((item) =>
          item.targetUserId === person.accountId ? { ...item, following: data.following } : item,
        );
      });
      void reloadOverview();
    } catch (cause) {
      setError(cause instanceof Error ? cause.message : "Không thể cập nhật theo dõi.");
    } finally {
      setBusy("");
    }
  };

  const message = async (person: Candidate) => {
    setBusy(person.accountId);
    setError("");
    try {
      const thread = await messagingApi.openDirect(person.accountId);
      const inbox = app.session?.role === "company" ? "/company/inbox" : "/messages";
      router.push(`${inbox}?id=${encodeURIComponent(thread.id)}`);
    } catch (cause) {
      setError(cause instanceof Error ? cause.message : "Không thể mở cuộc trò chuyện.");
    } finally {
      setBusy("");
    }
  };

  const query = search.trim().toLocaleLowerCase("vi");
  const visible = useMemo(() => {
    if (!people) return undefined;
    const base = people
      .filter((person) => {
        const relation = relationById.get(person.accountId);
        const connected = Boolean(relation?.connected || connectionByPeer.has(person.accountId));
        if (relation?.blocked) return false;
        if (tab === tabs[0] && connected) return false;
        if (tab === tabs[2] && !connected) return false;
        if (tab === tabs[3] && !relation?.following) return false;
        return [person.name, person.headline, person.company, ...person.skills]
          .join(" ")
          .toLocaleLowerCase("vi")
          .includes(query);
      })
      .sort((a, b) => Number(b.featured) - Number(a.featured));
    return base;
  }, [people, relationById, connectionByPeer, tab, query]);

  const switchTab = (next: string) => {
    const dest =
      next === tabs[4]
        ? "/network/invitations"
        : next === tabs[3]
          ? "/network?tab=following"
          : next === tabs[2]
            ? "/network?tab=connected"
            : next === tabs[1]
              ? "/network?tab=all"
              : "/network";
    router.replace(dest, { scroll: false });
  };

  return (
    <>
      <PageHeading
        title="Mạng lưới"
        description="Kết nối, theo dõi và nhắn tin trực tiếp với cộng đồng thành viên Aresa."
      />
      <div className="candidate-network-layout">
        <aside aria-labelledby="candidate-network-overview-title">
          <Card className="candidate-network-overview">
            <h2 id="candidate-network-overview-title">Tổng quan mạng lưới</h2>
            <dl>
              <div><dt>Lời mời đã gửi</dt><dd>{(overview?.pendingSent ?? sentInvitations.length).toLocaleString("vi-VN")}</dd></div>
              <div><dt>Kết nối</dt><dd>{(overview?.connections ?? connections.length).toLocaleString("vi-VN")}</dd></div>
              <div><dt>Đang theo dõi</dt><dd>{overview?.following.toLocaleString("vi-VN") ?? "–"}</dd></div>
            </dl>
            {overviewError && (
              <p className="candidate-network-overview-error" role="status">
                Chưa tải được số liệu.{" "}
                <button type="button" onClick={() => void reloadOverview()}>Thử lại</button>
              </p>
            )}
            <div className="candidate-network-overview-links">
              <ButtonLink href="/network/invitations" variant="ghost">
                Lời mời ({receivedInvitations.length})
              </ButtonLink>
              <ButtonLink href="/network?tab=connected" variant="ghost">
                Đã kết nối ({connections.length})
              </ButtonLink>
            </div>
          </Card>
        </aside>
        <Card className="candidate-network-directory">
          <div className="network-section-heading">
            <h2>{tab}</h2>
            <SearchInput value={search} onChange={setSearch} label="Tìm thành viên" placeholder="Tên, kỹ năng hoặc công ty" />
          </div>
          <Tabs items={tabs} value={tab} onChange={switchTab} />
          {error && (
            <div className="row gap-sm wrap" role="alert">
              <span>{error}</span>
              <Button variant="secondary" onClick={refresh}>Tải lại</Button>
            </div>
          )}
          {!people && !error && <p role="status">Đang tải danh bạ thành viên…</p>}
          {tab === tabs[4] ? (
            <div className="stack section-gap">
              <div>
                <h3>Lời mời đã nhận ({receivedInvitations.length})</h3>
                {receivedInvitations.length === 0 ? (
                  <p className="muted small">Bạn chưa có lời mời kết nối nào đang chờ.</p>
                ) : (
                  <div className="stack-sm">
                    {receivedInvitations.map((inv) => {
                      const sender = peopleById.get(inv.senderId);
                      return (
                        <Card key={inv.id} className="between wrap">
                          <div className="row gap-sm">
                            <Avatar name={sender?.name ?? "Thành viên Aresa"} src={portrait(inv.senderId)} />
                            <div>
                              <strong>{sender?.name ?? inv.senderId}</strong>
                              <p className="small muted">
                                {[sender?.headline, sender?.company].filter(Boolean).join(" · ") || inv.message || "Muốn kết nối với bạn"}
                              </p>
                            </div>
                          </div>
                          <div className="row gap-sm">
                            <Button
                              variant="secondary"
                              disabled={!!busy}
                              onClick={() => void rejectInvitation(inv)}
                            >
                              Từ chối
                            </Button>
                            <Button
                              disabled={!!busy}
                              onClick={() => void acceptInvitation(inv)}
                            >
                              Chấp nhận
                            </Button>
                          </div>
                        </Card>
                      );
                    })}
                  </div>
                )}
              </div>
              <div>
                <h3>Lời mời đã gửi ({sentInvitations.length})</h3>
                {sentInvitations.length === 0 ? (
                  <p className="muted small">Chưa có lời mời đã gửi nào đang chờ.</p>
                ) : (
                  <div className="stack-sm">
                    {sentInvitations.map((inv) => {
                      const receiver = peopleById.get(inv.receiverId);
                      return (
                        <Card key={inv.id} className="between wrap">
                          <div className="row gap-sm">
                            <Avatar name={receiver?.name ?? "Thành viên Aresa"} src={portrait(inv.receiverId)} />
                            <div>
                              <strong>{receiver?.name ?? inv.receiverId}</strong>
                              <p className="small muted">
                                {[receiver?.headline, receiver?.company].filter(Boolean).join(" · ") || "Đang chờ phản hồi"}
                              </p>
                            </div>
                          </div>
                          <Button
                            variant="secondary"
                            disabled={!!busy}
                            onClick={() => void withdrawInvitation(inv)}
                          >
                            Thu hồi
                          </Button>
                        </Card>
                      );
                    })}
                  </div>
                )}
              </div>
            </div>
          ) : (
            <>
              {visible?.length === 0 && <Empty title="Chưa có thành viên trong danh sách này" />}
              <div className="people-grid candidate-network-grid section-gap">
                {visible?.map((person) => {
                  const relation = relationById.get(person.accountId);
                  const conn = connectionByPeer.get(person.accountId);
                  const connected = Boolean(relation?.connected || conn);
                  const incomingInv = receivedBySender.get(person.accountId);
                  const outgoingInv = sentByReceiver.get(person.accountId);

                  return (
                    <Card key={person.accountId} className="person-card candidate-network-card">
                      <Avatar name={person.name} size="lg" src={portrait(person.accountId)} />
                      <div className="network-person-copy">
                        <h3>{person.name}</h3>
                        <p>{person.headline || "Thành viên Aresa"}</p>
                        <p className="network-person-company">{[person.company, person.location].filter(Boolean).join(" · ")}</p>
                      </div>
                      <div className="candidate-network-skills">
                        {person.skills.map((skill) => <Badge key={skill}>{skill}</Badge>)}
                      </div>
                      <div className="candidate-network-actions">
                        <Button variant="ghost" onClick={() => setSelected(person)}>Xem hồ sơ</Button>
                        {connected && conn ? (
                          <Button
                            variant="secondary"
                            disabled={!!busy || !relationsReady}
                            onClick={() => void removeConnection(person, conn.id)}
                          >
                            Hủy kết nối
                          </Button>
                        ) : incomingInv ? (
                          <Button
                            disabled={!!busy || !relationsReady}
                            onClick={() => void acceptInvitation(incomingInv)}
                          >
                            Chấp nhận
                          </Button>
                        ) : outgoingInv ? (
                          <Button
                            variant="secondary"
                            disabled={!!busy || !relationsReady}
                            onClick={() => void withdrawInvitation(outgoingInv)}
                          >
                            Thu hồi lời mời
                          </Button>
                        ) : (
                          <Button
                            variant="secondary"
                            disabled={!!busy || !relationsReady}
                            onClick={() => void sendInvitation(person)}
                          >
                            Kết nối
                          </Button>
                        )}
                        <Button
                          variant="secondary"
                          disabled={!!busy || !relationsReady}
                          onClick={() => void toggleFollow(person, Boolean(relation?.following))}
                        >
                          {relation?.following ? "Bỏ theo dõi" : "Theo dõi"}
                        </Button>
                        <Button disabled={!!busy || !relationsReady} onClick={() => void message(person)}>
                          Nhắn tin
                        </Button>
                      </div>
                    </Card>
                  );
                })}
              </div>
            </>
          )}
        </Card>
      </div>
      {selected && (
        <Modal title={selected.name} onClose={() => setSelected(null)}>
          <div className="row gap-sm">
            <Avatar name={selected.name} size="lg" src={portrait(selected.accountId)} />
            <div>
              <strong>{selected.headline || "Thành viên Aresa"}</strong>
              <p>{[selected.company, selected.location].filter(Boolean).join(" · ")}</p>
            </div>
          </div>
          <div className="row gap-sm wrap">{selected.skills.map((skill) => <Badge key={skill}>{skill}</Badge>)}</div>
          <CandidateCareer key={selected.accountId} person={selected} />
        </Modal>
      )}
    </>
  );
}

function CandidateCareer({ person }: { person: Candidate }) {
  const [career, setCareer] = useState<Career | null>(null);
  const [error, setError] = useState("");
  useEffect(() => {
    const request = new AbortController();
    apiRequest<{ data: Career }>("pro", `/candidate-directory/${encodeURIComponent(person.accountId)}/career`,
      { signal: request.signal })
      .then((result) => { if (!request.signal.aborted) setCareer(result.data); })
      .catch((cause) => { if (!request.signal.aborted) setError(cause.message); });
    return () => request.abort();
  }, [person.accountId]);

  if (error) return <p role="alert">{error}</p>;
  if (!career) return <p role="status">Đang tải kinh nghiệm và học vấn…</p>;
  return (
    <div className="stack-sm section-gap">
      <h3>Kinh nghiệm</h3>
      {career.experience.length === 0 && <p className="muted small">Chưa cập nhật kinh nghiệm.</p>}
      {career.experience.map((job, i) => (
        <Card key={i}>
          <strong>{job.title}</strong>
          <p>{job.company} · {job.startDate?.slice(0, 4)} – {job.endDate?.slice(0, 4) ?? "Hiện tại"}</p>
          {job.description && <p>{job.description}</p>}
        </Card>
      ))}
      <h3>Học vấn</h3>
      {career.education.length === 0 && <p className="muted small">Chưa cập nhật học vấn.</p>}
      {career.education.map((course, i) => (
        <Card key={i}>
          <strong>{course.school}</strong>
          <p>{course.degree} {course.major} · {course.startYear} – {course.endYear}</p>
        </Card>
      ))}
    </div>
  );
}
