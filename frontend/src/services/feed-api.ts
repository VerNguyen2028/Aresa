import { apiRequest } from "./backend-api";

export const MAX_POST_IMAGE_BYTES = 5 * 1024 * 1024;

export type FeedPost = {
  id: string;
  companyId: string | null;
  authorName: string;
  body: string;
  publishedAt: string;
  likes: number;
  comments: number;
  liked: boolean;
  own: boolean;
  authorLogoUrl?: string | null;
  imageUrl?: string | null;
  imageAlt?: string | null;
};

export type FeedComment = {
  id: string;
  authorName: string;
  body: string;
  createdAt: string;
};

type Page<T> = { items: T[]; hasMore: boolean };

const postPath = (id: string) => `/posts/${encodeURIComponent(id)}`;
const json = (method: string, body: object = {}) => ({
  method,
  body: JSON.stringify(body),
});

export const feedApi = {
  list(page: number, signal: AbortSignal, companyId?: string, authorId?: string, withImage = false) {
    const query = new URLSearchParams({ page: String(page) });
    if (companyId) query.set("companyId", companyId);
    if (authorId) query.set("authorId", authorId);
    if (withImage) query.set("withImage", "true");
    return apiRequest<Page<FeedPost>>("feed", `/feed?${query}`, { signal });
  },
  get: (id: string, signal: AbortSignal) =>
    apiRequest<FeedPost>("feed", postPath(id), { signal }),
  create(body: string, companyId?: string, image?: File) {
    if (!image) return apiRequest<FeedPost>("feed", "/posts", json("POST", { body, companyId }));
    const form = new FormData();
    form.set("post", new Blob([JSON.stringify({ body, companyId })], { type: "application/json" }));
    form.set("image", image);
    return apiRequest<FeedPost>("feed", "/posts", { method: "POST", body: form });
  },
  update: (id: string, body: string) =>
    apiRequest<FeedPost>("feed", postPath(id), json("PATCH", { body })),
  remove: (id: string) =>
    apiRequest<void>("feed", postPath(id), json("DELETE")),
  react: (id: string, liked: boolean) =>
    apiRequest<FeedPost>(
      "feed",
      `${postPath(id)}/reaction`,
      json(liked ? "PUT" : "DELETE"),
    ),
  comments: (id: string, page: number, signal: AbortSignal) =>
    apiRequest<Page<FeedComment>>(
      "feed",
      `${postPath(id)}/comments?page=${page}`,
      { signal },
    ),
  comment: (id: string, body: string) =>
    apiRequest<FeedComment>(
      "feed",
      `${postPath(id)}/comments`,
      json("POST", { body }),
    ),
};
