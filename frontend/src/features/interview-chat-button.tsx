"use client";

import { useRef, useState } from "react";
import { useRouter } from "next/navigation";
import { MessageCircle } from "lucide-react";
import { Button } from "@/components/ui";
import { messagingApi } from "@/services/messaging-api";

export default function InterviewChatButton({ applicationId }: { applicationId: string }) {
  const router = useRouter();
  const opening = useRef(false);
  const [busy, setBusy] = useState(false);
  const [error, setError] = useState("");

  async function open() {
    if (opening.current) return;
    opening.current = true;
    setBusy(true);
    setError("");
    try {
      const conversation = await messagingApi.open(applicationId);
      router.push(`/messages?id=${encodeURIComponent(conversation.id)}`);
    } catch (failure) {
      setError(failure instanceof Error ? failure.message : "Không mở được cuộc trò chuyện.");
    } finally {
      opening.current = false;
      setBusy(false);
    }
  }

  return (
    <div className="stack-sm">
      <Button type="button" variant="secondary" disabled={busy} onClick={() => void open()}>
        <MessageCircle size={17} aria-hidden="true" />
        {busy ? "Đang mở cuộc trò chuyện…" : "Nhắn tin với doanh nghiệp"}
      </Button>
      {error && <p role="alert">{error}</p>}
    </div>
  );
}
