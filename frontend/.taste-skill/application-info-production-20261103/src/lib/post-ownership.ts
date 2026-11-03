import type { DemoData, Post } from "@/types";

const legacyCompanyPosts: Record<string, { author: string; slug: string }> = {
  "feed-demo-1": { author: "Lumi Technology", slug: "lumi" },
  p2: { author: "Lumi Technology", slug: "lumi" },
};

export function getPostCompanySlug(post: Post): string | undefined {
  if (post.authorType !== "company") return undefined;
  if (post.companySlug) return post.companySlug;
  const legacy = legacyCompanyPosts[post.id];
  return legacy?.author === post.author ? legacy.slug : undefined;
}

export function canManageCompanyPost(
  data: Pick<DemoData, "session" | "company">,
  post: Post,
): boolean {
  const slug = getPostCompanySlug(post);
  return (
    data.session?.role === "company" && !!slug && slug === data.company.slug
  );
}
