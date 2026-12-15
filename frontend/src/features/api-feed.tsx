"use client";

import Link from "next/link";
import { useRouter, useSearchParams } from "next/navigation";
import { useCallback, useEffect, useState, type ChangeEvent, type FormEvent } from "react";
import { Globe2, ImagePlus, MessageCircle, Send, Share2, ThumbsUp, Trash2 } from "lucide-react";
import { useApp } from "@/components/provider";
import {
  Avatar,
  Button,
  ButtonLink,
  Card,
  Empty,
  Field,
  Modal,
  PageHeading,
  TextArea,
} from "@/components/ui";
import { loginHref } from "@/lib/access";
import { ApiError } from "@/services/backend-api";
import { feedApi, type FeedPost } from "@/services/feed-api";
import { mediaApi } from "@/services/media-api";
import { isOrgId } from "@/services/org-api";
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
  expanded = false,
  onRemoved,
}: {
  initial: FeedPost;
  expanded?: boolean;
  onRemoved?: () => void;
}) {
  const { data, toast } = useApp();
  const router = useRouter();
  const [post, setPost] = useState(initial);
  const [showComments, setShowComments] = useState(expanded);
  const [busy, setBusy] = useState(false);
  const [confirm, setConfirm] = useState(false);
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
          src={post.authorLogoUrl ?? undefined}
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

export function ApiFeedPosts({
  companyId,
  detail,
}: {
  companyId?: string;
  detail?: boolean;
}) {
  const params = useSearchParams();
  const id = detail ? params.get("id") : null;
  const [page, setPage] = useState(0);
  const load = useCallback(
    async (signal: AbortSignal) => {
      if (!detail) return feedApi.list(page, signal, companyId);
      if (!id || !isOrgId(id)) return { items: [], hasMore: false };
      try {
        return { items: [await feedApi.get(id, signal)], hasMore: false };
      } catch (error) {
        if (error instanceof ApiError && error.status === 404)
          return { items: [], hasMore: false };
        throw error;
      }
    },
    [companyId, detail, id, page],
  );
  const resource = useFeedResource(load);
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
              title={detail ? "Không tìm thấy bài viết" : "Chưa có bài viết"}
            />
          )}
          {resource.value.items.map((post) => (
            <ApiPostCard
              key={post.id}
              initial={post}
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
  const [imageUrl, setImageUrl] = useState(initial?.imageUrl ?? "");
  const [imageAlt, setImageAlt] = useState(initial?.imageAlt ?? "");
  const [uploadingImage, setUploadingImage] = useState(false);
  const [busy, setBusy] = useState(false);
  const { toast } = useApp();
  const router = useRouter();
  const back = companyId ? `/company/posts?companyId=${companyId}` : "/feed";

  async function handleImagePick(event: ChangeEvent<HTMLInputElement>) {
    const file = event.target.files?.[0];
    event.target.value = "";
    if (!file) return;
    setUploadingImage(true);
    try {
      const uploaded = await mediaApi.upload(file, "POST_IMAGE");
      setImageUrl(uploaded.publicUrl);
      if (!imageAlt.trim()) setImageAlt(file.name.replace(/\.[^.]+$/, ""));
      toast("Đã tải ảnh bài viết lên Azure/MED.");
    } catch (error) {
      toast(message(error), true);
    } finally {
      setUploadingImage(false);
    }
  }

  async function submit(event: FormEvent<HTMLFormElement>) {
    event.preventDefault();
    if (!body.trim() || busy || uploadingImage) return;
    setBusy(true);
    try {
      const media = {
        imageUrl: imageUrl.trim() || null,
        imageAlt: imageAlt.trim() || null,
      };
      const post = initial
        ? await feedApi.update(initial.id, body.trim(), media)
        : await feedApi.create(body.trim(), companyId, media);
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
          />
          <div className="stack-sm">
            <label className="btn btn-secondary" style={{ width: "fit-content", cursor: "pointer" }}>
              <ImagePlus size={16} aria-hidden="true" />
              {uploadingImage ? "Đang tải ảnh…" : imageUrl ? "Đổi ảnh đính kèm" : "Thêm ảnh bài viết"}
              <input
                type="file"
                accept="image/jpeg,image/png,image/webp,image/gif"
                hidden
                disabled={busy || uploadingImage}
                onChange={handleImagePick}
              />
            </label>
            {imageUrl && (
              <div className="stack-sm">
                <figure className="api-post-image">
                  <img src={imageUrl} alt={imageAlt || "Ảnh xem trước"} />
                </figure>
                <div className="row gap-sm wrap">
                  <div className="grow">
                    <Field
                      label="Mô tả ảnh (tùy chọn)"
                      value={imageAlt}
                      maxLength={300}
                      onChange={(event) => setImageAlt(event.target.value)}
                      disabled={busy}
                    />
                  </div>
                  <Button
                    type="button"
                    variant="secondary"
                    disabled={busy}
                    onClick={() => {
                      setImageUrl("");
                      setImageAlt("");
                    }}
                  >
                    <Trash2 size={15} aria-hidden="true" /> Xóa ảnh
                  </Button>
                </div>
              </div>
            )}
          </div>
          <div className="form-actions">
            <Button type="submit" disabled={busy || uploadingImage || !body.trim()}>
              {initial ? "Lưu thay đổi" : "Đăng công khai"}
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
