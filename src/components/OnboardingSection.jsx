import React, { useEffect, useState } from 'react';
import { AnimatePresence, motion } from 'framer-motion';
import {
  ArrowLeft,
  ArrowRight,
  CheckCircle2,
  GitBranch,
  Info,
  Loader2,
  MessageSquare,
  Phone,
  ShieldCheck,
  Sparkles,
  UserCheck,
} from 'lucide-react';
import { ProfileSetupForm } from './ProfileSetupForm';
import {
  COUNTRY_CODES,
  TEST_PHONE_PRESETS,
  formatDisplayPhone,
  formatE164Phone,
  isConfiguredTestPhone,
  sendPhoneOtp,
  verifyPhoneOtp,
} from '../lib/authProfile';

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

export function OnboardingSection({
  standalone = false,
  session,
  profile,
  onAuthCompleted,
  onProfileUpdated,
  onOpenProfile,
  onNavigateHome,
  onSignOut,
}) {
  const [slideIndex, setSlideIndex] = useState(0);
  const [isSignUp, setIsSignUp] = useState(true);
  const [countryCode, setCountryCode] = useState('+91');
  const [phoneDigits, setPhoneDigits] = useState('');
  const [otpStep, setOtpStep] = useState(false);
  const [otpCode, setOtpCode] = useState('');
  const [resendSeconds, setResendSeconds] = useState(0);

  const [loadingSend, setLoadingSend] = useState(false);
  const [loadingVerify, setLoadingVerify] = useState(false);
  const [errorMsg, setErrorMsg] = useState('');
  const [showSmsProviderHelper, setShowSmsProviderHelper] = useState(false);
  const [showSwitchToSignUp, setShowSwitchToSignUp] = useState(false);

  useEffect(() => {
    if (resendSeconds <= 0) return undefined;
    const t = setTimeout(() => setResendSeconds((s) => s - 1), 1000);
    return () => clearTimeout(t);
  }, [resendSeconds]);

  const activeSlide = ONBOARDING_SLIDES[slideIndex];
  const SlideIcon = activeSlide.icon;
  const e164Phone = formatE164Phone(countryCode, phoneDigits);

  const handleNextSlide = () => {
    setSlideIndex((prev) => (prev + 1) % ONBOARDING_SLIDES.length);
  };

  const handleSendOtp = async (e) => {
    if (e) e.preventDefault();
    if (loadingSend) return;

    const digits = phoneDigits.replace(/\D/g, '');
    if (digits.length < 7) {
      setErrorMsg('Please enter a valid mobile number (at least 7 digits).');
      return;
    }

    setLoadingSend(true);
    setErrorMsg('');
    setShowSmsProviderHelper(false);
    setShowSwitchToSignUp(false);

    const res = await sendPhoneOtp(e164Phone, isSignUp);
    setLoadingSend(false);

    if (!res.ok) {
      setErrorMsg(res.message);
      if (res.kind === 'sms_provider_unavailable') setShowSmsProviderHelper(true);
      if (res.kind === 'account_not_found') setShowSwitchToSignUp(true);
      return;
    }

    setOtpCode('');
    setResendSeconds(30);
    setOtpStep(true);
  };

  const handleVerifyOtp = async (e) => {
    if (e) e.preventDefault();
    if (loadingVerify) return;

    const cleanOtp = otpCode.replace(/\D/g, '');
    if (cleanOtp.length !== 6) {
      setErrorMsg('Enter the 6-digit OTP verification code.');
      return;
    }

    setLoadingVerify(true);
    setErrorMsg('');

    const res = await verifyPhoneOtp(e164Phone, cleanOtp);
    setLoadingVerify(false);

    if (!res.ok) {
      setErrorMsg(res.message);
      return;
    }

    setOtpStep(false);
    setOtpCode('');
    if (onAuthCompleted) {
      await onAuthCompleted(res.session);
    }
  };

  const handleEmailWaitlistJump = () => {
    if (standalone && onNavigateHome) {
      onNavigateHome('#early-access');
      return;
    }
    const target = document.getElementById('early-access');
    if (target) target.scrollIntoView({ behavior: 'smooth' });
  };

  const isAuthenticated = Boolean(session?.user);
  const needsProfileCompletion = isAuthenticated && !profile?.profile_completed;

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
              Onboarding &amp; Identity
            </p>
            <h2 className="mt-3 font-display text-3xl font-bold tracking-tight text-[#0D0D0D] sm:text-4xl lg:text-[42px]">
              Mobile OTP sign-up, login &amp; profile setup.
            </h2>
            <p className="mt-4 text-base leading-relaxed text-[#5A5A60] sm:text-lg">
              Verify your number with Supabase OTP authentication, claim your @username handle, pick
              your default Stall identity, and sync your profile across Web and Android.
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
            <span>{standalone ? 'Onboarding View' : 'Open Full Onboarding'}</span>
          </a>
        </motion.div>

        <div className="mt-12 grid grid-cols-1 gap-6 lg:grid-cols-12 lg:gap-8">
          {/* Left: 3-Step Interactive Walkthrough */}
          <div className="flex flex-col justify-between rounded-3xl border border-[#0D0D0D]/12 bg-[#F6F6F4] p-6 sm:p-8 lg:col-span-5">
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
                  Waitlist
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

          {/* Right: Live Mobile OTP Sign Up / Login + Full Profile Setup */}
          <div className="flex flex-col justify-between rounded-3xl border border-[#0D0D0D]/15 bg-[#F6F6F4] p-6 sm:p-8 lg:col-span-7">
            {needsProfileCompletion ? (
              <div>
                <div className="mb-5 flex flex-wrap items-center justify-between gap-2">
                  <div>
                    <span className="inline-flex items-center gap-1.5 font-mono text-xs font-semibold text-emerald-700">
                      <CheckCircle2 className="h-4 w-4" />
                      Mobile verified · Step 2 of 2
                    </span>
                    <h3 className="mt-1 font-display text-2xl font-bold text-[#0D0D0D]">
                      Complete your Chit Chai profile
                    </h3>
                  </div>
                  <button
                    type="button"
                    onClick={onSignOut}
                    className="text-xs font-semibold text-[#5A5A60] hover:text-red-600"
                  >
                    Sign Out
                  </button>
                </div>

                <ProfileSetupForm
                  user={session.user}
                  initialProfile={profile}
                  submitLabel="Save Profile & Finish Setup"
                  onSaved={(saved) => {
                    if (onProfileUpdated) onProfileUpdated(saved);
                  }}
                />
              </div>
            ) : isAuthenticated && profile?.profile_completed ? (
              <div className="flex h-full flex-col justify-between">
                <div>
                  <div className="flex items-center justify-between gap-2">
                    <span className="inline-flex items-center gap-1.5 rounded-full border border-emerald-200 bg-emerald-50 px-3 py-1 font-mono text-xs font-semibold text-emerald-700">
                      <UserCheck className="h-3.5 w-3.5" />
                      Signed In &amp; Profile Ready
                    </span>
                    <button
                      type="button"
                      onClick={onSignOut}
                      className="text-xs font-semibold text-red-600 hover:underline"
                    >
                      Sign Out
                    </button>
                  </div>

                  <div className="mt-6 rounded-2xl border border-[#0D0D0D]/10 bg-white p-5">
                    <div className="font-display text-2xl font-bold text-[#0D0D0D]">
                      {profile.full_name}
                    </div>
                    <div className="mt-0.5 font-mono text-sm font-semibold text-[#8A6500]">
                      @{profile.username}
                      {profile.city ? ` · ${profile.city}` : ''}
                    </div>
                    <div className="mt-2 font-mono text-xs text-[#5A5A60]">
                      Verified phone: {formatDisplayPhone(profile.phone || session.user.phone)}
                    </div>
                    {profile.bio && (
                      <p className="mt-3 text-sm leading-relaxed text-[#0D0D0D]/85">
                        {profile.bio}
                      </p>
                    )}
                    {Array.isArray(profile.interests) && profile.interests.length > 0 && (
                      <div className="mt-4 flex flex-wrap gap-1.5">
                        {profile.interests.map((tag) => (
                          <span
                            key={tag}
                            className="rounded-full border border-[#FFCC00]/65 bg-[#FFCC00]/20 px-2.5 py-0.5 font-mono text-[11px] font-semibold text-[#8A6500]"
                          >
                            {tag}
                          </span>
                        ))}
                      </div>
                    )}
                  </div>
                </div>

                <div className="mt-6 flex flex-col gap-3 sm:flex-row">
                  <button
                    type="button"
                    onClick={onOpenProfile}
                    className="inline-flex flex-1 items-center justify-center gap-2 rounded-xl bg-[#FFCC00] px-5 py-3.5 text-sm font-semibold text-[#0D0D0D] hover:bg-[#FFD633]"
                  >
                    <span>Open &amp; Edit Full Profile</span>
                    <ArrowRight className="h-4 w-4" />
                  </button>
                </div>
              </div>
            ) : otpStep ? (
              <div>
                <div className="flex flex-wrap items-center justify-between gap-2">
                  <span className="inline-flex items-center gap-2 text-sm font-semibold text-[#0D0D0D]">
                    <MessageSquare className="h-4 w-4 text-[#8A6500]" />
                    Verify 6-Digit OTP ({isSignUp ? 'Sign Up' : 'Login'})
                  </span>
                  <button
                    type="button"
                    onClick={() => {
                      setOtpStep(false);
                      setErrorMsg('');
                    }}
                    className="text-xs font-semibold text-[#5A5A60] hover:text-[#0D0D0D]"
                  >
                    Change number
                  </button>
                </div>

                <p className="mt-2.5 text-sm text-[#5A5A60]">
                  Enter the verification code sent to{' '}
                  <span className="font-mono font-semibold text-[#0D0D0D]">{e164Phone}</span>.
                </p>

                {isConfiguredTestPhone(e164Phone) && (
                  <div className="mt-3 flex items-start gap-2 rounded-2xl border border-[#FFCC00]/65 bg-white p-3 text-xs text-[#0D0D0D]">
                    <Info className="mt-0.5 h-4 w-4 shrink-0 text-[#8A6500]" />
                    <span>
                      Supabase test OTP enabled for <span className="font-mono">{e164Phone}</span> —
                      enter code <span className="font-mono font-bold">123456</span>.
                    </span>
                  </div>
                )}

                <form onSubmit={handleVerifyOtp} className="mt-5 space-y-3.5">
                  <input
                    type="text"
                    inputMode="numeric"
                    maxLength={6}
                    value={otpCode}
                    onChange={(e) => {
                      setOtpCode(e.target.value.replace(/\D/g, '').slice(0, 6));
                      setErrorMsg('');
                    }}
                    placeholder="123456"
                    aria-label="6-digit OTP code"
                    className="w-full rounded-xl border border-[#0D0D0D]/15 bg-white px-4 py-3.5 font-mono text-lg font-bold tracking-[0.35em] text-[#0D0D0D] placeholder-[#5A5A60]/40 focus:border-[#FFCC00] focus:outline-none"
                  />

                  {errorMsg && <p className="text-xs font-medium text-red-600">{errorMsg}</p>}

                  <button
                    type="submit"
                    disabled={loadingVerify}
                    className="inline-flex w-full items-center justify-center gap-2 rounded-xl bg-[#FFCC00] px-5 py-3.5 text-sm font-semibold text-[#0D0D0D] hover:bg-[#ffd633] disabled:opacity-60"
                  >
                    {loadingVerify && <Loader2 className="h-4 w-4 animate-spin" />}
                    <span>
                      {loadingVerify
                        ? 'Verifying...'
                        : isSignUp
                          ? 'Verify OTP & Set Up Profile'
                          : 'Verify OTP & Log In'}
                    </span>
                  </button>

                  <div className="flex items-center justify-between pt-1 text-xs">
                    <button
                      type="button"
                      disabled={resendSeconds > 0 || loadingSend}
                      onClick={handleSendOtp}
                      className="font-semibold text-[#8A6500] disabled:text-[#5A5A60] hover:underline"
                    >
                      {resendSeconds > 0 ? `Resend OTP in ${resendSeconds}s` : 'Resend OTP'}
                    </button>
                    <button
                      type="button"
                      onClick={() => {
                        setOtpStep(false);
                        setOtpCode('');
                        setErrorMsg('');
                      }}
                      className="font-semibold text-[#5A5A60] hover:text-[#0D0D0D]"
                    >
                      Edit phone number
                    </button>
                  </div>
                </form>
              </div>
            ) : (
              <div>
                <div className="flex flex-wrap items-center justify-between gap-2">
                  <span className="inline-flex items-center gap-2 text-sm font-semibold text-[#0D0D0D]">
                    <Phone className="h-4 w-4 text-[#8A6500]" />
                    {isSignUp ? 'Sign Up with Mobile OTP' : 'Log In with Mobile OTP'}
                  </span>
                  <span className="rounded-full border border-[#FFCC00]/65 bg-[#FFCC00]/20 px-2.5 py-0.5 font-mono text-[10px] font-semibold uppercase tracking-wider text-[#8A6500]">
                    Supabase Auth · OTP
                  </span>
                </div>

                {/* Sign Up / Login Mode Toggle */}
                <div className="mt-4 grid grid-cols-2 gap-1.5 rounded-xl border border-[#0D0D0D]/10 bg-white p-1">
                  {[
                    { flag: true, label: 'Sign Up' },
                    { flag: false, label: 'Login' },
                  ].map((item) => {
                    const active = isSignUp === item.flag;
                    return (
                      <button
                        key={item.label}
                        type="button"
                        onClick={() => {
                          setIsSignUp(item.flag);
                          setErrorMsg('');
                          setShowSwitchToSignUp(false);
                        }}
                        className={`rounded-lg py-2 text-xs font-semibold transition-colors ${
                          active
                            ? 'bg-[#FFCC00] text-[#0D0D0D]'
                            : 'text-[#5A5A60] hover:text-[#0D0D0D]'
                        }`}
                      >
                        {item.label}
                      </button>
                    );
                  })}
                </div>

                {/* Country Code */}
                <div className="mt-4">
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
                          onClick={() => {
                            setCountryCode(code);
                            setErrorMsg('');
                          }}
                          className={`rounded-xl border px-3 py-1.5 font-mono text-xs font-semibold transition-colors ${
                            selected
                              ? 'border-[#0D0D0D] bg-[#0D0D0D] text-white'
                              : 'border-[#0D0D0D]/10 bg-white text-[#5A5A60] hover:border-[#0D0D0D]/25 hover:text-[#0D0D0D]'
                          }`}
                        >
                          {code}
                        </button>
                      );
                    })}
                  </div>
                </div>

                {/* Phone Entry Form */}
                <form onSubmit={handleSendOtp} className="mt-4 space-y-3">
                  <div className="flex items-center rounded-xl border border-[#0D0D0D]/12 bg-white px-3.5 py-3 focus-within:border-[#FFCC00]">
                    <span className="mr-3 border-r border-[#0D0D0D]/12 pr-3 font-mono text-sm font-semibold text-[#0D0D0D]">
                      {countryCode}
                    </span>
                    <input
                      type="tel"
                      inputMode="numeric"
                      value={phoneDigits}
                      onChange={(e) => {
                        setPhoneDigits(e.target.value.replace(/\D/g, '').slice(0, 12));
                        setErrorMsg('');
                        setShowSmsProviderHelper(false);
                        setShowSwitchToSignUp(false);
                      }}
                      placeholder="9876543210"
                      aria-label="Mobile number"
                      className="w-full bg-transparent font-mono text-sm text-[#0D0D0D] placeholder-[#5A5A60]/55 focus:outline-none"
                    />
                  </div>

                  {errorMsg && <p className="text-xs font-medium text-red-600">{errorMsg}</p>}

                  {showSwitchToSignUp && (
                    <button
                      type="button"
                      onClick={() => {
                        setIsSignUp(true);
                        setErrorMsg('');
                        setShowSwitchToSignUp(false);
                      }}
                      className="w-full rounded-xl border border-[#FFCC00] bg-white px-4 py-2.5 text-xs font-semibold text-[#0D0D0D] hover:bg-[#FFCC00]/15"
                    >
                      Switch to Sign Up for {e164Phone}
                    </button>
                  )}

                  {showSmsProviderHelper && (
                    <div className="rounded-2xl border border-[#FFCC00]/65 bg-white p-3.5">
                      <div className="font-mono text-[11px] font-semibold text-[#8A6500]">
                        Test OTP Numbers (OTP: 123456)
                      </div>
                      <div className="mt-2 flex flex-wrap gap-2">
                        {TEST_PHONE_PRESETS.map((preset) => (
                          <button
                            key={preset.label}
                            type="button"
                            onClick={() => {
                              setCountryCode(preset.countryCode);
                              setPhoneDigits(preset.digits);
                              setErrorMsg('');
                              setShowSmsProviderHelper(false);
                            }}
                            className="rounded-lg border border-[#0D0D0D]/15 bg-[#F6F6F4] px-3 py-1.5 font-mono text-xs font-semibold text-[#0D0D0D] hover:border-[#FFCC00] hover:bg-[#FFCC00]/20"
                          >
                            Fill {preset.label}
                          </button>
                        ))}
                      </div>
                    </div>
                  )}

                  <button
                    type="submit"
                    disabled={loadingSend}
                    className="inline-flex w-full items-center justify-center gap-2 rounded-xl bg-[#FFCC00] px-4 py-3.5 text-sm font-semibold text-[#0D0D0D] transition-colors hover:bg-[#ffd633] disabled:opacity-60"
                  >
                    {loadingSend ? (
                      <Loader2 className="h-4 w-4 animate-spin" />
                    ) : (
                      <MessageSquare className="h-4 w-4" />
                    )}
                    <span>
                      {loadingSend
                        ? 'Sending OTP...'
                        : isSignUp
                          ? 'Send Sign-Up OTP'
                          : 'Send Login OTP'}
                    </span>
                  </button>
                </form>

                <div className="mt-6 flex flex-wrap items-center justify-between gap-3 border-t border-[#0D0D0D]/10 pt-4">
                  <span className="text-xs text-[#5A5A60]">Prefer email waitlist updates?</span>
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
            )}
          </div>
        </div>
      </div>
    </section>
  );
}
