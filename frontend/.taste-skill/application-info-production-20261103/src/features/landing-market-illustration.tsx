"use client";

import { useId } from "react";

export default function MarketIllustration() {
  const id = useId().replace(/:/g, "");
  const fill = (name: string) => `url(#${id}-${name})`;

  return (
    <svg
      viewBox="0 0 420 250"
      width={420}
      height={250}
      aria-hidden="true"
      focusable="false"
    >
      <defs>
        <linearGradient id={`${id}-screen`} x1="0" y1="0" x2="1" y2="1">
          <stop stopColor="#29b6f6" stopOpacity=".32" />
          <stop offset="1" stopColor="#0b6bcb" stopOpacity=".04" />
        </linearGradient>
        <linearGradient id={`${id}-shell`} x1="0" y1="0" x2=".85" y2="1">
          <stop stopColor="#fff" />
          <stop offset=".45" stopColor="#e5f6ff" />
          <stop offset="1" stopColor="#6badd4" />
        </linearGradient>
        <linearGradient id={`${id}-face`} x1="0" y1="0" x2=".5" y2="1">
          <stop stopColor="#23455c" />
          <stop offset=".48" stopColor="#0b263d" />
          <stop offset="1" stopColor="#031526" />
        </linearGradient>
        <linearGradient id={`${id}-blue`} x1="0" y1="0" x2="1" y2="1">
          <stop stopColor="#69d9ff" />
          <stop offset=".5" stopColor="#0e91e0" />
          <stop offset="1" stopColor="#075799" />
        </linearGradient>
        <linearGradient id={`${id}-base`} x1="0" y1="0" x2="0" y2="1">
          <stop stopColor="#1689d9" stopOpacity=".9" />
          <stop offset="1" stopColor="#054373" stopOpacity=".25" />
        </linearGradient>
        <radialGradient id={`${id}-halo`}>
          <stop stopColor="#39c6ff" stopOpacity=".22" />
          <stop offset="1" stopColor="#39c6ff" stopOpacity="0" />
        </radialGradient>
        <filter
          id={`${id}-shadow`}
          x="-40%"
          y="-30%"
          width="180%"
          height="180%"
        >
          <feDropShadow
            dx="0"
            dy="7"
            stdDeviation="5"
            floodColor="#00192b"
            floodOpacity=".25"
          />
        </filter>
      </defs>
      <ellipse cx="210" cy="137" rx="194" ry="112" fill={fill("halo")} />
      <g fill="none" stroke="#53c9ff" strokeLinecap="round">
        <path d="M30 46 151 59M264 59l125-14" strokeWidth="5" opacity=".22" />
        <path d="M53 147 153 133M269 133l102 15" strokeWidth="7" opacity=".2" />
        <path
          d="m40 65 117 12-12 53-93-8Z"
          fill={fill("screen")}
          strokeOpacity=".45"
        />
        <path
          d="m265 77 117-14-11 61-95 8Z"
          fill={fill("screen")}
          strokeOpacity=".45"
        />
        <path d="m62 108 17-15 17 9 19-21" strokeWidth="3" opacity=".8" />
        <path
          d="m291 111 15-9 14 4 15-19 20 10"
          strokeWidth="2.5"
          opacity=".8"
        />
        <path d="M287 122h65M289 87h12" strokeWidth="2" opacity=".25" />
        <ellipse
          cx="130"
          cy="101"
          rx="7"
          ry="11"
          strokeWidth="3"
          opacity=".8"
        />
        <ellipse
          cx="145"
          cy="103"
          rx="3"
          ry="6"
          strokeWidth="2"
          opacity=".45"
        />
      </g>
      <ellipse cx="210" cy="222" rx="104" ry="20" fill="#062d4d" opacity=".5" />
      <path
        d="M106 210v10c0 14 47 25 104 25s104-11 104-25v-10Z"
        fill={fill("base")}
      />
      <ellipse
        cx="210"
        cy="210"
        rx="104"
        ry="25"
        fill="#1599e6"
        fillOpacity=".44"
      />
      <ellipse
        cx="210"
        cy="210"
        rx="87"
        ry="18"
        fill="#0b6bcb"
        fillOpacity=".7"
        stroke="#48cdff"
        strokeOpacity=".65"
      />
      <ellipse
        cx="210"
        cy="212"
        rx="62"
        ry="10"
        fill="#052d50"
        fillOpacity=".45"
      />
      <g className="market-robot-float" filter={`url(#${id}-shadow)`}>
        <path
          d="M209 53V42"
          stroke="#7edbff"
          strokeWidth="4"
          strokeLinecap="round"
        />
        <circle cx="209" cy="39" r="5" fill="#66d5ff" />
        <rect
          x="151"
          y="83"
          width="14"
          height="27"
          rx="7"
          fill={fill("blue")}
        />
        <rect
          x="255"
          y="83"
          width="14"
          height="27"
          rx="7"
          fill={fill("blue")}
        />
        <rect
          x="161"
          y="53"
          width="98"
          height="85"
          rx="38"
          fill={fill("shell")}
        />
        <rect
          x="167"
          y="60"
          width="86"
          height="65"
          rx="29"
          fill={fill("face")}
        />
        <path
          d="M178 76c15-12 39-15 57-6"
          fill="none"
          stroke="#b1eaff"
          strokeWidth="3"
          strokeLinecap="round"
          opacity=".2"
        />
        <g fill="none" stroke="#6ce8ff" strokeWidth="5" strokeLinecap="round">
          <path d="M184 92v9m13-12v14m27-14v14m13-11v9" />
          <path d="M198 111q12 7 24 0" strokeWidth="2.5" />
        </g>
        <ellipse cx="178" cy="108" rx="5" ry="2" fill="#0cb0e7" opacity=".5" />
        <ellipse cx="242" cy="108" rx="5" ry="2" fill="#0cb0e7" opacity=".5" />
        <rect x="201" y="132" width="18" height="12" rx="5" fill="#4397ca" />
        <path
          d="M183 151c-12 2-18 14-21 28"
          fill="none"
          stroke="#8fc8e8"
          strokeWidth="13"
          strokeLinecap="round"
        />
        <ellipse
          cx="161"
          cy="181"
          rx="8"
          ry="10"
          transform="rotate(18 161 181)"
          fill={fill("shell")}
        />
        <path
          d="M237 151c15 0 20-15 24-24"
          fill="none"
          stroke="#a5d8f2"
          strokeWidth="13"
          strokeLinecap="round"
        />
        <ellipse
          cx="263"
          cy="123"
          rx="8"
          ry="11"
          transform="rotate(22 263 123)"
          fill={fill("shell")}
        />
        <path
          d="M187 143q23-8 46 0l8 35q0 17-31 17t-31-17Z"
          fill={fill("shell")}
        />
        <path
          d="m190 146 20 13 20-13"
          fill="none"
          stroke="#89bad8"
          strokeWidth="2"
        />
        <circle cx="210" cy="168" r="11" fill={fill("blue")} />
        <path
          d="M205 165v-2h10v2m-12 0h14v9h-14Zm6 0v9"
          fill="none"
          stroke="#eafaff"
          strokeWidth="1.5"
          strokeLinejoin="round"
        />
        <path
          d="M195 192v13m30-13v13"
          stroke="#79b4d9"
          strokeWidth="13"
          strokeLinecap="round"
        />
        <ellipse cx="192" cy="208" rx="14" ry="7" fill={fill("shell")} />
        <ellipse cx="228" cy="208" rx="14" ry="7" fill={fill("shell")} />
      </g>
      <g fill="#5bd6ff">
        <circle cx="91" cy="170" r="2" opacity=".6" />
        <circle cx="327" cy="164" r="2" opacity=".65" />
        <path
          d="M305 43h8m-4-4v8M117 53h6m-3-3v6"
          fill="none"
          stroke="#72dcff"
          strokeWidth="1.5"
          opacity=".7"
        />
      </g>
    </svg>
  );
}
