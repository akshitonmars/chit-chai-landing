import React from 'react';

/**
 * Chit Chai scalloped brand emblem served directly from processed brand mark PNG.
 */
export function ChitChaiMark({ className = 'h-9 w-9' }) {
  return (
    <img
      src="/logo.png"
      alt=""
      aria-hidden="true"
      className={`${className} shrink-0 object-contain select-none`}
    />
  );
}

export function ChitChaiLogo({ showTagline = false, size = 'md' }) {
  const markSize = size === 'sm' ? 'h-8 w-8' : 'h-9 w-9';
  const wordmarkSize = size === 'sm' ? 'text-base' : 'text-lg';

  return (
    <div className="inline-flex items-center gap-2.5 select-none">
      <ChitChaiMark className={markSize} />
      <div className="flex items-center gap-2">
        <span className={`font-display font-bold tracking-tight text-[#0D0D0D] ${wordmarkSize}`}>
          Chit Chai
        </span>
        {showTagline && (
          <span className="rounded-full border border-[#FFCC00]/60 bg-[#FFCC00]/20 px-2 py-0.5 font-mono text-[10px] font-semibold tracking-[0.2em] text-[#8A6500]">
            TALK
          </span>
        )}
      </div>
    </div>
  );
}
