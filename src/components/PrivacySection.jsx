import React from 'react';
import { motion } from 'framer-motion';
import { Eye, Lock, MapPin, ShieldCheck } from 'lucide-react';
import { PRIVACY_PILLARS } from '../data/landingData';

const PRIVACY_ICONS = {
  identities: Eye,
  'private-conversations': Lock,
  'generalized-location': MapPin,
  keepers: ShieldCheck,
};

export function PrivacySection() {
  return (
    <section id="privacy" className="border-b border-[#0D0D0D]/10 py-20 sm:py-24 lg:py-28">
      <div className="mx-auto max-w-6xl px-4 sm:px-6 lg:px-8">
        <motion.div
          initial={{ opacity: 0, y: 16 }}
          whileInView={{ opacity: 1, y: 0 }}
          viewport={{ once: true, margin: '-80px' }}
          transition={{ duration: 0.4, ease: 'easeOut' }}
          className="max-w-2xl"
        >
          <p className="font-mono text-xs font-semibold uppercase tracking-[0.18em] text-[#8A6500]">
            Privacy &amp; Governance
          </p>
          <h2 className="mt-3 font-display text-3xl font-bold tracking-tight text-[#0D0D0D] sm:text-4xl lg:text-[42px]">
            Your identity. Your choice.
          </h2>
          <p className="mt-4 text-base leading-relaxed text-[#5A5A60] sm:text-lg">
            Public discovery should never require giving up personal control. Chit Chai gives
            members clear boundaries between private threads, public presence, and community
            stewardship.
          </p>
        </motion.div>

        <div className="mt-12 grid grid-cols-1 gap-5 sm:grid-cols-2">
          {PRIVACY_PILLARS.map((pillar, idx) => {
            const Icon = PRIVACY_ICONS[pillar.id] || ShieldCheck;
            return (
              <motion.div
                key={pillar.id}
                initial={{ opacity: 0, y: 16 }}
                whileInView={{ opacity: 1, y: 0 }}
                viewport={{ once: true, margin: '-60px' }}
                transition={{ duration: 0.35, delay: idx * 0.05 }}
                className="flex flex-col justify-between rounded-3xl border border-[#0D0D0D]/10 bg-[#F6F6F4] p-6 transition-colors hover:border-[#0D0D0D]/20 sm:p-7"
              >
                <div>
                  <div className="flex items-center justify-between gap-4">
                    <div className="flex h-10 w-10 items-center justify-center rounded-xl border border-[#0D0D0D]/10 bg-white text-[#8A6500]">
                      <Icon className="h-5 w-5" />
                    </div>
                    <span className="rounded-full border border-[#0D0D0D]/10 bg-white px-3 py-1 font-mono text-[11px] text-[#5A5A60]">
                      {pillar.detail}
                    </span>
                  </div>

                  <h3 className="mt-5 font-display text-xl font-semibold text-[#0D0D0D]">
                    {pillar.title}
                  </h3>
                  <p className="mt-2.5 text-sm leading-relaxed text-[#5A5A60] sm:text-base">
                    {pillar.description}
                  </p>
                </div>
              </motion.div>
            );
          })}
        </div>
      </div>
    </section>
  );
}
