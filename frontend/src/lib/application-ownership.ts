import type { Application, Session } from "@/types";

export function candidateOwnsApplication(
  session: Session | null,
  application: Pick<Application, "email">,
): boolean {
  return (
    !!session &&
    session.role === "member" &&
    !!session.email.trim() &&
    application.email.trim().toLowerCase() ===
      session.email.trim().toLowerCase()
  );
}
