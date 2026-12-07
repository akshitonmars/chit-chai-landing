import React, { useEffect, useState } from 'react';
import { AnimatePresence, motion } from 'framer-motion';
import {
  ArrowLeft,
  ArrowRight,
  CheckCircle2,
  Fingerprint,
  GitBranch,
  KeyRound,
  Loader2,
  Mail,
  MailCheck,
  MessageSquare,
  ShieldCheck,
  Sparkles,
  UserCheck,
} from 'lucide-react';
import { ProfileSetupForm } from './ProfileSetupForm';
import {
  EMAIL_REGEX,
  PIN6_REGEX,
  authenticateWithWebBiometric,
  derivePinPassword,
  enrollWebBiometricPasskey,
  getWebBiometricVault,
  isWebBiometricAvailable,
  resolveLoginAccount,
  sendEmailVerificationOtp,
  setPinPasskey,
  signInWithPinPasskey,
  verifyEmailOtp,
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
    eyebrow: 'Privacy & Passkeys',
    badge: '6-Digit PIN + Optional Biometric',
    title: 'Protected accounts. Your identity choice.',
    description:
      'Verify with Email OTP, lock with a 6-digit passkey and optional single-account fingerprint unlock, and control Stall identity.',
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
  const [flowStep, setFlowStep] = useState('identifier'); // identifier | verify-email | verify-passkey | create-passkey
  const [identifierInput, setIdentifierInput] = useState('');
  const [pendingEmail, setPendingEmail] = useState('');
  const [resolvedAccount, setResolvedAccount] = useState(null);

  const [otpCode, setOtpCode] = useState('');
  const [resendSeconds, setResendSeconds] = useState(0);
  const [passkeyPin, setPasskeyPin] = useState('');
  const [newPin1, setNewPin1] = useState('');
  const [newPin2, setNewPin2] = useState('');
  const [enableBiometricOpt, setEnableBiometricOpt] = useState(false);
  const [isResettingPasskey, setIsResettingPasskey] = useState(false);
  const [webBioSupported, setWebBioSupported] = useState(false);

  const [busy, setBusy] = useState(false);
  const [errorMsg, setErrorMsg] = useState('');
  const [infoMsg, setInfoMsg] = useState('');

  useEffect(() => {
    isWebBiometricAvailable().then(setWebBioSupported);
  }, []);

  useEffect(() => {
    if (resendSeconds <= 0) return undefined;
    const t = setTimeout(() => setResendSeconds((s) => s - 1), 1000);
    return () => clearTimeout(t);
  }, [resendSeconds]);

  // Keep flow synced when user returns via email verification link
  useEffect(() => {
    if (session?.user && profile && !profile.passkey_configured) {
      setPendingEmail(session.user.email || '');
      setFlowStep('create-passkey');
    }
  }, [session?.user, profile]);

  const activeSlide = ONBOARDING_SLIDES[slideIndex];
  const SlideIcon = activeSlide.icon;

  const handleNextSlide = () => {
    setSlideIndex((prev) => (prev + 1) % ONBOARDING_SLIDES.length);
  };

  const handleIdentifierContinue = async (e) => {
    if (e) e.preventDefault();
    if (busy) return;

    const clean = identifierInput.trim();
    if (!clean) {
      setErrorMsg('Enter your email address or @username.');
      return;
    }
    const looksLikeEmail = clean.includes('@') && !clean.startsWith('@');
    if (looksLikeEmail && !EMAIL_REGEX.test(clean.toLowerCase())) {
      setErrorMsg('Please enter a valid email address or @username.');
      return;
    }

    setBusy(true);
    setErrorMsg('');
    setInfoMsg('');

    const res = await resolveLoginAccount(clean);
    if (!res.ok) {
      setBusy(false);
      setErrorMsg(res.message);
      return;
    }

    const account = res.account;
    setResolvedAccount(account);

    if (account.exists && account.email_confirmed && account.passkey_configured) {
      setBusy(false);
      setPendingEmail(account.email);
      setPasskeyPin('');
      setFlowStep('verify-passkey');
      return;
    }

    if (!looksLikeEmail) {
      setBusy(false);
      setErrorMsg(`No Chit Chai account found for @${clean}. Enter your email to register.`);
      return;
    }

    const normalizedEmail = clean.toLowerCase();
    setPendingEmail(normalizedEmail);
    const otpRes = await sendEmailVerificationOtp(normalizedEmail, true);
    setBusy(false);

    if (!otpRes.ok) {
      setErrorMsg(otpRes.message);
      return;
    }

    setIsResettingPasskey(false);
    setOtpCode('');
    setResendSeconds(30);
    setFlowStep('verify-email');
  };

  const handleResendEmailOtp = async () => {
    if (busy || resendSeconds > 0 || !pendingEmail) return;
    setBusy(true);
    setErrorMsg('');
    setInfoMsg('');
    const res = await sendEmailVerificationOtp(pendingEmail, !isResettingPasskey);
    setBusy(false);
    if (!res.ok) {
      setErrorMsg(res.message);
      return;
    }
    setResendSeconds(30);
    setInfoMsg(`Verification email re-sent to ${pendingEmail}.`);
  };

  const handleVerifyEmailOtp = async (e) => {
    if (e) e.preventDefault();
    if (busy) return;

    const digits = otpCode.replace(/\D/g, '');
    if (digits.length !== 6) {
      setErrorMsg('Enter the 6-digit verification code from your email.');
      return;
    }

    setBusy(true);
    setErrorMsg('');
    setInfoMsg('');

    const res = await verifyEmailOtp(pendingEmail, digits);
    setBusy(false);

    if (!res.ok) {
      setErrorMsg(res.message);
      return;
    }

    if (onAuthCompleted) {
      await onAuthCompleted(res.session);
    }
    setNewPin1('');
    setNewPin2('');
    setEnableBiometricOpt(false);
    setFlowStep('create-passkey');
  };

  const handleSaveNewPasskey = async (e) => {
    if (e) e.preventDefault();
    if (busy || !session?.user) return;

    if (!PIN6_REGEX.test(newPin1)) {
      setErrorMsg('Passkey must be exactly 6 numeric digits.');
      return;
    }
    if (newPin1 !== newPin2) {
      setErrorMsg('Passkeys do not match. Re-enter both 6-digit fields identically.');
      return;
    }

    setBusy(true);
    setErrorMsg('');
    setInfoMsg('');

    const pinRes = await setPinPasskey(session.user, newPin1);
    if (!pinRes.ok) {
      setBusy(false);
      setErrorMsg(pinRes.message);
      return;
    }

    let nextProfile = {
      ...(profile || {}),
      id: session.user.id,
      email: session.user.email,
      passkey_configured: true,
    };

    if (enableBiometricOpt) {
      const bioRes = await enrollWebBiometricPasskey(
        session.user,
        profile?.username,
        pinRes.derivedPassword || (await derivePinPassword(newPin1))
      );
      if (bioRes.ok) {
        nextProfile = { ...nextProfile, biometric_enabled: true };
      } else {
        setErrorMsg(`6-digit passkey saved, biometric skipped: ${bioRes.message}`);
      }
    }

    setBusy(false);
    if (onProfileUpdated) onProfileUpdated(nextProfile);
    setFlowStep('identifier');
  };

  const handlePasskeyPinLogin = async (e) => {
    if (e) e.preventDefault();
    if (busy) return;
    const emailTarget = resolvedAccount?.email || pendingEmail;
    if (!PIN6_REGEX.test(passkeyPin)) {
      setErrorMsg('Enter your 6-digit PIN passkey.');
      return;
    }

    setBusy(true);
    setErrorMsg('');
    const res = await signInWithPinPasskey(emailTarget, passkeyPin);
    setBusy(false);
    if (!res.ok) {
      setErrorMsg(res.message);
      return;
    }
    if (onAuthCompleted) await onAuthCompleted(res.session);
  };

  const handleBiometricLogin = async () => {
    if (busy || !resolvedAccount) return;
    setBusy(true);
    setErrorMsg('');
    const res = await authenticateWithWebBiometric(
      resolvedAccount.user_id,
      resolvedAccount.biometric_credential_id,
      resolvedAccount.email
    );
    setBusy(false);
    if (!res.ok) {
      setErrorMsg(res.message);
      return;
    }
    if (onAuthCompleted) await onAuthCompleted(res.session);
  };

  const handleForgotPasskey = async () => {
    if (busy) return;
    const targetEmail = resolvedAccount?.email || pendingEmail;
    if (!targetEmail) return;
    setBusy(true);
    setErrorMsg('');
    setInfoMsg('');
    setPendingEmail(targetEmail);
    const res = await sendEmailVerificationOtp(targetEmail, false);
    setBusy(false);
    if (!res.ok) {
      setErrorMsg(res.message);
      return;
    }
    setIsResettingPasskey(true);
    setOtpCode('');
    setResendSeconds(30);
    setFlowStep('verify-email');
    setInfoMsg(`Verification code sent to ${targetEmail} to reset your 6-digit passkey.`);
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
  const needsPasskeySetup =
    (isAuthenticated && profile && !profile.passkey_configured) ||
    flowStep === 'create-passkey';
  const needsProfileCompletion =
    isAuthenticated && profile?.passkey_configured && !profile?.profile_completed;

  const localVault = getWebBiometricVault();
  const bioAvailableForVerify = Boolean(
    resolvedAccount?.biometric_enabled &&
      localVault &&
      localVault.userId === resolvedAccount.user_id &&
      webBioSupported
  );
  const bioLockedByAnotherAccount = Boolean(
    localVault &&
      ((resolvedAccount?.user_id && localVault.userId !== resolvedAccount.user_id) ||
        (session?.user?.id && localVault.userId !== session.user.id))
  );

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
              Onboarding &amp; Passkey Access
            </p>
            <h2 className="mt-3 font-display text-3xl font-bold tracking-tight text-[#0D0D0D] sm:text-4xl lg:text-[42px]">
              Email verification, 6-digit passkey &amp; profile setup.
            </h2>
            <p className="mt-4 text-base leading-relaxed text-[#5A5A60] sm:text-lg">
              Enter your email or @username. Returning accounts verify right away with their 6-digit
              passkey or fingerprint; new emails verify via OTP, create a 6-digit passkey, and set
              up their profile.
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

          {/* Right: Email OTP / 6-Digit Passkey / Optional Biometric / Profile Setup */}
          <div className="flex flex-col justify-between rounded-3xl border border-[#0D0D0D]/15 bg-[#F6F6F4] p-6 sm:p-8 lg:col-span-7">
            {isAuthenticated && needsPasskeySetup ? (
              <div>
                <div className="mb-5 flex flex-wrap items-center justify-between gap-2">
                  <div>
                    <span className="inline-flex items-center gap-1.5 font-mono text-xs font-semibold text-emerald-700">
                      <CheckCircle2 className="h-4 w-4" />
                      Email verified ({session.user.email}) · Step 2 of 3
                    </span>
                    <h3 className="mt-1 font-display text-2xl font-bold text-[#0D0D0D]">
                      Create your 6-digit passkey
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

                <form onSubmit={handleSaveNewPasskey} className="space-y-4">
                  <div className="grid grid-cols-1 gap-3 sm:grid-cols-2">
                    <div>
                      <label className="mb-1.5 block font-mono text-[10px] font-semibold uppercase tracking-wider text-[#5A5A60]">
                        6-Digit Passkey
                      </label>
                      <input
                        type="password"
                        inputMode="numeric"
                        maxLength={6}
                        value={newPin1}
                        onChange={(e) => {
                          setNewPin1(e.target.value.replace(/\D/g, '').slice(0, 6));
                          setErrorMsg('');
                        }}
                        placeholder="••••••"
                        className="w-full rounded-xl border border-[#0D0D0D]/12 bg-white px-4 py-3 font-mono text-base tracking-[0.35em] text-[#0D0D0D] focus:border-[#FFCC00] focus:outline-none"
                      />
                    </div>
                    <div>
                      <label className="mb-1.5 block font-mono text-[10px] font-semibold uppercase tracking-wider text-[#5A5A60]">
                        Confirm Passkey
                      </label>
                      <input
                        type="password"
                        inputMode="numeric"
                        maxLength={6}
                        value={newPin2}
                        onChange={(e) => {
                          setNewPin2(e.target.value.replace(/\D/g, '').slice(0, 6));
                          setErrorMsg('');
                        }}
                        placeholder="••••••"
                        className="w-full rounded-xl border border-[#0D0D0D]/12 bg-white px-4 py-3 font-mono text-base tracking-[0.35em] text-[#0D0D0D] focus:border-[#FFCC00] focus:outline-none"
                      />
                    </div>
                  </div>

                  {/* Optional Biometric Toggle */}
                  <label
                    className={`flex cursor-pointer items-start gap-3 rounded-2xl border p-4 transition-colors ${
                      enableBiometricOpt
                        ? 'border-[#FFCC00] bg-[#FFCC00]/20'
                        : 'border-[#0D0D0D]/10 bg-white'
                    } ${bioLockedByAnotherAccount || !webBioSupported ? 'cursor-not-allowed opacity-70' : ''}`}
                  >
                    <Fingerprint className="mt-0.5 h-5 w-5 shrink-0 text-[#8A6500]" />
                    <div className="flex-1">
                      <div className="text-xs font-semibold text-[#0D0D0D]">
                        Also add Fingerprint / Biometric Passkey (Optional)
                      </div>
                      <p className="mt-0.5 text-[11px] leading-snug text-[#5A5A60]">
                        {bioLockedByAnotherAccount
                          ? `Already bound to @${localVault?.username || localVault?.email} on this browser (1 biometric = 1 account max).`
                          : !webBioSupported
                            ? 'Browser biometric authenticator is unavailable here; you can still set it up later or in the Android app.'
                            : 'Allows quick fingerprint unlock alongside your 6-digit PIN. Bound strictly to this single account.'}
                      </p>
                    </div>
                    {!bioLockedByAnotherAccount && webBioSupported && (
                      <input
                        type="checkbox"
                        checked={enableBiometricOpt}
                        onChange={(e) => setEnableBiometricOpt(e.target.checked)}
                        className="mt-1 h-4 w-4 accent-[#FFCC00]"
                      />
                    )}
                  </label>

                  {errorMsg && <p className="text-xs font-medium text-red-600">{errorMsg}</p>}

                  <button
                    type="submit"
                    disabled={busy}
                    className="inline-flex w-full items-center justify-center gap-2 rounded-xl bg-[#FFCC00] px-5 py-3.5 text-sm font-semibold text-[#0D0D0D] hover:bg-[#ffd633] disabled:opacity-60"
                  >
                    {busy && <Loader2 className="h-4 w-4 animate-spin" />}
                    <span>{busy ? 'Saving Passkey...' : 'Save 6-Digit Passkey & Continue'}</span>
                  </button>
                </form>
              </div>
            ) : needsProfileCompletion ? (
              <div>
                <div className="mb-5 flex flex-wrap items-center justify-between gap-2">
                  <div>
                    <span className="inline-flex items-center gap-1.5 font-mono text-xs font-semibold text-emerald-700">
                      <CheckCircle2 className="h-4 w-4" />
                      Passkey configured · Step 3 of 3
                    </span>
                    <h3 className="mt-1 font-display text-2xl font-bold text-[#0D0D0D]">
                      Set up your Chit Chai profile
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
                      Signed In &amp; Protected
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
                      Verified email: {profile.email || session.user.email}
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
                    <span>Manage Profile &amp; Passkeys</span>
                    <ArrowRight className="h-4 w-4" />
                  </button>
                </div>
              </div>
            ) : flowStep === 'verify-email' ? (
              <div>
                <div className="flex flex-wrap items-center justify-between gap-2">
                  <span className="inline-flex items-center gap-2 text-sm font-semibold text-[#0D0D0D]">
                    <MailCheck className="h-4 w-4 text-[#8A6500]" />
                    {isResettingPasskey ? 'Reset Passkey · Email Verification' : 'Step 1 of 3 · Verify Your Email'}
                  </span>
                  <button
                    type="button"
                    onClick={() => {
                      setFlowStep('identifier');
                      setErrorMsg('');
                      setInfoMsg('');
                    }}
                    className="text-xs font-semibold text-[#5A5A60] hover:text-[#0D0D0D]"
                  >
                    Change email
                  </button>
                </div>

                <p className="mt-2.5 text-sm text-[#5A5A60]">
                  We emailed <span className="font-mono font-semibold text-[#0D0D0D]">{pendingEmail}</span>.
                  Enter the 6-digit code shown in the email OR click{' '}
                  <strong className="text-[#0D0D0D]">Confirm email address</strong> inside your inbox
                  to continue automatically.
                </p>

                <form onSubmit={handleVerifyEmailOtp} className="mt-5 space-y-3.5">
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
                    aria-label="6-digit email verification code"
                    className="w-full rounded-xl border border-[#0D0D0D]/15 bg-white px-4 py-3.5 font-mono text-lg font-bold tracking-[0.35em] text-[#0D0D0D] placeholder-[#5A5A60]/40 focus:border-[#FFCC00] focus:outline-none"
                  />

                  {infoMsg && <p className="text-xs font-medium text-emerald-700">{infoMsg}</p>}
                  {errorMsg && <p className="text-xs font-medium text-red-600">{errorMsg}</p>}

                  <button
                    type="submit"
                    disabled={busy}
                    className="inline-flex w-full items-center justify-center gap-2 rounded-xl bg-[#FFCC00] px-5 py-3.5 text-sm font-semibold text-[#0D0D0D] hover:bg-[#ffd633] disabled:opacity-60"
                  >
                    {busy && <Loader2 className="h-4 w-4 animate-spin" />}
                    <span>{busy ? 'Verifying...' : 'Verify Email & Continue'}</span>
                  </button>

                  <div className="flex items-center justify-between pt-1 text-xs">
                    <button
                      type="button"
                      disabled={resendSeconds > 0 || busy}
                      onClick={handleResendEmailOtp}
                      className="font-semibold text-[#8A6500] disabled:text-[#5A5A60] hover:underline"
                    >
                      {resendSeconds > 0 ? `Resend in ${resendSeconds}s` : 'Resend Verification Email'}
                    </button>
                    <button
                      type="button"
                      onClick={() => {
                        setFlowStep('identifier');
                        setOtpCode('');
                        setErrorMsg('');
                      }}
                      className="font-semibold text-[#5A5A60] hover:text-[#0D0D0D]"
                    >
                      Back
                    </button>
                  </div>
                </form>
              </div>
            ) : flowStep === 'verify-passkey' ? (
              <div>
                <div className="flex flex-wrap items-center justify-between gap-2">
                  <span className="inline-flex items-center gap-2 text-sm font-semibold text-[#0D0D0D]">
                    <KeyRound className="h-4 w-4 text-[#8A6500]" />
                    Passkey Verification
                  </span>
                  <button
                    type="button"
                    onClick={() => {
                      setFlowStep('identifier');
                      setPasskeyPin('');
                      setErrorMsg('');
                    }}
                    className="text-xs font-semibold text-[#5A5A60] hover:text-[#0D0D0D]"
                  >
                    Switch account
                  </button>
                </div>

                <div className="mt-3 rounded-2xl border border-[#0D0D0D]/10 bg-white px-4 py-3">
                  <div className="font-display text-sm font-bold text-[#0D0D0D]">
                    {resolvedAccount?.full_name || resolvedAccount?.email || pendingEmail}
                  </div>
                  <div className="font-mono text-xs text-[#8A6500]">
                    {resolvedAccount?.username
                      ? `@${resolvedAccount.username} · ${resolvedAccount.email}`
                      : pendingEmail}
                  </div>
                </div>

                {bioAvailableForVerify && (
                  <div className="mt-4">
                    <button
                      type="button"
                      disabled={busy}
                      onClick={handleBiometricLogin}
                      className="inline-flex w-full items-center justify-center gap-2 rounded-xl bg-[#FFCC00] px-5 py-3.5 text-sm font-semibold text-[#0D0D0D] hover:bg-[#ffd633] disabled:opacity-60"
                    >
                      <Fingerprint className="h-4 w-4" />
                      <span>Unlock with Biometric Passkey</span>
                    </button>

                    <div className="my-3.5 flex items-center gap-3 text-[11px] font-mono text-[#5A5A60]">
                      <span className="h-px flex-1 bg-[#0D0D0D]/10" />
                      <span>OR USE 6-DIGIT PIN</span>
                      <span className="h-px flex-1 bg-[#0D0D0D]/10" />
                    </div>
                  </div>
                )}

                {bioLockedByAnotherAccount && (
                  <p className="mt-3 rounded-xl border border-[#0D0D0D]/10 bg-white px-3.5 py-2.5 text-[11px] text-[#5A5A60]">
                    This browser&apos;s biometric passkey is bound to @{localVault?.username || localVault?.email}.
                    Use your 6-digit PIN passkey for this account.
                  </p>
                )}

                <form onSubmit={handlePasskeyPinLogin} className="mt-4 space-y-3.5">
                  <input
                    type="password"
                    inputMode="numeric"
                    maxLength={6}
                    value={passkeyPin}
                    onChange={(e) => {
                      setPasskeyPin(e.target.value.replace(/\D/g, '').slice(0, 6));
                      setErrorMsg('');
                    }}
                    placeholder="6-digit PIN passkey"
                    aria-label="6-digit PIN passkey"
                    className="w-full rounded-xl border border-[#0D0D0D]/15 bg-white px-4 py-3.5 font-mono text-base tracking-[0.3em] text-[#0D0D0D] placeholder-[#5A5A60]/45 focus:border-[#FFCC00] focus:outline-none"
                  />

                  {errorMsg && <p className="text-xs font-medium text-red-600">{errorMsg}</p>}

                  <button
                    type="submit"
                    disabled={busy}
                    className={`inline-flex w-full items-center justify-center gap-2 rounded-xl px-5 py-3.5 text-sm font-semibold transition-colors disabled:opacity-60 ${
                      bioAvailableForVerify
                        ? 'border border-[#0D0D0D]/15 bg-white text-[#0D0D0D] hover:border-[#0D0D0D]/30'
                        : 'bg-[#FFCC00] text-[#0D0D0D] hover:bg-[#ffd633]'
                    }`}
                  >
                    {busy && <Loader2 className="h-4 w-4 animate-spin" />}
                    <span>{busy ? 'Verifying...' : 'Verify 6-Digit Passkey'}</span>
                  </button>

                  <div className="flex justify-end pt-1">
                    <button
                      type="button"
                      disabled={busy}
                      onClick={handleForgotPasskey}
                      className="text-xs font-semibold text-[#8A6500] hover:underline"
                    >
                      Forgot passkey? Reset via Email OTP
                    </button>
                  </div>
                </form>
              </div>
            ) : (
              <div>
                <div className="flex flex-wrap items-center justify-between gap-2">
                  <span className="inline-flex items-center gap-2 text-sm font-semibold text-[#0D0D0D]">
                    <Mail className="h-4 w-4 text-[#8A6500]" />
                    Sign In or Sign Up with Email
                  </span>
                  <span className="rounded-full border border-[#FFCC00]/65 bg-[#FFCC00]/20 px-2.5 py-0.5 font-mono text-[10px] font-semibold uppercase tracking-wider text-[#8A6500]">
                    Email + 6-Digit Passkey
                  </span>
                </div>

                <p className="mt-3 text-sm leading-relaxed text-[#5A5A60]">
                  Already registered? Enter your email or{' '}
                  <code className="rounded bg-white px-1.5 py-0.5 font-mono text-xs text-[#0D0D0D]">
                    @username
                  </code>{' '}
                  to unlock with your passkey. New here? Enter your email for verification OTP.
                </p>

                <form onSubmit={handleIdentifierContinue} className="mt-5 space-y-3.5">
                  <div className="flex items-center rounded-xl border border-[#0D0D0D]/12 bg-white px-3.5 py-3 focus-within:border-[#FFCC00]">
                    <Mail className="mr-2.5 h-4 w-4 shrink-0 text-[#5A5A60]" />
                    <input
                      type="text"
                      value={identifierInput}
                      onChange={(e) => {
                        setIdentifierInput(e.target.value.slice(0, 80));
                        setErrorMsg('');
                      }}
                      placeholder="you@example.com or kabir_m"
                      aria-label="Email address or username"
                      className="w-full bg-transparent text-sm text-[#0D0D0D] placeholder-[#5A5A60]/55 focus:outline-none"
                    />
                  </div>

                  {errorMsg && <p className="text-xs font-medium text-red-600">{errorMsg}</p>}

                  <button
                    type="submit"
                    disabled={busy}
                    className="inline-flex w-full items-center justify-center gap-2 rounded-xl bg-[#FFCC00] px-4 py-3.5 text-sm font-semibold text-[#0D0D0D] transition-colors hover:bg-[#ffd633] disabled:opacity-60"
                  >
                    {busy ? (
                      <Loader2 className="h-4 w-4 animate-spin" />
                    ) : (
                      <ArrowRight className="h-4 w-4" />
                    )}
                    <span>{busy ? 'Checking account...' : 'Continue'}</span>
                  </button>
                </form>

                <div className="mt-6 flex flex-wrap items-center justify-between gap-3 border-t border-[#0D0D0D]/10 pt-4">
                  <span className="text-xs text-[#5A5A60]">Prefer waitlist updates only?</span>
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
