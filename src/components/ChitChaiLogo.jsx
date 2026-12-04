import React from 'react';

/**
 * Scalable Chit Chai brand mark:
 * A minimalist chai glass with rising steam transforming into a three-dot chat bubble.
 */
export function ChitChaiMark({ className = 'h-9 w-9', showFrame = false }) {
  return (
    <svg
      viewBox="0 0 64 64"
      fill="none"
      xmlns="http://www.w3.org/2000/svg"
      className={className}
      aria-hidden="true"
    >
      {showFrame && (
        <>
          <rect width="64" height="64" rx="16" fill="#141414" />
          <rect
            x="0.75"
            y="0.75"
            width="62.5"
            height="62.5"
            rx="15.25"
            stroke="#FFFFFF"
            strokeOpacity="0.1"
            strokeWidth="1.5"
          />
        </>
      )}
      {/* Three-dot chat bubble formed by rising steam */}
      <rect x="20" y="9" width="28" height="16" rx="8" fill="#FFCC00" />
      <circle cx="28" cy="17" r="1.85" fill="#0D0D0D" />
      <circle cx="34" cy="17" r="1.85" fill="#0D0D0D" />
      <circle cx="40" cy="17" r="1.85" fill="#0D0D0D" />

      {/* Rising steam curve connecting glass to bubble */}
      <path
        d="M27.5 31.5C25.5 29 30.5 27.5 28.5 24"
        stroke="#FFCC00"
        strokeWidth="2.4"
        strokeLinecap="round"
      />

      {/* Minimalist chai glass */}
      <path
        d="M17.5 34.5H42.5L38.7 52.8C38.4 54.1 37.3 55 36 55H24C22.7 55 21.6 54.1 21.3 52.8L17.5 34.5Z"
        stroke="#FFFFFF"
        strokeWidth="2.5"
        strokeLinecap="round"
        strokeLinejoin="round"
      />
      <path
        d="M19.3 41.5H40.7"
        stroke="#FFCC00"
        strokeOpacity="0.78"
        strokeWidth="2"
        strokeLinecap="round"
      />
      <path
        d="M26 45.5L26.9 51.5M34 45.5L33.1 51.5"
        stroke="#FFFFFF"
        strokeOpacity="0.32"
        strokeWidth="1.75"
        strokeLinecap="round"
      />
    </svg>
  );
}

export function ChitChaiLogo({ showTagline = false, size = 'md' }) {
  const markSize = size === 'sm' ? 'h-8 w-8' : 'h-9 w-9';
  const wordmarkSize = size === 'sm' ? 'text-base' : 'text-lg';

  return (
    <div className="inline-flex items-center gap-2.5 select-none">
      <ChitChaiMark className={markSize} showFrame />
      <div className="flex items-center gap-2">
        <span className={`font-display font-bold tracking-tight text-white ${wordmarkSize}`}>
          Chit Chai
        </span>
        {showTagline && (
          <span className="rounded-full border border-[#FFCC00]/30 bg-[#FFCC00]/10 px-2 py-0.5 font-mono text-[10px] font-medium tracking-[0.2em] text-[#FFCC00]">
            TALK
          </span>
        )}
      </div>
    </div>
  );
}
