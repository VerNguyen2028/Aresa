"use client";

import { useEffect, useRef, useState } from "react";
import { BriefcaseBusiness, Check, FileText, Users } from "lucide-react";
import type { CareerScene } from "./career-scene-renderer";
import "./auth-career-scene.css";

export function AuthCareerScene() {
  const host = useRef<HTMLDivElement>(null);
  const scene = useRef<CareerScene | null>(null);
  const [status, setStatus] = useState("loading");
  useEffect(() => {
    const desktop = matchMedia("(min-width: 1001px)");
    let active = true;
    let generation = 0;
    const mount = () => {
      const current = ++generation;
      scene.current?.dispose();
      scene.current = null;
      if (!desktop.matches || !host.current) return;
      setStatus("loading");
      void import("./career-scene-renderer")
        .then(({ mountCareerScene }) => {
          if (!active || current !== generation || !host.current) return;
          scene.current = mountCareerScene(host.current, {
            onReady: () => {
              if (active && current === generation) setStatus("ready");
            },
            onFailure: () => {
              if (active && current === generation) setStatus("fallback");
            },
          });
        })
        .catch(() => {
          if (active && current === generation) setStatus("fallback");
        });
    };
    desktop.addEventListener("change", mount);
    mount();
    return () => {
      active = false;
      generation++;
      desktop.removeEventListener("change", mount);
      scene.current?.dispose();
      scene.current = null;
    };
  }, []);
  return (
    <div className="auth-career-scene" data-scene={status}>
      <div className="auth-scene-stage">
        <div className="auth-scene-glow" aria-hidden="true" />
        <div className="auth-scene-fallback" aria-hidden="true">
          <div className="auth-scene-orbit" />
          <div className="auth-scene-case">
            <BriefcaseBusiness size={100} strokeWidth={1.4} />
          </div>
          <div className="auth-scene-resume">
            <FileText size={40} />
          </div>
          <div className="auth-scene-check">
            <Check size={30} />
          </div>
          <div className="auth-scene-people">
            <Users size={25} />
          </div>
        </div>
        <div ref={host} className="auth-scene-canvas" aria-hidden="true" />
      </div>
      <span className="auth-scene-caption">
        Kết nối hôm nay. Mở lối ngày mai.
      </span>
    </div>
  );
}
