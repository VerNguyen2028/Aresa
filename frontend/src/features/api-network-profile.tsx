"use client";

import { useCallback, useState } from "react";
import { useRouter, useSearchParams } from "next/navigation";
import { BriefcaseBusiness, MapPin, MessageCircle, UserPlus } from "lucide-react";
import { Avatar, Badge, Button, Card, Empty, PageHeading, Tabs } from "@/components/ui";
import { apiRequest } from "@/services/backend-api";
import { messagingApi } from "@/services/messaging-api";
import { isOrgId } from "@/services/org-api";
import { portrait, type Candidate } from "./api-candidate-network";
import { ResourceStatus, useOrgResource } from "./api-company";
import { ApiFeedPosts } from "./api-feed";
import "./network-profile.css";

type Relationship = { following: boolean; blocked: boolean; connected: boolean };
type Stats = { followerCount: number; connectionCount: number };
type Career = {
  experience: { title: string; company: string | null; description: string | null; startDate: string; endDate: string | null }[];
  education: { school: string; degree: string | null; major: string | null; startYear: number | null; endYear: number | null }[];
  openToWork?: { desiredRole: string | null; location: string | null; workMode: string | null } | null;
};

const message = (cause: unknown) => cause instanceof Error ? cause.message : "Vui lòng thử lại.";
const items = (...values: (string | null | undefined)[]) => values.filter(Boolean).join(" · ");
const month = new Intl.DateTimeFormat("vi-VN", { month: "2-digit", year: "numeric", timeZone: "UTC" });
const dateLabel = (value: string) => month.format(new Date(value));

export default function ApiNetworkProfile() {
  const id = useSearchParams().get("id") ?? "";
  if (!isOrgId(id)) {
    return <Empty title="Không tìm thấy hồ sơ ứng viên" action={<a href="/network">Về Mạng lưới</a>} />;
  }
  return <NetworkProfile key={id} id={id} />;
}

function NetworkProfile({ id }: { id: string }) {
  const state = useOrgResource(useCallback(async (signal: AbortSignal) => {
    const { data: relationship } = await apiRequest<{ data: Relationship }>("net", `/network/${id}/relationship`, { signal });
    if (relationship.blocked) throw new Error("Hồ sơ này hiện không khả dụng.");
    const { data: candidate } = await apiRequest<{ data: Candidate }>("pro", `/candidate-directory/${id}`, { signal });
    return { relationship, candidate };
  }, [id]));

  if (!state.value || state.error) {
    return <><PageHeading title="Hồ sơ nghề nghiệp" back="/network" /><ResourceStatus {...state} /></>;
  }

  return <ProfileDetails candidate={state.value.candidate} initialRelation={state.value.relationship} />;
}

function ProfileDetails({ candidate, initialRelation }: { candidate: Candidate; initialRelation: Relationship }) {
  const router = useRouter();
  const id = candidate.accountId;
  const [following, setFollowing] = useState(initialRelation.following);
  const [followerCount, setFollowerCount] = useState<number>();
  const [busy, setBusy] = useState<"follow" | "message" | null>(null);
  const [error, setError] = useState("");
  const [tab, setTab] = useState("Bài đăng");
  const career = useOrgResource(useCallback(async (signal: AbortSignal) =>
    (await apiRequest<{ data: Career }>("pro", `/candidate-directory/${id}/career`, { signal })).data, [id]));
  const stats = useOrgResource(useCallback(async (signal: AbortSignal) =>
    (await apiRequest<{ data: Stats }>("net", `/network/${id}/stats`, { signal })).data, [id]));

  async function follow() {
    setBusy("follow");
    setError("");
    try {
      const { data } = await apiRequest<{ data: { following: boolean; followerCount: number } }>(
        "net", `/follows/USER/${id}`, { method: following ? "DELETE" : "PUT", body: "{}" },
      );
      setFollowing(data.following);
      setFollowerCount(data.followerCount);
    } catch (cause) {
      setError(message(cause));
    } finally {
      setBusy(null);
    }
  }

  async function chat() {
    setBusy("message");
    setError("");
    try {
      const thread = await messagingApi.openDirectory(id);
      router.push(`/messages?id=${encodeURIComponent(thread.id)}`);
    } catch (cause) {
      setError(message(cause));
    } finally {
      setBusy(null);
    }
  }

  const contactCount = stats.value?.connectionCount;
  const totalFollowers = followerCount ?? stats.value?.followerCount;
  const work = career.value?.openToWork;
  const education = career.value?.education ?? [];

  return (
    <div className="network-profile">
      <a className="back-link" href="/network">← Về Mạng lưới</a>
      <Card className="network-profile-header">
        <div className="network-profile-cover" aria-hidden="true" />
        <div className="network-profile-identity">
          <div className="network-profile-main">
            <Avatar name={candidate.name} size="xl" src={portrait(id)} />
            <h1>{candidate.name}</h1>
            {candidate.headline && <p className="network-profile-headline">{candidate.headline}</p>}
            <div className="network-profile-meta">
              {candidate.company && <span><BriefcaseBusiness size={16} aria-hidden="true" />{candidate.company}</span>}
              {candidate.location && <span><MapPin size={16} aria-hidden="true" />{candidate.location}</span>}
            </div>
            <div className="network-profile-meta">
              {typeof contactCount === "number" && <span><strong>{contactCount.toLocaleString("vi-VN")}</strong> kết nối</span>}
              {typeof totalFollowers === "number" && <span><strong>{totalFollowers.toLocaleString("vi-VN")}</strong> người theo dõi</span>}
            </div>
          </div>
          <div className="network-profile-actions">
            <Button variant={following ? "secondary" : "primary"} onClick={() => void follow()} disabled={busy !== null}>
              <UserPlus size={17} aria-hidden="true" /> {busy === "follow" ? "Đang lưu…" : following ? "Bỏ theo dõi" : "Theo dõi"}
            </Button>
            <Button variant="secondary" onClick={() => void chat()} disabled={busy !== null}>
              <MessageCircle size={17} aria-hidden="true" /> {busy === "message" ? "Đang mở…" : "Nhắn tin"}
            </Button>
          </div>
          {error && <p className="network-profile-error" role="alert">{error}</p>}
        </div>
      </Card>

      <div className="network-profile-grid">
        <div className="stack">
          {candidate.summary && (
            <Card className="network-profile-section">
              <h2>Giới thiệu</h2>
              <p className="pre-line">{candidate.summary}</p>
            </Card>
          )}
          <ResourceStatus {...career} />
          <Card className="network-profile-section">
            <h2>Kinh nghiệm</h2>
            {career.value?.experience.length ? (
              <ul className="network-profile-timeline">
                {career.value.experience.map((job, i) => <li key={i}>
                  <div className="network-profile-entry">
                    <h3>{job.title}</h3>
                    {!job.endDate && <Badge tone="green">Hiện tại</Badge>}
                  </div>
                  {job.company && <p>{job.company}</p>}
                  {job.startDate && <p className="muted">{dateLabel(job.startDate)} – {job.endDate ? dateLabel(job.endDate) : "Hiện tại"}</p>}
                  {job.description && <p className="pre-line">{job.description}</p>}
                </li>)}
              </ul>
            ) : career.value && <p className="muted">Chưa có kinh nghiệm được chia sẻ.</p>}
          </Card>
          <Card className="network-profile-section">
            <h2>Học vấn</h2>
            {education.length ? (
              <ul className="network-profile-timeline">
                {education.map((course, i) => <li key={i}>
                  <h3>{course.school}</h3>
                  {items(course.degree, course.major) && <p>{items(course.degree, course.major)}</p>}
                  {course.startYear && <p className="muted">{course.startYear} – {course.endYear ?? "Hiện tại"}</p>}
                </li>)}
              </ul>
            ) : career.value && <p className="muted">Chưa có học vấn được chia sẻ.</p>}
          </Card>
        </div>
        <aside className="stack" aria-label="Kỹ năng và hoạt động">
          {work && <Card className="network-profile-section">
            <h2>Đang tìm việc</h2>
            {work.desiredRole && <p>{work.desiredRole}</p>}
            {items(work.location, work.workMode) && <p className="muted">{items(work.location, work.workMode)}</p>}
          </Card>}
          <Card className="network-profile-section">
            <h2>Kỹ năng</h2>
            {candidate.skills.length ? <div className="network-profile-skills">
              {candidate.skills.map(skill => <Badge key={skill}>{skill}</Badge>)}
            </div> : <p className="muted">Chưa có kỹ năng được chia sẻ.</p>}
          </Card>
          <section className="network-profile-activity">
            <div className="network-profile-activity-title"><h2>Hoạt động</h2>
              <Tabs items={["Bài đăng", "Ảnh"]} value={tab} onChange={setTab} />
            </div>
            <ApiFeedPosts key={tab} authorId={id} authorPortrait={portrait(id)} withImage={tab === "Ảnh"} />
          </section>
        </aside>
      </div>
    </div>
  );
}
