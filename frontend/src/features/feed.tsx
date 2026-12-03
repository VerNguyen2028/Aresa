"use client";
import Link from "next/link";
import { useRouter, useSearchParams } from "next/navigation";
import { useEffect, useId, useRef, useState, type FormEvent } from "react";
import {
  ThumbsUp,
  MessageCircle,
  Share2,
  Bookmark,
  MoreHorizontal,
  ImagePlus,
  ArrowUpRight,
  Sparkles,
  ArrowRight,
  Send,
  Trash2,
  Pencil,
  Flag,
  ChevronLeft,
  ChevronRight,
  Expand,
  Globe2,
} from "lucide-react";
import { useApp } from "@/components/provider";
import {
  Avatar,
  Badge,
  Button,
  ButtonLink,
  Card,
  Empty,
  Field,
  IconButton,
  Modal,
  PageHeading,
  Select,
  TextArea,
} from "@/components/ui";
import { service, validateFile } from "@/services/aresa-service";
import { apiMode } from "@/services/backend-api";
import { searchApi, type SearchJob } from "@/services/search-api";
import type { Post } from "@/types";
import { loginHref } from "@/lib/access";
import { canManageCompanyPost } from "@/lib/post-ownership";
import { ApiFeedPosts, ApiPostEditor } from "./api-feed";
import "./feed-posts.css";

const publicPost = (post: Post) =>
  !post.audience || post.audience === "Công khai";

function PostMedia({ post }: { post: Post }) {
  const photos = post.images?.length
    ? post.images
    : post.image
      ? [
          {
            src: post.image,
            alt: post.imageAlt || "Hình ảnh đính kèm bài viết",
          },
        ]
      : [];
  const track = useRef<HTMLDivElement>(null);
  const [index, setIndex] = useState(0);
  const [preview, setPreview] = useState<(typeof photos)[number] | null>(null);
  const gallery = photos.length > 1;
  const goTo = (next: number) => {
    const container = track.current;
    const item = container?.children[next] as HTMLElement | undefined;
    if (!container || !item) return;
    const left =
      item.getBoundingClientRect().left -
      container.getBoundingClientRect().left +
      container.scrollLeft;
    container.scrollTo({
      left,
      behavior: window.matchMedia("(prefers-reduced-motion: reduce)").matches
        ? "auto"
        : "smooth",
    });
  };
  if (!photos.length) return null;
  return (
    <>
      <div
        className={`post-media ${gallery ? "is-gallery" : ""}`}
        role="region"
        aria-label={`Ảnh trong bài viết của ${post.author}`}
      >
        <div
          ref={track}
          className="post-media-track"
          onScroll={() => {
            const container = track.current;
            if (!container || !gallery) return;
            let closest = 0;
            let distance = Infinity;
            Array.from(container.children).forEach((item, i) => {
              const delta = Math.abs(
                item.getBoundingClientRect().left -
                  container.getBoundingClientRect().left,
              );
              if (delta < distance) {
                distance = delta;
                closest = i;
              }
            });
            setIndex(closest);
          }}
        >
          {photos.map((photo, i) => (
            <button
              type="button"
              className="post-media-item"
              key={`${photo.src}-${i}`}
              onClick={() => setPreview(photo)}
              aria-label={`Xem ảnh ${i + 1} của ${post.author}: ${photo.alt}`}
            >
              <img
                src={photo.src}
                alt={photo.alt}
                className="post-image"
                width={1200}
                height={800}
                loading="lazy"
              />
              <span className="post-media-open" aria-hidden="true">
                <Expand size={17} />
              </span>
            </button>
          ))}
        </div>
        {gallery && (
          <>
            <span className="post-media-count" aria-live="polite">
              {index + 1} / {photos.length} ảnh
            </span>
            <button
              type="button"
              className="post-media-nav previous"
              aria-label="Ảnh trước"
              disabled={index === 0}
              onClick={() => goTo(index - 1)}
            >
              <ChevronLeft size={22} />
            </button>
            <button
              type="button"
              className="post-media-nav next"
              aria-label="Ảnh tiếp theo"
              disabled={index === photos.length - 1}
              onClick={() => goTo(index + 1)}
            >
              <ChevronRight size={22} />
            </button>
          </>
        )}
      </div>
      {preview && (
        <Modal
          title={`Ảnh trong bài viết của ${post.author}`}
          className="post-photo-dialog"
          onClose={() => setPreview(null)}
        >
          <figure className="post-photo-preview">
            <img src={preview.src} alt={preview.alt} />
            <figcaption>{preview.alt}</figcaption>
          </figure>
        </Modal>
      )}
    </>
  );
}

export function PostCard({
  post,
  expanded = false,
  management = false,
}: {
  post: Post;
  expanded?: boolean;
  management?: boolean;
}) {
  const { data, run, toast, requireAuth } = useApp();
  const [comments, setComments] = useState(expanded);
  const [text, setText] = useState("");
  const [menu, setMenu] = useState(false);
  const [report, setReport] = useState(false);
  const [reason, setReason] = useState("Spam hoặc quảng cáo");
  const [remove, setRemove] = useState(false);
  const [fullContent, setFullContent] = useState(expanded);
  const contentId = useId();
  const longContent =
    post.content.length > 260 || post.content.split("\n").length > 5;
  const companyPost = post.authorType === "company";
  const companyOwner = management && canManageCompanyPost(data, post);
  const memberOwner =
    data.session?.role === "member" && post.own && !companyPost;
  const person = data.people.find((person) => person.name === post.author);
  const authorHref = companyPost
    ? undefined
    : post.own
      ? "/profile"
      : person
        ? `/network/profile?id=${person.id}`
        : undefined;
  const guest = !data.session;
  const liked = !guest && post.liked;
  const saved = !guest && post.saved;
  const detailHref = management
    ? "/company/posts"
    : `/posts/detail?id=${post.id}`;
  const addComment = async (e: FormEvent) => {
    e.preventDefault();
    if (!requireAuth(detailHref)) return;
    if (await run(service.comment(post.id, text))) setText("");
  };
  if (guest && !publicPost(post)) return null;
  return (
    <Card
      className={`post-card ${companyPost ? "company-post" : "person-post"}`}
    >
      <div className="post-author">
        <Avatar name={post.author} color={post.color} square={companyPost} />
        <div className="grow">
          <h3>
            {authorHref ? (
              <Link className="post-author-name" href={authorHref}>
                {post.author}
              </Link>
            ) : (
              post.author
            )}
          </h3>
          <p className="post-headline">{post.headline}</p>
          <span className="post-time">
            {companyPost && (
              <span className="post-author-kind">Doanh nghiệp · </span>
            )}
            {post.time} · {post.audience ?? "Công khai"}{" "}
            {publicPost(post) && <Globe2 size={12} aria-hidden="true" />}
          </span>
        </div>
        <IconButton
          label={`Tùy chọn bài viết của ${post.author}`}
          onClick={() => {
            if (requireAuth(detailHref)) setMenu(!menu);
          }}
        >
          <MoreHorizontal size={20} />
        </IconButton>
      </div>
      {menu && (
        <div className="post-menu">
          {companyOwner || memberOwner ? (
            <>
              <ButtonLink
                variant="ghost"
                href={`${companyOwner ? "/company/posts/new" : "/posts/new"}?id=${post.id}`}
              >
                <Pencil size={14} />
                Chỉnh sửa
              </ButtonLink>
              <Button variant="ghost" onClick={() => setRemove(true)}>
                <Trash2 size={14} />
                Xóa bài viết
              </Button>
            </>
          ) : (
            <Button
              variant="ghost"
              onClick={() => {
                setReport(true);
                setMenu(false);
              }}
            >
              <Flag size={14} />
              Báo cáo bài viết
            </Button>
          )}
        </div>
      )}
      <div className="post-body">
        <p
          id={contentId}
          className={`post-content ${longContent && !fullContent ? "is-collapsed" : ""}`}
        >
          {post.content}
        </p>
        {longContent && (
          <button
            type="button"
            className="post-read-more"
            aria-expanded={fullContent}
            aria-controls={contentId}
            onClick={() => setFullContent(!fullContent)}
          >
            {fullContent ? "Thu gọn" : "Xem thêm"}
          </button>
        )}
        {post.tag && (
          <p className="post-tag">
            #{post.tag.replace(/^#+/, "").replaceAll(" ", "")}
          </p>
        )}
      </div>
      <PostMedia post={post} />
      <div className="post-count">
        <span>
          <i className="like-dot">
            <ThumbsUp size={10} />
          </i>
          {post.likes} lượt thích
        </span>
        {management ? (
          <button
            type="button"
            className="post-comment-count"
            aria-expanded={comments}
            onClick={() => setComments(!comments)}
          >
            {post.comments.length} bình luận
          </button>
        ) : (
          <Link href={`/posts/detail?id=${post.id}`}>
            {post.comments.length} bình luận
          </Link>
        )}
      </div>
      {!management && (
        <div className="post-actions">
          <button
            className={liked ? "is-active" : ""}
            aria-pressed={liked}
            onClick={() => {
              if (requireAuth(detailHref))
                run(service.postAction(post.id, "like"));
            }}
          >
            <ThumbsUp size={17} />
            {liked ? "Đã thích" : "Thích"}
          </button>
          <button onClick={() => setComments(!comments)}>
            <MessageCircle size={17} />
            Bình luận
          </button>
          <button
            onClick={async () => {
              try {
                await navigator.clipboard.writeText(
                  `${location.origin}/posts/detail?id=${post.id}`,
                );
                toast("Đã sao chép liên kết");
              } catch {
                toast(
                  "Không thể sao chép. Bạn có thể lấy liên kết từ trang chi tiết.",
                  true,
                );
              }
            }}
          >
            <Share2 size={17} />
            Chia sẻ
          </button>
          <button
            aria-pressed={saved}
            className={saved ? "is-active" : ""}
            onClick={() => {
              if (requireAuth(detailHref))
                run(service.postAction(post.id, "save"));
            }}
          >
            <Bookmark size={17} />
            {saved ? "Đã lưu" : "Lưu"}
          </button>
        </div>
      )}
      {comments && (
        <div className="stack-sm section-gap">
          {post.comments.map((c) => (
            <div className="comment" key={c.id}>
              <strong>{c.author}</strong>
              <p>{c.content}</p>
            </div>
          ))}
          {management ? null : guest ? (
            <ButtonLink href={loginHref(detailHref)} variant="secondary">
              Đăng nhập để bình luận
            </ButtonLink>
          ) : (
            <form className="comment-form" onSubmit={addComment}>
              <input
                aria-label="Viết bình luận"
                placeholder="Chia sẻ suy nghĩ của bạn…"
                value={text}
                onChange={(e) => setText(e.target.value)}
                maxLength={1000}
                required
              />
              <Button
                type="submit"
                aria-label="Gửi bình luận"
                disabled={!text.trim()}
              >
                <Send size={16} />
              </Button>
            </form>
          )}
        </div>
      )}
      {report && (
        <Modal title="Báo cáo bài viết" onClose={() => setReport(false)}>
          <div className="stack">
            <Select
              label="Lý do báo cáo"
              options={[
                "Spam hoặc quảng cáo",
                "Thông tin sai lệch",
                "Nội dung không phù hợp",
                "Lừa đảo",
              ]}
              value={reason}
              onChange={(e) => setReason(e.target.value)}
            />
            <p className="muted small">
              Báo cáo sẽ được lưu trong danh sách kiểm duyệt của bản trải
              nghiệm.
            </p>
            <Button
              onClick={async () => {
                if (
                  await run(
                    service.update((d) => {
                      d.reports.unshift({
                        id: crypto.randomUUID(),
                        target: `Bài viết của ${post.author}`,
                        targetId: post.id,
                        author: post.author,
                        reason,
                        content: post.content,
                        type: "Bài viết",
                        source: data.session?.name ?? "Người dùng",
                        date: new Date().toLocaleDateString("vi-VN"),
                        status: "Chờ xử lý",
                      });
                    }),
                    "Đã lưu báo cáo",
                  )
                )
                  setReport(false);
              }}
            >
              Gửi báo cáo
            </Button>
          </div>
        </Modal>
      )}
      {remove && (
        <Modal title="Xóa bài viết này?" onClose={() => setRemove(false)}>
          <p className="muted">
            Bài viết và các bình luận sẽ được gỡ khỏi Bảng tin.
          </p>
          <div className="form-actions">
            <Button variant="secondary" onClick={() => setRemove(false)}>
              Hủy
            </Button>
            <Button
              variant="danger"
              onClick={async () => {
                if (
                  await run(
                    companyOwner
                      ? service.deleteCompanyPost(post.id)
                      : service.postAction(post.id, "delete"),
                    "Đã xóa bài viết",
                  )
                )
                  setRemove(false);
              }}
            >
              Xóa bài viết
            </Button>
          </div>
        </Modal>
      )}
    </Card>
  );
}
export default function Feed({ mode }: { mode?: string }) {
  const { data, run, toast, busy } = useApp();
  const query = useSearchParams();
  const router = useRouter();
  const edit = data.posts.find((p) => p.id === query.get("id") && p.own);
  const [content, setContent] = useState(edit?.content ?? data.drafts.post);
  const [audience, setAudience] = useState(edit?.audience ?? "Công khai");
  const [image, setImage] = useState<string | undefined>(edit?.image);
  const [sort, setSort] = useState("Mới nhất");
  if (mode === "compose" && apiMode) return <ApiPostEditor />;
  if (mode === "compose")
    return (
      <div className="form-width">
        <PageHeading
          title={edit ? "Chỉnh sửa bài viết" : "Chia sẻ điều bạn nghĩ"}
          description="Một câu chuyện nhỏ cũng có thể mở ra một kết nối mới."
          back="/feed"
        />
        <Card>
          <form
            onSubmit={async (e) => {
              e.preventDefault();
              if (
                await run(
                  service.createPost(content, audience, image, edit?.id),
                  edit ? "Đã cập nhật bài viết" : "Đã đăng bài viết",
                )
              )
                router.push("/feed");
            }}
            className="stack"
          >
            <div className="row">
              <Avatar name={data.session?.name ?? data.profile.name} />
              <div>
                <strong>{data.session?.name}</strong>
                <p className="small muted">{data.profile.headline}</p>
              </div>
            </div>
            <Select
              label="Ai có thể xem?"
              options={["Công khai", "Kết nối"]}
              value={audience}
              onChange={(e) => setAudience(e.target.value)}
            />
            <TextArea
              label="Nội dung bài viết"
              placeholder="Bạn đang nghĩ gì? Chia sẻ trải nghiệm, kiến thức hoặc cơ hội mới…"
              rows={9}
              value={content}
              onChange={(e) => setContent(e.target.value)}
              required
              maxLength={5000}
            />
            {image && (
              <img className="post-image" src={image} alt="Ảnh xem trước" />
            )}
            <Field
              label="Thêm ảnh (không bắt buộc)"
              type="file"
              accept="image/png,image/jpeg,image/webp"
              hint="PNG, JPG, WEBP · tối đa 2 MB"
              onChange={(e) => {
                const f = e.target.files?.[0];
                if (!f) return;
                try {
                  validateFile(f, "image");
                  const reader = new FileReader();
                  reader.onload = () => setImage(String(reader.result));
                  reader.readAsDataURL(f);
                } catch (error) {
                  toast((error as Error).message, true);
                  e.target.value = "";
                }
              }}
            />
            <div className="form-actions">
              <Button
                type="button"
                variant="secondary"
                onClick={() =>
                  run(
                    service.update((d) => {
                      d.drafts.post = content;
                    }),
                    "Đã lưu bản nháp nội dung",
                  )
                }
              >
                Lưu nháp
              </Button>
              <Button disabled={busy || !content.trim()} type="submit">
                {edit ? "Lưu thay đổi" : "Đăng bài viết"}
              </Button>
            </div>
          </form>
        </Card>
      </div>
    );
  const posts =
    mode === "detail"
      ? data.posts.filter(
          (p) =>
            p.id === (query.get("id") ?? "p1") &&
            (data.session || publicPost(p)),
        )
      : mode === "saved"
        ? data.posts.filter((p) => p.saved)
        : data.posts
            .filter((p) => data.session || publicPost(p))
            .sort((a, b) => (sort === "Nổi bật" ? b.likes - a.likes : 0));
  return (
    <>
      {!mode && <h1 className="visually-hidden">Bảng tin</h1>}
      {mode && (
        <div className="feed-intro">
          <h1>{mode === "saved" ? "Bài viết đã lưu" : "Chi tiết bài viết"}</h1>
          <p>
            {mode === "saved"
              ? "Những chia sẻ bạn muốn đọc lại."
              : "Cùng chia sẻ góc nhìn của bạn."}
          </p>
        </div>
      )}
      <div className="content-columns">
        <div>
          {!mode && (
            <>
              {data.session && (
                <Card className="composer">
                  <div className="row">
                    <Avatar name={data.profile.name} />
                    <button
                      className="composer-open"
                      onClick={() => router.push("/posts/new")}
                    >
                      Hôm nay bạn muốn chia sẻ điều gì?
                    </button>
                  </div>
                  <div className="composer-bottom">
                    <Link href="/posts/new">
                      {apiMode ? <Pencil size={16} /> : <ImagePlus size={16} />}
                      {apiMode ? "Bài viết" : "Ảnh / Bài viết"}
                    </Link>
                    <Link href="/jobs">
                      <BriefcaseIcon />
                      Khám phá việc làm
                    </Link>
                    <ButtonLink href="/posts/new">
                      Viết bài
                      <ArrowUpRight size={13} />
                    </ButtonLink>
                  </div>
                </Card>
              )}
              {!apiMode && (
                <div className="feed-sort">
                  Sắp xếp theo
                  <select
                    aria-label="Sắp xếp bảng tin"
                    value={sort}
                    onChange={(e) => setSort(e.target.value)}
                  >
                    <option>Mới nhất</option>
                    <option>Nổi bật</option>
                  </select>
                </div>
              )}
            </>
          )}
          {posts.map((post) => (
            <PostCard key={post.id} post={post} expanded={mode === "detail"} />
          ))}
          {apiMode && (!mode || mode === "detail") && (
            <ApiFeedPosts detail={mode === "detail"} />
          )}
          {apiMode && !mode && <SuggestedJobPosts />}
          {!posts.length && (!apiMode || mode === "saved") && (
            <Card>
              <Empty
                title={
                  mode === "detail"
                    ? "Không tìm thấy bài viết"
                    : "Chưa có bài viết đã lưu"
                }
                description={
                  mode === "detail"
                    ? "Bài viết không tồn tại hoặc chưa được chia sẻ công khai."
                    : "Lưu những bài viết bạn yêu thích để dễ tìm lại."
                }
                action={<ButtonLink href="/feed">Khám phá bảng tin</ButtonLink>}
              />
            </Card>
          )}
        </div>
        <aside className="right-rail">
          <Card>
            <h2 className="rail-heading">
              {apiMode
                ? "Việc làm"
                : data.session
                  ? "Cơ hội dành cho bạn"
                  : "Việc làm nổi bật"}
            </h2>
            {data.jobs
              .filter((j) => j.status === "Đang tuyển")
              .slice(0, 3)
              .map((j) => (
                <Link
                  href={`/jobs/detail?id=${j.id}`}
                  className="rail-item"
                  key={j.id}
                >
                  <Avatar name={j.company} color={j.color} square />
                  <div>
                    <h4>{j.title}</h4>
                    <p>{j.company}</p>
                    <p>
                      {j.location} · {j.mode}
                    </p>
                  </div>
                </Link>
              ))}
            <Link className="rail-link" href="/jobs">
              Xem tất cả việc làm <ArrowRight size={13} />
            </Link>
          </Card>
          <Card>
            <h2 className="rail-heading">Mở rộng mạng lưới</h2>
            {data.people
              .filter((p) => !data.session || p.relation === "suggested")
              .slice(0, 2)
              .map((p) => (
                <div key={p.id} className="rail-item">
                  <Avatar name={p.name} color={p.color} />
                  <div className="grow">
                    <h4>{p.name}</h4>
                    <p>{p.headline}</p>
                    <button
                      className="btn btn-ghost"
                      style={{
                        padding: "5px 0",
                        minHeight: 32,
                        fontSize: 13,
                        color: "var(--blue-dark)",
                      }}
                      onClick={() =>
                        run(
                          service.connect(p.id, "send"),
                          "Đã gửi lời mời kết nối",
                        )
                      }
                    >
                      + Kết nối
                    </button>
                  </div>
                </div>
              ))}
            <Link className="rail-link" href="/network">
              Khám phá mạng lưới <ArrowRight size={13} />
            </Link>
          </Card>
          {data.session && (
            <div className="rail-feature">
              <Sparkles size={22} className="blue" />
              <h3>
                Sẵn sàng cho
                <br />
                cơ hội tiếp theo?
              </h3>
              <p>Một hồ sơ đầy đủ giúp nhà tuyển dụng hiểu bạn hơn.</p>
              <ButtonLink href="/profile/edit" variant="secondary">
                Hoàn thiện hồ sơ
                <ArrowUpRight size={13} />
              </ButtonLink>
            </div>
          )}
          <p className="page-note">
            Nơi kết nối con người và cơ hội.
            <br />
            Aresa © 2026
          </p>
        </aside>
      </div>
    </>
  );
}
function SuggestedJobPosts() {
  const [jobs, setJobs] = useState<SearchJob[] | null>(null);
  const [failed, setFailed] = useState(false);
  const [attempt, setAttempt] = useState(0);

  useEffect(() => {
    const controller = new AbortController();
    searchApi.jobs({}, controller.signal).then(
      (result) => {
        if (!controller.signal.aborted)
          setJobs(result.items.filter((job) => !job.demo).slice(0, 4));
      },
      () => {
        if (!controller.signal.aborted) setFailed(true);
      },
    );
    return () => controller.abort();
  }, [attempt]);

  return (
    <Card className="feed-suggested-jobs">
      <section aria-labelledby="feed-suggested-jobs">
        <h2 className="rail-heading" id="feed-suggested-jobs">
          Tin tuyển dụng gợi ý
        </h2>
        {failed ? (
          <div className="stack-sm">
            <p role="alert">Chưa tải được tin tuyển dụng.</p>
            <Button
              variant="secondary"
              onClick={() => {
                setFailed(false);
                setAttempt((current) => current + 1);
              }}
            >
              Thử lại
            </Button>
          </div>
        ) : jobs === null ? (
          <p role="status">Đang tải tin tuyển dụng…</p>
        ) : jobs.length === 0 ? (
          <p className="muted">Hiện chưa có tin tuyển dụng đang mở.</p>
        ) : (
          jobs.map((job) => (
            <Link
              className="rail-item"
              href={"/jobs/detail?id=" + encodeURIComponent(job.id)}
              key={job.id}
            >
              <Avatar name={job.company.replace(/\s+\(Demo\)$/i, "")} square />
              <div>
                <h3>{job.title}</h3>
                <p>
                  {[job.company, job.location, job.mode].filter(Boolean).join(" · ")}
                </p>
              </div>
            </Link>
          ))
        )}
      </section>
    </Card>
  );
}
function BriefcaseIcon() {
  return (
    <svg
      width="16"
      height="16"
      viewBox="0 0 24 24"
      fill="none"
      stroke="currentColor"
      strokeWidth="1.6"
    >
      <rect x="3" y="7" width="18" height="14" rx="3" />
      <path d="M8 7V5a2 2 0 0 1 2-2h4a2 2 0 0 1 2 2v2M3 12h18" />
    </svg>
  );
}
