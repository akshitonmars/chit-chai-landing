import React from 'react';
import { ArrowLeft } from 'lucide-react';
import { ChitChaiLogo } from './ChitChaiLogo';

export function NotFoundView({ onReturnHome }) {
  return (
    <div className="flex min-h-screen flex-col items-center justify-center bg-white px-4 text-center text-[#0D0D0D]">
      <ChitChaiLogo showTagline />
      <p className="mt-10 font-mono text-xs uppercase tracking-[0.2em] text-[#8A6500]">
        404 · Branch Not Found
      </p>
      <h1 className="mt-3 font-display text-3xl font-bold tracking-tight sm:text-4xl">
        This Stall does not exist.
      </h1>
      <p className="mt-3 max-w-md text-sm leading-relaxed text-[#5A5A60] sm:text-base">
        The link you followed may have moved or has not been created yet. Return to the main Chit
        Chai page to explore the platform.
      </p>
      <button
        type="button"
        onClick={onReturnHome}
        className="mt-8 inline-flex items-center gap-2 rounded-full bg-[#FFCC00] px-6 py-3 text-sm font-semibold text-[#0D0D0D] transition-colors hover:bg-[#ffd633]"
      >
        <ArrowLeft className="h-4 w-4" />
        <span>Back to Chit Chai</span>
      </button>
    </div>
  );
}
