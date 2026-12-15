import { ApiError, apiRequest } from "./backend-api";

export type OwnProfile = {
  accountId: string;
  displayName: string;
  headline: string | null;
  location: string | null;
  version: number;
};

type ProfileUpdate = Pick<
  OwnProfile,
  "displayName" | "headline" | "location"
> & {
  expectedVersion: number;
};

const path = "/me/profile";

export const profileApi = {
  async get(): Promise<OwnProfile | null> {
    try {
      return (await apiRequest<{ data: OwnProfile }>("pro", path)).data;
    } catch (error) {
      if (error instanceof ApiError && error.status === 404) return null;
      throw error;
    }
  },
  async save(profile: ProfileUpdate): Promise<OwnProfile> {
    return (
      await apiRequest<{ data: OwnProfile }>("pro", path, {
        method: "PATCH",
        body: JSON.stringify(profile),
      })
    ).data;
  },
  async updateAvatar(fileId: string): Promise<string> {
    return (
      await apiRequest<{ data: string }>("pro", `${path}/avatar/${encodeURIComponent(fileId)}`, {
        method: "PUT",
        body: "{}",
      })
    ).data;
  },
};
