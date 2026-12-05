import React, { useState } from 'react';
import {
  ArrowLeft,
  CheckCircle2,
  Edit3,
  LogOut,
  MapPin,
  Phone,
  ShieldCheck,
} from 'lucide-react';
import { ProfileSetupForm } from './ProfileSetupForm';
import { formatDisplayPhone } from '../lib/authProfile';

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
  const [editing, setEditing] = useState(false);

  const user = session?.user;
  const avatarColor = profile?.avatar_color || '#FFCC00';
  const isYellowAvatar = avatarColor.toUpperCase() === '#FFCC00';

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
          Account &amp; Identity
        </p>
        <h1 className="mt-3 font-display text-3xl font-bold tracking-tight text-[#0D0D0D] sm:text-4xl">
          {user ? 'Your Chit Chai Profile' : 'Sign in to manage your profile'}
        </h1>

        {!user ? (
          <div className="mt-8 rounded-3xl border border-[#0D0D0D]/12 bg-[#F6F6F4] p-6 sm:p-8">
            <div className="flex items-center gap-3">
              <div className="flex h-11 w-11 items-center justify-center rounded-2xl border border-[#FFCC00]/60 bg-[#FFCC00]/20 text-[#8A6500]">
                <Phone className="h-5 w-5" />
              </div>
              <div>
                <h2 className="font-display text-lg font-semibold text-[#0D0D0D]">
                  No active mobile session
                </h2>
                <p className="text-sm text-[#5A5A60]">
                  Verify your phone number via OTP to claim your @username and set up your Stall
                  profile.
                </p>
              </div>
            </div>
            <button
              type="button"
              onClick={onStartAuth}
              className="mt-6 inline-flex items-center justify-center rounded-xl bg-[#FFCC00] px-6 py-3.5 text-sm font-semibold text-[#0D0D0D] transition-colors hover:bg-[#ffd633]"
            >
              Sign Up / Log In with Mobile OTP
            </button>
          </div>
        ) : editing || !profile?.profile_completed ? (
          <div className="mt-8 rounded-3xl border border-[#0D0D0D]/12 bg-[#F6F6F4] p-6 sm:p-8">
            <ProfileSetupForm
              user={user}
              initialProfile={profile}
              submitLabel={profile?.profile_completed ? 'Save Profile Changes' : 'Complete Profile Setup'}
              onSaved={(saved) => {
                setEditing(false);
                if (onProfileUpdated) onProfileUpdated(saved);
              }}
              onCancel={profile?.profile_completed ? () => setEditing(false) : undefined}
            />
          </div>
        ) : (
          <div className="mt-8 space-y-5">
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
                      <span>Verified {formatDisplayPhone(profile.phone || user.phone)}</span>
                    </div>
                  </div>
                </div>

                <div className="flex flex-wrap gap-2">
                  <button
                    type="button"
                    onClick={() => setEditing(true)}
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
          </div>
        )}
      </div>
    </section>
  );
}
