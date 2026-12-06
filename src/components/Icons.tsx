import React from 'react';

export function BananaLogo({ size = 23 }: { size?: number }) {
  return (
    <svg width={size} height={size} viewBox="0 0 24 24" aria-hidden="true">
      <path
        d="M5 4A12 12 0 0 0 20 19A40 40 0 0 1 5 4Z"
        fill="#F4C832"
        stroke="#3A2B16"
        strokeWidth="1.6"
        strokeLinejoin="round"
      />
      <path
        d="M5 4 3.8 2.6"
        stroke="#3A2B16"
        strokeWidth="2"
        strokeLinecap="round"
      />
    </svg>
  );
}

export function TabBananaIcon({ size = 20 }: { size?: number }) {
  return (
    <svg
      width={size}
      height={size}
      viewBox="0 0 24 24"
      fill="none"
      stroke="currentColor"
      strokeWidth="2"
      strokeLinejoin="round"
      aria-hidden="true"
    >
      <path d="M5 4A12 12 0 0 0 20 19A40 40 0 0 1 5 4Z" />
      <path d="M5 4 3.8 2.6" />
    </svg>
  );
}

export function TabAdvIcon({ size = 20 }: { size?: number }) {
  return (
    <svg
      width={size}
      height={size}
      viewBox="0 0 24 24"
      fill="none"
      stroke="currentColor"
      strokeWidth="2"
      strokeLinecap="round"
      aria-hidden="true"
    >
      <path d="M4 7h9M17 7h3M4 17h3M11 17h9" />
      <circle cx="15" cy="7" r="2" />
      <circle cx="9" cy="17" r="2" />
    </svg>
  );
}

export function TabAppsIcon({ size = 20 }: { size?: number }) {
  return (
    <svg
      width={size}
      height={size}
      viewBox="0 0 24 24"
      fill="none"
      stroke="currentColor"
      strokeWidth="2"
      aria-hidden="true"
    >
      <rect x="4" y="4" width="6" height="6" rx="1.5" />
      <rect x="14" y="4" width="6" height="6" rx="1.5" />
      <rect x="4" y="14" width="6" height="6" rx="1.5" />
      <rect x="14" y="14" width="6" height="6" rx="1.5" />
    </svg>
  );
}

export function TabSidebarIcon({ size = 20 }: { size?: number }) {
  return (
    <svg
      width={size}
      height={size}
      viewBox="0 0 24 24"
      fill="none"
      stroke="currentColor"
      strokeWidth="2"
      strokeLinecap="round"
      aria-hidden="true"
    >
      <rect x="4" y="5" width="16" height="14" rx="2" />
      <path d="M15 5v14" />
    </svg>
  );
}

export function TabMusicIcon({ size = 20 }: { size?: number }) {
  return (
    <svg
      width={size}
      height={size}
      viewBox="0 0 24 24"
      fill="none"
      stroke="currentColor"
      strokeWidth="2"
      strokeLinecap="round"
      strokeLinejoin="round"
      aria-hidden="true"
    >
      <path d="M9 18V6l10-2v12" />
      <circle cx="7" cy="18" r="2.5" />
      <circle cx="17" cy="16" r="2.5" />
    </svg>
  );
}

export function ModeSvg({ path, color }: { path: string; color: string }) {
  return (
    <svg
      width="24"
      height="24"
      viewBox="0 0 24 24"
      fill="none"
      stroke={color}
      strokeWidth="2"
      strokeLinecap="round"
      strokeLinejoin="round"
      aria-hidden="true"
      style={{ flex: 'none' }}
    >
      <path d={path} />
    </svg>
  );
}

export function VinylDisc({
  accent,
  trackColor,
  spinning,
  size = 100,
}: {
  accent: string;
  trackColor: string;
  spinning: boolean;
  size?: number;
}) {
  return (
    <div
      style={{
        flex: 'none',
        width: size,
        height: size,
        borderRadius: '50%',
        boxShadow: '0 6px 18px rgba(90,65,20,.2)',
        animation: 'dspin 7s linear infinite',
        animationPlayState: spinning ? 'running' : 'paused',
      }}
    >
      <svg width={size} height={size} viewBox="0 0 100 100" aria-hidden="true">
        <defs>
          <linearGradient id="bbVinylLabel" x1="0" y1="0" x2="1" y2="1">
            <stop offset="0" stopColor={accent} />
            <stop offset="1" stopColor={trackColor} />
          </linearGradient>
        </defs>
        <circle cx="50" cy="50" r="49" fill="#3A2B16" stroke="#2A1E0E" />
        <circle cx="50" cy="50" r="40" fill="none" stroke="#5A4630" strokeWidth="1.5" />
        <circle cx="50" cy="50" r="33" fill="none" stroke="#5A4630" />
        <circle cx="50" cy="50" r="26" fill="none" stroke="#5A4630" />
        <path
          d="M50 4a46 46 0 0 1 40 24"
          fill="none"
          stroke="#FFFFFF"
          strokeOpacity=".2"
          strokeWidth="3"
          strokeLinecap="round"
        />
        <circle cx="50" cy="50" r="17" fill="url(#bbVinylLabel)" />
        <circle cx="50" cy="50" r="3" fill="#3A2B16" />
      </svg>
    </div>
  );
}

export const ChevronIcon: React.FC<{ flip?: number; size?: number; strokeWidth?: number }> = ({
  flip = 1,
  size = 18,
  strokeWidth = 2.6,
}) => (
  <svg
    width={size}
    height={size}
    viewBox="0 0 24 24"
    fill="none"
    stroke="currentColor"
    strokeWidth={strokeWidth}
    strokeLinecap="round"
    strokeLinejoin="round"
    style={{ transform: `scaleX(${flip})` }}
    aria-hidden="true"
  >
    <path d="M15 6l-6 6 6 6" />
  </svg>
);
