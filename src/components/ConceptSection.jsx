import React, { useState } from 'react';
import { motion } from 'framer-motion';
import { Check, Compass, GitBranch, Lock, MessageCircle, ShieldCheck, Users } from 'lucide-react';
import { CONCEPT_PRIMITIVES, STALL_TREE } from '../data/landingData';

const PRIMITIVE_ICONS = {
  'one-on-one': MessageCircle,
  'private-stall': Lock,
  'social-stall': Compass,
  'sub-stall': GitBranch,
};

export function ConceptSection() {
  const [selectedNodeId, setSelectedNodeId] = useState('car-guys');

  const allNodes = [STALL_TREE, ...STALL_TREE.children];
  const activeNode = allNodes.find((node) => node.id === selectedNodeId) || STALL_TREE;

  return (
    <section id="concept" className="border-b border-[#0D0D0D]/10 py-20 sm:py-24 lg:py-28">
      <div className="mx-auto max-w-6xl px-4 sm:px-6 lg:px-8">
        <motion.div
          initial={{ opacity: 0, y: 16 }}
          whileInView={{ opacity: 1, y: 0 }}
          viewport={{ once: true, margin: '-80px' }}
          transition={{ duration: 0.4, ease: 'easeOut' }}
          className="max-w-2xl"
        >
          <p className="font-mono text-xs font-semibold uppercase tracking-[0.18em] text-[#8A6500]">
            The Core Concept
          </p>
          <h2 className="mt-3 font-display text-3xl font-bold tracking-tight text-[#0D0D0D] sm:text-4xl lg:text-[42px]">
            One community. Multiple spaces.
          </h2>
          <p className="mt-4 text-base leading-relaxed text-[#5A5A60] sm:text-lg">
            Just like code repositories branch without breaking the main project, Chit Chai lets
            public Stalls spawn focused Sub-Stalls while keeping private conversations distinct.
          </p>
        </motion.div>

        {/* Four core primitives */}
        <div className="mt-12 grid grid-cols-1 gap-4 sm:grid-cols-2 lg:grid-cols-4">
          {CONCEPT_PRIMITIVES.map((item, idx) => {
            const Icon = PRIMITIVE_ICONS[item.id] || MessageCircle;
            return (
              <motion.div
                key={item.id}
                initial={{ opacity: 0, y: 14 }}
                whileInView={{ opacity: 1, y: 0 }}
                viewport={{ once: true, margin: '-60px' }}
                transition={{ duration: 0.35, delay: idx * 0.05 }}
                className="flex flex-col justify-between rounded-2xl border border-[#0D0D0D]/10 bg-[#F6F6F4] p-5 transition-colors hover:border-[#0D0D0D]/20"
              >
                <div>
                  <div className="flex items-center justify-between">
                    <div className="flex h-9 w-9 items-center justify-center rounded-xl border border-[#0D0D0D]/10 bg-white text-[#8A6500]">
                      <Icon className="h-4 w-4" />
                    </div>
                    <span className="rounded-full border border-[#0D0D0D]/10 bg-white px-2.5 py-0.5 font-mono text-[10px] text-[#5A5A60]">
                      {item.badge}
                    </span>
                  </div>
                  <h3 className="mt-4 font-display text-base font-semibold text-[#0D0D0D]">
                    {item.label}
                  </h3>
                  <p className="mt-1 text-xs font-semibold text-[#8A6500]">{item.title}</p>
                  <p className="mt-2.5 text-sm leading-relaxed text-[#5A5A60]">
                    {item.description}
                  </p>
                </div>
              </motion.div>
            );
          })}
        </div>

        {/* Interactive Hierarchy Visualization */}
        <motion.div
          initial={{ opacity: 0, y: 18 }}
          whileInView={{ opacity: 1, y: 0 }}
          viewport={{ once: true, margin: '-80px' }}
          transition={{ duration: 0.45, ease: 'easeOut' }}
          className="mt-10 overflow-hidden rounded-3xl border border-[#0D0D0D]/12 bg-[#F6F6F4]"
        >
          <div className="flex flex-wrap items-center justify-between gap-3 border-b border-[#0D0D0D]/10 bg-white px-5 py-3.5 sm:px-7">
            <div className="flex items-center gap-2">
              <GitBranch className="h-4 w-4 text-[#8A6500]" />
              <span className="font-mono text-xs font-semibold text-[#0D0D0D]">
                Interactive Stall Hierarchy
              </span>
            </div>
            <span className="text-xs text-[#5A5A60]">
              Select any Stall or Sub-Stall branch to inspect its structure
            </span>
          </div>

          <div className="grid grid-cols-1 lg:grid-cols-12">
            {/* Tree Selector */}
            <div className="border-b border-[#0D0D0D]/10 p-5 sm:p-7 lg:col-span-6 lg:border-b-0 lg:border-r">
              {/* Root Node */}
              <button
                type="button"
                onClick={() => setSelectedNodeId(STALL_TREE.id)}
                className={`flex w-full items-center justify-between rounded-2xl border px-4 py-3.5 text-left transition-all ${
                  selectedNodeId === STALL_TREE.id
                    ? 'border-[#FFCC00] bg-[#FFCC00]/20 shadow-[0_0_0_1px_rgba(255,204,0,0.35)]'
                    : 'border-[#0D0D0D]/10 bg-white hover:border-[#0D0D0D]/25'
                }`}
              >
                <div>
                  <span className="font-mono text-[10px] font-semibold uppercase tracking-[0.14em] text-[#8A6500]">
                    {STALL_TREE.type}
                  </span>
                  <div className="mt-0.5 font-display text-lg font-bold text-[#0D0D0D]">
                    {STALL_TREE.name}
                  </div>
                </div>
                <span className="rounded-full border border-[#0D0D0D]/10 bg-white px-3 py-1 font-mono text-xs text-[#5A5A60]">
                  root
                </span>
              </button>

              {/* Tree Branches */}
              <div className="mt-3 ml-4 space-y-2.5 border-l border-[#0D0D0D]/15 pl-4 sm:ml-6 sm:pl-6">
                {STALL_TREE.children.map((child, index) => {
                  const isSelected = selectedNodeId === child.id;
                  const isLast = index === STALL_TREE.children.length - 1;
                  return (
                    <div key={child.id} className="relative flex items-center">
                      <span
                        aria-hidden="true"
                        className="mr-2 font-mono text-sm text-[#5A5A60]/70 select-none"
                      >
                        {isLast ? '└──' : '├──'}
                      </span>
                      <button
                        type="button"
                        onClick={() => setSelectedNodeId(child.id)}
                        className={`flex w-full items-center justify-between rounded-xl border px-4 py-3 text-left transition-all ${
                          isSelected
                            ? 'border-[#FFCC00] bg-[#FFCC00]/20 text-[#0D0D0D]'
                            : 'border-[#0D0D0D]/10 bg-white text-[#5A5A60] hover:border-[#0D0D0D]/25 hover:text-[#0D0D0D]'
                        }`}
                      >
                        <div>
                          <div className="font-display text-sm font-semibold text-[#0D0D0D]">
                            {child.name}
                          </div>
                          <div className="mt-0.5 text-[11px] text-[#5A5A60]">
                            {child.scope}
                          </div>
                        </div>
                        <span
                          className={`font-mono text-[11px] font-semibold ${
                            isSelected ? 'text-[#8A6500]' : 'text-[#5A5A60]'
                          }`}
                        >
                          Sub-Stall
                        </span>
                      </button>
                    </div>
                  );
                })}
              </div>

              {/* Clean monospace representation */}
              <div className="mt-6 rounded-xl border border-[#0D0D0D]/10 bg-white px-4 py-3 font-mono text-xs leading-relaxed text-[#5A5A60]">
                <div className="font-semibold text-[#0D0D0D]">{STALL_TREE.name}</div>
                {STALL_TREE.children.map((child, idx) => (
                  <div key={child.id}>
                    <span className="text-[#0D0D0D]/30">
                      {idx === STALL_TREE.children.length - 1 ? '└── ' : '├── '}
                    </span>
                    <span className={selectedNodeId === child.id ? 'font-semibold text-[#8A6500]' : 'text-[#5A5A60]'}>
                      {child.name}
                    </span>
                  </div>
                ))}
              </div>
            </div>

            {/* Active Branch Detail Panel */}
            <div className="flex flex-col justify-between bg-white p-5 sm:p-7 lg:col-span-6">
              <motion.div
                key={activeNode.id}
                initial={{ opacity: 0, y: 6 }}
                animate={{ opacity: 1, y: 0 }}
                transition={{ duration: 0.2 }}
              >
                <div className="flex flex-wrap items-center justify-between gap-2">
                  <span className="inline-flex items-center rounded-full border border-[#FFCC00]/60 bg-[#FFCC00]/20 px-3 py-1 font-mono text-[11px] font-semibold text-[#8A6500]">
                    {activeNode.type}
                  </span>
                  <span className="font-mono text-xs text-[#5A5A60]">{activeNode.scope}</span>
                </div>

                <h3 className="mt-4 font-display text-2xl font-bold text-[#0D0D0D]">
                  {activeNode.name}
                </h3>
                <p className="mt-3 text-sm leading-relaxed text-[#5A5A60] sm:text-base">
                  {activeNode.summary}
                </p>

                <div className="mt-6 grid grid-cols-2 gap-3">
                  <div className="rounded-2xl border border-[#0D0D0D]/10 bg-[#F6F6F4] p-4">
                    <div className="flex items-center gap-2 text-xs text-[#5A5A60]">
                      <Users className="h-3.5 w-3.5 text-[#8A6500]" />
                      <span>Active Members</span>
                    </div>
                    <div className="mt-1.5 font-display text-2xl font-bold text-[#0D0D0D]">
                      {activeNode.members}
                    </div>
                  </div>
                  <div className="rounded-2xl border border-[#0D0D0D]/10 bg-[#F6F6F4] p-4">
                    <div className="flex items-center gap-2 text-xs text-[#5A5A60]">
                      <ShieldCheck className="h-3.5 w-3.5 text-[#8A6500]" />
                      <span>Keepers</span>
                    </div>
                    <div className="mt-1.5 font-display text-2xl font-bold text-[#0D0D0D]">
                      {activeNode.keepers}
                    </div>
                  </div>
                </div>

                <ul className="mt-6 space-y-2.5">
                  {activeNode.highlights.map((point) => (
                    <li key={point} className="flex items-start gap-2.5 text-sm text-[#0D0D0D]/85">
                      <Check className="mt-0.5 h-4 w-4 shrink-0 text-[#8A6500]" />
                      <span>{point}</span>
                    </li>
                  ))}
                </ul>
              </motion.div>

              <div className="mt-8 border-t border-[#0D0D0D]/10 pt-4 text-xs text-[#5A5A60]">
                Branching keeps the root community intact—members join the exact Sub-Stalls that
                match their needs.
              </div>
            </div>
          </div>
        </motion.div>
      </div>
    </section>
  );
}
