import { apiRequest } from "./backend-api";
import type { ApplyPayload } from "./rec-api";

export const MAX_CV_BYTES = 5_000_000;

export type SavedCv = Required<Omit<ApplyPayload, "answers">> & {
  createdAt: string;
};

const cvPath = "/me/cvs";
const proxy = "/api/services/rec";

export const cvApi = {
  list: (signal: AbortSignal) =>
    apiRequest<SavedCv[]>("rec", cvPath, { signal }),
  upload: (file: File) =>
    apiRequest<SavedCv>("rec", cvPath, {
      method: "POST",
      headers: {
        "Content-Type": "application/octet-stream",
        "X-CV-Name": encodeURIComponent(file.name),
      },
      body: file,
    }),
  remove: (id: string) =>
    apiRequest<void>("rec", `${cvPath}/${encodeURIComponent(id)}`, {
      method: "DELETE",
      body: "{}",
    }),
  personalDownload: (id: string) =>
    `${proxy}${cvPath}/${encodeURIComponent(id)}/content`,
  applicationDownload: (id: string) =>
    `${proxy}/applications/${encodeURIComponent(id)}/cv`,
};
