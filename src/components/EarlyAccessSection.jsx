import React, { useState } from 'react';
import { AnimatePresence, motion } from 'framer-motion';
import { ArrowRight, CheckCircle2, Info } from 'lucide-react';

const INTEREST_OPTIONS = [
  'Launching a Social Stall',
  'Joining local Sub-Stalls',
  'Private invite-only Stalls',
];

export function EarlyAccessSection() {
  const [panelOpen, setPanelOpen] = useState(false);
  const [selectedInterest, setSelectedInterest] = useState(INTEREST_OPTIONS[0]);
  const [previewDone, setPreviewDone] = useState(false);

  const handleOpen = () => {
    setPanelOpen(true);
    setPreviewDone(false);
  };

  const handlePreviewConfirm = (e) => {
    e.preventDefault();
    setPreviewDone(true);
  };

  return (
    <section id="early-access" className="border-b border-white/10 py-20 sm:py-24 lg:py-28">
      <div className="mx-auto max-w-6xl px-4 sm:px-6 lg:px-8">
        <motion.div
          initial={{ opacity: 0, y: 18 }}
          whileInView={{ opacity: 1, y: 0 }}
          viewport={{ once: true, margin: '-80px' }}
          transition={{ duration: 0.45, ease: 'easeOut' }}
          className="rounded-[32px] border border-white/12 bg-[#1A1A1A] px-6 py-12 text-center sm:px-12 sm:py-16"
        >
          <div className="mx-auto inline-flex items-center gap-2 rounded-full border border-[#FFCC00]/30 bg-[#FFCC00]/10 px-3.5 py-1 font-mono text-[11px] uppercase tracking-[0.18em] text-[#FFCC00]">
            Upcoming Mobile Platform
          </div>

          <h2 className="mx-auto mt-5 max-w-2xl font-display text-3xl font-bold tracking-tight text-white sm:text-4xl lg:text-5xl">
            Your next community starts here.
          </h2>

          <p className="mx-auto mt-4 max-w-xl text-base leading-relaxed text-[#A0A0A0] sm:text-lg">
            Be among the first to experience a different way to connect.
          </p>

          <div className="mt-8 flex justify-center">
            <button
              type="button"
              onClick={handleOpen}
              className="inline-flex items-center justify-center gap-2 rounded-full bg-[#FFCC00] px-7 py-3.5 text-sm font-semibold text-[#0D0D0D] transition-all duration-200 hover:bg-[#ffd633] active:scale-[0.98] focus:outline-none focus-visible:ring-2 focus-visible:ring-[#FFCC00] focus-visible:ring-offset-2 focus-visible:ring-offset-[#1A1A1A]"
            >
              <span>Join the Early Access List</span>
              <ArrowRight className="h-4 w-4" />
            </button>
          </div>

          <AnimatePresence>
            {panelOpen && (
              <motion.div
                initial={{ opacity: 0, y: 10, height: 0 }}
                animate={{ opacity: 1, y: 0, height: 'auto' }}
                exit={{ opacity: 0, y: 6, height: 0 }}
                transition={{ duration: 0.25 }}
                className="mx-auto mt-8 max-w-lg overflow-hidden text-left"
              >
                <div className="rounded-2xl border border-white/12 bg-[#0D0D0D] p-5 sm:p-6">
                  {!previewDone ? (
                    <form onSubmit={handlePreviewConfirm} className="space-y-4">
                      <div className="flex items-start gap-2.5 rounded-xl border border-[#FFCC00]/25 bg-[#FFCC00]/8 p-3 text-xs leading-relaxed text-white/90">
                        <Info className="mt-0.5 h-4 w-4 shrink-0 text-[#FFCC00]" />
                        <span>
                          <strong>Frontend preview notice:</strong> The early-access waitlist
                          backend is not live yet. This interactive preview does not collect, save,
                          or transmit email addresses.
                        </span>
                      </div>

                      <div>
                        <p className="text-xs font-medium text-[#A0A0A0]">
                          How do you plan to use Chit Chai?
                        </p>
                        <div className="mt-2.5 flex flex-wrap gap-2">
                          {INTEREST_OPTIONS.map((option) => (
                            <button
                              key={option}
                              type="button"
                              onClick={() => setSelectedInterest(option)}
                              className={`rounded-full border px-3 py-1.5 text-xs font-medium transition-colors ${
                                selectedInterest === option
                                  ? 'border-[#FFCC00] bg-[#FFCC00]/15 text-[#FFCC00]'
                                  : 'border-white/10 bg-[#1A1A1A] text-[#A0A0A0] hover:text-white'
                              }`}
                            >
                              {option}
                            </button>
                          ))}
                        </div>
                      </div>

                      <div className="flex items-center justify-between gap-3 pt-1">
                        <button
                          type="button"
                          onClick={() => setPanelOpen(false)}
                          className="text-xs font-medium text-[#A0A0A0] hover:text-white"
                        >
                          Close
                        </button>
                        <button
                          type="submit"
                          className="rounded-full border border-[#FFCC00]/40 bg-[#FFCC00]/15 px-4 py-2 text-xs font-semibold text-[#FFCC00] transition-colors hover:bg-[#FFCC00] hover:text-[#0D0D0D]"
                        >
                          Preview Early Access Status
                        </button>
                      </div>
                    </form>
                  ) : (
                    <div className="space-y-3">
                      <div className="flex items-center gap-2 text-sm font-semibold text-white">
                        <CheckCircle2 className="h-4 w-4 text-[#FFCC00]" />
                        <span>Waitlist registration opens soon</span>
                      </div>
                      <p className="text-xs leading-relaxed text-[#A0A0A0]">
                        Selected interest: <span className="text-white">{selectedInterest}</span>.
                        No personal information or email address was stored—backend signups will
                        open alongside the upcoming mobile beta release.
                      </p>
                      <button
                        type="button"
                        onClick={() => setPanelOpen(false)}
                        className="text-xs font-medium text-[#FFCC00] hover:underline"
                      >
                        Done
                      </button>
                    </div>
                  )}
                </div>
              </motion.div>
            )}
          </AnimatePresence>
        </motion.div>
      </div>
    </section>
  );
}
