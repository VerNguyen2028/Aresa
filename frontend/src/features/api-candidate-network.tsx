"use client";

import { useEffect, useState } from "react";
import { useRouter, useSearchParams } from "next/navigation";
import { useApp } from "@/components/provider";
import { Avatar, Badge, Button, ButtonLink, Card, Empty, Modal, PageHeading, SearchInput, Tabs } from "@/components/ui";
import { apiRequest, envoyUrl } from "@/services/backend-api";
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
type Relationship = { targetUserId: string; following: boolean; blocked: boolean };
type NetworkOverview = { pendingSent: number; connections: number; following: number };
type Career = {
  experience: { title: string; company: string; description: string; startDate: string; endDate: string | null }[];
  education: { school: string; degree: string; major: string; startYear: number; endYear: number }[];
};
const tabs = ["Gợi ý cho bạn", "Tất cả ứng viên", "Đang theo dõi"];
const portrait = (id: string) =>
  envoyUrl(`/svc/pro/api/v1/candidate-directory/${encodeURIComponent(id)}/portrait`);

export default function ApiCandidateNetwork() {
  const router = useRouter();
  const { data: app } = useApp();
  const params = useSearchParams();
  const [people, setPeople] = useState<Candidate[] | null>(null);
  const [relations, setRelations] = useState<Relationship[]>([]);
  const [relationsReady, setRelationsReady] = useState(false);
  const tab = params.get("tab") === "following" ? tabs[2] : params.get("tab") === "all" ? tabs[1] : tabs[0];
  const [search, setSearch] = useState("");
  const [error, setError] = useState("");
  const [busy, setBusy] = useState("");
  const [selected, setSelected] = useState<Candidate | null>(null);
  const [retry, setRetry] = useState(0);
  const [overview, setOverview] = useState<NetworkOverview | null>(null);
  const [overviewError, setOverviewError] = useState(false);
  const [overviewRevision, setOverviewRevision] = useState(0);

  useEffect(() => {
    const request = new AbortController();
    setOverviewError(false);
    apiRequest<{ data: NetworkOverview }>("net", "/network/overview", { signal: request.signal })
      .then(({ data }) => { if (!request.signal.aborted) setOverview(data); })
      .catch(() => {
        if (!request.signal.aborted) {
          setOverview(null);
          setOverviewError(true);
        }
      });
    return () => request.abort();
  }, [overviewRevision]);

  useEffect(() => {
    const request = new AbortController();
    async function load() {
      setError("");
      try {
        const { data } = await apiRequest<{data: Candidate[]}>("pro", "/candidate-directory", { signal: request.signal });
        if (request.signal.aborted) return;
        setPeople(data);
        if (data.length) {
          const result = await apiRequest<{data: {items: Relationship[]}}>("net", "/network/relationships/batch", {
            method: "POST",
            body: JSON.stringify({ targetIds: data.map(person => person.accountId) }),
            signal: request.signal,
          });
          if (request.signal.aborted) return;
          setRelations(result.data.items);
        }
        setRelationsReady(true);
      } catch (cause) {
        if (!request.signal.aborted)
          setError(cause instanceof Error ? cause.message : "Chưa tải được mạng lưới ứng viên.");
      }
    }
    void load();
    return () => request.abort();
  }, [retry]);

  const toggleFollow = async (person: Candidate, following: boolean) => {
    setBusy(person.accountId);
    setError("");
    try {
      const { data } = await apiRequest<{data: {following: boolean}}>(
        "net", `/follows/USER/${encodeURIComponent(person.accountId)}`,
        { method: following ? "DELETE" : "PUT", body: "{}" },
      );
      setRelations(current => current.map(item => item.targetUserId === person.accountId
        ? { ...item, following: data.following } : item));
      setOverviewRevision(value => value + 1);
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
      const thread = await messagingApi.openDirectory(person.accountId);
      const inbox = app.session?.role === "company" ? "/company/inbox" : "/messages";
      router.push(`${inbox}?id=${encodeURIComponent(thread.id)}`);
    } catch (cause) {
      setError(cause instanceof Error ? cause.message : "Không thể mở cuộc trò chuyện.");
    } finally {
      setBusy("");
    }
  };

  const query = search.trim().toLocaleLowerCase("vi");
  const visible = people?.filter(person => {
    const relation = relations.find(item => item.targetUserId === person.accountId);
    return !relation?.blocked && (tab !== tabs[0] || person.featured)
      && (tab !== tabs[2] || relation?.following)
      && [person.name, person.headline, person.company, ...person.skills].join(" ").toLocaleLowerCase("vi").includes(query);
  });

  return (
    <>
      <PageHeading title="Mạng lưới" description="Khám phá và liên hệ với ứng viên trên Aresa."
      />
      <div className="candidate-network-layout">
      <aside aria-labelledby="candidate-network-overview-title">
        <Card className="candidate-network-overview">
          <h2 id="candidate-network-overview-title">Tổng quan mạng lưới</h2>
          <dl>
            <div><dt>Lời mời đã gửi</dt><dd>{overview?.pendingSent.toLocaleString("vi-VN") ?? "–"}</dd></div>
            <div><dt>Kết nối</dt><dd>{overview?.connections.toLocaleString("vi-VN") ?? "–"}</dd></div>
            <div><dt>Đang theo dõi</dt><dd>{overview?.following.toLocaleString("vi-VN") ?? "–"}</dd></div>
          </dl>
          {overviewError && (
            <p className="candidate-network-overview-error" role="status">
              Chưa tải được số liệu.{" "}
              <button type="button" onClick={() => setOverviewRevision(value => value + 1)}>Thử lại</button>
            </p>
          )}
          <div className="candidate-network-overview-links">
            <ButtonLink href="/network/invitations" variant="ghost">Lời mời kết nối</ButtonLink>
            <ButtonLink href="/network?tab=connected" variant="ghost">Đã kết nối</ButtonLink>
          </div>
        </Card>
      </aside>
      <Card className="candidate-network-directory">
        <div className="network-section-heading">
          <h2>{tab === tabs[0] ? "Ứng viên nổi bật" : tab}</h2>
          <SearchInput value={search} onChange={setSearch} label="Tìm ứng viên" placeholder="Tên, kỹ năng hoặc công ty" />
        </div>
        <Tabs items={tabs} value={tab} onChange={next => router.replace(
          next === tabs[2] ? "/network?tab=following" : next === tabs[1] ? "/network?tab=all" : "/network",
          { scroll: false },
        )} />
        {error && (
          <div className="row gap-sm wrap" role="alert">
            <span>{error}</span>
            <Button variant="secondary" onClick={() => setRetry(value => value + 1)}>Tải lại</Button>
          </div>
        )}
        {!people && !error && <p role="status">Đang tải hồ sơ ứng viên…</p>}
        {visible?.length === 0 && <Empty title="Chưa có ứng viên trong danh sách này" />}
        <div className="people-grid candidate-network-grid section-gap">
          {visible?.map(person => {
            const relation = relations.find(item => item.targetUserId === person.accountId);
            return (
              <Card key={person.accountId} className="person-card candidate-network-card">
                <Avatar name={person.name} size="lg" src={portrait(person.accountId)} />
                <div className="network-person-copy">
                  <h3>{person.name}</h3>
                  <p>{person.headline}</p>
                  <p className="network-person-company">{[person.company, person.location].filter(Boolean).join(" · ")}</p>
                </div>
                <div className="candidate-network-skills">{person.skills.map(skill => <Badge key={skill}>{skill}</Badge>)}</div>
                <div className="candidate-network-actions">
                  <Button variant="ghost" onClick={() => setSelected(person)}>Xem hồ sơ</Button>
                  <Button variant="secondary" disabled={!!busy || !relationsReady} onClick={() => toggleFollow(person, Boolean(relation?.following))}>
                    {relation?.following ? "Bỏ theo dõi" : "Theo dõi"}
                  </Button>
                  <Button disabled={!!busy || !relationsReady} onClick={() => message(person)}>Nhắn tin</Button>
                </div>
              </Card>
            );
          })}
        </div>
      </Card>
      </div>
      {selected && (
        <Modal title={selected.name} onClose={() => setSelected(null)}>
          <div className="row gap-sm">
            <Avatar name={selected.name} size="lg" src={portrait(selected.accountId)} />
            <div>
              <strong>{selected.headline}</strong>
              <p>{[selected.company, selected.location].filter(Boolean).join(" · ")}</p>
            </div>
          </div>
          <div className="row gap-sm wrap">{selected.skills.map(skill => <Badge key={skill}>{skill}</Badge>)}</div>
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
    apiRequest<{data: Career}>("pro", `/candidate-directory/${encodeURIComponent(person.accountId)}/career`,
      { signal: request.signal })
      .then(result => { if (!request.signal.aborted) setCareer(result.data); })
      .catch(cause => { if (!request.signal.aborted) setError(cause.message); });
    return () => request.abort();
  }, [person.accountId]);

  if (error) return <p role="alert">{error}</p>;
  if (!career) return <p role="status">Đang tải kinh nghiệm và học vấn…</p>;
  return (
    <div className="stack-sm section-gap">
      <h3>Kinh nghiệm</h3>
      {career.experience.map((job, i) => (
        <Card key={i}>
          <strong>{job.title}</strong>
          <p>{job.company} · {job.startDate?.slice(0, 4)} – {job.endDate?.slice(0, 4) ?? "Hiện tại"}</p>
          {job.description && <p>{job.description}</p>}
        </Card>
      ))}
      <h3>Học vấn</h3>
      {career.education.map((course, i) => (
        <Card key={i}>
          <strong>{course.school}</strong>
          <p>{course.degree} {course.major} · {course.startYear} – {course.endYear}</p>
        </Card>
      ))}
    </div>
  );
}
