import React, { useEffect, useState } from 'react';
import {
  ArrowLeft,
  CheckCircle2,
  Edit3,
  Fingerprint,
  KeyRound,
  Loader2,
  LogOut,
  Mail,
  MapPin,
  ShieldCheck,
} from 'lucide-react';
import { ProfileSetupForm } from './ProfileSetupForm';
import {
  PIN6_REGEX,
  derivePinPassword,
  enrollWebBiometricPasskey,
  getWebBiometricVault,
  isWebBiometricAvailable,
  removeWebBiometricPasskey,
  setPinPasskey,
  signInWithPinPasskey,
} from '../lib/authProfile';

function getInitials(name, handle) {
  const parts = String(name || '').trim().split(/\s+/).filter(Boolean);
  if (parts.length >= 2) return `${parts[0][0]}${parts[1][0]}`.toUpperCase();
  if (parts.length === 1) return parts[0].slice(0, 2).toUpperCase();
  if (handle) return String(handle).slice(0, 2).toUpperCase();
  return 'CC';
}

export function ProfileSection({
  session,
  profile,
  onNavigateHome,
  onStartAuth,
  onProfileUpdated,
  onSignOut,
}) {
  const [editingProfile, setEditingProfile] = useState(false);
  const [showChangePin, setShowChangePin] = useState(false);
  const [showEnableBio, setShowEnableBio] = useState(false);
  const [newPin, setNewPin] = useState('');
  const [confirmPin, setConfirmPin] = useState('');
  const [bioVerifyPin, setBioVerifyPin] = useState('');
  const [securityBusy, setSecurityBusy] = useState(false);
  const [securityFeedback, setSecurityFeedback] = useState({ error: false, text: '' });
  const [webBioSupported, setWebBioSupported] = useState(false);

  useEffect(() => {
    isWebBiometricAvailable().then(setWebBioSupported);
  }, []);

  const user = session?.user;
  const avatarColor = profile?.avatar_color || '#FFCC00';
  const isYellowAvatar = avatarColor.toUpperCase() === '#FFCC00';

  const localVault = getWebBiometricVault();
  const bioBoundHere = Boolean(user && localVault && localVault.userId === user.id);
  const bioBoundOther = Boolean(user && localVault && localVault.userId !== user.id);

  const handleSaveNewPin = async (e) => {
    e.preventDefault();
    if (securityBusy || !user) return;
    if (!PIN6_REGEX.test(newPin)) {
      setSecurityFeedback({ error: true, text: 'Enter a valid 6-digit passkey.' });
      return;
    }
    if (newPin !== confirmPin) {
      setSecurityFeedback({ error: true, text: 'Passkeys do not match.' });
      return;
    }
    setSecurityBusy(true);
    setSecurityFeedback({ error: false, text: '' });

    const res = await setPinPasskey(user, newPin);
    if (!res.ok) {
      setSecurityBusy(false);
      setSecurityFeedback({ error: true, text: res.message });
      return;
    }

    if (bioBoundHere) {
      const enrollRes = await enrollWebBiometricPasskey(
        user,
        profile?.username,
        res.derivedPassword
      );
      setSecurityBusy(false);
      setShowChangePin(false);
      setNewPin('');
      setConfirmPin('');
      if (!enrollRes.ok) {
        await removeWebBiometricPasskey(user);
        onProfileUpdated({ ...profile, passkey_configured: true, biometric_enabled: false });
        setSecurityFeedback({
          error: false,
          text: '6-digit passkey updated. Re-link biometric passkey if you want browser fingerprint unlock.',
        });
        return;
      }
    } else {
      setSecurityBusy(false);
    }

    setShowChangePin(false);
    setNewPin('');
    setConfirmPin('');
    onProfileUpdated({ ...profile, passkey_configured: true });
    setSecurityFeedback({ error: false, text: '6-digit passkey updated cleanly.' });
  };

  const handleEnrollBiometric = async (e) => {
    e.preventDefault();
    if (securityBusy || !user) return;
    if (!PIN6_REGEX.test(bioVerifyPin)) {
      setSecurityFeedback({ error: true, text: 'Confirm your current 6-digit passkey first.' });
      return;
    }
    setSecurityBusy(true);
    setSecurityFeedback({ error: false, text: '' });

    const verifyPin = await signInWithPinPasskey(user.email, bioVerifyPin);
    if (!verifyPin.ok) {
      setSecurityBusy(false);
      setSecurityFeedback({ error: true, text: verifyPin.message });
      return;
    }

    const derived = await derivePinPassword(bioVerifyPin);
    const res = await enrollWebBiometricPasskey(user, profile?.username, derived);
    setSecurityBusy(false);
    if (!res.ok) {
      setSecurityFeedback({ error: true, text: res.message });
      return;
    }
    setShowEnableBio(false);
    setBioVerifyPin('');
    onProfileUpdated({ ...profile, biometric_enabled: true });
    setSecurityFeedback({
      error: false,
      text: `Biometric passkey linked exclusively to @${profile?.username || user.email}.`,
    });
  };

  const handleRemoveBiometric = async () => {
    if (securityBusy || !user) return;
    setSecurityBusy(true);
    const res = await removeWebBiometricPasskey(user);
    setSecurityBusy(false);
    if (!res.ok) {
      setSecurityFeedback({ error: true, text: res.message });
      return;
    }
    onProfileUpdated({ ...profile, biometric_enabled: false });
    setSecurityFeedback({ error: false, text: 'Biometric passkey removed from this account.' });
  };

  return (
    <section className="min-h-screen border-b border-[#0D0D0D]/10 bg-white pt-24 pb-20">
      <div className="mx-auto max-w-3xl px-4 sm:px-6 lg:px-8">
        <button
          type="button"
          onClick={() => onNavigateHome('')}
          className="mb-8 inline-flex items-center gap-2 rounded-full border border-[#0D0D0D]/12 bg-[#F6F6F4] px-4 py-2 text-xs font-semibold text-[#0D0D0D] transition-colors hover:border-[#0D0D0D]/25"
        >
          <ArrowLeft className="h-3.5 w-3.5" />
          <span>Back to Chit Chai Home</span>
        </button>

        <p className="font-mono text-xs font-semibold uppercase tracking-[0.18em] text-[#8A6500]">
          Account &amp; Passkey Security
        </p>
        <h1 className="mt-3 font-display text-3xl font-bold tracking-tight text-[#0D0D0D] sm:text-4xl">
          {user ? 'Your Chit Chai Profile' : 'Sign in with Email & Passkey'}
        </h1>

        {!user ? (
          <div className="mt-8 rounded-3xl border border-[#0D0D0D]/12 bg-[#F6F6F4] p-6 sm:p-8">
            <div className="flex items-center gap-3">
              <div className="flex h-11 w-11 items-center justify-center rounded-2xl border border-[#FFCC00]/60 bg-[#FFCC00]/20 text-[#8A6500]">
                <Mail className="h-5 w-5" />
              </div>
              <div>
                <h2 className="font-display text-lg font-semibold text-[#0D0D0D]">
                  No active Chit Chai session
                </h2>
                <p className="text-sm text-[#5A5A60]">
                  Enter your email or @username with your 6-digit passkey, or register a new email
                  with OTP verification.
                </p>
              </div>
            </div>
            <button
              type="button"
              onClick={onStartAuth}
              className="mt-6 inline-flex items-center justify-center rounded-xl bg-[#FFCC00] px-6 py-3.5 text-sm font-semibold text-[#0D0D0D] transition-colors hover:bg-[#ffd633]"
            >
              Sign In or Create Account
            </button>
          </div>
        ) : editingProfile || !profile?.profile_completed ? (
          <div className="mt-8 rounded-3xl border border-[#0D0D0D]/12 bg-[#F6F6F4] p-6 sm:p-8">
            <ProfileSetupForm
              user={user}
              initialProfile={profile}
              submitLabel={profile?.profile_completed ? 'Save Profile Changes' : 'Complete Profile Setup'}
              onSaved={(saved) => {
                setEditingProfile(false);
                if (onProfileUpdated) onProfileUpdated(saved);
              }}
              onCancel={profile?.profile_completed ? () => setEditingProfile(false) : undefined}
            />
          </div>
        ) : (
          <div className="mt-8 space-y-5">
            {/* Identity Summary */}
            <div className="rounded-3xl border border-[#0D0D0D]/15 bg-[#F6F6F4] p-6 sm:p-8">
              <div className="flex flex-wrap items-center justify-between gap-4">
                <div className="flex items-center gap-4">
                  <div
                    style={{ backgroundColor: avatarColor }}
                    className={`flex h-16 w-16 shrink-0 items-center justify-center rounded-full font-display text-xl font-bold ${
                      isYellowAvatar ? 'text-[#0D0D0D]' : 'text-white'
                    }`}
                  >
                    {getInitials(profile.full_name, profile.username)}
                  </div>
                  <div>
                    <h2 className="font-display text-2xl font-bold text-[#0D0D0D]">
                      {profile.full_name || 'Chit Chai Member'}
                    </h2>
                    <div className="font-mono text-sm font-semibold text-[#8A6500]">
                      @{profile.username}
                    </div>
                    <div className="mt-1 inline-flex items-center gap-1.5 font-mono text-xs text-emerald-700">
                      <CheckCircle2 className="h-3.5 w-3.5" />
                      <span>Verified {profile.email || user.email}</span>
                    </div>
                  </div>
                </div>

                <div className="flex flex-wrap gap-2">
                  <button
                    type="button"
                    onClick={() => setEditingProfile(true)}
                    className="inline-flex items-center gap-2 rounded-full bg-[#FFCC00] px-5 py-2.5 text-xs font-semibold text-[#0D0D0D] hover:bg-[#ffd633]"
                  >
                    <Edit3 className="h-3.5 w-3.5" />
                    <span>Edit Profile</span>
                  </button>
                  <button
                    type="button"
                    onClick={onSignOut}
                    className="inline-flex items-center gap-2 rounded-full border border-red-200 bg-white px-4 py-2.5 text-xs font-semibold text-red-600 hover:bg-red-50"
                  >
                    <LogOut className="h-3.5 w-3.5" />
                    <span>Sign Out</span>
                  </button>
                </div>
              </div>

              {profile.bio && (
                <p className="mt-5 text-sm leading-relaxed text-[#0D0D0D]/90 sm:text-base">
                  {profile.bio}
                </p>
              )}

              <div className="mt-6 grid grid-cols-1 gap-3 sm:grid-cols-2">
                <div className="rounded-2xl border border-[#0D0D0D]/10 bg-white p-4">
                  <div className="flex items-center gap-1.5 font-mono text-[10px] font-semibold uppercase tracking-wider text-[#5A5A60]">
                    <MapPin className="h-3.5 w-3.5 text-[#8A6500]" />
                    <span>Broad Metro Zone</span>
                  </div>
                  <div className="mt-1 font-display text-base font-semibold text-[#0D0D0D]">
                    {profile.city || 'Not specified'}
                  </div>
                </div>

                <div className="rounded-2xl border border-[#0D0D0D]/10 bg-white p-4">
                  <div className="flex items-center gap-1.5 font-mono text-[10px] font-semibold uppercase tracking-wider text-[#5A5A60]">
                    <ShieldCheck className="h-3.5 w-3.5 text-[#8A6500]" />
                    <span>Default Stall Identity</span>
                  </div>
                  <div className="mt-1 font-display text-base font-semibold capitalize text-[#0D0D0D]">
                    {profile.identity_mode || 'public'}
                    {profile.identity_mode !== 'public' && profile.anon_alias
                      ? ` · ${profile.anon_alias}`
                      : ''}
                  </div>
                </div>
              </div>

              {Array.isArray(profile.interests) && profile.interests.length > 0 && (
                <div className="mt-5 border-t border-[#0D0D0D]/10 pt-4">
                  <div className="mb-2 font-mono text-[10px] font-semibold uppercase tracking-wider text-[#5A5A60]">
                    Stall Interests
                  </div>
                  <div className="flex flex-wrap gap-2">
                    {profile.interests.map((tag) => (
                      <span
                        key={tag}
                        className="rounded-full border border-[#FFCC00]/65 bg-[#FFCC00]/20 px-3 py-1 font-mono text-xs font-semibold text-[#8A6500]"
                      >
                        {tag}
                      </span>
                    ))}
                  </div>
                </div>
              )}
            </div>

            {/* Passkey & Optional Biometric Card */}
            <div className="rounded-3xl border border-[#0D0D0D]/12 bg-[#F6F6F4] p-6 sm:p-8">
              <h3 className="font-display text-xl font-bold text-[#0D0D0D]">
                Passkeys &amp; Biometric Unlock
              </h3>
              <p className="mt-1 text-xs text-[#5A5A60]">
                A single device biometric passkey can only be linked to one Chit Chai account.
              </p>

              <div className="mt-5 space-y-3">
                {/* 6-digit PIN passkey row */}
                <div className="rounded-2xl border border-[#0D0D0D]/10 bg-white p-4">
                  <div className="flex items-center justify-between gap-3">
                    <div className="flex items-center gap-2.5">
                      <KeyRound className="h-4 w-4 text-[#8A6500]" />
                      <div>
                        <div className="text-sm font-semibold text-[#0D0D0D]">
                          6-Digit PIN Passkey
                        </div>
                        <div className="font-mono text-xs text-emerald-700">
                          {profile.passkey_configured ? 'Active' : 'Not configured'}
                        </div>
                      </div>
                    </div>
                    <button
                      type="button"
                      onClick={() => {
                        setShowChangePin((v) => !v);
                        setSecurityFeedback({ error: false, text: '' });
                      }}
                      className="text-xs font-semibold text-[#8A6500] hover:underline"
                    >
                      {showChangePin ? 'Cancel' : 'Change PIN'}
                    </button>
                  </div>

                  {showChangePin && (
                    <form onSubmit={handleSaveNewPin} className="mt-4 space-y-3 border-t border-[#0D0D0D]/8 pt-4">
                      <div className="grid grid-cols-1 gap-2.5 sm:grid-cols-2">
                        <input
                          type="password"
                          inputMode="numeric"
                          maxLength={6}
                          value={newPin}
                          onChange={(e) => setNewPin(e.target.value.replace(/\D/g, '').slice(0, 6))}
                          placeholder="New 6-digit PIN"
                          className="rounded-xl border border-[#0D0D0D]/12 bg-[#F6F6F4] px-3.5 py-2.5 font-mono text-sm tracking-widest text-[#0D0D0D] focus:border-[#FFCC00] focus:outline-none"
                        />
                        <input
                          type="password"
                          inputMode="numeric"
                          maxLength={6}
                          value={confirmPin}
                          onChange={(e) => setConfirmPin(e.target.value.replace(/\D/g, '').slice(0, 6))}
                          placeholder="Confirm 6-digit PIN"
                          className="rounded-xl border border-[#0D0D0D]/12 bg-[#F6F6F4] px-3.5 py-2.5 font-mono text-sm tracking-widest text-[#0D0D0D] focus:border-[#FFCC00] focus:outline-none"
                        />
                      </div>
                      <button
                        type="submit"
                        disabled={securityBusy}
                        className="inline-flex items-center gap-2 rounded-xl bg-[#FFCC00] px-4 py-2.5 text-xs font-semibold text-[#0D0D0D] hover:bg-[#ffd633] disabled:opacity-60"
                      >
                        {securityBusy && <Loader2 className="h-3.5 w-3.5 animate-spin" />}
                        <span>Save New 6-Digit Passkey</span>
                      </button>
                    </form>
                  )}
                </div>

                {/* Biometric row */}
                <div className="rounded-2xl border border-[#0D0D0D]/10 bg-white p-4">
                  <div className="flex flex-wrap items-center justify-between gap-3">
                    <div className="flex items-center gap-2.5">
                      <Fingerprint className="h-5 w-5 text-[#8A6500]" />
                      <div>
                        <div className="text-sm font-semibold text-[#0D0D0D]">
                          Fingerprint / Biometric Passkey (Optional)
                        </div>
                        <div className="font-mono text-xs text-[#5A5A60]">
                          {bioBoundHere ? (
                            <span className="text-emerald-700">
                              Active · Bound exclusively to @{profile.username}
                            </span>
                          ) : bioBoundOther ? (
                            <span className="text-red-600">
                              Unavailable · Bound to @
                              {localVault?.username || localVault?.email} on this device
                            </span>
                          ) : !webBioSupported ? (
                            'Unavailable in this browser (use Android app or supported Chrome/Safari biometric)'
                          ) : (
                            'Not linked on this browser'
                          )}
                        </div>
                      </div>
                    </div>

                    {bioBoundHere ? (
                      <button
                        type="button"
                        disabled={securityBusy}
                        onClick={handleRemoveBiometric}
                        className="rounded-xl border border-[#0D0D0D]/15 bg-[#F6F6F4] px-3.5 py-2 text-xs font-semibold text-[#0D0D0D] hover:border-red-300 hover:text-red-600"
                      >
                        Remove Biometric
                      </button>
                    ) : !bioBoundOther && webBioSupported ? (
                      <button
                        type="button"
                        onClick={() => {
                          setShowEnableBio((v) => !v);
                          setSecurityFeedback({ error: false, text: '' });
                        }}
                        className="text-xs font-semibold text-[#8A6500] hover:underline"
                      >
                        {showEnableBio ? 'Cancel' : 'Enable Biometric'}
                      </button>
                    ) : null}
                  </div>

                  {showEnableBio && !bioBoundHere && !bioBoundOther && webBioSupported && (
                    <form
                      onSubmit={handleEnrollBiometric}
                      className="mt-4 flex flex-col gap-2.5 border-t border-[#0D0D0D]/8 pt-4 sm:flex-row"
                    >
                      <input
                        type="password"
                        inputMode="numeric"
                        maxLength={6}
                        value={bioVerifyPin}
                        onChange={(e) => setBioVerifyPin(e.target.value.replace(/\D/g, '').slice(0, 6))}
                        placeholder="Confirm current 6-digit PIN"
                        className="flex-1 rounded-xl border border-[#0D0D0D]/12 bg-[#F6F6F4] px-3.5 py-2.5 font-mono text-sm tracking-widest text-[#0D0D0D] focus:border-[#FFCC00] focus:outline-none"
                      />
                      <button
                        type="submit"
                        disabled={securityBusy}
                        className="inline-flex items-center justify-center gap-2 rounded-xl bg-[#FFCC00] px-4 py-2.5 text-xs font-semibold text-[#0D0D0D] hover:bg-[#ffd633]"
                      >
                        {securityBusy && <Loader2 className="h-3.5 w-3.5 animate-spin" />}
                        <span>Verify Biometric &amp; Link</span>
                      </button>
                    </form>
                  )}
                </div>
              </div>

              {securityFeedback.text && (
                <p
                  className={`mt-3 text-xs font-medium ${
                    securityFeedback.error ? 'text-red-600' : 'text-emerald-700'
                  }`}
                >
                  {securityFeedback.text}
                </p>
              )}
            </div>
          </div>
        )}
      </div>
    </section>
  );
}
