"use client";
import dynamic from "next/dynamic";
import { useSearchParams } from "next/navigation";
import { Shell } from "@/components/shell";
import { Skeleton } from "@/components/ui";
import { useApp } from "@/components/provider";
import type { Screen } from "@/lib/routes";
import { apiMode } from "@/services/backend-api";
import { ButtonLink, Empty } from "@/components/ui";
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
const PersonProfile = dynamic(
  () => import("./community").then((m) => m.PersonProfile),
  { loading: Skeleton },
);
const Messages = dynamic(() => import("./community").then((m) => m.Messages), {
  loading: Skeleton,
});
const Notifications = dynamic(
  () => import("./community").then((m) => m.Notifications),
  { loading: Skeleton },
);
const Company = dynamic(() => import("./company"), { loading: Skeleton });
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
const ApiOrganizationAdmin = dynamic(
  () => import("./api-company").then((m) => m.ApiOrganizationAdmin),
  { loading: Skeleton },
);

function ApiUnavailable() {
  return (
    <Empty
      title="Chức năng chưa được kết nối"
      description="Chức năng này cần dịch vụ ngoài ORG, REC và tìm kiếm. Bạn có thể tiếp tục xem và ứng tuyển việc làm."
      action={<ButtonLink href="/jobs">Tìm việc làm</ButtonLink>}
    />
  );
}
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
    cv: apiMode ? ApiUnavailable : CV,
    network: Network,
    "network-person": PersonProfile,
    messages: Messages,
    notifications: Notifications,
    company: apiMode ? ApiCompany : Company,
    "company-posts": apiMode ? ApiUnavailable : CompanyPosts,
    "company-verification": apiMode
      ? ApiCompanyVerification
      : CompanyVerification,
    recruitment: apiMode ? ApiRecruitment : Recruitment,
    admin:
      apiMode && screen.mode !== "accounts" && screen.mode !== "account"
        ? ApiOrganizationAdmin
        : Admin,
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
