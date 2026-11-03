"use client";

import Link from "next/link";
import { useRouter, useSearchParams } from "next/navigation";
import { useState, type FormEvent } from "react";
import { Globe2, Images, LoaderCircle, Plus, Send, X } from "lucide-react";
import { useApp } from "@/components/provider";
import {
  Avatar,
  Button,
  ButtonLink,
  Card,
  Empty,
  Field,
  PageHeading,
  TextArea,
} from "@/components/ui";
import { canManageCompanyPost } from "@/lib/post-ownership";
import { service, validateFile } from "@/services/aresa-service";
import type { Post } from "@/types";
import { PostCard } from "./feed";
import "./company-posts.css";

type PostImage = { src: string; alt: string };
const MAX_IMAGES = 4;
const MAX_ENCODED_IMAGES = 2 * 1024 * 1024;
const TARGET_IMAGE_LENGTH = Math.ceil((350 * 1024 * 4) / 3);

async function prepareImage(file: File, alt: string): Promise<PostImage> {
  validateFile(file, "image");
  if (!/^(image\/jpeg|image\/png|image\/webp)$/.test(file.type)) {
    throw new Error("Vui lòng chọn ảnh JPG, PNG hoặc WEBP.");
  }
  const url = URL.createObjectURL(file);
  try {
    const image = await new Promise<HTMLImageElement>((resolve, reject) => {
      const photo = new Image();
      photo.onload = () => resolve(photo);
      photo.onerror = () =>
        reject(
          new Error(
            `Không thể đọc ảnh “${file.name}”. Vui lòng chọn ảnh khác.`,
          ),
        );
      photo.src = url;
    });
    const ratio = Math.min(
      1,
      1600 / Math.max(image.naturalWidth, image.naturalHeight),
    );
    const canvas = document.createElement("canvas");
    canvas.width = Math.max(1, Math.round(image.naturalWidth * ratio));
    canvas.height = Math.max(1, Math.round(image.naturalHeight * ratio));
    const context = canvas.getContext("2d");
    if (!context) throw new Error("Chưa thể xử lý ảnh. Vui lòng thử lại.");
    let quality = 0.82;
    let src = "";
    for (let attempt = 0; attempt < 10; attempt += 1) {
      context.drawImage(image, 0, 0, canvas.width, canvas.height);
      src = canvas.toDataURL("image/webp", quality);
      if (src.length <= TARGET_IMAGE_LENGTH) return { src, alt };
      if (quality > 0.56) quality -= 0.09;
      else {
        canvas.width = Math.max(1, Math.round(canvas.width * 0.8));
        canvas.height = Math.max(1, Math.round(canvas.height * 0.8));
      }
    }
    throw new Error(
      `Ảnh “${file.name}” quá lớn sau khi xử lý. Vui lòng chọn ảnh khác.`,
    );
  } finally {
    URL.revokeObjectURL(url);
  }
}

function postImages(post?: Post): PostImage[] {
  if (post?.images?.length) return post.images;
  return post?.image
    ? [
        {
          src: post.image,
          alt: post.imageAlt ?? `Ảnh trong bài viết của ${post.author}`,
        },
      ]
    : [];
}

function CompanyPostEditor({ post }: { post?: Post }) {
  const { data, run, busy, toast } = useApp();
  const router = useRouter();
  const [content, setContent] = useState(post?.content ?? "");
  const [images, setImages] = useState<PostImage[]>(() => postImages(post));
  const [preparing, setPreparing] = useState(false);
  const [imageError, setImageError] = useState("");
  const pending = busy || preparing;

  async function addImages(files: File[]) {
    setImageError("");
    if (images.length + files.length > MAX_IMAGES) {
      setImageError(
        "Mỗi bài viết có tối đa 4 ảnh. Hãy xóa bớt ảnh trước khi thêm.",
      );
      return;
    }
    setPreparing(true);
    try {
      const prepared = await Promise.all(
        files.map((file, index) =>
          prepareImage(
            file,
            `Ảnh ${images.length + index + 1} trong bài viết của ${data.company.name}`,
          ),
        ),
      );
      const next = [...images, ...prepared];
      if (JSON.stringify(next).length > MAX_ENCODED_IMAGES) {
        throw new Error(
          "Tổng dung lượng ảnh còn quá lớn. Vui lòng giảm số ảnh hoặc chọn ảnh nhỏ hơn.",
        );
      }
      setImages(next);
    } catch (error) {
      const message =
        error instanceof Error
          ? error.message
          : "Không thể thêm ảnh. Vui lòng thử lại.";
      setImageError(message);
      toast(message, true);
    } finally {
      setPreparing(false);
    }
  }

  async function submit(event: FormEvent<HTMLFormElement>) {
    event.preventDefault();
    if (pending || !content.trim()) return;
    if (
      await run(
        service.saveCompanyPost(content, images, post?.id),
        post
          ? "Đã cập nhật bài viết doanh nghiệp"
          : "Đã đăng bài viết lên Bảng tin của ứng viên",
      )
    )
      router.push("/company/posts");
  }

  return (
    <>
      <PageHeading
        title={post ? "Chỉnh sửa bài viết" : "Đăng bài viết mới"}
        description="Chia sẻ câu chuyện, văn hóa làm việc và những cơ hội tại doanh nghiệp."
        back="/company/posts"
      />
      <div className="company-post-editor-layout">
        <Card className="company-post-editor-card">
          <form onSubmit={submit} className="company-post-form">
            <div className="company-post-author">
              <Avatar name={data.company.name} square size="lg" />
              <div>
                <strong>{data.company.name}</strong>
                <span>
                  <Globe2 size={15} /> Bài viết công khai
                </span>
              </div>
            </div>
            <p className="company-post-public-note">
              Bài viết công khai sẽ xuất hiện trên Bảng tin của ứng viên.
            </p>
            <div className="company-post-content-field">
              <TextArea
                label="Nội dung bài viết"
                placeholder="Doanh nghiệp của bạn có câu chuyện gì muốn chia sẻ?"
                value={content}
                onChange={(event) => setContent(event.target.value)}
                required
                maxLength={5000}
                rows={10}
                disabled={pending}
              />
              <span className="company-post-character-count">
                {content.length.toLocaleString("vi-VN")} / 5.000 ký tự
              </span>
            </div>
            <div className="company-post-upload">
              <div className="company-post-upload-title">
                <Images size={20} />
                <strong>Hình ảnh bài viết</strong>
                <span>{images.length} / 4 ảnh</span>
              </div>
              <Field
                label="Thêm ảnh"
                type="file"
                accept="image/png,image/jpeg,image/webp"
                multiple
                disabled={pending || images.length >= MAX_IMAGES}
                hint="Tối đa 4 ảnh · JPG, PNG hoặc WEBP · mỗi ảnh tối đa 2 MB."
                onChange={(event) => {
                  const files = Array.from(event.target.files ?? []);
                  event.target.value = "";
                  if (files.length) void addImages(files);
                }}
              />
              {preparing && (
                <p className="company-post-upload-status" role="status">
                  <LoaderCircle size={17} className="company-post-spinner" />{" "}
                  Đang chuẩn bị ảnh…
                </p>
              )}
              {imageError && (
                <p className="company-post-image-error" role="alert">
                  {imageError}
                </p>
              )}
              {images.length > 0 && (
                <div className="company-post-selected-images">
                  {images.map((image, index) => (
                    <div
                      className="company-post-selected-image"
                      key={`${index}-${image.src.slice(-32)}`}
                    >
                      <img src={image.src} alt={image.alt} />
                      <button
                        type="button"
                        aria-label={`Xóa ảnh ${index + 1}`}
                        disabled={pending}
                        onClick={() => {
                          setImages((current) =>
                            current.filter((_, position) => position !== index),
                          );
                          setImageError("");
                        }}
                      >
                        <X size={18} />
                      </button>
                      <span>Ảnh {index + 1}</span>
                    </div>
                  ))}
                </div>
              )}
            </div>
            <div className="company-post-form-actions">
              {pending ? (
                <Button type="button" variant="secondary" disabled>
                  Hủy
                </Button>
              ) : (
                <Link className="btn btn-secondary" href="/company/posts">
                  Hủy
                </Link>
              )}
              <Button type="submit" disabled={pending || !content.trim()}>
                <Send size={17} />
                {busy ? "Đang lưu…" : post ? "Lưu thay đổi" : "Đăng bài viết"}
              </Button>
            </div>
          </form>
        </Card>
        <aside className="company-post-preview" aria-label="Xem trước bài viết">
          <div className="company-post-preview-heading">
            <h2>Xem trước bài viết</h2>
            <span>Giao diện Bảng tin</span>
          </div>
          <Card className="company-post-preview-card">
            <div className="company-post-author">
              <Avatar name={data.company.name} square />
              <div>
                <strong>{data.company.name}</strong>
                <span>
                  Vừa xong · <Globe2 size={14} />
                </span>
              </div>
            </div>
            {content.trim() ? (
              <p className="company-post-preview-content">{content}</p>
            ) : (
              <p className="company-post-preview-placeholder">
                Nội dung bài viết và hình ảnh của doanh nghiệp sẽ xuất hiện tại
                đây.
              </p>
            )}
            {images.length > 0 && (
              <div
                className={`company-post-preview-images ${images.length === 1 ? "single-image" : ""}`}
              >
                {images.map((image, index) => (
                  <img key={index} src={image.src} alt={image.alt} />
                ))}
              </div>
            )}
          </Card>
        </aside>
      </div>
    </>
  );
}

export default function CompanyPosts({ mode }: { mode?: string }) {
  const { data } = useApp();
  const query = useSearchParams();
  const editId = query.get("id");
  const posts = data.posts.filter((post) => canManageCompanyPost(data, post));
  if (mode === "editor") {
    const edit = editId ? posts.find((post) => post.id === editId) : undefined;
    if (editId && !edit)
      return (
        <Card className="company-post-unavailable">
          <Empty
            title="Không tìm thấy bài viết"
            description="Bài viết đã được xóa hoặc không thuộc doanh nghiệp của bạn."
            action={
              <ButtonLink href="/company/posts">
                Về bài viết doanh nghiệp
              </ButtonLink>
            }
          />
        </Card>
      );
    return <CompanyPostEditor key={edit?.id ?? "new"} post={edit} />;
  }
  return (
    <div className="company-posts-page">
      <PageHeading
        title="Bài viết doanh nghiệp"
        description="Đưa câu chuyện của doanh nghiệp đến gần hơn với cộng đồng ứng viên."
        action={
          <ButtonLink href="/company/posts/new">
            <Plus size={19} />
            Đăng bài viết
          </ButtonLink>
        }
      />
      <Card className="company-posts-summary">
        <div className="company-post-author">
          <Avatar name={data.company.name} square size="lg" />
          <div>
            <strong>{data.company.name}</strong>
            <span>{posts.length} bài viết đã đăng</span>
          </div>
        </div>
        <p>
          <Globe2 size={19} />
          Các bài viết công khai xuất hiện trên Bảng tin của ứng viên.
        </p>
      </Card>
      {posts.length ? (
        <div className="company-posts-list">
          {posts.map((post) => (
            <PostCard key={post.id} post={post} management />
          ))}
        </div>
      ) : (
        <Card>
          <Empty
            title="Chia sẻ câu chuyện đầu tiên"
            description="Giới thiệu đội ngũ, những hoạt động thú vị hoặc cơ hội phát triển tại doanh nghiệp của bạn."
            action={
              <ButtonLink href="/company/posts/new">
                <Plus size={18} />
                Đăng bài viết
              </ButtonLink>
            }
          />
        </Card>
      )}
    </div>
  );
}
