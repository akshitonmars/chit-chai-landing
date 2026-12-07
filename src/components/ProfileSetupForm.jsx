import React, { useEffect, useState } from 'react';
import { AtSign, Check, Loader2, MapPin, ShieldCheck, User } from 'lucide-react';
import {
  AVATAR_SWATCHES,
  IDENTITY_MODES,
  INTEREST_OPTIONS,
  USERNAME_REGEX,
  checkUsernameAvailability,
  saveUserProfile,
} from '../lib/authProfile';

function getInitials(name, handle) {
  const parts = String(name || '').trim().split(/\s+/).filter(Boolean);
  if (parts.length >= 2) return `${parts[0][0]}${parts[1][0]}`.toUpperCase();
  if (parts.length === 1) return parts[0].slice(0, 2).toUpperCase();
  if (handle) return String(handle).slice(0, 2).toUpperCase();
  return 'CC';
}

export function ProfileSetupForm({
  user,
  initialProfile,
  submitLabel = 'Save Profile & Continue',
  onSaved,
  onCancel,
}) {
  const [fullName, setFullName] = useState(initialProfile?.full_name || '');
  const [username, setUsername] = useState(initialProfile?.username || '');
  const [city, setCity] = useState(initialProfile?.city || '');
  const [bio, setBio] = useState(initialProfile?.bio || '');
  const [identityMode, setIdentityMode] = useState(initialProfile?.identity_mode || 'public');
  const [anonAlias, setAnonAlias] = useState(initialProfile?.anon_alias || '');
  const [interests, setInterests] = useState(
    Array.isArray(initialProfile?.interests) ? initialProfile.interests : []
  );
  const [avatarColor, setAvatarColor] = useState(initialProfile?.avatar_color || '#FFCC00');

  const [checkingHandle, setCheckingHandle] = useState(false);
  const [handleStatus, setHandleStatus] = useState({ state: 'idle', message: '' });
  const [saving, setSaving] = useState(false);
  const [errorMsg, setErrorMsg] = useState('');

  useEffect(() => {
    setFullName(initialProfile?.full_name || '');
    setUsername(initialProfile?.username || '');
    setCity(initialProfile?.city || '');
    setBio(initialProfile?.bio || '');
    setIdentityMode(initialProfile?.identity_mode || 'public');
    setAnonAlias(initialProfile?.anon_alias || '');
    setInterests(Array.isArray(initialProfile?.interests) ? initialProfile.interests : []);
    setAvatarColor(initialProfile?.avatar_color || '#FFCC00');
  }, [initialProfile]);

  const handleToggleInterest = (tag) => {
    setInterests((prev) =>
      prev.includes(tag) ? prev.filter((item) => item !== tag) : [...prev, tag]
    );
  };

  const handleCheckUsername = async () => {
    setCheckingHandle(true);
    setHandleStatus({ state: 'idle', message: '' });
    const res = await checkUsernameAvailability(username);
    setCheckingHandle(false);
    if (!res.ok) {
      setHandleStatus({ state: 'error', message: res.message });
      return;
    }
    setHandleStatus({
      state: res.available ? 'available' : 'taken',
      message: res.available ? `@${username} is available` : `@${username} is already taken`,
    });
  };

  const handleSubmit = async (e) => {
    e.preventDefault();
    if (saving) return;

    const cleanName = fullName.trim();
    const cleanHandle = username.trim().toLowerCase();

    if (cleanName.length < 2) {
      setErrorMsg('Please enter your display name (at least 2 characters).');
      return;
    }
    if (!USERNAME_REGEX.test(cleanHandle)) {
      setErrorMsg('Handle must be 3–24 lowercase letters, numbers, or underscores.');
      return;
    }
    if (!city.trim()) {
      setErrorMsg('Add your broad city or metro zone (e.g. Chandigarh).');
      return;
    }
    if ((identityMode === 'hybrid' || identityMode === 'anonymous') && anonAlias.trim().length < 2) {
      setErrorMsg('Add an anonymous alias to use in anonymous Stall mode.');
      return;
    }

    setSaving(true);
    setErrorMsg('');

    const res = await saveUserProfile(user, {
      email: initialProfile?.email || user?.email,
      full_name: cleanName,
      username: cleanHandle,
      bio,
      city,
      identity_mode: identityMode,
      anon_alias: anonAlias,
      interests,
      avatar_color: avatarColor,
    });

    setSaving(false);
    if (!res.ok) {
      setErrorMsg(res.message);
      return;
    }
    if (onSaved) onSaved(res.profile);
  };

  const isYellowAvatar = avatarColor.toUpperCase() === '#FFCC00';
  const verifiedEmail = user?.email || initialProfile?.email || '';

  return (
    <form onSubmit={handleSubmit} className="space-y-5">
      {/* Live Avatar & Handle Preview */}
      <div className="rounded-2xl border border-[#0D0D0D]/12 bg-white p-4">
        <div className="flex items-center gap-3.5">
          <div
            style={{ backgroundColor: avatarColor }}
            className={`flex h-14 w-14 shrink-0 items-center justify-center rounded-full font-display text-lg font-bold ${
              isYellowAvatar ? 'text-[#0D0D0D]' : 'text-white'
            }`}
          >
            {getInitials(fullName, username)}
          </div>
          <div className="min-w-0 flex-1">
            <div className="truncate font-display text-base font-bold text-[#0D0D0D]">
              {fullName.trim() || 'Your Display Name'}
            </div>
            <div className="truncate font-mono text-xs font-semibold text-[#8A6500]">
              {username.trim() ? `@${username.trim().toLowerCase()}` : '@your_handle'}
              {city.trim() ? ` · ${city.trim()}` : ''}
            </div>
            <div className="mt-0.5 truncate font-mono text-[11px] text-[#5A5A60]">
              Verified: {verifiedEmail}
            </div>
          </div>
        </div>

        <div className="mt-3.5 flex flex-wrap items-center gap-2 border-t border-[#0D0D0D]/8 pt-3">
          <span className="mr-1 font-mono text-[10px] font-semibold uppercase tracking-wider text-[#5A5A60]">
            Avatar color
          </span>
          {AVATAR_SWATCHES.map((hex) => {
            const active = avatarColor.toUpperCase() === hex.toUpperCase();
            const darkTick = hex.toUpperCase() === '#FFCC00';
            return (
              <button
                key={hex}
                type="button"
                onClick={() => setAvatarColor(hex)}
                aria-label={`Select avatar color ${hex}`}
                style={{ backgroundColor: hex }}
                className={`flex h-7 w-7 items-center justify-center rounded-full transition-transform ${
                  active ? 'scale-110 ring-2 ring-[#0D0D0D] ring-offset-2 ring-offset-white' : 'opacity-85 hover:opacity-100'
                }`}
              >
                {active && (
                  <Check className={`h-3.5 w-3.5 ${darkTick ? 'text-[#0D0D0D]' : 'text-white'}`} />
                )}
              </button>
            );
          })}
        </div>
      </div>

      {/* Display Name & Unique @username */}
      <div className="grid grid-cols-1 gap-3.5 sm:grid-cols-2">
        <div>
          <label className="mb-1.5 block font-mono text-[10px] font-semibold uppercase tracking-wider text-[#5A5A60]">
            Display Name
          </label>
          <div className="flex items-center rounded-xl border border-[#0D0D0D]/12 bg-white px-3 py-2.5 focus-within:border-[#FFCC00]">
            <User className="mr-2 h-4 w-4 shrink-0 text-[#5A5A60]" />
            <input
              type="text"
              value={fullName}
              onChange={(e) => {
                setFullName(e.target.value.slice(0, 40));
                setErrorMsg('');
              }}
              placeholder="Kabir Malhotra"
              className="w-full bg-transparent text-sm text-[#0D0D0D] placeholder-[#5A5A60]/55 focus:outline-none"
            />
          </div>
        </div>

        <div>
          <label className="mb-1.5 block font-mono text-[10px] font-semibold uppercase tracking-wider text-[#5A5A60]">
            Unique Handle
          </label>
          <div className="flex items-center rounded-xl border border-[#0D0D0D]/12 bg-white px-3 py-2.5 focus-within:border-[#FFCC00]">
            <AtSign className="mr-1.5 h-4 w-4 shrink-0 text-[#5A5A60]" />
            <input
              type="text"
              value={username}
              onChange={(e) => {
                setUsername(e.target.value.toLowerCase().replace(/[^a-z0-9_]/g, '').slice(0, 24));
                setHandleStatus({ state: 'idle', message: '' });
                setErrorMsg('');
              }}
              placeholder="kabir_m"
              className="w-full bg-transparent font-mono text-sm text-[#0D0D0D] placeholder-[#5A5A60]/55 focus:outline-none"
            />
            <button
              type="button"
              disabled={checkingHandle || username.length < 3}
              onClick={handleCheckUsername}
              className="ml-2 shrink-0 font-mono text-[11px] font-semibold text-[#8A6500] disabled:opacity-40 hover:underline"
            >
              {checkingHandle ? '...' : 'Check'}
            </button>
          </div>
          {handleStatus.message && (
            <p
              className={`mt-1 font-mono text-[11px] ${
                handleStatus.state === 'available'
                  ? 'text-emerald-700'
                  : handleStatus.state === 'taken' || handleStatus.state === 'error'
                    ? 'text-red-600'
                    : 'text-[#5A5A60]'
              }`}
            >
              {handleStatus.message}
            </p>
          )}
        </div>
      </div>

      {/* Broad Metro Zone */}
      <div>
        <label className="mb-1.5 block font-mono text-[10px] font-semibold uppercase tracking-wider text-[#5A5A60]">
          Broad Metro Zone / City (No Exact GPS)
        </label>
        <div className="flex items-center rounded-xl border border-[#0D0D0D]/12 bg-white px-3 py-2.5 focus-within:border-[#FFCC00]">
          <MapPin className="mr-2 h-4 w-4 shrink-0 text-[#8A6500]" />
          <input
            type="text"
            value={city}
            onChange={(e) => {
              setCity(e.target.value.slice(0, 40));
              setErrorMsg('');
            }}
            placeholder="Chandigarh / South Bengaluru"
            className="w-full bg-transparent text-sm text-[#0D0D0D] placeholder-[#5A5A60]/55 focus:outline-none"
          />
        </div>
      </div>

      {/* Bio */}
      <div>
        <label className="mb-1.5 flex items-center justify-between font-mono text-[10px] font-semibold uppercase tracking-wider text-[#5A5A60]">
          <span>Short Bio</span>
          <span>{bio.length}/160</span>
        </label>
        <textarea
          rows={2}
          value={bio}
          onChange={(e) => setBio(e.target.value.slice(0, 160))}
          placeholder="Weekend drives, chai spots & building software..."
          className="w-full rounded-xl border border-[#0D0D0D]/12 bg-white px-3.5 py-2.5 text-sm text-[#0D0D0D] placeholder-[#5A5A60]/55 focus:border-[#FFCC00] focus:outline-none"
        />
      </div>

      {/* Identity Preference */}
      <div>
        <span className="mb-2 flex items-center gap-1.5 font-mono text-[10px] font-semibold uppercase tracking-wider text-[#5A5A60]">
          <ShieldCheck className="h-3.5 w-3.5 text-[#8A6500]" />
          Default Stall Identity Mode
        </span>
        <div className="grid grid-cols-1 gap-2 sm:grid-cols-3">
          {IDENTITY_MODES.map((mode) => {
            const active = identityMode === mode.id;
            return (
              <button
                key={mode.id}
                type="button"
                onClick={() => {
                  setIdentityMode(mode.id);
                  setErrorMsg('');
                }}
                className={`rounded-xl border p-3 text-left transition-colors ${
                  active
                    ? 'border-[#FFCC00] bg-[#FFCC00]/20 text-[#0D0D0D]'
                    : 'border-[#0D0D0D]/10 bg-white text-[#5A5A60] hover:border-[#0D0D0D]/25'
                }`}
              >
                <div className="text-xs font-semibold text-[#0D0D0D]">{mode.label}</div>
                <div className="mt-1 text-[11px] leading-snug text-[#5A5A60]">{mode.subtitle}</div>
              </button>
            );
          })}
        </div>

        {(identityMode === 'hybrid' || identityMode === 'anonymous') && (
          <div className="mt-3">
            <label className="mb-1.5 block font-mono text-[10px] font-semibold uppercase tracking-wider text-[#5A5A60]">
              Anonymous Stall Alias
            </label>
            <input
              type="text"
              value={anonAlias}
              onChange={(e) => {
                setAnonAlias(e.target.value.replace(/[^a-zA-Z0-9_ ]/g, '').slice(0, 28));
                setErrorMsg('');
              }}
              placeholder="midnight_wrench"
              className="w-full rounded-xl border border-[#0D0D0D]/12 bg-white px-3.5 py-2.5 text-sm text-[#0D0D0D] placeholder-[#5A5A60]/55 focus:border-[#FFCC00] focus:outline-none"
            />
          </div>
        )}
      </div>

      {/* Interests */}
      <div>
        <span className="mb-2 block font-mono text-[10px] font-semibold uppercase tracking-wider text-[#5A5A60]">
          Community Interests
        </span>
        <div className="grid grid-cols-2 gap-2">
          {INTEREST_OPTIONS.map((tag) => {
            const active = interests.includes(tag);
            return (
              <button
                key={tag}
                type="button"
                onClick={() => handleToggleInterest(tag)}
                className={`rounded-xl border px-3 py-2 text-left text-xs font-medium transition-colors ${
                  active
                    ? 'border-[#FFCC00] bg-[#FFCC00]/20 font-semibold text-[#0D0D0D]'
                    : 'border-[#0D0D0D]/10 bg-white text-[#5A5A60] hover:border-[#0D0D0D]/25 hover:text-[#0D0D0D]'
                }`}
              >
                {tag}
              </button>
            );
          })}
        </div>
      </div>

      {errorMsg && <p className="text-xs font-medium text-red-600">{errorMsg}</p>}

      <div className="flex flex-col gap-2 sm:flex-row">
        <button
          type="submit"
          disabled={saving}
          className="inline-flex flex-1 items-center justify-center gap-2 rounded-xl bg-[#FFCC00] px-5 py-3.5 text-sm font-semibold text-[#0D0D0D] transition-colors hover:bg-[#FFD633] disabled:opacity-60"
        >
          {saving && <Loader2 className="h-4 w-4 animate-spin" />}
          <span>{saving ? 'Saving to Supabase...' : submitLabel}</span>
        </button>

        {onCancel && (
          <button
            type="button"
            onClick={onCancel}
            className="rounded-xl border border-[#0D0D0D]/15 bg-white px-5 py-3 text-xs font-semibold text-[#5A5A60] hover:border-[#0D0D0D]/30 hover:text-[#0D0D0D]"
          >
            Cancel
          </button>
        )}
      </div>
    </form>
  );
}
