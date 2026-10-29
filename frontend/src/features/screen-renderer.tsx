"use client";
import dynamic from "next/dynamic";
import { useSearchParams } from "next/navigation";
import { Shell } from "@/components/shell";
import { Skeleton } from "@/components/ui";
import { useApp } from "@/components/provider";
import type { Screen } from "@/lib/routes";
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
export default function ScreenRenderer({ screen }: { screen: Screen }) {
  const { ready } = useApp();
  const params = useSearchParams();
  if (!ready) return <Skeleton />;
  const components: Record<string, React.ComponentType<{ mode?: string }>> = {
    landing: Landing,
    auth: Auth,
    feed: Feed,
    jobs: Jobs,
    applications: Applications,
    profile: Profile,
    settings: Settings,
    cv: CV,
    network: Network,
    "network-person": PersonProfile,
    messages: Messages,
    notifications: Notifications,
    company: Company,
    "company-posts": CompanyPosts,
    "company-verification": CompanyVerification,
    recruitment: Recruitment,
    admin: Admin,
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
