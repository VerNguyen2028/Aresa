import { apiRequest, envoyUrl } from "./backend-api";
import type { ApplyPayload } from "./rec-api";

export const MAX_CV_BYTES = 5_000_000;

export type SavedCv = Required<Omit<ApplyPayload, "answers">> & {
  createdAt: string;
};

const cvPath = "/me/cvs";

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
  personalDownload: (id: string) =>
    envoyUrl(`/svc/rec/api/v1${cvPath}/${encodeURIComponent(id)}/content`),
  applicationDownload: (id: string) =>
    envoyUrl(`/svc/rec/api/v1/applications/${encodeURIComponent(id)}/cv`),
};
