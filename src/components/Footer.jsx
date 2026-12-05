import React from 'react';
import { ChitChaiLogo } from './ChitChaiLogo';

export function Footer() {
  const year = new Date().getFullYear();

  return (
    <footer className="bg-white py-12 sm:py-16">
      <div className="mx-auto max-w-6xl px-4 sm:px-6 lg:px-8">
        <div className="flex flex-col items-start justify-between gap-8 border-b border-[#0D0D0D]/10 pb-10 sm:flex-row sm:items-center">
          <div>
            <a
              href="#top"
              className="inline-block rounded-lg focus:outline-none focus-visible:ring-2 focus-visible:ring-[#FFCC00]"
            >
              <ChitChaiLogo showTagline />
            </a>
            <p className="mt-3 max-w-xs text-sm text-[#5A5A60]">
              The GitHub of Social Groups — built for focused conversations, branched communities,
              and local discovery.
            </p>
          </div>

          <nav aria-label="Footer" className="flex flex-wrap items-center gap-6 sm:gap-8">
            <a
              href="#onboarding"
              className="text-sm font-medium text-[#5A5A60] transition-colors hover:text-[#0D0D0D]"
            >
              Onboarding
            </a>
            <a
              href="#concept"
              className="text-sm font-medium text-[#5A5A60] transition-colors hover:text-[#0D0D0D]"
            >
              About
            </a>
            <a
              href="#privacy"
              className="text-sm font-medium text-[#5A5A60] transition-colors hover:text-[#0D0D0D]"
            >
              Privacy
            </a>
            <a
              href="#early-access"
              className="text-sm font-medium text-[#5A5A60] transition-colors hover:text-[#0D0D0D]"
            >
              Contact
            </a>
          </nav>
        </div>

        <div className="mt-8 flex flex-col items-start justify-between gap-3 text-xs text-[#5A5A60] sm:flex-row sm:items-center">
          <p>&copy; {year} Chit Chai. All rights reserved.</p>
          <p className="font-mono text-[11px] uppercase tracking-[0.18em] text-[#5A5A60]">
            TALK · Independent Messaging &amp; Community Platform
          </p>
        </div>
      </div>
    </footer>
  );
}
