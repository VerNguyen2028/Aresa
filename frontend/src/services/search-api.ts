import { apiRequest } from "./backend-api";

export type SearchJob = {
  id: string;
  title: string;
  company: string;
  companyLogoFileId?: string | null;
  publishedAt?: string | null;
  applicationDeadline?: string | null;
  location: string;
  salary: string;
  mode: string;
  level: string;
  skills: string[];
  description: string;
  demo: boolean;
};
export type SearchResult = {
  query: string;
  items: SearchJob[];
  total: number;
  page: number;
  size: number;
  totalPages: number;
  nextCursor: string | null;
  searchMode: string;
  totalRelation: string;
};
export type Suggestion = Pick<
  SearchJob,
  "id" | "title" | "company" | "location"
>;

export const searchApi = {
  jobs(
    filters: { q?: string; location?: string; mode?: string; cursor?: string },
    signal?: AbortSignal,
  ) {
    const query = new URLSearchParams({ size: "10" });
    for (const [key, value] of Object.entries(filters))
      if (value) query.set(key, value);
    return apiRequest<SearchResult>("search", `/jobs?${query}`, { signal });
  },
  suggestions(q: string, signal?: AbortSignal) {
    return apiRequest<{ query: string; suggestions: Suggestion[] }>(
      "search",
      `/jobs/suggestions?${new URLSearchParams({ q, limit: "6" })}`,
      { signal },
    );
  },
};
