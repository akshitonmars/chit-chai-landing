import React, { useState } from 'react';
import { motion } from 'framer-motion';
import { GitBranch, MapPin, ShieldCheck, Users } from 'lucide-react';
import { HERO_MEMBERS, HERO_STALL_BRANCHES } from '../data/landingData';

/**
 * Interactive mobile-first dark product mockup showcasing:
 * - A Social Stall (Car Guys)
 * - Multiple Sub-Stalls (Extreme, Chandigarh, Marketplace)
 * - Member list drawer / bar with Keeper & anonymous identity tags
 * - A modern dark chat thread
 */
export function ProductMockup() {
  const [selectedBranchId, setSelectedBranchId] = useState('chandigarh');
  const [showMembers, setShowMembers] = useState(false);

  const activeBranch =
    HERO_STALL_BRANCHES.find((branch) => branch.id === selectedBranchId) ||
    HERO_STALL_BRANCHES[0];

  return (
    <div className="relative mx-auto w-full max-w-[660px]">
      {/* Subtle hardware-like outer chassis */}
      <div className="overflow-hidden rounded-[28px] border border-white/12 bg-[#141414] shadow-[0_32px_90px_-20px_rgba(0,0,0,0.85)]">
        {/* Top native app status & Stall header bar */}
        <div className="flex items-center justify-between border-b border-white/10 bg-[#1A1A1A]/90 px-4 py-3 sm:px-5">
          <div className="flex min-w-0 items-center gap-3">
            <div className="flex h-9 w-9 shrink-0 items-center justify-center rounded-xl border border-[#FFCC00]/30 bg-[#FFCC00]/10 font-display text-sm font-bold text-[#FFCC00]">
              CG
            </div>
            <div className="min-w-0">
              <div className="flex items-center gap-2">
                <span className="truncate font-display text-sm font-semibold text-white">
                  Car Guys
                </span>
                <span className="inline-flex shrink-0 items-center gap-1 rounded-full border border-[#FFCC00]/30 bg-[#FFCC00]/10 px-2 py-0.5 text-[10px] font-medium text-[#FFCC00]">
                  Social Stall
                </span>
              </div>
              <div className="mt-0.5 flex items-center gap-2.5 text-[11px] text-[#A0A0A0]">
                <span className="inline-flex items-center gap-1">
                  <MapPin className="h-3 w-3 text-[#FFCC00]" />
                  Metro Area
                </span>
                <span>·</span>
                <span>418 members</span>
              </div>
            </div>
          </div>

          <button
            type="button"
            onClick={() => setShowMembers((prev) => !prev)}
            className={`inline-flex shrink-0 items-center gap-1.5 rounded-full border px-3 py-1.5 text-xs font-medium transition-colors ${
              showMembers
                ? 'border-[#FFCC00]/50 bg-[#FFCC00]/15 text-[#FFCC00]'
                : 'border-white/10 bg-[#0D0D0D]/70 text-[#A0A0A0] hover:border-white/20 hover:text-white'
            }`}
            aria-expanded={showMembers}
          >
            <Users className="h-3.5 w-3.5" />
            <span>Members</span>
          </button>
        </div>

        {/* Sub-Stalls branch strip (mobile horizontal, desktop split) */}
        <div className="grid grid-cols-1 md:grid-cols-[205px_1fr]">
          {/* Sub-Stall rail + compact member roster on desktop */}
          <aside className="border-b border-white/10 bg-[#111111] p-3 md:border-b-0 md:border-r">
            <div className="mb-2 flex items-center justify-between px-1">
              <span className="flex items-center gap-1.5 font-mono text-[10px] uppercase tracking-[0.14em] text-[#A0A0A0]">
                <GitBranch className="h-3 w-3 text-[#FFCC00]" />
                Sub-Stalls
              </span>
              <span className="font-mono text-[10px] text-[#A0A0A0]">
                {HERO_STALL_BRANCHES.length}
              </span>
            </div>

            <div className="flex gap-1.5 overflow-x-auto pb-1 chai-scroll md:flex-col md:overflow-visible md:pb-0">
              {HERO_STALL_BRANCHES.map((branch) => {
                const isActive = branch.id === activeBranch.id;
                return (
                  <button
                    key={branch.id}
                    type="button"
                    onClick={() => setSelectedBranchId(branch.id)}
                    className={`flex shrink-0 items-center justify-between gap-2 rounded-xl px-2.5 py-2 text-left transition-all md:w-full ${
                      isActive
                        ? 'border border-[#FFCC00]/35 bg-[#FFCC00]/10 text-white'
                        : 'border border-transparent text-[#A0A0A0] hover:bg-[#1A1A1A] hover:text-white'
                    }`}
                  >
                    <span className="flex min-w-0 items-center gap-2">
                      <span
                        className={`h-1.5 w-1.5 shrink-0 rounded-full ${
                          isActive ? 'bg-[#FFCC00]' : 'bg-white/25'
                        }`}
                      />
                      <span className="truncate text-xs font-medium">
                        {branch.isRoot ? 'General (Root)' : branch.name.replace('Car Guys ', '')}
                      </span>
                    </span>
                    <span className="font-mono text-[10px] text-[#A0A0A0]">
                      {branch.activeNow}
                    </span>
                  </button>
                );
              })}
            </div>

            {/* Member roster preview on desktop (or when toggled on mobile) */}
            <div className={`${showMembers ? 'mt-3 block' : 'mt-4 hidden md:block'} border-t border-white/10 pt-3`}>
              <div className="mb-2 flex items-center justify-between px-1">
                <span className="font-mono text-[10px] uppercase tracking-[0.14em] text-[#A0A0A0]">
                  In This Stall
                </span>
                <span className="text-[10px] text-[#FFCC00]">Keepers · 3</span>
              </div>
              <ul className="space-y-1.5">
                {HERO_MEMBERS.slice(0, showMembers ? 6 : 4).map((member) => (
                  <li
                    key={member.handle}
                    className="flex items-center justify-between rounded-lg px-1.5 py-1 text-xs"
                  >
                    <div className="flex min-w-0 items-center gap-2">
                      <span
                        className={`h-1.5 w-1.5 shrink-0 rounded-full ${
                          member.status === 'online' ? 'bg-emerald-400' : 'bg-[#A0A0A0]/40'
                        }`}
                      />
                      <span className="truncate text-white/90">{member.name}</span>
                    </div>
                    <span
                      className={`shrink-0 rounded px-1.5 py-0.5 font-mono text-[9px] ${
                        member.role === 'Keeper'
                          ? 'bg-[#FFCC00]/15 text-[#FFCC00]'
                          : member.anonymous
                            ? 'bg-white/5 text-[#A0A0A0]'
                            : 'text-[#A0A0A0]'
                      }`}
                    >
                      {member.role}
                    </span>
                  </li>
                ))}
              </ul>
            </div>
          </aside>

          {/* Active Sub-Stall Chat Surface */}
          <div className="flex min-h-[340px] flex-col justify-between bg-[#0D0D0D]">
            {/* Branch sub-header */}
            <div className="flex items-center justify-between border-b border-white/8 px-4 py-2.5">
              <div className="min-w-0">
                <div className="flex items-center gap-2">
                  <span className="truncate text-xs font-semibold text-white">
                    {activeBranch.name}
                  </span>
                  <span className="rounded bg-[#1A1A1A] px-1.5 py-0.5 font-mono text-[10px] text-[#FFCC00]">
                    {activeBranch.branchPath}
                  </span>
                </div>
                <p className="mt-0.5 truncate text-[11px] text-[#A0A0A0]">
                  {activeBranch.topic}
                </p>
              </div>
              <span className="hidden shrink-0 items-center gap-1 text-[11px] text-[#A0A0A0] sm:inline-flex">
                <ShieldCheck className="h-3.5 w-3.5 text-[#FFCC00]" />
                Keeper moderated
              </span>
            </div>

            {/* Message Stream */}
            <motion.div
              key={activeBranch.id}
              initial={{ opacity: 0, y: 6 }}
              animate={{ opacity: 1, y: 0 }}
              transition={{ duration: 0.2 }}
              className="flex-1 space-y-3 p-4"
            >
              {activeBranch.messages.map((msg) => (
                <div
                  key={msg.id}
                  className="rounded-2xl border border-white/8 bg-[#161616] p-3"
                >
                  <div className="flex items-center justify-between gap-2">
                    <div className="flex items-center gap-2">
                      <span className="text-xs font-semibold text-white">
                        {msg.author}
                      </span>
                      <span className="font-mono text-[10px] text-[#A0A0A0]">
                        {msg.handle}
                      </span>
                      {msg.role === 'Keeper' && (
                        <span className="rounded bg-[#FFCC00]/15 px-1.5 py-0.5 font-mono text-[9px] font-medium text-[#FFCC00]">
                          KEEPER
                        </span>
                      )}
                      {msg.anonymous && (
                        <span className="rounded border border-white/10 bg-white/5 px-1.5 py-0.5 font-mono text-[9px] text-[#A0A0A0]">
                          ANON
                        </span>
                      )}
                    </div>
                    <span className="font-mono text-[10px] text-[#A0A0A0]">
                      {msg.time}
                    </span>
                  </div>
                  <p className="mt-1.5 text-xs leading-relaxed text-white/85">
                    {msg.text}
                  </p>
                </div>
              ))}
            </motion.div>

            {/* Mobile app composer bar */}
            <div className="border-t border-white/8 bg-[#121212] px-4 py-3">
              <div className="flex items-center justify-between rounded-xl border border-white/10 bg-[#1A1A1A] px-3 py-2">
                <span className="truncate text-xs text-[#A0A0A0]">
                  Message {activeBranch.name} as public or anonymous...
                </span>
                <span className="ml-2 shrink-0 rounded-lg bg-[#FFCC00] px-2.5 py-1 text-[11px] font-semibold text-[#0D0D0D]">
                  Send
                </span>
              </div>
            </div>
          </div>
        </div>
      </div>
    </div>
  );
}
