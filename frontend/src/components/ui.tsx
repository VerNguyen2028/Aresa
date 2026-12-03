"use client";
import Link from "next/link";
import {
  useEffect,
  useId,
  useRef,
  useState,
  type ReactNode,
  type ButtonHTMLAttributes,
  type InputHTMLAttributes,
  type SelectHTMLAttributes,
  type TextareaHTMLAttributes,
} from "react";
import { ArrowLeft, ChevronRight, Search, X, Inbox, Check } from "lucide-react";
import { getDemoAvatar } from "@/lib/demo-avatars";
import { apiMode } from "@/services/backend-api";

export function Avatar({
  name,
  color = "blue",
  size = "md",
  square = false,
  src,
}: {
  name: string;
  color?: string;
  size?: "sm" | "md" | "lg" | "xl";
  square?: boolean;
  src?: string;
}) {
  const asset = apiMode ? undefined : getDemoAvatar(name);
  const imageSrc = src ?? asset?.src;
  const isCompany = square || asset?.kind === "company";
  const [failedSrc, setFailedSrc] = useState<string>();
  const showImage = imageSrc && failedSrc !== imageSrc;
  const initialAvatar = apiMode && !isCompany && !showImage;
  const initials =
    name.length <= 3
      ? name
      : name
          .split(" ")
          .slice(-2)
          .map((s) => s[0])
          .join("");
  return (
    <span
      aria-hidden="true"
      className={`avatar avatar-${size} tone-${color} ${isCompany ? "avatar-square" : ""} ${initialAvatar ? "avatar-initial" : ""} ${showImage ? `avatar-with-image ${isCompany ? "avatar-logo" : "avatar-photo"}` : ""}`}
    >
      {showImage ? (
        <img
          src={imageSrc}
          alt=""
          width={96}
          height={96}
          decoding="async"
          onError={() => setFailedSrc(imageSrc)}
        />
      ) : initialAvatar ? (
        Array.from(name.trim())[0]?.toLocaleUpperCase("vi") || "?"
      ) : (
        initials
      )}
    </span>
  );
}
export function Button({
  children,
  variant = "primary",
  className = "",
  ...props
}: ButtonHTMLAttributes<HTMLButtonElement> & {
  variant?: "primary" | "secondary" | "ghost" | "danger";
  children: ReactNode;
}) {
  return (
    <button className={`btn btn-${variant} ${className}`} {...props}>
      {children}
    </button>
  );
}
export function ButtonLink({
  children,
  href,
  variant = "primary",
  className = "",
}: {
  children: ReactNode;
  href: string;
  variant?: "primary" | "secondary" | "ghost";
  className?: string;
}) {
  return (
    <Link href={href} className={`btn btn-${variant} ${className}`}>
      {children}
    </Link>
  );
}
export function IconButton({
  children,
  label,
  ...props
}: ButtonHTMLAttributes<HTMLButtonElement> & {
  children: ReactNode;
  label: string;
}) {
  return (
    <button className="icon-btn" aria-label={label} title={label} {...props}>
      {children}
    </button>
  );
}
export function Card({
  children,
  className = "",
}: {
  children: ReactNode;
  className?: string;
}) {
  return <section className={`card ${className}`}>{children}</section>;
}
export function PageHeading({
  title,
  description,
  action,
  back,
}: {
  title: string;
  description?: string;
  action?: ReactNode;
  back?: string;
}) {
  return (
    <div className="page-heading">
      {back && (
        <Link className="back-link" href={back}>
          <ArrowLeft size={17} /> Quay lại
        </Link>
      )}
      <div className="heading-row">
        <div>
          <h1>{title}</h1>
          {description && <p>{description}</p>}
        </div>
        {action}
      </div>
    </div>
  );
}
export function Badge({
  children,
  tone = "blue",
}: {
  children: ReactNode;
  tone?: string;
}) {
  return <span className={`badge badge-${tone}`}>{children}</span>;
}
export function Status({ value }: { value: string }) {
  return (
    <Badge
      tone={
        /khóa|từ chối|gỡ|đóng/i.test(value)
          ? "red"
          : /chờ|Mới|Nháp/i.test(value)
            ? "amber"
            : "green"
      }
    >
      {value}
    </Badge>
  );
}
export function Tabs({
  items,
  value,
  onChange,
}: {
  items: (string | { label: string; value: string; count?: number })[];
  value: string;
  onChange: (value: string) => void;
}) {
  return (
    <div className="tabs" role="tablist">
      {items.map((item) => {
        const x =
          typeof item === "string" ? { label: item, value: item } : item;
        return (
          <button
            type="button"
            key={x.value}
            role="tab"
            aria-selected={value === x.value}
            className={value === x.value ? "active" : ""}
            onClick={() => onChange(x.value)}
          >
            {x.label}
            {x.count !== undefined && (
              <span className="tab-count">{x.count}</span>
            )}
          </button>
        );
      })}
    </div>
  );
}
export function Field({
  label,
  hint,
  ...props
}: InputHTMLAttributes<HTMLInputElement> & { label: string; hint?: string }) {
  const id = useId();
  return (
    <label className="field" htmlFor={id}>
      <span>
        {label}
        {props.required && <b className="required"> *</b>}
      </span>
      <input
        id={id}
        aria-label={label}
        aria-describedby={hint ? `${id}-hint` : undefined}
        {...props}
      />
      {hint && <small id={`${id}-hint`}>{hint}</small>}
    </label>
  );
}
export function Select({
  label,
  options,
  ...props
}: SelectHTMLAttributes<HTMLSelectElement> & {
  label: string;
  options: string[];
}) {
  const id = useId();
  return (
    <label className="field" htmlFor={id}>
      <span>{label}</span>
      <select id={id} {...props}>
        {options.map((option) => (
          <option key={option}>{option}</option>
        ))}
      </select>
    </label>
  );
}
export function TextArea({
  label,
  ...props
}: TextareaHTMLAttributes<HTMLTextAreaElement> & { label: string }) {
  const id = useId();
  return (
    <label className="field" htmlFor={id}>
      <span>
        {label}
        {props.required && <b className="required"> *</b>}
      </span>
      <textarea id={id} aria-label={label} rows={4} {...props} />
    </label>
  );
}
export function SearchInput({
  value,
  onChange,
  placeholder = "Tìm kiếm…",
  label,
}: {
  value: string;
  onChange: (value: string) => void;
  placeholder?: string;
  label?: string;
}) {
  return (
    <div className="search-field">
      <Search size={18} />
      <input
        aria-label={label ?? placeholder}
        placeholder={placeholder}
        value={value}
        onChange={(e) => onChange(e.target.value)}
      />
      {value && (
        <button aria-label="Xóa tìm kiếm" onClick={() => onChange("")}>
          <X size={15} />
        </button>
      )}
    </div>
  );
}
export function Empty({
  title = "Chưa có nội dung",
  description = "Nội dung sẽ xuất hiện tại đây khi có cập nhật.",
  action,
}: {
  title?: string;
  description?: string;
  action?: ReactNode;
}) {
  return (
    <div className="empty">
      <span className="empty-icon">
        <Inbox size={30} />
      </span>
      <h3>{title}</h3>
      <p>{description}</p>
      {action}
    </div>
  );
}
export function Toggle({
  label,
  description,
  checked,
  onChange,
}: {
  label: string;
  description?: string;
  checked: boolean;
  onChange: (v: boolean) => void;
}) {
  return (
    <div className="toggle-row">
      <div>
        <strong>{label}</strong>
        {description && <p>{description}</p>}
      </div>
      <button
        type="button"
        role="switch"
        aria-label={label}
        aria-checked={checked}
        onClick={() => onChange(!checked)}
        className={`toggle ${checked ? "on" : ""}`}
      >
        <span />
      </button>
    </div>
  );
}
export function Modal({
  title,
  children,
  onClose,
  className = "",
}: {
  title: string;
  children: ReactNode;
  onClose: () => void;
  className?: string;
}) {
  const ref = useRef<HTMLDivElement>(null);
  const titleId = useId();
  const close = useRef(onClose);
  close.current = onClose;
  useEffect(() => {
    const previous = document.activeElement as HTMLElement | null;
    const overflow = document.body.style.overflow;
    document.body.style.overflow = "hidden";
    const focusables = () =>
      Array.from(
        ref.current?.querySelectorAll<HTMLElement>(
          'button:not(:disabled), a[href], input, select, textarea, [tabindex="0"]',
        ) ?? [],
      );
    focusables()[0]?.focus();
    const handle = (event: KeyboardEvent) => {
      if (event.key === "Escape") close.current();
      if (event.key === "Tab") {
        const elements = focusables();
        const first = elements[0];
        const last = elements.at(-1);
        if (event.shiftKey && document.activeElement === first) {
          event.preventDefault();
          last?.focus();
        } else if (!event.shiftKey && document.activeElement === last) {
          event.preventDefault();
          first?.focus();
        }
      }
    };
    document.addEventListener("keydown", handle);
    return () => {
      document.body.style.overflow = overflow;
      document.removeEventListener("keydown", handle);
      previous?.focus();
    };
  }, []);
  return (
    <div
      className="modal-backdrop"
      onMouseDown={(e) => {
        if (e.target === e.currentTarget) onClose();
      }}
    >
      <div
        ref={ref}
        className={`modal ${className}`.trim()}
        role="dialog"
        aria-modal="true"
        aria-labelledby={titleId}
      >
        <div className="modal-header">
          <h2 id={titleId}>{title}</h2>
          <IconButton label="Đóng" onClick={onClose}>
            <X size={20} />
          </IconButton>
        </div>
        {children}
      </div>
    </div>
  );
}
export function Stepper({ steps, step }: { steps: string[]; step: number }) {
  return (
    <ol className="stepper">
      {steps.map((label, i) => (
        <li key={label} className={i <= step ? "active" : ""}>
          <span>{i < step ? <Check size={16} /> : i + 1}</span>
          <b>{label}</b>
          {i < steps.length - 1 && <ChevronRight size={16} />}
        </li>
      ))}
    </ol>
  );
}
export function Skeleton() {
  return (
    <div className="loading-shell" aria-label="Đang tải giao diện">
      <div className="skeleton" style={{ height: 72 }} />
      <div className="skeleton" style={{ height: 160 }} />
      <div className="skeleton" style={{ height: 300 }} />
    </div>
  );
}
export function FormActions({ children }: { children: ReactNode }) {
  return <div className="form-actions">{children}</div>;
}
