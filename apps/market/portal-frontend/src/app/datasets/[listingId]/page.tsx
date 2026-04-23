import { PortalPage } from "@/components/portal/PortalPage";

export default async function DatasetDetailPage({ params }: { params: Promise<{ listingId: string }> }) {
  const { listingId } = await params;
  return <PortalPage mode="detail" listingId={listingId} />;
}
