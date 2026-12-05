import React, { useState } from 'react';
import { motion } from 'framer-motion';
import { Compass, GitBranch, MapPin, Users } from 'lucide-react';
import { DISCOVER_STALLS } from '../data/landingData';

export function DiscoverSection() {
  const [activeId, setActiveId] = useState(DISCOVER_STALLS[0].id);

  return (
    <section id="community" className="border-b border-[#0D0D0D]/10 py-20 sm:py-24 lg:py-28">
      <div className="mx-auto max-w-6xl px-4 sm:px-6 lg:px-8">
        <motion.div
          initial={{ opacity: 0, y: 16 }}
          whileInView={{ opacity: 1, y: 0 }}
          viewport={{ once: true, margin: '-80px' }}
          transition={{ duration: 0.4, ease: 'easeOut' }}
          className="max-w-2xl"
        >
          <p className="font-mono text-xs font-semibold uppercase tracking-[0.18em] text-[#8A6500]">
            Discover
          </p>
          <h2 className="mt-3 font-display text-3xl font-bold tracking-tight text-[#0D0D0D] sm:text-4xl lg:text-[42px]">
            Find conversations around you.
          </h2>
          <p className="mt-4 text-base leading-relaxed text-[#5A5A60] sm:text-lg">
            Browse location-aware Social Stalls across your broader city or neighborhood zone.
            Community discovery highlights shared spaces nearby—never individual user locations or
            exact coordinates.
          </p>
        </motion.div>

        <div className="mt-12 grid grid-cols-1 gap-6 lg:grid-cols-12 lg:gap-8">
          {/* Stylized Abstract Vector Map */}
          <motion.div
            initial={{ opacity: 0, y: 18 }}
            whileInView={{ opacity: 1, y: 0 }}
            viewport={{ once: true, margin: '-80px' }}
            transition={{ duration: 0.45 }}
            className="relative min-h-[360px] overflow-hidden rounded-3xl border border-[#0D0D0D]/12 bg-[#F6F6F4] p-5 sm:min-h-[420px] lg:col-span-7"
          >
            {/* Map top bar */}
            <div className="relative z-10 flex items-center justify-between rounded-2xl border border-[#0D0D0D]/10 bg-white/90 px-4 py-2.5 backdrop-blur-md">
              <div className="flex items-center gap-2">
                <Compass className="h-4 w-4 text-[#8A6500]" />
                <span className="text-xs font-semibold text-[#0D0D0D]">
                  Metro Discovery Scope
                </span>
              </div>
              <span className="rounded-full border border-[#0D0D0D]/10 bg-[#F6F6F4] px-2.5 py-0.5 font-mono text-[10px] text-[#5A5A60]">
                City-level only
              </span>
            </div>

            {/* Abstract Stylized Map Canvas */}
            <svg
              viewBox="0 0 600 420"
              fill="none"
              xmlns="http://www.w3.org/2000/svg"
              className="pointer-events-none absolute inset-0 h-full w-full opacity-90"
              aria-hidden="true"
            >
              {/* Subtle geometric grid */}
              <path
                d="M0 90H600M0 180H600M0 270H600M0 360H600M120 0V420M240 0V420M360 0V420M480 0V420"
                stroke="#0D0D0D"
                strokeOpacity="0.06"
                strokeWidth="1"
              />
              {/* Abstract neighborhood zones & avenues */}
              <path
                d="M40 310C150 250 260 280 390 205C470 160 530 115 585 80"
                stroke="#0D0D0D"
                strokeOpacity="0.12"
                strokeWidth="1.5"
              />
              <path
                d="M70 85C165 145 265 160 365 225C435 270 500 325 565 385"
                stroke="#0D0D0D"
                strokeOpacity="0.1"
                strokeWidth="1.5"
              />
              {/* Generalized discovery rings */}
              <circle
                cx="300"
                cy="215"
                r="75"
                stroke="#8A6500"
                strokeOpacity="0.28"
                strokeDasharray="4 6"
              />
              <circle
                cx="300"
                cy="215"
                r="145"
                stroke="#0D0D0D"
                strokeOpacity="0.12"
                strokeDasharray="4 6"
              />
              <circle cx="300" cy="215" r="215" stroke="#0D0D0D" strokeOpacity="0.06" />
            </svg>

            {/* Interactive Community Pins */}
            {DISCOVER_STALLS.map((stall) => {
              const isSelected = stall.id === activeId;
              return (
                <button
                  key={stall.id}
                  type="button"
                  onClick={() => setActiveId(stall.id)}
                  onMouseEnter={() => setActiveId(stall.id)}
                  style={{ left: `${stall.pinPos.x}%`, top: `${stall.pinPos.y}%` }}
                  className="group absolute z-10 -translate-x-1/2 -translate-y-1/2 focus:outline-none"
                  aria-label={`Inspect ${stall.name} in ${stall.area}`}
                >
                  <div
                    className={`flex items-center gap-2 rounded-full border px-3 py-1.5 text-xs font-medium transition-all duration-200 ${
                      isSelected
                        ? 'scale-105 border-[#0D0D0D] bg-[#FFCC00] text-[#0D0D0D] shadow-[0_8px_24px_rgba(255,204,0,0.35)]'
                        : 'border-[#0D0D0D]/15 bg-white text-[#0D0D0D] hover:border-[#FFCC00]'
                    }`}
                  >
                    <MapPin
                      className={`h-3.5 w-3.5 shrink-0 ${
                        isSelected ? 'text-[#0D0D0D]' : 'text-[#8A6500]'
                      }`}
                    />
                    <span className="hidden whitespace-nowrap sm:inline">{stall.name}</span>
                    <span className="whitespace-nowrap sm:hidden">
                      {stall.name.split(' ').slice(0, 2).join(' ')}
                    </span>
                  </div>
                </button>
              );
            })}

            {/* Bottom generalized disclaimer bar */}
            <div className="absolute inset-x-5 bottom-5 z-10 flex items-center justify-between rounded-xl border border-[#0D0D0D]/10 bg-white/90 px-3.5 py-2 text-[11px] text-[#5A5A60] backdrop-blur-md">
              <span>Stylized community view · Generalized area zones</span>
              <span className="font-mono font-semibold text-[#8A6500]">{DISCOVER_STALLS.length} public Stalls</span>
            </div>
          </motion.div>

          {/* Synchronized Discovery Feed Cards */}
          <div className="space-y-3 lg:col-span-5">
            {DISCOVER_STALLS.map((stall) => {
              const isSelected = stall.id === activeId;
              return (
                <button
                  key={stall.id}
                  type="button"
                  onClick={() => setActiveId(stall.id)}
                  onMouseEnter={() => setActiveId(stall.id)}
                  className={`w-full rounded-2xl border p-4 text-left transition-all duration-200 ${
                    isSelected
                      ? 'border-[#FFCC00] bg-[#F6F6F4]'
                      : 'border-[#0D0D0D]/10 bg-white hover:border-[#0D0D0D]/25 hover:bg-[#F6F6F4]/60'
                  }`}
                >
                  <div className="flex items-start justify-between gap-3">
                    <div>
                      <div className="flex items-center gap-2">
                        <span className="font-display text-base font-semibold text-[#0D0D0D]">
                          {stall.name}
                        </span>
                        <span className="rounded-full border border-[#0D0D0D]/10 bg-white px-2 py-0.5 text-[10px] text-[#5A5A60]">
                          {stall.category}
                        </span>
                      </div>
                      <p className="mt-1 text-xs font-semibold text-[#8A6500]">{stall.area}</p>
                    </div>
                    <span className="shrink-0 font-mono text-[11px] text-[#5A5A60]">
                      {stall.activity}
                    </span>
                  </div>

                  <p className="mt-2.5 text-xs leading-relaxed text-[#5A5A60]">
                    {stall.preview}
                  </p>

                  <div className="mt-3 flex items-center gap-4 border-t border-[#0D0D0D]/8 pt-2.5 font-mono text-[11px] text-[#5A5A60]">
                    <span className="inline-flex items-center gap-1">
                      <Users className="h-3 w-3 text-[#8A6500]" />
                      {stall.members} members
                    </span>
                    <span className="inline-flex items-center gap-1">
                      <GitBranch className="h-3 w-3 text-[#8A6500]" />
                      {stall.branches} Sub-Stalls
                    </span>
                    <span className="ml-auto truncate">Keeper {stall.keeper}</span>
                  </div>
                </button>
              );
            })}
          </div>
        </div>
      </div>
    </section>
  );
}
