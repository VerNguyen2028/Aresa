import { envoyUrl, jsonRequest } from "./backend-api";

export type MediaPurpose =
  | "POST_IMAGE"
  | "PROFILE_PHOTO"
  | "COMPANY_LOGO"
  | "VERIFICATION_DOC"
  | "CV"
  | "FEATURED";

export type UploadedMedia = {
  fileId: string;
  purpose: string;
  contentType?: string;
  mimeType: string;
  sizeBytes: number;
  status?: string;
  publicUrl: string;
  contentUrl: string;
  fileName: string;
};

type RawStoredMedia = {
  fileId: string;
  purpose: string;
  contentType?: string;
  mimeType?: string;
  sizeBytes: number;
  status?: string;
  publicUrl?: string | null;
  contentUrl?: string | null;
  fileName?: string;
};

export const mediaApi = {
  async upload(file: File, purpose: MediaPurpose): Promise<UploadedMedia> {
    const form = new FormData();
    form.set("file", file);
    form.set("purpose", purpose);
    const wrapped = await jsonRequest<{ data?: RawStoredMedia } | RawStoredMedia>(
      "/svc/med/api/v1/med/files",
      {
        method: "POST",
        body: form,
      },
    );
    const result = "data" in wrapped && wrapped.data ? wrapped.data : (wrapped as RawStoredMedia);
    const publicPath = result.publicUrl || `/svc/med/api/v1/med/public/${encodeURIComponent(result.fileId)}`;
    const contentPath = result.contentUrl || `/svc/med/api/v1/med/files/${encodeURIComponent(result.fileId)}/content`;
    return {
      fileId: result.fileId,
      purpose: result.purpose,
      contentType: result.contentType,
      mimeType: result.mimeType || result.contentType || file.type,
      sizeBytes: result.sizeBytes,
      status: result.status,
      fileName: result.fileName || file.name,
      publicUrl: envoyUrl(publicPath),
      contentUrl: envoyUrl(contentPath),
    };
  },
};
