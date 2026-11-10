import React from 'react';

interface SpacedRepLogoProps {
  size?: number;
  className?: string;
}

/**
 * Vector logo directly faithful to SpacedRep's Android adaptive launcher icon
 * (res/mipmap-anydpi-v26/ic_launcher.xml): deep indigo shield, three concentric
 * spaced-repetition retention arcs, cyan spark node, and grounded platform bar.
 */
export const SpacedRepLogoMark: React.FC<SpacedRepLogoProps> = ({ size = 36, className = '' }) => (
  <svg
    width={size}
    height={size}
    viewBox="0 0 108 108"
    fill="none"
    aria-hidden="true"
    className={className}
  >
    <rect width="108" height="108" rx="24" fill="#1E1B4B" />
    <path
      d="M24 70 A36 36 0 0 1 84 70"
      stroke="#38BDF8"
      strokeOpacity="0.48"
      strokeWidth="3.2"
      strokeLinecap="round"
    />
    <path
      d="M32 66 A26 26 0 0 1 76 66"
      stroke="#818CF8"
      strokeOpacity="0.82"
      strokeWidth="3.6"
      strokeLinecap="round"
    />
    <path
      d="M40 62 A16 16 0 0 1 68 62"
      stroke="#A78BFA"
      strokeWidth="4"
      strokeLinecap="round"
    />
    <circle cx="54" cy="42" r="6" fill="#38BDF8" />
    <rect x="50" y="68" width="8" height="4" rx="1.5" fill="#FFFFFF" />
  </svg>
);
