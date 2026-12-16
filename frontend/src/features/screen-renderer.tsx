"use client";
import dynamic from "next/dynamic";
import { useSearchParams } from "next/navigation";
import { Shell } from "@/components/shell";
import { Skeleton } from "@/components/ui";
import { useApp } from "@/components/provider";
import type { Screen } from "@/lib/routes";
import { apiMode } from "@/services/backend-api";
const Auth = dynamic(() => import("./auth"), { loading: Skeleton });
const Landing = dynamic(() => import("./landing"), { loading: Skeleton });
const Feed = dynamic(() => import("./feed"), { loading: Skeleton });
const Jobs = dynamic(() => import("./jobs"), { loading: Skeleton });
const Applications = dynamic(
  () => import("./jobs").then((m) => m.Applications),
  { loading: Skeleton },
);
const Profile = dynamic(() => import("./profile"), { loading: Skeleton });
const Settings = dynamic(() => import("./profile").then((m) => m.Settings), {
  loading: Skeleton,
});
const CV = dynamic(() => import("./profile").then((m) => m.CV), {
  loading: Skeleton,
});
const Network = dynamic(() => import("./community").then((m) => m.Network), {
  loading: Skeleton,
});
const ApiCandidateNetwork = dynamic(() => import("./api-candidate-network"), { loading: Skeleton });
const ApiNetworkProfile = dynamic(() => import("./api-network-profile"), { loading: Skeleton });
const PersonProfile = dynamic(
  () => import("./community").then((m) => m.PersonProfile),
  { loading: Skeleton },
);
const RecruitmentInbox = dynamic(() => import("./recruitment-inbox"), { loading: Skeleton });
const Messages = dynamic(() => import("./community").then((m) => m.Messages), {
  loading: Skeleton,
});
const Notifications = dynamic(
  () => import("./community").then((m) => m.Notifications),
  { loading: Skeleton },
);
const ApiInterviewInbox = dynamic(() => import("./api-interview-inbox"), { loading: Skeleton });
const Company = dynamic(() => import("./company"), { loading: Skeleton });
const ApiCompanyPosts = dynamic(() => import("./api-feed").then((m) => m.ApiCompanyPosts), {
  loading: Skeleton,
});
const CompanyPosts = dynamic(() => import("./company-posts"), {
  loading: Skeleton,
});
const CompanyVerification = dynamic(() => import("./company-verification"), {
  loading: Skeleton,
});
const Recruitment = dynamic(() => import("./recruitment"), {
  loading: Skeleton,
});
const Admin = dynamic(() => import("./admin"), { loading: Skeleton });
const ApiJobs = dynamic(() => import("./api-jobs"), { loading: Skeleton });
const ApiApplications = dynamic(
  () => import("./api-applications").then((m) => m.ApiApplications),
  { loading: Skeleton },
);
const ApiRecruitment = dynamic(
  () => import("./api-recruitment").then((m) => m.ApiRecruitment),
  { loading: Skeleton },
);
const ApiCompany = dynamic(
  () => import("./api-company").then((m) => m.ApiCompany),
  { loading: Skeleton },
);
const ApiCompanyVerification = dynamic(
  () => import("./api-company").then((m) => m.ApiCompanyVerification),
  { loading: Skeleton },
);
const ApiAdmin = dynamic(() => import("./api-admin").then((m) => m.ApiAdmin), { loading: Skeleton });
const ApiOrganizationAdmin = dynamic(
  () => import("./api-company").then((m) => m.ApiOrganizationAdmin),
  { loading: Skeleton },
);

const ApiCv = dynamic(() => import("./api-cv").then((m) => m.ApiCv), {
  loading: Skeleton,
});
export default function ScreenRenderer({ screen }: { screen: Screen }) {
  const { ready, data } = useApp();
  const params = useSearchParams();
  if (!ready) return <Skeleton />;
  if (screen.path === "/admin" && !data.session)
    return <Auth key={`admin?${params.toString()}`} mode="admin" />;
  const components: Record<string, React.ComponentType<{ mode?: string }>> = {
    landing: Landing,
    auth: Auth,
    feed: Feed,
    jobs: apiMode ? ApiJobs : Jobs,
    applications: apiMode ? ApiApplications : Applications,
    profile: Profile,
    settings: Settings,
    cv: apiMode ? ApiCv : CV,
    network: apiMode && screen.path === "/network" && params.get("tab") !== "connected" ? ApiCandidateNetwork : Network,
    "network-person": apiMode ? ApiNetworkProfile : PersonProfile,
    messages: apiMode ? RecruitmentInbox : Messages,
    notifications: apiMode ? ApiInterviewInbox : Notifications,
    company: apiMode ? ApiCompany : Company,
    "company-posts": apiMode ? ApiCompanyPosts : CompanyPosts,
    "company-verification": apiMode
      ? ApiCompanyVerification
      : CompanyVerification,
    recruitment: apiMode || screen.mode === "history" ? ApiRecruitment : Recruitment,
    admin:
      !apiMode || screen.mode === "accounts" || screen.mode === "account"
        ? Admin
        : screen.mode === "requests" || screen.mode === "request"
          ? ApiOrganizationAdmin
          : ApiAdmin,
  };
  const Component = components[screen.feature];
  return (
    <Shell screen={screen}>
      <Component
        key={
          screen.feature === "network"
            ? screen.path
            : `${screen.path}?${params.toString()}`
        }
        mode={screen.mode}
      />
    </Shell>
  );
}
