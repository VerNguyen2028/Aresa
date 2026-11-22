"use client";

import { useEffect, useState } from "react";
import { deadlineTime } from "@/lib/job-deadline";

export function useDeadlineClock(deadlines: (string | null | undefined)[]) {
  const [now, setNow] = useState(Date.now);
  const next = Math.min(
    ...deadlines.map(deadlineTime).filter((time) => time > now),
  );
  useEffect(() => {
    const refresh = () => setNow(Date.now());
    const timer = Number.isFinite(next)
      ? window.setTimeout(
          refresh,
          Math.min(Math.max(next - Date.now() + 1, 1), 2147483647),
        )
      : undefined;
    window.addEventListener("focus", refresh);
    return () => {
      window.clearTimeout(timer);
      window.removeEventListener("focus", refresh);
    };
  }, [next, now]);
  return now;
}
