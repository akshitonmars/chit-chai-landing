import React from 'react';
import { ChitChaiLogo } from './ChitChaiLogo';

export function Footer() {
  const year = new Date().getFullYear();

  return (
    <footer className="bg-[#0D0D0D] py-12 sm:py-16">
      <div className="mx-auto max-w-6xl px-4 sm:px-6 lg:px-8">
        <div className="flex flex-col items-start justify-between gap-8 border-b border-white/10 pb-10 sm:flex-row sm:items-center">
          <div>
            <a
              href="#top"
              className="inline-block rounded-lg focus:outline-none focus-visible:ring-2 focus-visible:ring-[#FFCC00]"
            >
              <ChitChaiLogo showTagline />
            </a>
            <p className="mt-3 max-w-xs text-sm text-[#A0A0A0]">
              The GitHub of Social Groups — built for focused conversations, branched communities,
              and local discovery.
            </p>
          </div>

          <nav aria-label="Footer" className="flex flex-wrap items-center gap-6 sm:gap-8">
            <a
              href="#concept"
              className="text-sm font-medium text-[#A0A0A0] transition-colors hover:text-white"
            >
              About
            </a>
            <a
              href="#privacy"
              className="text-sm font-medium text-[#A0A0A0] transition-colors hover:text-white"
            >
              Privacy
            </a>
            <a
              href="#early-access"
              className="text-sm font-medium text-[#A0A0A0] transition-colors hover:text-white"
            >
              Contact
            </a>
          </nav>
        </div>

        <div className="mt-8 flex flex-col items-start justify-between gap-3 text-xs text-[#A0A0A0] sm:flex-row sm:items-center">
          <p>&copy; {year} Chit Chai. All rights reserved.</p>
          <p className="font-mono text-[11px] uppercase tracking-[0.18em] text-[#A0A0A0]">
            TALK · Independent Messaging &amp; Community Platform
          </p>
        </div>
      </div>
    </footer>
  );
}
