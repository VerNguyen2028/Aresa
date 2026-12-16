"use client";

import Link from "next/link";
import { useRouter, useSearchParams } from "next/navigation";
import { useCallback, useEffect, useRef, useState, type FormEvent } from "react";
import { Flag, Globe2, ImagePlus, MessageCircle, Send, Share2, ThumbsUp, X } from "lucide-react";
import { useApp } from "@/components/provider";
import {
  Avatar,
  Button,
  ButtonLink,
  Card,
  Empty,
  Modal,
  PageHeading,
  TextArea,
} from "@/components/ui";
import { loginHref } from "@/lib/access";
import { companyLogoUrl } from "@/lib/company-logo";
import { ApiError } from "@/services/backend-api";
import { feedApi, MAX_POST_IMAGE_BYTES, type FeedPost } from "@/services/feed-api";
import { govApi } from "@/services/gov-api";
import { isOrgId, orgApi } from "@/services/org-api";
import { ManagedPicker, useManagedCompany } from "./api-company";
import "./feed-posts.css";

const detailHref = (id: string) => `/posts/detail?id=${id}`;
const date = (value: string) => new Date(value).toLocaleDateString("vi-VN");
const message = (error: unknown) =>
  error instanceof Error
    ? error.message
    : "Không thể tải dữ liệu. Vui lòng thử lại.";

function useFeedResource<T>(load: (signal: AbortSignal) => Promise<T>) {
  const [value, setValue] = useState<T>();
  const [error, setError] = useState("");
  const [revision, setRevision] = useState(0);
  useEffect(() => {
    const controller = new AbortController();
    setValue(undefined);
    setError("");
    load(controller.signal).then(
      (result) => {
        if (!controller.signal.aborted) setValue(result);
      },
      (reason) => {
        if (!controller.signal.aborted) setError(message(reason));
      },
    );
    return () => controller.abort();
  }, [load, revision]);
  return {
    value,
    error,
    refresh: () => setRevision((revision) => revision + 1),
  };
}

function Pagination({
  page,
  hasMore,
  setPage,
}: {
  page: number;
  hasMore: boolean;
  setPage: (page: number) => void;
}) {
  if (!page && !hasMore) return null;
  return (
    <div className="form-actions">
      <Button
        variant="secondary"
        disabled={!page}
        onClick={() => setPage(page - 1)}
      >
        Trang trước
      </Button>
      <Button
        variant="secondary"
        disabled={!hasMore}
        onClick={() => setPage(page + 1)}
      >
        Trang sau
      </Button>
    </div>
  );
}

function PostComments({ id, onPosted }: { id: string; onPosted: () => void }) {
  const { data, toast } = useApp();
  const [page, setPage] = useState(0);
  const [text, setText] = useState("");
  const [sending, setSending] = useState(false);
  const load = useCallback(
    (signal: AbortSignal) => feedApi.comments(id, page, signal),
    [id, page],
  );
  const comments = useFeedResource(load);

  async function submit(event: FormEvent<HTMLFormElement>) {
    event.preventDefault();
    if (sending || !text.trim()) return;
    setSending(true);
    try {
      await feedApi.comment(id, text.trim());
      setText("");
      if (page) setPage(0);
      else comments.refresh();
      onPosted();
    } catch (error) {
      toast(message(error), true);
    } finally {
      setSending(false);
    }
  }

  return (
    <div className="stack-sm section-gap">
      {data.session ? (
        <form className="comment-form" onSubmit={submit}>
          <input
            aria-label="Viết bình luận"
            placeholder="Viết bình luận…"
            value={text}
            onChange={(event) => setText(event.target.value)}
            required
            maxLength={1000}
          />
          <Button
            type="submit"
            aria-label="Gửi bình luận"
            disabled={sending || !text.trim()}
          >
            <Send size={16} />
          </Button>
        </form>
      ) : (
        <ButtonLink href={loginHref(detailHref(id))} variant="secondary">
          Đăng nhập để bình luận
        </ButtonLink>
      )}
      {comments.error ? (
        <p role="alert">{comments.error}</p>
      ) : !comments.value ? (
        <p role="status">Đang tải bình luận…</p>
      ) : (
        <>
          {comments.value.items.length === 0 && (
            <p className="small muted">Chưa có bình luận.</p>
          )}
          {comments.value.items.map((comment) => (
            <div className="comment" key={comment.id}>
              <strong>{comment.authorName}</strong>
              <p className="post-content">{comment.body}</p>
            </div>
          ))}
          <Pagination
            page={page}
            hasMore={comments.value.hasMore}
            setPage={setPage}
          />
        </>
      )}
    </div>
  );
}

function ApiPostCard({
  initial,
  companyLogo,
  authorPortrait,
  expanded = false,
  onRemoved,
}: {
  initial: FeedPost;
  companyLogo?: string;
  authorPortrait?: string;
  expanded?: boolean;
  onRemoved?: () => void;
}) {
  const { data, toast } = useApp();
  const router = useRouter();
  const [post, setPost] = useState(initial);
  const [showComments, setShowComments] = useState(expanded);
  const [busy, setBusy] = useState(false);
  const [confirm, setConfirm] = useState(false);
  const [reporting, setReporting] = useState(false);
  const href = detailHref(post.id);
  const editHref = post.companyId
    ? `/company/posts/new?companyId=${post.companyId}&id=${post.id}`
    : `/posts/new?id=${post.id}`;

  async function react() {
    if (!data.session) {
      router.push(loginHref(href));
      return;
    }
    setBusy(true);
    try {
      const updated = await feedApi.react(post.id, !post.liked);
      setPost(updated);
    } catch (error) {
      toast(message(error), true);
    } finally {
      setBusy(false);
    }
  }

  async function share() {
    const url = new URL(href, location.origin).href;
    try {
      if (navigator.share) {
        await navigator.share({
          title: `Bài viết của ${post.authorName}`,
          url,
        });
      } else {
        await navigator.clipboard.writeText(url);
        toast("Đã sao chép liên kết bài viết.");
      }
    } catch (error) {
      if (!(error instanceof DOMException && error.name === "AbortError")) {
        router.push(href);
        toast("Bạn có thể sao chép liên kết từ thanh địa chỉ.");
      }
    }
  }

  async function remove() {
    setBusy(true);
    try {
      await feedApi.remove(post.id);
      toast("Đã xóa bài viết.");
      if (onRemoved) onRemoved();
      else router.push("/feed");
    } catch (error) {
      toast(message(error), true);
    } finally {
      setBusy(false);
      setConfirm(false);
    }
  }

  return (
    <Card className="post-card api-post-card">
      <div className="post-author">
        <Avatar
          name={
            post.companyId
              ? post.authorName.replace(/\s+\(Demo\)$/i, "")
              : post.authorName
          }
          src={post.authorLogoUrl || (post.companyId ? companyLogo : authorPortrait)}
          square={!!post.companyId}
        />
        <div className="grow">
          <h3>
            {post.companyId ? (
              <Link
                className="post-author-name"
                href={`/companies/lumi?companyId=${post.companyId}`}
              >
                {post.authorName}
              </Link>
            ) : (
              post.authorName
            )}
          </h3>
          <span className="post-time">
            {post.companyId && (
              <span className="post-author-kind">Doanh nghiệp · </span>
            )}
            <Link href={href}>{date(post.publishedAt)}</Link> ·{" "}
            <Globe2 size={13} aria-label="Công khai" />
          </span>
        </div>
      </div>
      <div className="post-body">
        <p className="post-content">{post.body}</p>
      </div>
      {post.imageUrl && (
        <figure className="api-post-image">
          <img
            src={post.imageUrl}
            alt={post.imageAlt ?? ""}
            width={1200}
            height={800}
            loading="lazy"
            decoding="async"
          />
        </figure>
      )}
      <div className="post-count">
        <span>
          <i className="like-dot">
            <ThumbsUp size={10} />
          </i>
          {post.likes} lượt thích
        </span>
        <button
          type="button"
          className="post-comment-count"
          aria-expanded={showComments}
          onClick={() => setShowComments(!showComments)}
        >
          {post.comments} bình luận
        </button>
      </div>
      <div className="post-actions">
        <button
          type="button"
          className={post.liked ? "is-active" : ""}
          aria-pressed={post.liked}
          disabled={busy}
          onClick={react}
        >
          <ThumbsUp size={17} />
          {post.liked ? "Đã thích" : "Thích"}
        </button>
        <button
          type="button"
          aria-expanded={showComments}
          onClick={() => setShowComments(!showComments)}
        >
          <MessageCircle size={17} />
          Bình luận
        </button>
        <button type="button" onClick={share}>
          <Share2 size={17} />
          Chia sẻ
        </button>
      </div>
      {showComments && (
        <PostComments
          id={post.id}
          onPosted={() =>
            setPost((current) => ({
              ...current,
              comments: current.comments + 1,
            }))
          }
        />
      )}
      {!post.own && (
        <button type="button" className="post-comment-count" onClick={() => {
          if (!data.session) router.push(loginHref(href));
          else setReporting(true);
        }}><Flag size={14} aria-hidden="true" /> Báo cáo bài viết</button>
      )}
      {reporting && <PostReport id={post.id} onClose={() => setReporting(false)} />}
      {post.own && (
        <div className="form-actions">
          <ButtonLink href={editHref} variant="secondary">
            Sửa bài
          </ButtonLink>
          <Button
            variant="secondary"
            disabled={busy}
            onClick={() => setConfirm(true)}
          >
            Xóa bài
          </Button>
        </div>
      )}
      {confirm && (
        <Modal
          title="Xóa bài viết?"
          onClose={() => {
            if (!busy) setConfirm(false);
          }}
        >
          <p>Bài viết cùng các lượt thích và bình luận sẽ bị xóa.</p>
          <div className="form-actions">
            <Button
              variant="secondary"
              disabled={busy}
              onClick={() => setConfirm(false)}
            >
              Hủy
            </Button>
            <Button disabled={busy} onClick={remove}>
              Xác nhận xóa
            </Button>
          </div>
        </Modal>
      )}
    </Card>
  );
}

function PostReport({ id, onClose }: { id: string; onClose: () => void }) {
  const { toast } = useApp();
  const [reason, setReason] = useState("SPAM");
  const [description, setDescription] = useState("");
  const [pending, setPending] = useState(false);
  const [error, setError] = useState("");

  async function submit(event: FormEvent<HTMLFormElement>) {
    event.preventDefault();
    setPending(true);
    setError("");
    try {
      await govApi.submit("POST", id, reason, description.trim());
      toast("Đã gửi báo cáo.");
      onClose();
    } catch (failure) {
      setError(message(failure));
    } finally {
      setPending(false);
    }
  }

  return (
    <Modal title="Báo cáo bài viết" onClose={() => { if (!pending) onClose(); }}>
      <form className="stack" onSubmit={submit}>
        <label className="field">
          <span>Lý do báo cáo</span>
          <select value={reason} onChange={(event) => setReason(event.target.value)} disabled={pending}>
            <option value="SPAM">Spam</option>
            <option value="FRAUD">Lừa đảo</option>
            <option value="INAPPROPRIATE">Nội dung không phù hợp</option>
            <option value="OTHER">Lý do khác</option>
          </select>
        </label>
        <TextArea label="Mô tả bổ sung" value={description} disabled={pending}
          onChange={(event) => setDescription(event.target.value)} maxLength={2000} />
        {error && <p role="alert">{error}</p>}
        <Button type="submit" disabled={pending}>{pending ? "Đang gửi…" : "Gửi báo cáo"}</Button>
      </form>
    </Modal>
  );
}

export function ApiFeedPosts({
  companyId,
  authorId,
  authorPortrait,
  withImage = false,
  detail,
}: {
  companyId?: string;
  authorId?: string;
  authorPortrait?: string;
  withImage?: boolean;
  detail?: boolean;
}) {
  const params = useSearchParams();
  const id = detail ? params.get("id") : null;
  const [page, setPage] = useState(0);
  const load = useCallback(
    async (signal: AbortSignal) => {
      if (!detail) return feedApi.list(page, signal, companyId, authorId, withImage);
      if (!id || !isOrgId(id)) return { items: [], hasMore: false };
      try {
        return { items: [await feedApi.get(id, signal)], hasMore: false };
      } catch (error) {
        if (error instanceof ApiError && error.status === 404)
          return { items: [], hasMore: false };
        throw error;
      }
    },
    [authorId, companyId, detail, id, page, withImage],
  );
  const resource = useFeedResource(load);
  const posts = resource.value?.items;
  const [companyLogos, setCompanyLogos] = useState<Record<string, string>>({});
  useEffect(() => {
    setCompanyLogos({});
    if (!posts) return;
    const controller = new AbortController();
    const companyIds = new Set(
      posts.flatMap(({ companyId, authorLogoUrl }) =>
        companyId && isOrgId(companyId) && !authorLogoUrl ? [companyId] : [],
      ),
    );

    for (const id of companyIds) {
      void orgApi.get(id, controller.signal).then(
        (company) => {
          if (!controller.signal.aborted && company.logoFileId) {
            setCompanyLogos((logos) => ({ ...logos, [id]: companyLogoUrl(company.logoFileId) }));
          }
        },
        () => { /* The author's initials remain available if ORG is unavailable. */ },
      );
    }
    return () => controller.abort();
  }, [posts]);

  return (
    <div className="api-feed-posts">
      {resource.error ? (
        <Card>
          <p role="alert">{resource.error}</p>
          <Button variant="secondary" onClick={resource.refresh}>
            Thử lại
          </Button>
        </Card>
      ) : !resource.value ? (
        <p role="status">Đang tải bài viết…</p>
      ) : (
        <>
          {!resource.value.items.length && (
            <Empty
              title={detail ? "Không tìm thấy bài viết" : withImage ? "Chưa có bài viết kèm ảnh" : "Chưa có bài viết"}
            />
          )}
          {resource.value.items.map((post) => (
            <ApiPostCard
              key={post.id}
              initial={post}
              companyLogo={post.companyId ? companyLogos[post.companyId] : undefined}
              authorPortrait={authorPortrait}
              expanded={detail}
              onRemoved={
                detail
                  ? undefined
                  : () => {
                      if (page) setPage(0);
                      else resource.refresh();
                    }
              }
            />
          ))}
          <Pagination
            page={page}
            hasMore={resource.value.hasMore}
            setPage={setPage}
          />
        </>
      )}
    </div>
  );
}

function PostEditor({
  companyId,
  initial,
}: {
  companyId?: string;
  initial?: FeedPost;
}) {
  const [body, setBody] = useState(initial?.body ?? "");
  const [image, setImage] = useState<File>();
  const [preview, setPreview] = useState("");
  const [imageError, setImageError] = useState("");
  const input = useRef<HTMLInputElement>(null);

  useEffect(() => {
    if (!image) {
      setPreview("");
      return;
    }
    const url = URL.createObjectURL(image);
    setPreview(url);
    return () => URL.revokeObjectURL(url);
  }, [image]);

  function selectImage(file: File | undefined) {
    if (!file) return;
    if (!["image/jpeg", "image/png"].includes(file.type) || file.size === 0) {
      setImageError("Vui lòng chọn ảnh JPG hoặc PNG hợp lệ.");
      return;
    }
    if (file.size > MAX_POST_IMAGE_BYTES) {
      setImageError("Ảnh vượt quá 5 MB.");
      return;
    }
    setImageError("");
    setImage(file);
  }
  const [busy, setBusy] = useState(false);
  const { toast } = useApp();
  const router = useRouter();
  const back = companyId ? `/company/posts?companyId=${companyId}` : "/feed";

  async function submit(event: FormEvent<HTMLFormElement>) {
    event.preventDefault();
    if (!body.trim() || busy) return;
    setBusy(true);
    try {
      const post = initial
        ? await feedApi.update(initial.id, body.trim())
        : await feedApi.create(body.trim(), companyId, image);
      toast(initial ? "Đã cập nhật bài viết." : "Đã đăng bài viết công khai.");
      router.push(companyId ? back : detailHref(post.id));
    } catch (error) {
      toast(message(error), true);
    } finally {
      setBusy(false);
    }
  }

  return (
    <div className="form-width">
      <PageHeading
        title={initial ? "Chỉnh sửa bài viết" : "Đăng bài viết"}
        back={back}
      />
      <Card>
        <form className="stack" onSubmit={submit}>
          <TextArea
            label="Nội dung bài viết"
            rows={8}
            required
            maxLength={5000}
            placeholder="Bạn muốn chia sẻ điều gì?"
            value={body}
            onChange={(event) => setBody(event.target.value)}
            disabled={busy}
          />
          {!initial && (
            <div id="post-image-picker" className="post-image-picker">
              <input
                ref={input}
                type="file"
                accept="image/jpeg,image/png"
                aria-label="Chọn ảnh bài viết"
                hidden
                disabled={busy}
                onChange={(event) => {
                  selectImage(event.currentTarget.files?.[0]);
                  event.currentTarget.value = "";
                }}
              />
              <div className="row wrap">
                <Button type="button" variant="secondary" disabled={busy} onClick={() => input.current?.click()}>
                  <ImagePlus size={18} aria-hidden="true" /> {image ? "Đổi ảnh" : "Thêm ảnh từ máy"}
                </Button>
                <small className="muted">JPG hoặc PNG, tối đa 5 MB</small>
              </div>
              {imageError && <p role="alert">{imageError}</p>}
              {image && preview && (
                <figure className="post-image-preview">
                  {/* eslint-disable-next-line @next/next/no-img-element */}
                  <img src={preview} alt="Ảnh xem trước của bài viết" />
                  <figcaption>
                    <span>{image.name}</span>
                    <Button type="button" variant="ghost" disabled={busy}
                      onClick={() => { setImage(undefined); setImageError(""); }}>
                      <X size={16} aria-hidden="true" /> Gỡ ảnh
                    </Button>
                  </figcaption>
                </figure>
              )}
            </div>
          )}
          <div className="form-actions">
            <Button type="submit" disabled={busy || !body.trim()}>
              {busy ? "Đang lưu…" : initial ? "Lưu thay đổi" : "Đăng công khai"}
            </Button>
          </div>
        </form>
      </Card>
    </div>
  );
}

function EditExistingPost({
  id,
  companyId,
}: {
  id: string;
  companyId?: string;
}) {
  const load = useCallback(
    (signal: AbortSignal) => feedApi.get(id, signal),
    [id],
  );
  const { value, error } = useFeedResource(load);
  if (error) return <p role="alert">{error}</p>;
  if (!value) return <p role="status">Đang tải bài viết…</p>;
  if (!value.own || (value.companyId ?? undefined) !== companyId) {
    return <Empty title="Bạn không có quyền sửa bài viết này" />;
  }
  return <PostEditor initial={value} companyId={companyId} />;
}

export function ApiPostEditor({ companyId }: { companyId?: string }) {
  const id = useSearchParams().get("id");
  if (id && !isOrgId(id)) return <Empty title="Mã bài viết không hợp lệ" />;
  return id ? (
    <EditExistingPost id={id} companyId={companyId} />
  ) : (
    <PostEditor companyId={companyId} />
  );
}

export function ApiCompanyPosts({ mode }: { mode?: string }) {
  const state = useManagedCompany();
  const company = state.value?.company?.company;
  if (state.error) return <p role="alert">{state.error}</p>;
  if (state.loading) return <p role="status">Đang tải doanh nghiệp…</p>;
  if (!company)
    return (
      <Empty
        title="Chưa có trang doanh nghiệp"
        action={
          <ButtonLink href="/company/settings">
            Tạo trang doanh nghiệp
          </ButtonLink>
        }
      />
    );
  if (mode === "editor") {
    return company.canRecruit ? (
      <ApiPostEditor companyId={company.companyId} />
    ) : (
      <Empty title="Doanh nghiệp cần được xác minh để đăng bài" />
    );
  }
  return (
    <>
      <PageHeading title="Bài viết doanh nghiệp" />
      <ManagedPicker state={state} />
      <div className="form-actions">
        {company.canRecruit ? (
          <ButtonLink
            href={`/company/posts/new?companyId=${company.companyId}`}
          >
            Đăng bài viết
          </ButtonLink>
        ) : (
          <p className="muted">Doanh nghiệp cần được xác minh để đăng bài.</p>
        )}
      </div>
      <ApiFeedPosts key={company.companyId} companyId={company.companyId} />
    </>
  );
}
