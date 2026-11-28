"use client";

import { Avatar, SearchInput } from "@/components/ui";

type Tone = "success" | "warning" | "danger" | "info";

const tones: Record<string, Tone> = {
  "Đang hoạt động": "success",
  "Đã phê duyệt": "success",
  "Đã được duyệt": "success",
  "Chờ xử lý": "warning",
  "Chờ xét duyệt": "warning",
  "Đang chờ xét duyệt": "warning",
  "Chờ duyệt": "warning",
  "Cần bổ sung": "danger",
  "Đã khóa": "danger",
  "Ngừng hoạt động": "warning",
  "Đã từ chối": "danger",
  "Đã gỡ": "danger",
  "Đã xóa": "danger",
};

export function AdminStatus({ value }: { value: string }) {
  const tone = tones[value] ?? "info";
  return <span className={`admin-status admin-status-${tone}`}>{value}</span>;
}

export function AdminIdentity({
  name,
  detail,
}: {
  name: string;
  detail: string;
}) {
  return (
    <div className="admin-identity">
      <Avatar name={name} square />
      <div>
        <strong>{name}</strong>
        <small>{detail}</small>
      </div>
    </div>
  );
}

export function AdminFilters({
  statuses,
  counts,
  value,
  onChange,
  search,
  onSearch,
  placeholder,
}: {
  statuses: string[];
  counts?: Record<string, number>;
  value: string;
  onChange: (value: string) => void;
  search: string;
  onSearch: (value: string) => void;
  placeholder: string;
}) {
  return (
    <div className="admin-filter-bar">
      <div className="admin-status-tabs" role="tablist" aria-label="Trạng thái">
        {statuses.map((status) => (
          <button
            key={status}
            type="button"
            role="tab"
            aria-selected={value === status}
            onClick={() => onChange(status)}
          >
            {status}
            {counts && <span aria-hidden="true">{counts[status] ?? 0}</span>}
          </button>
        ))}
      </div>
      <SearchInput
        value={search}
        onChange={onSearch}
        placeholder={placeholder}
      />
    </div>
  );
}

export function adminStatusCounts(items: readonly { status: string }[]) {
  const counts: Record<string, number> = { "Tất cả": items.length };
  for (const { status } of items) counts[status] = (counts[status] ?? 0) + 1;
  return counts;
}
