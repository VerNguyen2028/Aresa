import { apiRequest } from "./backend-api";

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
  list(page: number, signal: AbortSignal, companyId?: string) {
    const query = new URLSearchParams({ page: String(page) });
    if (companyId) query.set("companyId", companyId);
    return apiRequest<Page<FeedPost>>("feed", `/feed?${query}`, { signal });
  },
  get: (id: string, signal: AbortSignal) =>
    apiRequest<FeedPost>("feed", postPath(id), { signal }),
  create: (
    body: string,
    companyId?: string,
    media?: { imageUrl?: string | null; imageAlt?: string | null },
  ) =>
    apiRequest<FeedPost>(
      "feed",
      "/posts",
      json("POST", {
        body,
        companyId,
        imageUrl: media?.imageUrl || null,
        imageAlt: media?.imageAlt || null,
      }),
    ),
  update: (
    id: string,
    body: string,
    media?: { imageUrl?: string | null; imageAlt?: string | null },
  ) =>
    apiRequest<FeedPost>(
      "feed",
      postPath(id),
      json("PATCH", {
        body,
        ...(media ? { imageUrl: media.imageUrl ?? null, imageAlt: media.imageAlt ?? null } : {}),
      }),
    ),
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
