"use client";

import Link from "next/link";
import { useSearchParams } from "next/navigation";
import { useEffect, useRef, useState } from "react";
import {
  ArrowLeft,
  ArrowRight,
  BriefcaseBusiness,
  FileText,
  GraduationCap,
  Mail,
  MapPin,
  MessageSquare,
  Pencil,
  Plus,
  Share2,
  ShieldCheck,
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
  Modal,
  PageHeading,
  Tabs,
} from "@/components/ui";
import { service } from "@/services/aresa-service";
import type { Person } from "@/types";
import { PostCard } from "./feed";
import { ApiFeedPosts } from "./api-feed";
import { apiMode } from "@/services/backend-api";
import type { OwnProfileDetails } from "@/services/profile-api";
import { cvApi, type SavedCv } from "@/services/cv-api";
import { ResourceStatus } from "./api-company";
import { ProfileSectionEditor, type ProfileSection } from "./profile-section-editor";
import { CvUpload } from "./cv-upload";
import {
  getCandidateDetails,
  type CandidateDetails,
} from "./candidate-profile-data";
import "./candidate-profile.css";

type Featured = CandidateDetails["featured"][number] & { href?: string };

const careerMonth = new Intl.DateTimeFormat("vi-VN", {
  month: "2-digit",
  year: "numeric",
  timeZone: "UTC",
});

export function CandidateProfile({
  personId,
  onMessage,
  ownDetails,
  reloadOwnDetails,
  cvLibrary,
}: {
  personId?: string;
  onMessage?: () => void | Promise<void>;
  ownDetails?: OwnProfileDetails;
  reloadOwnDetails?: () => void;
  cvLibrary?: { value?: SavedCv[]; loading: boolean; error: string; reload: () => void };
}) {
  const { data, run, requireAuth, toast, busy } = useApp();
  const params = useSearchParams();
  const own = personId === undefined;
  const professionalDetails = own ? ownDetails : undefined;
  const portraitUrl = professionalDetails?.portraitUrl;
  const education = professionalDetails?.education ?? [];
  const personalActivityId = apiMode && own ? data.session?.accountId : undefined;
  const person = data.people.find((item) => item.id === personId);
  const name = own ? data.profile.name : (person?.name ?? "");
  const headline = own ? data.profile.headline : (person?.headline ?? "");
  const company = own ? (professionalDetails?.company ?? data.profile.company) : (person?.company ?? "");
  const details = person ? getCandidateDetails(person) : null;
  const location = own ? data.profile.location : details?.location;
  const school = own ? (education[0]?.school ?? data.profile.school) : details?.school;
  const about = own ? data.profile.about : details?.about;
  const skills = own ? (professionalDetails?.skills.map((skill) => skill.name) ?? data.profile.skills) : (details?.skills ?? []);
  const posts = data.posts.filter((post) =>
    own
      ? post.own && post.authorType !== "company"
      : post.authorType !== "company" &&
        post.author === name &&
        (!post.audience || post.audience === "Công khai"),
  );
  const comments = data.posts
    .filter((post) => own || !post.audience || post.audience === "Công khai")
    .flatMap((post) =>
      post.comments
        .filter((comment) => comment.author === name)
        .map((comment) => ({ ...comment, post })),
    );
  const experience: CandidateDetails["experience"] = professionalDetails
    ? professionalDetails.experience.map((job) => ({
        role: job.title,
        company: job.company ?? "",
        description: job.description ?? undefined,
        period: job.startDate
          ? `${careerMonth.format(new Date(job.startDate))} – ${job.endDate ? careerMonth.format(new Date(job.endDate)) : "Hiện tại"}`
          : undefined,
      }))
    : own
    ? data.profile.experience || company
      ? [
          {
            role: headline.split(" · ")[0],
            company,
            description: data.profile.experience,
            location,
          },
        ]
      : []
    : (details?.experience ?? []);
  const featured: Featured[] = own
    ? [
        ...(data.profile.cv
          ? [
              {
                title: data.profile.cv.name,
                description:
                  "Kinh nghiệm, kỹ năng và hành trình nghề nghiệp của mình.",
                image: "/landing/career-workspace.webp",
                tag: "CV & hồ sơ",
                href: "/cv",
              },
            ]
          : []),
        ...posts.slice(0, 1).map((post) => ({
          title: post.content.split("\n")[0],
          description: "Một chia sẻ từ hoạt động của mình trên Aresa.",
          image: "/landing/career-conversation.webp",
          tag: "Bài viết",
          href: `/posts/detail?id=${post.id}`,
        })),
      ]
    : (details?.featured ?? []);
  const suggested = data.people.filter(
    (item) => item.id !== personId && item.name !== name,
  );
  const [activityTab, setActivityTab] = useState("Bài đăng");
  const [section, setSection] = useState(
    params.get("tab") === "activity" ? "Hoạt động" : "Giới thiệu",
  );
  const [contactOpen, setContactOpen] = useState(false);
  const [editingSection, setEditingSection] = useState<ProfileSection | null>(null);
  const [cvUploadOpen, setCvUploadOpen] = useState(false);
  const [cvUploading, setCvUploading] = useState(false);
  const sectionEdit = (section: ProfileSection, label: string) =>
    professionalDetails ? (
      <IconButton label={label} onClick={() => setEditingSection(section)}><Pencil size={17} /></IconButton>
    ) : !apiMode ? (
      <Link href="/profile/edit" aria-label={label}><Pencil size={17} /></Link>
    ) : null;
  const [shareOpen, setShareOpen] = useState(false);
  const [preview, setPreview] = useState<Featured | null>(null);
  const [sticky, setSticky] = useState(false);
  const hero = useRef<HTMLDivElement>(null);
  const intro = useRef<HTMLElement>(null);
  const activity = useRef<HTMLElement>(null);

  useEffect(() => {
    const target = hero.current;
    if (!target) return;
    const headerHeight =
      document.querySelector(".topbar")?.getBoundingClientRect().height ?? 78;
    const observer = new IntersectionObserver(
      ([entry]) => {
        setSticky(!entry.isIntersecting && entry.boundingClientRect.top < 0);
      },
      { rootMargin: `-${headerHeight}px 0px 0px 0px` },
    );
    observer.observe(target);
    return () => observer.disconnect();
  }, [personId]);

  useEffect(() => {
    if (params.get("tab") !== "activity") return;
    const frame = requestAnimationFrame(() =>
      activity.current?.scrollIntoView({ block: "start" }),
    );
    return () => cancelAnimationFrame(frame);
  }, [params]);

  const showSection = (value: string) => {
    setSection(value);
    const target = value === "Hoạt động" ? activity.current : intro.current;
    target?.scrollIntoView({
      block: "start",
      behavior: window.matchMedia("(prefers-reduced-motion: reduce)").matches
        ? "auto"
        : "smooth",
    });
  };
  const connect = (
    candidate: Person,
    action: "send" | "remove" | "accept" | "follow",
  ) => {
    if (!requireAuth(`/network/profile?id=${candidate.id}`)) return;
    void run(
      service.connect(candidate.id, action),
      action === "send"
        ? "Đã gửi lời mời kết nối"
        : action === "accept"
          ? "Đã chấp nhận kết nối"
          : undefined,
    );
  };
  const follow = (candidate: Person, compact = false) => (
    <Button
      variant="secondary"
      aria-pressed={candidate.followed}
      disabled={busy}
      onClick={() => connect(candidate, "follow")}
      aria-label={
        compact
          ? `${candidate.followed ? "Bỏ theo dõi" : "Theo dõi"} ${candidate.name}`
          : undefined
      }
    >
      {!candidate.followed && <Plus size={16} />}
      {candidate.followed ? "Bỏ theo dõi" : "Theo dõi"}
    </Button>
  );
  const actions = () =>
    own ? (
      <>
        <ButtonLink href="/profile/edit">
          <Pencil size={16} />
          Chỉnh sửa hồ sơ
        </ButtonLink>
        <ButtonLink href="/cv" variant="secondary">
          <FileText size={16} />
          CV của tôi
        </ButtonLink>
      </>
    ) : person ? (
      <>
        {person.relation === "received" ? (
          <>
            <Button disabled={busy} onClick={() => connect(person, "accept")}>
              Chấp nhận kết nối
            </Button>
            <Button
              variant="secondary"
              disabled={busy}
              onClick={() => connect(person, "remove")}
            >
              Bỏ qua
            </Button>
          </>
        ) : person.relation === "sent" ? (
          <Button
            variant="secondary"
            disabled={busy}
            onClick={() => connect(person, "remove")}
          >
            Thu hồi lời mời
          </Button>
        ) : person.relation !== "connected" ? (
          <Button
            aria-label="+ Kết nối"
            disabled={busy}
            onClick={() => connect(person, "send")}
          >
            <Plus size={17} />
            Kết nối
          </Button>
        ) : null}
        <Button
          variant={person.relation === "connected" ? "primary" : "secondary"}
          onClick={() => void onMessage?.()}
          disabled={busy}
        >
          <MessageSquare size={16} />
          Nhắn tin
        </Button>
        {!["received", "sent"].includes(person.relation) && follow(person)}
      </>
    ) : null;
  const copyProfile = async () => {
    try {
      await navigator.clipboard.writeText(window.location.href);
      toast("Đã sao chép liên kết hồ sơ");
      setShareOpen(false);
    } catch {
      toast("Bạn có thể chọn và sao chép liên kết trong ô bên dưới.");
    }
  };
  const suggestion = (candidate: Person) => (
    <div className="candidate-suggestion" key={candidate.id}>
      <Link
        href={`/network/profile?id=${candidate.id}`}
        aria-label={`Xem hồ sơ ${candidate.name}`}
      >
        <Avatar name={candidate.name} color={candidate.color} />
      </Link>
      <div className="candidate-suggestion-copy">
        <h3>
          <Link href={`/network/profile?id=${candidate.id}`}>
            {candidate.name}
          </Link>
        </h3>
        <p>{candidate.headline}</p>
        {candidate.relation === "connected" ? (
          <ButtonLink
            href={`/network/profile?id=${candidate.id}`}
            variant="secondary"
          >
            Xem hồ sơ
          </ButtonLink>
        ) : candidate.relation === "sent" ? (
          <Button
            variant="secondary"
            disabled={busy}
            onClick={() => connect(candidate, "remove")}
            aria-label={`Thu hồi lời mời ${candidate.name}`}
          >
            Đã gửi lời mời
          </Button>
        ) : candidate.relation === "received" ? (
          <Button
            variant="secondary"
            disabled={busy}
            onClick={() => connect(candidate, "accept")}
            aria-label={`Chấp nhận kết nối ${candidate.name}`}
          >
            Chấp nhận
          </Button>
        ) : (
          <Button
            variant="secondary"
            disabled={busy}
            onClick={() => connect(candidate, "send")}
            aria-label={`Kết nối với ${candidate.name}`}
          >
            <Plus size={15} />
            Kết nối
          </Button>
        )}
      </div>
    </div>
  );

  if (!own && !person)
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

  return (
    <div className="candidate-profile">
      {!own && (
        <Link className="back-link" href="/network">
          <ArrowLeft size={17} />
          Quay lại mạng lưới
        </Link>
      )}
      {sticky && (
        <div
          className="candidate-sticky-bar is-visible"
          aria-label="Thao tác nhanh với hồ sơ"
        >
          <div className="candidate-sticky-inner">
            <div className="candidate-sticky-person">
              <Avatar name={name} size="sm" src={portraitUrl} />
              <div>
                <strong>{name}</strong>
                <p>{headline}</p>
              </div>
            </div>
            <div className="candidate-sticky-actions">{actions()}</div>
          </div>
        </div>
      )}
      <div className="candidate-columns">
        <div className="candidate-main">
          <div ref={hero}>
            <Card
              className={`candidate-hero ${own ? "" : "person-profile-hero"}`}
            >
              <div className="candidate-cover" aria-hidden="true">
                <div className="candidate-cover-wordmark">
                  <strong>ARESA.</strong>
                  <small>Kết nối để tiến xa</small>
                </div>
              </div>
              <div className="candidate-hero-body">
                <div className="candidate-avatar-row">
                  <Avatar name={name} color={person?.color} size="xl" src={portraitUrl} />
                  <div className="candidate-hero-tools">
                    <IconButton
                      label="Thông tin liên hệ"
                      onClick={() => setContactOpen(true)}
                    >
                      <Mail size={18} />
                    </IconButton>
                    {!own && (
                      <IconButton
                        label="Chia sẻ hồ sơ"
                        onClick={() => setShareOpen(true)}
                      >
                        <Share2 size={18} />
                      </IconButton>
                    )}
                  </div>
                </div>
                <div className="candidate-identity-grid">
                  <div className="candidate-identity">
                    <div className="candidate-name-line">
                      <h1>{name}</h1>
                      {own && data.settings.verified && (
                        <ShieldCheck
                          size={23}
                          className="success-color"
                          aria-label="Email đã xác minh"
                        />
                      )}
                    </div>
                    <p className="candidate-headline">{headline}</p>
                    <div className="candidate-location">
                      {location && (
                        <>
                          <MapPin size={14} />
                          <span>{location}</span>
                          <span aria-hidden="true">·</span>
                        </>
                      )}
                      <button
                        className="text-button"
                        onClick={() => setContactOpen(true)}
                      >
                        Thông tin liên hệ
                      </button>
                    </div>
                    <div className="candidate-meta">
                      <strong>
                        {own
                          ? `${data.people.filter((item) => item.relation === "connected").length} kết nối`
                          : `${person!.mutual} kết nối chung`}
                      </strong>
                      {person?.relation === "connected" && (
                        <Badge tone="green">Đã kết nối</Badge>
                      )}
                      {person?.relation === "sent" && (
                        <Badge tone="amber">Đã gửi lời mời</Badge>
                      )}
                      {person?.relation === "received" && (
                        <Badge tone="amber">Đã nhận lời mời</Badge>
                      )}
                    </div>
                  </div>
                  <div className="candidate-affiliations">
                    {company && (
                      <div>
                        <Avatar name={company} square />
                        <span>{company}</span>
                      </div>
                    )}
                    {school && (
                      <div>
                        <GraduationCap size={26} />
                        <span>{school}</span>
                      </div>
                    )}
                    {!school && skills.length > 0 && (
                      <div>
                        <BriefcaseBusiness size={25} />
                        <span>{skills.slice(0, 2).join(" · ")}</span>
                      </div>
                    )}
                  </div>
                </div>
                <div className="candidate-actions">{actions()}</div>
                {own && data.profile.openToWork && (
                  <div className="candidate-status">
                    <BriefcaseBusiness size={20} />
                    <div>
                      <strong>Sẵn sàng cho cơ hội mới</strong>
                      <p>
                        {data.profile.desiredRole || headline} ·{" "}
                        <Link href="/career-preferences">
                          Cập nhật mong muốn nghề nghiệp
                        </Link>
                      </p>
                    </div>
                  </div>
                )}
              </div>
            </Card>
          </div>
          <div className="candidate-section-nav">
            <Tabs
              items={["Giới thiệu", "Hoạt động"]}
              value={section}
              onChange={showSection}
            />
          </div>
          <section className="card candidate-section" ref={intro}>
            <div className="candidate-section-heading">
              <h2>Giới thiệu</h2>
              {own && sectionEdit("about", "Chỉnh sửa giới thiệu")}
            </div>
            <p className="candidate-about pre-line">
              {about ||
                (own
                  ? "Thêm một vài dòng về bạn, điều bạn yêu thích và hướng phát triển sắp tới."
                  : `${name} đang làm việc tại ${company || "cộng đồng Aresa"} với vai trò ${headline}.`)}
            </p>
          </section>
          <Card className="candidate-section">
            <div className="candidate-section-heading">
              <h2>Nổi bật</h2>
              {own && (
                <div className="row">
                  {cvLibrary?.value?.length ? (
                    <Button variant="secondary" onClick={() => setCvUploadOpen(true)}>Thêm CV</Button>
                  ) : null}
                  <Link href="/cv">Quản lý CV <ArrowRight size={15} /></Link>
                </div>
              )}
            </div>
            {cvLibrary && <ResourceStatus {...cvLibrary} />}
            {cvLibrary?.value?.length ? (
              <ul className="stack">
                {cvLibrary.value.map((cv) => (
                  <li key={cv.cvFileId}>
                    <a className="btn btn-secondary" href={cvApi.personalDownload(cv.cvFileId)}>
                      <FileText size={16} /> {cv.cvFileName}
                    </a>
                  </li>
                ))}
              </ul>
            ) : featured.length ? (
              <div className="candidate-featured-grid">
                {featured.map((item) => {
                  const content = (
                    <>
                      <img
                        src={item.image}
                        alt=""
                        width={640}
                        height={360}
                        loading="lazy"
                      />
                      <div className="candidate-featured-copy">
                        <small>{item.tag}</small>
                        <h3>{item.title}</h3>
                        <p>{item.description}</p>
                      </div>
                    </>
                  );
                  return item.href ? (
                    <Link
                      className="candidate-featured-card"
                      href={item.href}
                      key={item.title}
                    >
                      {content}
                    </Link>
                  ) : (
                    <button
                      type="button"
                      className="candidate-featured-card"
                      key={item.title}
                      onClick={() => setPreview(item)}
                    >
                      {content}
                    </button>
                  );
                })}
              </div>
            ) : !cvLibrary?.loading && !cvLibrary?.error && (
              <Empty
                title={
                  own ? "Đặt dấu ấn của bạn ở đây" : "Chưa có nội dung nổi bật"
                }
                description={
                  own
                    ? "Thêm CV để giới thiệu kinh nghiệm và những kỹ năng bạn tự tin nhất."
                    : undefined
                }
                action={
                  cvLibrary ? (
                    <Button variant="secondary" onClick={() => setCvUploadOpen(true)}>Thêm CV</Button>
                  ) : own ? (
                    <ButtonLink href="/cv" variant="secondary">
                      Thêm CV
                    </ButtonLink>
                  ) : undefined
                }
              />
            )}
          </Card>
          <section className="card candidate-section" ref={activity}>
            <div className="candidate-section-heading">
              <div>
                <h2>Hoạt động</h2>
                {!apiMode && <p>{posts.length} bài đăng · {comments.length} bình luận</p>}
              </div>
              {own ? (
                <Link href="/posts/new">
                  Viết bài <Pencil size={15} />
                </Link>
              ) : (
                person && follow(person)
              )}
            </div>
            <div className="candidate-activity-tabs">
              <Tabs
                items={personalActivityId ? ["Bài đăng", "Ảnh"] : ["Bài đăng", "Bình luận"]}
                value={activityTab}
                onChange={setActivityTab}
              />
            </div>
            {personalActivityId ? (
              <ApiFeedPosts key={activityTab} authorId={personalActivityId} authorPortrait={portraitUrl} withImage={activityTab === "Ảnh"} />
            ) : activityTab === "Bài đăng" ? (
              posts.length ? (
                <div className="candidate-activity-grid">
                  {posts.map((post) => (
                    <PostCard post={post} key={post.id} />
                  ))}
                </div>
              ) : (
                <Empty
                  title={
                    own
                      ? "Chia sẻ câu chuyện đầu tiên"
                      : "Chưa có bài viết công khai"
                  }
                  description={
                    own
                      ? "Một dự án mới, một điều vừa học được hay một trải nghiệm đáng nhớ."
                      : undefined
                  }
                  action={
                    own ? (
                      <ButtonLink href="/posts/new" variant="secondary">
                        Viết bài
                      </ButtonLink>
                    ) : undefined
                  }
                />
              )
            ) : comments.length ? (
              <div className="candidate-comment-list">
                {comments.map((comment) => (
                  <div
                    className="candidate-comment-item"
                    key={`${comment.post.id}-${comment.id}`}
                  >
                    <Avatar name={name} size="sm" />
                    <div>
                      <strong>{name}</strong>
                      <p>{comment.content}</p>
                      <Link href={`/posts/detail?id=${comment.post.id}`}>
                        Xem bài viết của {comment.post.author}{" "}
                        <ArrowRight size={14} />
                      </Link>
                    </div>
                  </div>
                ))}
              </div>
            ) : (
              <Empty title="Chưa có bình luận công khai" />
            )}
          </section>
          <Card className="candidate-section">
            <div className="candidate-section-heading">
              <h2>Kinh nghiệm</h2>
              {own && sectionEdit("experience", "Chỉnh sửa kinh nghiệm")}
            </div>
            {experience.length ? (
              <div className="candidate-timeline">
                {experience.map((item, index) => (
                  <div
                    className="candidate-experience"
                    key={`${item.company}-${index}`}
                  >
                    <Avatar name={item.company || "CV"} square />
                    <div className="candidate-experience-body">
                      <h3>{item.role}</h3>
                      <p>{item.company}</p>
                      <p className="candidate-experience-meta">
                        {"period" in item && item.period}
                        {item.location && (
                          <>
                            {"period" in item && item.period ? " · " : ""}
                            {item.location}
                          </>
                        )}
                      </p>
                      {item.description && (
                        <p className="pre-line">{item.description}</p>
                      )}
                    </div>
                  </div>
                ))}
              </div>
            ) : (
              <Empty
                title="Chưa có thông tin kinh nghiệm"
                action={
                  professionalDetails ? (
                    <Button variant="secondary" onClick={() => setEditingSection("experience")}>Thêm kinh nghiệm</Button>
                  ) : own && !apiMode ? (
                    <ButtonLink href="/profile/edit" variant="secondary">
                      Thêm kinh nghiệm
                    </ButtonLink>
                  ) : undefined
                }
              />
            )}
          </Card>
          <Card className="candidate-section">
            <div className="candidate-section-heading">
              <h2>Học vấn</h2>
              {own && sectionEdit("education", "Chỉnh sửa học vấn")}
            </div>
            {education.length > 0 ? (
              <div className="candidate-timeline">
                {education.map((course, index) => {
                  const qualification = [course.degree, course.major].filter(Boolean).join(" · ");
                  return (
                    <div className="candidate-education" key={`${course.school}-${index}`}>
                      <span className="candidate-school-icon"><GraduationCap size={26} /></span>
                      <div>
                        <h3>{course.school}</h3>
                        {qualification && <p>{qualification}</p>}
                        {course.description && <p className="pre-line">{course.description}</p>}
                        {course.startYear && (
                          <p className="candidate-experience-meta">
                            {course.startYear} – {course.endYear ?? "Hiện tại"}
                          </p>
                        )}
                      </div>
                    </div>
                  );
                })}
              </div>
            ) : school || (own && data.profile.certificate) ? (
              <div className="candidate-education">
                <span className="candidate-school-icon">
                  <GraduationCap size={26} />
                </span>
                <div>
                  <h3>{school || data.profile.certificate}</h3>
                  {own && school && data.profile.certificate && (
                    <p>{data.profile.certificate}</p>
                  )}
                </div>
              </div>
            ) : (
              <p className="muted">
                {own
                  ? "Thêm trường học, bằng cấp và ngành học để hoàn thiện hồ sơ."
                  : "Ứng viên chưa cập nhật thông tin học vấn."}
              </p>
            )}
          </Card>
          <Card className="candidate-section">
            <div className="candidate-section-heading">
              <h2>Kỹ năng</h2>
              {own && sectionEdit("skills", "Chỉnh sửa kỹ năng")}
            </div>
            <div className="candidate-skills">
              {skills.length ? (
                skills.map((skill) => (
                  <Badge tone="gray" key={skill}>
                    {skill}
                  </Badge>
                ))
              ) : (
                <p className="muted">Chưa cập nhật kỹ năng.</p>
              )}
            </div>
          </Card>
        </div>
        <aside className="candidate-rail" aria-label="Gợi ý dành cho bạn">
          <Card className="candidate-rail-promo">
            <img
              src="/landing/career-conversation.webp"
              alt="Đồng nghiệp trao đổi trong không gian làm việc"
              width={600}
              height={400}
            />
            <div>
              <small>CƠ HỘI TIẾP THEO</small>
              <h2>Đi xa hơn cùng những kết nối tốt.</h2>
              <p>Khám phá công việc và gặp gỡ những người cùng chuyên môn.</p>
              <ButtonLink href="/jobs" variant="secondary">
                Khám phá việc làm <ArrowRight size={15} />
              </ButtonLink>
            </div>
          </Card>
          {suggested.length > 0 && (
            <Card className="candidate-suggestions">
              <h2>Các hồ sơ khác dành cho bạn</h2>
              {suggested.slice(0, 3).map(suggestion)}
              <Link className="rail-link" href="/network">
                Hiển thị tất cả <ArrowRight size={16} />
              </Link>
            </Card>
          )}
          {suggested.length > 3 && (
            <Card className="candidate-suggestions">
              <h2>Những người bạn có thể biết</h2>
              {suggested.slice(3, 5).map(suggestion)}
            </Card>
          )}
          <p className="candidate-rail-footer">Aresa · Kết nối để tiến xa</p>
        </aside>
      </div>
      {cvUploadOpen && cvLibrary && (
        <Modal title="Thêm CV" onClose={() => { if (!cvUploading) setCvUploadOpen(false); }}>
          <CvUpload
            disabled={cvUploading}
            uploading={cvUploading}
            onUploading={setCvUploading}
            onUploaded={() => {
              cvLibrary.reload();
              setCvUploadOpen(false);
            }}
          />
        </Modal>
      )}
      {editingSection && professionalDetails && (
        <ProfileSectionEditor
          key={editingSection}
          section={editingSection}
          about={data.profile.about}
          details={professionalDetails}
          saveAbout={async (value) => {
            const saved = await run(service.saveProfile({ ...data.profile, about: value }), "Đã lưu giới thiệu");
            if (!saved) throw new Error("Chưa lưu được giới thiệu. Vui lòng kiểm tra thông báo và thử lại.");
          }}
          onSaved={() => {
            setEditingSection(null);
            reloadOwnDetails?.();
          }}
          onClose={() => setEditingSection(null)}
        />
      )}
      {contactOpen && (
        <Modal title="Thông tin liên hệ" onClose={() => setContactOpen(false)}>
          <div className="stack">
            <div className="row">
              <Avatar name={name} />
              <div>
                <strong>{name}</strong>
                <p className="muted">{company}</p>
              </div>
            </div>
            {own ? (
              <div>
                <strong>Email</strong>
                <p>{data.session?.email || "Chưa cập nhật"}</p>
              </div>
            ) : (
              <p>
                Gửi tin nhắn trên Aresa để trao đổi về công việc và cơ hội hợp
                tác.
              </p>
            )}
            {!own && (
              <Button
                onClick={() => {
                  setContactOpen(false);
                  void onMessage?.();
                }}
              >
                <MessageSquare size={16} />
                Nhắn tin
              </Button>
            )}
          </div>
        </Modal>
      )}
      {shareOpen && (
        <Modal title="Chia sẻ hồ sơ" onClose={() => setShareOpen(false)}>
          <div className="stack">
            <label className="field">
              <span>Liên kết hồ sơ</span>
              <input
                value={
                  typeof window === "undefined" ? "" : window.location.href
                }
                readOnly
                onFocus={(event) => event.currentTarget.select()}
              />
            </label>
            <Button onClick={() => void copyProfile()}>
              <Share2 size={16} />
              Sao chép liên kết
            </Button>
          </div>
        </Modal>
      )}
      {preview && (
        <Modal title={preview.title} onClose={() => setPreview(null)}>
          <div className="stack">
            <div className="candidate-featured-preview">
              <img src={preview.image} alt="" width={900} height={500} />
            </div>
            <Badge tone="gray">{preview.tag}</Badge>
            <p>{preview.description}</p>
            <Button
              onClick={() => {
                setPreview(null);
                requestAnimationFrame(() => showSection("Hoạt động"));
              }}
            >
              Xem hoạt động <ArrowRight size={16} />
            </Button>
          </div>
        </Modal>
      )}
    </div>
  );
}
