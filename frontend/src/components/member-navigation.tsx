"use client";

import Link from "next/link";
import { useLayoutEffect, useRef, useState } from "react";
import type { LucideIcon } from "lucide-react";
import "./member-navigation.css";

type NavigationItem = { href: string; label: string; icon: LucideIcon };
type Highlight = { x: number; y: number; width: number; height: number };

export function MemberNavigation({
  items,
  pathname,
  hasUnreadNotifications,
  unreadConversations,
}: {
  items: NavigationItem[];
  pathname: string;
  hasUnreadNotifications: boolean;
  unreadConversations: number;
}) {
  const navigationRef = useRef<HTMLElement>(null);
  const [previewHref, setPreviewHref] = useState<string | null>(null);
  const [highlight, setHighlight] = useState<Highlight | null>(null);
  const activeHref = items.find(
    ({ href }) => pathname === href || pathname.startsWith(href + "/"),
  )?.href;
  const highlightedHref = previewHref ?? activeHref;

  useLayoutEffect(() => {
    const navigation = navigationRef.current;
    if (!navigation) return;
    let cancelled = false;
    let frame = 0;
    const links = Array.from(
      navigation.querySelectorAll<HTMLAnchorElement>("a"),
    );
    const measure = () => {
      frame = 0;
      if (cancelled) return;
      const link = links.find(
        (item) => item.getAttribute("href") === highlightedHref,
      );
      if (!link || !navigation.offsetWidth || !link.offsetWidth) {
        setHighlight(null);
        return;
      }
      const next = {
        x: link.offsetLeft,
        y: link.offsetTop,
        width: link.offsetWidth,
        height: link.offsetHeight,
      };
      setHighlight((current) =>
        current?.x === next.x &&
        current.y === next.y &&
        current.width === next.width &&
        current.height === next.height
          ? current
          : next,
      );
    };
    const scheduleMeasure = () => {
      if (!cancelled && !frame) frame = requestAnimationFrame(measure);
    };
    measure();
    const observer = new ResizeObserver(scheduleMeasure);
    observer.observe(navigation);
    links.forEach((link) => observer.observe(link));
    document.fonts.ready.then(scheduleMeasure);
    document.fonts.addEventListener("loadingdone", scheduleMeasure);
    return () => {
      cancelled = true;
      cancelAnimationFrame(frame);
      observer.disconnect();
      document.fonts.removeEventListener("loadingdone", scheduleMeasure);
    };
  }, [highlightedHref, items]);

  return (
    <nav
      ref={navigationRef}
      className="top-nav member-navigation"
      aria-label="Điều hướng chính"
      data-highlighted={highlight !== null}
      onPointerLeave={(event) => {
        if (event.pointerType === "mouse") {
          const focusedLink =
            event.currentTarget.querySelector("a:focus-visible");
          setPreviewHref(focusedLink?.getAttribute("href") ?? null);
        }
      }}
      onBlur={(event) => {
        if (!event.currentTarget.contains(event.relatedTarget))
          setPreviewHref(null);
      }}
    >
      <span
        className="member-nav-indicator"
        aria-hidden="true"
        style={
          highlight
            ? {
                width: highlight.width,
                height: highlight.height,
                transform: `translate(${highlight.x}px, ${highlight.y}px)`,
                opacity: 1,
              }
            : { opacity: 0 }
        }
      />
      {items.map(({ href, label, icon: Icon }) => (
        <Link
          key={href}
          href={href}
          className={href === activeHref ? "active" : ""}
          aria-current={href === activeHref ? "page" : undefined}
          onPointerEnter={(event) => {
            if (event.pointerType === "mouse") setPreviewHref(href);
          }}
          onFocus={() => setPreviewHref(href)}
        >
          <span className="nav-icon">
            <Icon size={21} strokeWidth={2} aria-hidden="true" />
            {href === "/messages" && unreadConversations > 0 && <b className="message-unread-badge nav-message-unread" aria-label={unreadConversations + " cuộc hội thoại chưa đọc"}>{unreadConversations}</b>}
            {href === "/notifications" && hasUnreadNotifications && <i />}
          </span>
          <span>{label}</span>
        </Link>
      ))}
    </nav>
  );
}
