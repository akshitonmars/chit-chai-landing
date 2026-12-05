import React from 'react';
import { motion } from 'framer-motion';
import { ArrowRight } from 'lucide-react';
import { ProductMockup } from './ProductMockup';

export function HeroSection() {
  return (
    <section
      id="top"
      className="relative overflow-hidden border-b border-[#0D0D0D]/10 pt-28 pb-20 sm:pt-32 sm:pb-24 lg:pt-36 lg:pb-28"
    >
      <div className="mx-auto max-w-6xl px-4 sm:px-6 lg:px-8">
        <div className="grid grid-cols-1 items-center gap-12 lg:grid-cols-12 lg:gap-10">
          {/* Copy Column */}
          <motion.div
            initial={{ opacity: 0, y: 16 }}
            animate={{ opacity: 1, y: 0 }}
            transition={{ duration: 0.45, ease: 'easeOut' }}
            className="lg:col-span-5"
          >
            <div className="inline-flex items-center gap-2.5 rounded-full border border-[#0D0D0D]/12 bg-[#F6F6F4] px-3.5 py-1.5">
              <span className="h-2 w-2 rounded-full bg-[#FFCC00]" />
              <span className="font-mono text-[11px] font-semibold uppercase tracking-[0.18em] text-[#8A6500]">
                TALK
              </span>
              <span className="text-xs text-[#5A5A60]">The GitHub of Social Groups</span>
            </div>

            <h1 className="mt-6 font-display text-4xl font-bold leading-[1.06] tracking-tight text-[#0D0D0D] sm:text-5xl lg:text-[54px]">
              Good conversations deserve better spaces.
            </h1>

            <p className="mt-6 max-w-xl text-base leading-relaxed text-[#5A5A60] sm:text-lg">
              From private conversations to growing communities, Chit Chai gives every group a space
              to connect, branch out and belong.
            </p>

            <div className="mt-9 flex flex-col gap-3 sm:flex-row sm:items-center">
              <a
                href="#onboarding"
                className="inline-flex items-center justify-center gap-2 rounded-full bg-[#FFCC00] px-6 py-3.5 text-sm font-semibold text-[#0D0D0D] transition-all duration-200 hover:bg-[#ffd633] active:scale-[0.98] focus:outline-none focus-visible:ring-2 focus-visible:ring-[#FFCC00] focus-visible:ring-offset-2 focus-visible:ring-offset-white"
              >
                <span>Start Onboarding</span>
                <ArrowRight className="h-4 w-4" />
              </a>

              <a
                href="#concept"
                className="inline-flex items-center justify-center rounded-full border border-[#0D0D0D]/15 bg-[#F6F6F4] px-6 py-3.5 text-sm font-semibold text-[#0D0D0D] transition-all duration-200 hover:border-[#0D0D0D]/30 hover:bg-[#ECECE8] active:scale-[0.98] focus:outline-none focus-visible:ring-2 focus-visible:ring-[#FFCC00]"
              >
                Discover the Concept
              </a>
            </div>
          </motion.div>

          {/* Product Mockup Column */}
          <motion.div
            initial={{ opacity: 0, y: 20 }}
            animate={{ opacity: 1, y: 0 }}
            transition={{ duration: 0.5, delay: 0.1, ease: 'easeOut' }}
            className="lg:col-span-7"
          >
            <ProductMockup />
          </motion.div>
        </div>
      </div>
    </section>
  );
}
