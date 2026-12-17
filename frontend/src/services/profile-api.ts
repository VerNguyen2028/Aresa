import { ApiError, apiRequest } from "./backend-api";

export type OwnProfile = {
  accountId: string;
  displayName: string;
  headline: string | null;
  location: string | null;
  about?: string | null;
  version: number;
};

export type CareerExperience = {
    id: string;
    title: string;
    company: string | null;
    description: string | null;
    startDate: string | null;
    endDate: string | null;
    current: boolean;
};

export type CareerEducation = {
    id: string;
    school: string;
    degree: string | null;
    major: string | null;
    startYear: number | null;
    endYear: number | null;
    description: string | null;
};

export type CareerSkill = { id: string; name: string };

export type OwnProfileDetails = {
  company: string | null;
  skills: CareerSkill[];
  portraitUrl: string;
  experience: CareerExperience[];
  education: CareerEducation[];
};

type ProfileUpdate = Pick<
  OwnProfile,
  "displayName" | "headline" | "location" | "about"
> & {
  expectedVersion: number;
};

const path = "/me/profile";

type ProfileExperience = Omit<OwnProfileDetails["experience"][number], "company"> & {
  companyText: string | null;
};

type ProfileEducation = Omit<OwnProfileDetails["education"][number], "school"> & {
  schoolText: string;
};

function saveCatalogEntry(
  collection: "experiences" | "education" | "skills",
  body: object,
  id?: string,
) {
  const suffix = id ? `/${encodeURIComponent(id)}` : "";
  return apiRequest("pro", `/me/${collection}${suffix}`, {
    method: id ? "PUT" : "POST",
    body: JSON.stringify(body),
  });
}

export const profileApi = {
  async ownDetails(
    accountId: string,
    signal: AbortSignal,
  ): Promise<OwnProfileDetails> {
    const [experience, education, skills] = await Promise.all([
      apiRequest<{ data: ProfileExperience[] }>("pro", "/me/experiences", { signal }),
      apiRequest<{ data: ProfileEducation[] }>("pro", "/me/education", { signal }),
      apiRequest<{ data: CareerSkill[] }>("pro", "/me/skills", { signal }),
    ]);
    const currentJob = experience.data.find((job) => job.current);
    return {
      company: currentJob?.companyText ?? null,
      skills: skills.data,
      portraitUrl: `/api/services/pro/candidate-directory/${encodeURIComponent(accountId)}/portrait`,
      experience: experience.data.map(({ id, title, companyText, description, startDate, endDate, current }) => ({
        id, title, company: companyText, description, startDate, endDate, current,
      })),
      education: education.data
        .map(({ id, schoolText, degree, major, startYear, endYear, description }) => ({
          id, school: schoolText, degree, major, startYear, endYear, description,
        }))
        .sort((first, second) => (second.endYear ?? 0) - (first.endYear ?? 0)),
    };
  },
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
  saveExperience: ({ id, company, ...entry }: Omit<CareerExperience, "id"> & { id?: string }) =>
    saveCatalogEntry("experiences", { ...entry, companyText: company }, id),
  saveEducation: ({ id, school, ...entry }: Omit<CareerEducation, "id"> & { id?: string }) =>
    saveCatalogEntry("education", { ...entry, schoolText: school }, id),
  addSkill: (name: string) => saveCatalogEntry("skills", { name }),
  removeEntry: (collection: "experiences" | "education" | "skills", id: string) =>
    apiRequest("pro", `/me/${collection}/${encodeURIComponent(id)}`, {
      method: "DELETE",
      body: "{}",
    }),
};
