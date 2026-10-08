import { notFound } from "next/navigation";
import { Suspense } from "react";
import { findScreen } from "@/lib/routes";
import ScreenRenderer from "@/features/screen-renderer";
import { Skeleton } from "@/components/ui";
type Props = { params: Promise<{ slug?: string[] }> };
export async function generateMetadata({ params }: Props) {
  const { slug } = await params;
  const screen = findScreen("/" + (slug?.join("/") ?? ""));
  return { title: screen?.title ?? "Aresa" };
}
export default async function Page({ params }: Props) {
  const { slug } = await params;
  const screen = findScreen("/" + (slug?.join("/") ?? ""));
  if (!screen) notFound();
  return (
    <Suspense fallback={<Skeleton />}>
      <ScreenRenderer screen={screen} />
    </Suspense>
  );
}
