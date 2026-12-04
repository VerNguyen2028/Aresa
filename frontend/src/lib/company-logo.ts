export function companyLogoUrl(fileId: string | null | undefined): string {
  return fileId ? `/api/services/org/companies/logos/${encodeURIComponent(fileId)}` : "";
}

export function demoCompanyCover(fileId: string | null): string {
  return fileId === "78b1000a-0225-4bed-b004-000000000021" ? "/demo/company-covers/anphax.webp" : "";
}
