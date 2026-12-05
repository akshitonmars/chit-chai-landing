import { supabase } from './supabase';

export const USERNAME_REGEX = /^[a-z0-9_]{3,24}$/;

export const COUNTRY_CODES = ['+91', '+1', '+44', '+65'];

export const TEST_PHONE_PRESETS = [
  { countryCode: '+91', digits: '9876543210', label: '+91 98765 43210' },
  { countryCode: '+1', digits: '5555550100', label: '+1 555 555 0100' },
];

export const INTEREST_OPTIONS = [
  'Tech & Builders',
  'Cars & Motorsport',
  'Local Meetups',
  'Founders & Indie',
  'Photography',
  'Music & Vinyl',
  'Design',
  'Sports & Running',
];

export const IDENTITY_MODES = [
  {
    id: 'public',
    label: 'Public Profile',
    subtitle: 'Join Stalls with your verified name & @handle',
  },
  {
    id: 'hybrid',
    label: 'Hybrid per Stall',
    subtitle: 'Choose public or anonymous alias on each Stall',
  },
  {
    id: 'anonymous',
    label: 'Anonymous First',
    subtitle: 'Use your anonymous alias by default in public Stalls',
  },
];

export const AVATAR_SWATCHES = [
  '#FFCC00',
  '#0D0D0D',
  '#15803D',
  '#2563EB',
  '#EA580C',
  '#7C3AED',
];

export function formatE164Phone(countryCode, rawDigits) {
  const code = String(countryCode || '').replace(/\D/g, '');
  const digits = String(rawDigits || '').replace(/\D/g, '');
  return `+${code}${digits}`;
}

export function formatDisplayPhone(rawPhone) {
  const clean = String(rawPhone || '').trim();
  if (!clean) return '';
  return clean.startsWith('+') ? clean : `+${clean}`;
}

export function isConfiguredTestPhone(e164Phone) {
  const digits = String(e164Phone || '').replace(/\D/g, '');
  return digits === '919876543210' || digits === '15555550100';
}

export function classifyOtpError(error) {
  const msg = String(error?.message || error?.error_description || '').trim();
  const code = String(error?.code || '').trim();
  const lower = `${msg} ${code}`.toLowerCase();

  if (lower.includes('unable to get sms provider') || lower.includes('sms_send_failed')) {
    return {
      kind: 'sms_provider_unavailable',
      message:
        'Live carrier SMS delivery is awaiting Twilio configuration in Supabase Auth. Select one of the test mobile numbers below (OTP: 123456) to verify the full Supabase OTP & Profile flow right now.',
    };
  }
  if (lower.includes('otp_disabled') || lower.includes('signups not allowed')) {
    return {
      kind: 'account_not_found',
      message:
        'No Chit Chai account is registered with that mobile number yet. Switch to Sign Up to create one.',
    };
  }
  return {
    kind: 'error',
    message: msg || 'Unable to process mobile verification right now.',
  };
}

export async function sendPhoneOtp(e164Phone, isSignUp) {
  if (!supabase) {
    return { ok: false, kind: 'error', message: 'Supabase client is not configured.' };
  }
  const { error } = await supabase.auth.signInWithOtp({
    phone: e164Phone,
    options: {
      shouldCreateUser: Boolean(isSignUp),
    },
  });
  if (error) {
    return { ok: false, ...classifyOtpError(error) };
  }
  return { ok: true };
}

export async function verifyPhoneOtp(e164Phone, otpCode) {
  if (!supabase) {
    return { ok: false, message: 'Supabase client is not configured.' };
  }
  const { data, error } = await supabase.auth.verifyOtp({
    phone: e164Phone,
    token: String(otpCode || '').trim(),
    type: 'sms',
  });
  if (error || !data?.session) {
    return {
      ok: false,
      message: error?.message || 'Invalid or expired 6-digit OTP code.',
    };
  }
  return { ok: true, session: data.session, user: data.user };
}

export async function fetchUserProfile(user) {
  if (!supabase || !user?.id) return null;
  const { data, error } = await supabase
    .from('profiles')
    .select('*')
    .eq('id', user.id)
    .maybeSingle();

  if (error) {
    return {
      id: user.id,
      phone: formatDisplayPhone(user.phone),
      full_name: '',
      username: '',
      bio: '',
      city: '',
      identity_mode: 'public',
      anon_alias: '',
      interests: [],
      avatar_color: '#FFCC00',
      profile_completed: false,
    };
  }

  return (
    data || {
      id: user.id,
      phone: formatDisplayPhone(user.phone),
      full_name: '',
      username: '',
      bio: '',
      city: '',
      identity_mode: 'public',
      anon_alias: '',
      interests: [],
      avatar_color: '#FFCC00',
      profile_completed: false,
    }
  );
}

export async function checkUsernameAvailability(desiredUsername) {
  if (!supabase) return { ok: false, message: 'Supabase is not configured.' };
  const clean = String(desiredUsername || '').trim().toLowerCase();
  if (!USERNAME_REGEX.test(clean)) {
    return { ok: false, message: 'Use 3–24 lowercase letters, numbers, or underscores.' };
  }
  const { data, error } = await supabase.rpc('is_username_available', {
    desired_username: clean,
  });
  if (error) {
    return { ok: false, message: error.message || 'Could not check handle availability.' };
  }
  return { ok: true, available: Boolean(data) };
}

export async function saveUserProfile(user, draft) {
  if (!supabase || !user?.id) {
    return { ok: false, message: 'Not authenticated.' };
  }
  const cleanHandle = String(draft.username || '').trim().toLowerCase();
  const payload = {
    id: user.id,
    phone: String(user.phone || draft.phone || '').replace(/\D/g, ''),
    full_name: String(draft.full_name || '').trim(),
    username: cleanHandle || null,
    bio: String(draft.bio || '').trim(),
    city: String(draft.city || '').trim(),
    identity_mode: draft.identity_mode || 'public',
    anon_alias: String(draft.anon_alias || '').trim(),
    interests: Array.isArray(draft.interests) ? draft.interests : [],
    avatar_color: draft.avatar_color || '#FFCC00',
    profile_completed: true,
  };

  const { data, error } = await supabase
    .from('profiles')
    .upsert(payload, { onConflict: 'id' })
    .select()
    .single();

  if (error) {
    if (error.code === '23505') {
      return { ok: false, message: 'That @username is already taken. Try another one.' };
    }
    return { ok: false, message: error.message || 'Unable to save profile.' };
  }
  return { ok: true, profile: data };
}
