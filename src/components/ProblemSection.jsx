import React from 'react';
import { motion } from 'framer-motion';
import { GitBranch, MessageSquareOff } from 'lucide-react';
import { OVERCROWDED_CHAT_NOISE, STALL_TREE } from '../data/landingData';

export function ProblemSection() {
  return (
    <section id="features" className="border-b border-white/10 py-20 sm:py-24 lg:py-28">
      <div className="mx-auto max-w-6xl px-4 sm:px-6 lg:px-8">
        <motion.div
          initial={{ opacity: 0, y: 16 }}
          whileInView={{ opacity: 1, y: 0 }}
          viewport={{ once: true, margin: '-80px' }}
          transition={{ duration: 0.4, ease: 'easeOut' }}
          className="max-w-2xl"
        >
          <p className="font-mono text-xs uppercase tracking-[0.18em] text-[#FFCC00]">
            The Problem
          </p>
          <h2 className="mt-3 font-display text-3xl font-bold tracking-tight text-white sm:text-4xl lg:text-[42px]">
            Groups grow. Conversations get lost.
          </h2>
          <p className="mt-4 text-base leading-relaxed text-[#A0A0A0] sm:text-lg">
            Traditional group chats force hundreds of people into one linear scroll. Meetups get
            buried under classifieds, side discussions collide, and members mute the entire group
            just to stay sane.
          </p>
        </motion.div>

        <div className="mt-12 grid grid-cols-1 gap-6 lg:grid-cols-2 lg:gap-8">
          {/* Left: Overcrowded Group Chat */}
          <motion.div
            initial={{ opacity: 0, y: 18 }}
            whileInView={{ opacity: 1, y: 0 }}
            viewport={{ once: true, margin: '-80px' }}
            transition={{ duration: 0.4, ease: 'easeOut' }}
            className="flex flex-col justify-between rounded-3xl border border-white/10 bg-[#141414] p-6 sm:p-7"
          >
            <div>
              <div className="flex items-center justify-between border-b border-white/10 pb-4">
                <div className="flex items-center gap-2.5">
                  <MessageSquareOff className="h-4 w-4 text-[#A0A0A0]" />
                  <h3 className="font-display text-lg font-semibold text-white">
                    Overcrowded Group Chat
                  </h3>
                </div>
                <span className="rounded-full border border-white/10 bg-[#1A1A1A] px-2.5 py-1 font-mono text-[11px] text-[#A0A0A0]">
                  1,240 unread
                </span>
              </div>

              <div className="mt-5 space-y-2.5">
                {OVERCROWDED_CHAT_NOISE.map((item, idx) => (
                  <div
                    key={idx}
                    className="rounded-2xl border border-white/6 bg-[#1A1A1A]/70 px-4 py-3"
                  >
                    <div className="flex items-center justify-between gap-2">
                      <span className="font-mono text-[11px] text-[#A0A0A0]">
                        {item.sender}
                      </span>
                      <span className="rounded bg-white/5 px-1.5 py-0.5 font-mono text-[9px] tracking-wider text-[#A0A0A0]">
                        {item.tag}
                      </span>
                    </div>
                    <p className="mt-1 text-sm text-white/75">{item.text}</p>
                  </div>
                ))}
              </div>
            </div>

            <p className="mt-6 border-t border-white/8 pt-4 text-xs text-[#A0A0A0]">
              One flat timeline. No sub-communities, no quiet spaces, and zero separation between
              local meetups and off-topic noise.
            </p>
          </motion.div>

          {/* Right: Chit Chai Structured Stall Architecture */}
          <motion.div
            initial={{ opacity: 0, y: 18 }}
            whileInView={{ opacity: 1, y: 0 }}
            viewport={{ once: true, margin: '-80px' }}
            transition={{ duration: 0.4, delay: 0.08, ease: 'easeOut' }}
            className="flex flex-col justify-between rounded-3xl border border-[#FFCC00]/30 bg-[#1A1A1A] p-6 sm:p-7"
          >
            <div>
              <div className="flex items-center justify-between border-b border-white/10 pb-4">
                <div className="flex items-center gap-2.5">
                  <GitBranch className="h-4 w-4 text-[#FFCC00]" />
                  <h3 className="font-display text-lg font-semibold text-white">
                    Chit Chai Stall Architecture
                  </h3>
                </div>
                <span className="rounded-full border border-[#FFCC00]/30 bg-[#FFCC00]/10 px-2.5 py-1 font-mono text-[11px] text-[#FFCC00]">
                  3 clean branches
                </span>
              </div>

              <div className="mt-5 rounded-2xl border border-white/10 bg-[#0D0D0D] p-5">
                <div className="flex items-center justify-between">
                  <div>
                    <span className="font-mono text-[10px] uppercase tracking-[0.14em] text-[#FFCC00]">
                      Root Social Stall
                    </span>
                    <div className="mt-0.5 font-display text-lg font-semibold text-white">
                      {STALL_TREE.name}
                    </div>
                  </div>
                  <span className="rounded-full border border-white/10 bg-[#1A1A1A] px-2.5 py-1 font-mono text-[11px] text-[#A0A0A0]">
                    {STALL_TREE.members} members
                  </span>
                </div>

                <div className="mt-4 space-y-2.5 border-l border-[#FFCC00]/35 pl-4">
                  {STALL_TREE.children.map((branch) => (
                    <div
                      key={branch.id}
                      className="rounded-xl border border-white/10 bg-[#161616] px-4 py-3 transition-colors hover:border-[#FFCC00]/35"
                    >
                      <div className="flex items-center justify-between gap-2">
                        <span className="text-sm font-semibold text-white">
                          {branch.name}
                        </span>
                        <span className="font-mono text-[11px] text-[#FFCC00]">
                          {branch.members} active
                        </span>
                      </div>
                      <p className="mt-1 text-xs text-[#A0A0A0]">{branch.scope}</p>
                    </div>
                  ))}
                </div>
              </div>
            </div>

            <p className="mt-6 border-t border-white/10 pt-4 text-xs text-[#A0A0A0]">
              Conversations stay rooted in one community while branching cleanly by interest,
              location, or intent—keeping smaller threads intact as groups grow.
            </p>
          </motion.div>
        </div>
      </div>
    </section>
  );
}
