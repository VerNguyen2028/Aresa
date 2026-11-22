// Date-only deadlines include the entire selected day in Vietnam (UTC+7).
export function deadlineTime(value: string | null | undefined): number {
  if (!value) return NaN;
  return Date.parse(
    /^\d{4}-\d{2}-\d{2}$/.test(value) ? `${value}T23:59:59.999+07:00` : value,
  );
}

export function deadlineExpired(
  value: string | null | undefined,
  now = Date.now(),
): boolean {
  return deadlineTime(value) <= now;
}

export function recruitmentDate(value = Date.now()): string {
  return new Date(value + 7 * 3600000).toISOString().slice(0, 10);
}

export function deadlineDate(value: string | null): string {
  return value ? recruitmentDate(deadlineTime(value)) : "";
}

export function deadlineISO(value: string): string {
  const time = deadlineTime(value);
  if (
    !/^\d{4}-\d{2}-\d{2}$/.test(value) ||
    !Number.isFinite(time) ||
    recruitmentDate(time) !== value ||
    time <= Date.now()
  )
    throw new Error("Ngày kết thúc tuyển phải từ hôm nay trở đi.");
  return new Date(time).toISOString();
}
