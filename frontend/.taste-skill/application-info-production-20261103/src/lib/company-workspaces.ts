import type {
  Account,
  Application,
  Company,
  Conversation,
  DemoData,
  Job,
} from "@/types";

type CompanyIdentity = Pick<Company, "slug">;

export function getCompanyAccountSlug(account: Account): string | undefined {
  return account.role === "Quản trị doanh nghiệp"
    ? account.companySlug || "lumi"
    : undefined;
}

export function getCompanyProfile(
  data: Pick<DemoData, "company" | "companyProfiles">,
  slug: string,
): Company | undefined {
  return data.company.slug === slug
    ? data.company
    : data.companyProfiles?.find((company) => company.slug === slug);
}

export function getJobCompanySlug(job: Job): string | undefined {
  return job.companySlug || (job.owned ? "lumi" : undefined);
}

export function companyOwnsJob(company: CompanyIdentity, job: Job): boolean {
  return !!job.owned && getJobCompanySlug(job) === company.slug;
}

export function getApplicationCompanySlug(
  application: Application,
  jobs: Job[],
): string | undefined {
  if (application.companySlug) return application.companySlug;
  const job = jobs.find((item) => item.id === application.jobId);
  if (job) return getJobCompanySlug(job);
  return application.company === "Lumi Technology" ? "lumi" : undefined;
}

export function companyOwnsApplication(
  company: CompanyIdentity,
  application: Application,
  jobs: Job[],
): boolean {
  return getApplicationCompanySlug(application, jobs) === company.slug;
}

export function getConversationCompanySlug(
  conversation: Conversation,
): string | undefined {
  return (
    conversation.companySlug || (conversation.business ? "lumi" : undefined)
  );
}

export function companyOwnsConversation(
  company: CompanyIdentity,
  conversation: Conversation,
): boolean {
  return (
    conversation.business &&
    getConversationCompanySlug(conversation) === company.slug
  );
}
