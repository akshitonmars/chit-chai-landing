import React, { useState } from 'react';
import { AnimatePresence, motion } from 'framer-motion';
import {
  ArrowLeft,
  ArrowRight,
  GitBranch,
  Info,
  MessageSquare,
  Phone,
  ShieldCheck,
  Sparkles,
} from 'lucide-react';

const ONBOARDING_SLIDES = [
  {
    id: 'welcome',
    eyebrow: 'Welcome to Chit Chai',
    badge: 'TALK · Independent',
    title: 'Good conversations deserve better spaces.',
    description:
      'Start with quiet 1-on-1 chats or step into lively city Stalls—crafted for real belonging without overcrowded group chat chaos.',
    icon: MessageSquare,
  },
  {
    id: 'branches',
    eyebrow: 'Branch Like Code',
    badge: 'Root -> Sub-Stalls',
    title: 'Communities branch cleanly instead of splitting.',
    description:
      'Growing Stalls spin off focused Sub-Stalls for meetups, builds, and swaps while staying connected to the root Stall.',
    icon: GitBranch,
  },
  {
    id: 'privacy',
    eyebrow: 'Privacy & Keepers',
    badge: 'Your identity, your choice',
    title: 'Public, anonymous, or invite-only.',
    description:
      'Switch identities per Stall, discover communities by broad metro zones only, and rely on accountable Keepers.',
    icon: ShieldCheck,
  },
];

const COUNTRY_CODES = ['+91', '+1', '+44', '+65'];

const PHONE_OTP_PENDING_MESSAGE =
  'Mobile number sign-up is staged in Supabase Auth (`phone` provider + `mobile_signups` table). Live SMS OTP dispatch is coming soon—join the email Early Access list below to reserve your spot.';

export function OnboardingSection({ standalone = false, onNavigateHome }) {
  const [slideIndex, setSlideIndex] = useState(0);
  const [countryCode, setCountryCode] = useState('+91');
  const [phone, setPhone] = useState('');
  const [showPendingNotice, setShowPendingNotice] = useState(false);

  const activeSlide = ONBOARDING_SLIDES[slideIndex];
  const SlideIcon = activeSlide.icon;

  const handleNextSlide = () => {
    setSlideIndex((prev) => (prev + 1) % ONBOARDING_SLIDES.length);
  };

  const handleMobilePreviewClick = (e) => {
    if (e) e.preventDefault();
    setShowPendingNotice(true);
  };

  const handleEmailWaitlistJump = () => {
    if (standalone && onNavigateHome) {
      onNavigateHome('#early-access');
      return;
    }
    const target = document.getElementById('early-access');
    if (target) target.scrollIntoView({ behavior: 'smooth' });
  };

  return (
    <section
      id="onboarding"
      className={`border-b border-[#0D0D0D]/10 bg-white ${
        standalone ? 'min-h-screen pt-24 pb-20' : 'py-20 sm:py-24 lg:py-28'
      }`}
    >
      <div className="mx-auto max-w-6xl px-4 sm:px-6 lg:px-8">
        {standalone && onNavigateHome && (
          <button
            type="button"
            onClick={() => onNavigateHome('')}
            className="mb-8 inline-flex items-center gap-2 rounded-full border border-[#0D0D0D]/12 bg-[#F6F6F4] px-4 py-2 text-xs font-semibold text-[#0D0D0D] transition-colors hover:border-[#0D0D0D]/25"
          >
            <ArrowLeft className="h-3.5 w-3.5" />
            <span>Back to Chit Chai Home</span>
          </button>
        )}

        <motion.div
          initial={{ opacity: 0, y: 16 }}
          whileInView={{ opacity: 1, y: 0 }}
          viewport={{ once: true, margin: '-80px' }}
          transition={{ duration: 0.4, ease: 'easeOut' }}
          className="flex flex-col justify-between gap-4 sm:flex-row sm:items-end"
        >
          <div className="max-w-2xl">
            <p className="font-mono text-xs font-semibold uppercase tracking-[0.18em] text-[#8A6500]">
              Onboarding
            </p>
            <h2 className="mt-3 font-display text-3xl font-bold tracking-tight text-[#0D0D0D] sm:text-4xl lg:text-[42px]">
              Step into Chit Chai in seconds.
            </h2>
            <p className="mt-4 text-base leading-relaxed text-[#5A5A60] sm:text-lg">
              Tour how Stalls work and preview Mobile Number sign-up—backed by Supabase Phone Auth
              schema while SMS OTP delivery rolls out.
            </p>
          </div>

          <a
            href="/onboarding"
            onClick={(e) => {
              if (!standalone) {
                e.preventDefault();
                window.history.pushState({}, '', '/onboarding');
                window.dispatchEvent(new PopStateEvent('popstate'));
                window.scrollTo({ top: 0, behavior: 'smooth' });
              }
            }}
            className="inline-flex shrink-0 items-center gap-2 self-start rounded-full border border-[#0D0D0D]/12 bg-[#F6F6F4] px-4 py-2 text-xs font-semibold text-[#0D0D0D] transition-colors hover:border-[#0D0D0D]/25 sm:self-auto"
          >
            <Sparkles className="h-3.5 w-3.5 text-[#8A6500]" />
            <span>{standalone ? 'Onboarding View' : 'Open Onboarding Page'}</span>
          </a>
        </motion.div>

        <div className="mt-12 grid grid-cols-1 gap-6 lg:grid-cols-12 lg:gap-8">
          {/* Left: 3-Step Interactive Onboarding Walkthrough */}
          <div className="flex flex-col justify-between rounded-3xl border border-[#0D0D0D]/12 bg-[#F6F6F4] p-6 sm:p-8 lg:col-span-6">
            <div>
              <div className="flex items-center justify-between gap-3">
                <span className="inline-flex items-center gap-2 rounded-full border border-[#FFCC00]/65 bg-[#FFCC00]/20 px-3 py-1 font-mono text-[11px] font-semibold text-[#8A6500]">
                  Step {slideIndex + 1} of {ONBOARDING_SLIDES.length}
                </span>
                <button
                  type="button"
                  onClick={handleEmailWaitlistJump}
                  className="text-xs font-semibold text-[#5A5A60] transition-colors hover:text-[#0D0D0D]"
                >
                  Skip to Early Access
                </button>
              </div>

              <AnimatePresence mode="wait">
                <motion.div
                  key={activeSlide.id}
                  initial={{ opacity: 0, y: 8 }}
                  animate={{ opacity: 1, y: 0 }}
                  exit={{ opacity: 0, y: -6 }}
                  transition={{ duration: 0.22 }}
                  className="mt-7"
                >
                  <div className="flex h-12 w-12 items-center justify-center rounded-2xl border border-[#0D0D0D]/10 bg-white text-[#8A6500]">
                    <SlideIcon className="h-6 w-6" />
                  </div>

                  <p className="mt-5 font-mono text-xs font-semibold uppercase tracking-[0.16em] text-[#8A6500]">
                    {activeSlide.eyebrow}
                  </p>
                  <h3 className="mt-2 font-display text-2xl font-bold leading-snug text-[#0D0D0D]">
                    {activeSlide.title}
                  </h3>
                  <p className="mt-3 text-sm leading-relaxed text-[#5A5A60] sm:text-base">
                    {activeSlide.description}
                  </p>

                  <div className="mt-5 inline-flex items-center rounded-xl border border-[#0D0D0D]/10 bg-white px-3.5 py-2 font-mono text-xs text-[#0D0D0D]">
                    {activeSlide.badge}
                  </div>
                </motion.div>
              </AnimatePresence>
            </div>

            <div className="mt-8 flex items-center justify-between border-t border-[#0D0D0D]/10 pt-5">
              {/* Slide indicator dots */}
              <div className="flex items-center gap-2" role="tablist" aria-label="Onboarding slides">
                {ONBOARDING_SLIDES.map((slide, idx) => {
                  const active = idx === slideIndex;
                  return (
                    <button
                      key={slide.id}
                      type="button"
                      onClick={() => setSlideIndex(idx)}
                      aria-label={`Go to slide ${idx + 1}: ${slide.eyebrow}`}
                      aria-selected={active}
                      className={`h-2 rounded-full transition-all ${
                        active ? 'w-7 bg-[#FFCC00]' : 'w-2 bg-[#0D0D0D]/20 hover:bg-[#0D0D0D]/40'
                      }`}
                    />
                  );
                })}
              </div>

              <button
                type="button"
                onClick={handleNextSlide}
                className="inline-flex items-center gap-2 rounded-full border border-[#0D0D0D]/15 bg-white px-4 py-2 text-xs font-semibold text-[#0D0D0D] transition-colors hover:border-[#FFCC00] hover:bg-[#FFCC00]/15"
              >
                <span>
                  {slideIndex < ONBOARDING_SLIDES.length - 1 ? 'Next Slide' : 'Restart Tour'}
                </span>
                <ArrowRight className="h-3.5 w-3.5" />
              </button>
            </div>
          </div>

          {/* Right: Mobile Number Sign-Up Preview Card (Supabase Auth staged, SMS OTP not live yet) */}
          <div className="flex flex-col justify-between rounded-3xl border border-[#0D0D0D]/15 bg-[#F6F6F4] p-6 sm:p-8 lg:col-span-6">
            <div>
              <div className="flex flex-wrap items-center justify-between gap-2">
                <span className="inline-flex items-center gap-2 text-sm font-semibold text-[#0D0D0D]">
                  <Phone className="h-4 w-4 text-[#8A6500]" />
                  Sign up with Mobile Number
                </span>
                <span className="rounded-full border border-[#FFCC00]/65 bg-[#FFCC00]/20 px-2.5 py-0.5 font-mono text-[10px] font-semibold uppercase tracking-wider text-[#8A6500]">
                  Coming Soon · Supabase
                </span>
              </div>

              <p className="mt-3 text-sm leading-relaxed text-[#5A5A60]">
                Reserve your mobile sign-up flow. Supabase Phone Auth and the{' '}
                <code className="rounded bg-white px-1.5 py-0.5 font-mono text-xs text-[#0D0D0D]">
                  mobile_signups
                </code>{' '}
                schema are configured; SMS verification buttons remain in preview until live OTP
                dispatch goes online.
              </p>

              {/* Country Code Selector */}
              <div className="mt-5">
                <span className="block font-mono text-[10px] font-semibold uppercase tracking-[0.14em] text-[#5A5A60]">
                  Country Code
                </span>
                <div className="mt-2 flex flex-wrap gap-2">
                  {COUNTRY_CODES.map((code) => {
                    const selected = code === countryCode;
                    return (
                      <button
                        key={code}
                        type="button"
                        onClick={() => setCountryCode(code)}
                        className={`rounded-xl border px-3 py-1.5 font-mono text-xs font-semibold transition-colors ${
                          selected
                            ? 'border-[#FFCC00] bg-[#FFCC00]/25 text-[#0D0D0D]'
                            : 'border-[#0D0D0D]/10 bg-white text-[#5A5A60] hover:border-[#0D0D0D]/25 hover:text-[#0D0D0D]'
                        }`}
                      >
                        {code}
                      </button>
                    );
                  })}
                </div>
              </div>

              {/* Mobile Number Input */}
              <form onSubmit={handleMobilePreviewClick} className="mt-4 space-y-3">
                <div className="flex items-center rounded-xl border border-[#0D0D0D]/12 bg-white px-3.5 py-3 focus-within:border-[#FFCC00]">
                  <span className="mr-3 border-r border-[#0D0D0D]/12 pr-3 font-mono text-sm font-semibold text-[#0D0D0D]">
                    {countryCode}
                  </span>
                  <input
                    type="tel"
                    inputMode="numeric"
                    value={phone}
                    onChange={(e) => {
                      setPhone(e.target.value.replace(/[^0-9]/g, '').slice(0, 12));
                      setShowPendingNotice(false);
                    }}
                    placeholder="98765 43210"
                    aria-label="Mobile number"
                    className="w-full bg-transparent font-mono text-sm text-[#0D0D0D] placeholder-[#5A5A60]/55 focus:outline-none"
                  />
                </div>

                {/* Non-working preview action buttons as requested */}
                <button
                  type="submit"
                  className="inline-flex w-full items-center justify-between rounded-xl bg-[#FFCC00] px-4 py-3.5 text-sm font-semibold text-[#0D0D0D] transition-colors hover:bg-[#ffd633]"
                >
                  <span className="inline-flex items-center gap-2">
                    <Phone className="h-4 w-4" />
                    <span>Continue with Phone Number</span>
                  </span>
                  <span className="rounded-md bg-[#0D0D0D]/10 px-2 py-0.5 font-mono text-[10px] font-semibold uppercase text-[#0D0D0D]">
                    Preview
                  </span>
                </button>

                <button
                  type="button"
                  onClick={handleMobilePreviewClick}
                  className="inline-flex w-full items-center justify-between rounded-xl border border-[#0D0D0D]/15 bg-white px-4 py-3 text-xs font-semibold text-[#0D0D0D] transition-colors hover:border-[#0D0D0D]/30 hover:bg-[#ECECE8]/50"
                >
                  <span className="inline-flex items-center gap-2">
                    <MessageSquare className="h-4 w-4 text-[#8A6500]" />
                    <span>Send SMS OTP Verification</span>
                  </span>
                  <span className="rounded-md border border-[#FFCC00]/65 bg-[#FFCC00]/20 px-2 py-0.5 font-mono text-[10px] font-semibold text-[#8A6500]">
                    Coming Soon
                  </span>
                </button>
              </form>

              {showPendingNotice && (
                <motion.div
                  initial={{ opacity: 0, y: 6 }}
                  animate={{ opacity: 1, y: 0 }}
                  className="mt-4 flex items-start gap-2.5 rounded-2xl border border-[#FFCC00]/60 bg-white p-3.5 text-xs leading-relaxed text-[#0D0D0D]"
                >
                  <Info className="mt-0.5 h-4 w-4 shrink-0 text-[#8A6500]" />
                  <span>{PHONE_OTP_PENDING_MESSAGE}</span>
                </motion.div>
              )}
            </div>

            <div className="mt-6 flex flex-wrap items-center justify-between gap-3 border-t border-[#0D0D0D]/10 pt-4">
              <span className="text-xs text-[#5A5A60]">Want an invite right away?</span>
              <button
                type="button"
                onClick={handleEmailWaitlistJump}
                className="inline-flex items-center gap-1.5 text-xs font-semibold text-[#8A6500] hover:underline"
              >
                <span>Join Email Early Access</span>
                <ArrowRight className="h-3.5 w-3.5" />
              </button>
            </div>
          </div>
        </div>
      </div>
    </section>
  );
}
