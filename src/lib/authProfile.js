import { supabase } from './supabase';

export const EMAIL_REGEX = /^[^\s@]+@[^\s@]+\.[^\s@]+$/;
export const PIN6_REGEX = /^\d{6}$/;
export const USERNAME_REGEX = /^[a-z0-9_]{3,24}$/;

const BIO_VAULT_KEY = 'chitchai_web_biometric_vault';
const BIO_DEVICE_ID_KEY = 'chitchai_web_device_id';
const BIO_SECRET_FALLBACK_PREFIX = 'chitchai_bio_secret_';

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

// Compact pure-JS SHA-256 fallback only when crypto.subtle is unavailable (e.g. insecure LAN HTTP)
function sha256FallbackHex(ascii) {
  function rightRotate(value, amount) {
    return (value >>> amount) | (value << (32 - amount));
  }
  const mathPow = Math.pow;
  const maxWord = mathPow(2, 32);
  let result = '';
  const words = [];
  const asciiBitLength = ascii.length * 8;
  const hash = [];
  const k = [];
  let primeCounter = 0;
  const isComposite = {};
  for (let candidate = 2; primeCounter < 64; candidate++) {
    if (!isComposite[candidate]) {
      for (let i = 0; i < 313; i += candidate) isComposite[i] = candidate;
      hash[primeCounter] = (mathPow(candidate, 0.5) * maxWord) | 0;
      k[primeCounter++] = (mathPow(candidate, 1 / 3) * maxWord) | 0;
    }
  }
  ascii += '\x80';
  while ((ascii.length % 64) - 56) ascii += '\x00';
  for (let i = 0; i < ascii.length; i++) {
    const j = ascii.charCodeAt(i);
    words[i >> 2] |= j << (((3 - i) % 4) * 8);
  }
  words[words.length] = (asciiBitLength / maxWord) | 0;
  words[words.length] = asciiBitLength;
  for (let j = 0; j < words.length; ) {
    const w = words.slice(j, (j += 16));
    const oldHash = hash.slice(0);
    for (let i = 0; i < 64; i++) {
      const w15 = w[i - 15];
      const w2 = w[i - 2];
      const a = hash[0];
      const e = hash[4];
      const temp1 =
        hash[7] +
        (rightRotate(e, 6) ^ rightRotate(e, 11) ^ rightRotate(e, 25)) +
        ((e & hash[5]) ^ (~e & hash[6])) +
        k[i] +
        (w[i] =
          i < 16
            ? w[i]
            : (w[i - 16] +
                (rightRotate(w15, 7) ^ rightRotate(w15, 18) ^ (w15 >>> 3)) +
                w[i - 7] +
                (rightRotate(w2, 17) ^ rightRotate(w2, 19) ^ (w2 >>> 10))) |
              0);
      const temp2 =
        (rightRotate(a, 2) ^ rightRotate(a, 13) ^ rightRotate(a, 22)) +
        ((a & hash[1]) ^ (a & hash[2]) ^ (hash[1] & hash[2]));
      hash[7] = hash[6];
      hash[6] = hash[5];
      hash[5] = hash[4];
      hash[4] = (hash[3] + temp1) | 0;
      hash[3] = hash[2];
      hash[2] = hash[1];
      hash[1] = hash[0];
      hash[0] = (temp1 + temp2) | 0;
    }
    for (let i = 0; i < 8; i++) hash[i] = (hash[i] + oldHash[i]) | 0;
  }
  for (let i = 0; i < 8; i++) {
    for (let j = 3; j + 1; j--) {
      const b = (hash[i] >> (j * 8)) & 255;
      result += (b < 16 ? '0' : '') + b.toString(16);
    }
  }
  return result;
}

export async function sha256Hex(input) {
  const text = String(input || '');
  if (typeof window !== 'undefined' && window.crypto?.subtle) {
    const bytes = new TextEncoder().encode(text);
    const digest = await window.crypto.subtle.digest('SHA-256', bytes);
    return Array.from(new Uint8Array(digest))
      .map((b) => b.toString(16).padStart(2, '0'))
      .join('');
  }
  const utf8Binary = unescape(encodeURIComponent(text));
  return sha256FallbackHex(utf8Binary);
}

/**
 * Matches Android's `AuthProfileClient.derivePinPassword` byte-for-byte
 * so 6-digit passkeys work seamlessly across Android and Web.
 */
export async function derivePinPassword(pin6) {
  const hash = await sha256Hex(`chitchai-passkey-v1:${String(pin6 || '').trim()}`);
  return `CcPin1_${hash.slice(0, 48)}`;
}

export async function resolveLoginAccount(identifier) {
  if (!supabase) {
    return { ok: false, message: 'Supabase client is not configured.' };
  }
  const { data, error } = await supabase.rpc('resolve_login_account', {
    identifier: String(identifier || '').trim(),
  });
  if (error) {
    return { ok: false, message: error.message || 'Unable to verify account status.' };
  }
  return { ok: true, account: data || { exists: false } };
}

export async function sendEmailVerificationOtp(email, createUser = true) {
  if (!supabase) {
    return { ok: false, message: 'Supabase client is not configured.' };
  }
  const cleanEmail = String(email || '').trim().toLowerCase();
  const { error } = await supabase.auth.signInWithOtp({
    email: cleanEmail,
    options: {
      shouldCreateUser: Boolean(createUser),
    },
  });
  if (error) {
    const msg = String(error.message || '');
    const lower = msg.toLowerCase();
    if (error.status === 429 || lower.includes('rate limit')) {
      return {
        ok: false,
        message: 'Too many verification codes requested. Wait ~30 seconds and try again.',
      };
    }
    if (error.status >= 500 || lower.includes('error sending')) {
      return {
        ok: false,
        message: `Resend could not deliver to ${cleanEmail}. Without a verified custom domain, Resend sandbox (onboarding@resend.dev) only delivers to your own Resend account email.`,
      };
    }
    return { ok: false, message: msg || 'Unable to send verification code.' };
  }
  return { ok: true };
}

export async function verifyEmailOtp(email, otpCode) {
  if (!supabase) {
    return { ok: false, message: 'Supabase client is not configured.' };
  }
  const cleanEmail = String(email || '').trim().toLowerCase();
  const cleanToken = String(otpCode || '').trim();

  let res = await supabase.auth.verifyOtp({
    email: cleanEmail,
    token: cleanToken,
    type: 'email',
  });

  if (res.error) {
    const fallback = await supabase.auth.verifyOtp({
      email: cleanEmail,
      token: cleanToken,
      type: 'signup',
    });
    if (!fallback.error) res = fallback;
  }

  if (res.error || !res.data?.session) {
    return {
      ok: false,
      message: res.error?.message || 'Invalid or expired verification code.',
    };
  }
  return { ok: true, session: res.data.session, user: res.data.user };
}

export async function setPinPasskey(user, pin6) {
  if (!supabase || !user?.id) {
    return { ok: false, message: 'Not authenticated.' };
  }
  if (!PIN6_REGEX.test(String(pin6 || '').trim())) {
    return { ok: false, message: 'Passkey must be exactly 6 numeric digits.' };
  }

  const derivedPassword = await derivePinPassword(pin6);
  const { error: authErr } = await supabase.auth.updateUser({
    password: derivedPassword,
  });
  if (authErr) {
    return { ok: false, message: authErr.message || 'Unable to save 6-digit passkey.' };
  }

  const { error: profErr } = await supabase
    .from('profiles')
    .upsert(
      {
        id: user.id,
        email: String(user.email || '').toLowerCase(),
        passkey_configured: true,
      },
      { onConflict: 'id' }
    );

  if (profErr) {
    return { ok: false, message: profErr.message || 'Failed to update passkey flag.' };
  }
  return { ok: true, derivedPassword };
}

export async function signInWithPinPasskey(email, pin6) {
  if (!PIN6_REGEX.test(String(pin6 || '').trim())) {
    return { ok: false, message: 'Enter your 6-digit numeric passkey.' };
  }
  const derivedPassword = await derivePinPassword(pin6);
  return signInWithDerivedCredential(email, derivedPassword);
}

export async function signInWithDerivedCredential(email, derivedPassword) {
  if (!supabase) {
    return { ok: false, message: 'Supabase client is not configured.' };
  }
  const { data, error } = await supabase.auth.signInWithPassword({
    email: String(email || '').trim().toLowerCase(),
    password: derivedPassword,
  });
  if (error || !data?.session) {
    const raw = String(error?.message || '');
    if (raw.toLowerCase().includes('invalid login credentials')) {
      return { ok: false, message: 'Incorrect 6-digit passkey. Try again or reset via Email.' };
    }
    return { ok: false, message: raw || 'Unable to verify passkey.' };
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

  const fallback = {
    id: user.id,
    email: String(user.email || '').toLowerCase(),
    full_name: '',
    username: '',
    bio: '',
    city: '',
    identity_mode: 'public',
    anon_alias: '',
    interests: [],
    avatar_color: '#FFCC00',
    passkey_configured: false,
    biometric_enabled: false,
    profile_completed: false,
  };

  if (error || !data) return fallback;
  return {
    ...fallback,
    ...data,
    email: data.email || fallback.email,
  };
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
    email: String(user.email || draft.email || '').toLowerCase(),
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

// --- WebAuthn Platform Biometric Passkey Helpers (Strict 1-Account-Only Lock) ---

function bufferToBase64Url(buf) {
  const bytes = new Uint8Array(buf);
  let str = '';
  for (let i = 0; i < bytes.length; i++) str += String.fromCharCode(bytes[i]);
  return btoa(str).replace(/\+/g, '-').replace(/\//g, '_').replace(/=+$/g, '');
}

function base64UrlToBuffer(b64u) {
  const b64 = b64u.replace(/-/g, '+').replace(/_/g, '/');
  const pad = b64.length % 4 ? '='.repeat(4 - (b64.length % 4)) : '';
  const bin = atob(b64 + pad);
  const bytes = new Uint8Array(bin.length);
  for (let i = 0; i < bin.length; i++) bytes[i] = bin.charCodeAt(i);
  return bytes;
}

function getOrCreateBrowserDeviceId() {
  if (typeof window === 'undefined') return 'server';
  let id = window.localStorage.getItem(BIO_DEVICE_ID_KEY);
  if (!id) {
    id = window.crypto?.randomUUID
      ? window.crypto.randomUUID()
      : `${Date.now()}-${Math.random().toString(36).slice(2)}`;
    window.localStorage.setItem(BIO_DEVICE_ID_KEY, id);
  }
  return id;
}

export async function isWebBiometricAvailable() {
  if (
    typeof window === 'undefined' ||
    !window.PublicKeyCredential ||
    !navigator.credentials ||
    !window.isSecureContext
  ) {
    return false;
  }
  try {
    return await window.PublicKeyCredential.isUserVerifyingPlatformAuthenticatorAvailable();
  } catch {
    return false;
  }
}

export function getWebBiometricVault() {
  if (typeof window === 'undefined') return null;
  try {
    const raw = window.localStorage.getItem(BIO_VAULT_KEY);
    return raw ? JSON.parse(raw) : null;
  } catch {
    return null;
  }
}

export function clearWebBiometricVault() {
  if (typeof window === 'undefined') return;
  const vault = getWebBiometricVault();
  if (vault?.userId) {
    window.localStorage.removeItem(`${BIO_SECRET_FALLBACK_PREFIX}${vault.userId}`);
  }
  window.localStorage.removeItem(BIO_VAULT_KEY);
}

async function sealSecret(userId, plainText) {
  if (!window.crypto?.subtle) {
    return { iv: 'plain', data: btoa(plainText), keyB64: '' };
  }
  const aesKey = await window.crypto.subtle.generateKey(
    { name: 'AES-GCM', length: 256 },
    true,
    ['encrypt', 'decrypt']
  );
  const iv = window.crypto.getRandomValues(new Uint8Array(12));
  const encoded = new TextEncoder().encode(plainText);
  const cipher = await window.crypto.subtle.encrypt({ name: 'AES-GCM', iv }, aesKey, encoded);
  const rawKey = await window.crypto.subtle.exportKey('raw', aesKey);
  window.localStorage.setItem(`${BIO_SECRET_FALLBACK_PREFIX}${userId}`, bufferToBase64Url(rawKey));
  return {
    iv: bufferToBase64Url(iv),
    data: bufferToBase64Url(cipher),
  };
}

async function unsealSecret(userId, sealed) {
  if (!window.crypto?.subtle || sealed.iv === 'plain') {
    return atob(sealed.data);
  }
  const rawKeyB64 = window.localStorage.getItem(`${BIO_SECRET_FALLBACK_PREFIX}${userId}`);
  if (!rawKeyB64) throw new Error('Biometric key missing');
  const rawKey = base64UrlToBuffer(rawKeyB64);
  const aesKey = await window.crypto.subtle.importKey('raw', rawKey, 'AES-GCM', false, [
    'decrypt',
  ]);
  const plainBuf = await window.crypto.subtle.decrypt(
    { name: 'AES-GCM', iv: base64UrlToBuffer(sealed.iv) },
    aesKey,
    base64UrlToBuffer(sealed.data)
  );
  return new TextDecoder().decode(plainBuf);
}

export async function enrollWebBiometricPasskey(user, username, derivedPinPassword) {
  if (!supabase || !user?.id) {
    return { ok: false, message: 'Sign in first before enabling biometric passkey.' };
  }

  const existing = getWebBiometricVault();
  if (existing && existing.userId !== user.id) {
    const label = existing.username ? `@${existing.username}` : existing.email;
    return {
      ok: false,
      message: `This device's biometric passkey is already bound exclusively to ${label}. A single biometric passkey can only be used with one account.`,
    };
  }

  const supported = await isWebBiometricAvailable();
  if (!supported) {
    return {
      ok: false,
      message: 'Biometric passkey (WebAuthn platform authenticator) is unavailable in this browser.',
    };
  }

  try {
    const challenge = window.crypto.getRandomValues(new Uint8Array(32));
    const userIdBytes = new TextEncoder().encode(user.id);
    const credential = await navigator.credentials.create({
      publicKey: {
        challenge,
        rp: {
          name: 'Chit Chai',
          id: window.location.hostname,
        },
        user: {
          id: userIdBytes,
          name: user.email,
          displayName: username || user.email,
        },
        pubKeyCredParams: [
          { type: 'public-key', alg: -7 },
          { type: 'public-key', alg: -257 },
        ],
        authenticatorSelection: {
          authenticatorAttachment: 'platform',
          residentKey: 'preferred',
          userVerification: 'required',
        },
        timeout: 60000,
        attestation: 'none',
      },
    });

    if (!credential?.rawId) {
      return { ok: false, message: 'Biometric setup was canceled.' };
    }

    const credentialId = bufferToBase64Url(credential.rawId);
    const deviceKeyHash = await sha256Hex(`web-bio-device:${getOrCreateBrowserDeviceId()}`);

    await supabase.from('user_biometric_passkeys').delete().eq('user_id', user.id);

    const { error: dbErr } = await supabase.from('user_biometric_passkeys').insert({
      user_id: user.id,
      credential_id: credentialId,
      device_key_hash: deviceKeyHash,
      platform: 'web',
      label: 'Browser Biometric Passkey',
    });

    if (dbErr) {
      if (dbErr.code === '23505') {
        return {
          ok: false,
          message:
            'This biometric passkey is already bound exclusively to another Chit Chai account.',
        };
      }
      return { ok: false, message: dbErr.message || 'Could not register biometric passkey.' };
    }

    await supabase.rpc('mark_biometric_state', { is_enabled: true });

    const sealed = await sealSecret(user.id, derivedPinPassword);
    window.localStorage.setItem(
      BIO_VAULT_KEY,
      JSON.stringify({
        userId: user.id,
        email: String(user.email || '').toLowerCase(),
        username: String(username || '').toLowerCase(),
        credentialId,
        deviceKeyHash,
        iv: sealed.iv,
        data: sealed.data,
      })
    );

    return { ok: true, credentialId };
  } catch (err) {
    return {
      ok: false,
      message: err?.message || 'Biometric verification was canceled or unavailable.',
    };
  }
}

export async function authenticateWithWebBiometric(expectedUserId, expectedCredentialId, email) {
  const vault = getWebBiometricVault();
  if (!vault || vault.userId !== expectedUserId) {
    return {
      ok: false,
      message: 'No biometric passkey is linked to this account on this browser.',
    };
  }
  if (expectedCredentialId && vault.credentialId !== expectedCredentialId) {
    return {
      ok: false,
      message: 'This biometric credential no longer matches the account. Use your 6-digit PIN passkey.',
    };
  }

  try {
    const challenge = window.crypto.getRandomValues(new Uint8Array(32));
    const assertion = await navigator.credentials.get({
      publicKey: {
        challenge,
        rpId: window.location.hostname,
        allowCredentials: [
          {
            id: base64UrlToBuffer(vault.credentialId),
            type: 'public-key',
          },
        ],
        userVerification: 'required',
        timeout: 60000,
      },
    });
    if (!assertion) {
      return { ok: false, message: 'Biometric verification was canceled.' };
    }

    const derivedPassword = await unsealSecret(vault.userId, vault);
    return await signInWithDerivedCredential(email || vault.email, derivedPassword);
  } catch (err) {
    return {
      ok: false,
      message: err?.message || 'Biometric unlock failed. Try your 6-digit PIN passkey.',
    };
  }
}

export async function removeWebBiometricPasskey(user) {
  if (!supabase || !user?.id) return { ok: false, message: 'Not authenticated.' };
  const { error } = await supabase
    .from('user_biometric_passkeys')
    .delete()
    .eq('user_id', user.id);

  if (error) {
    return { ok: false, message: error.message || 'Unable to remove biometric passkey.' };
  }
  await supabase.rpc('mark_biometric_state', { is_enabled: false });
  clearWebBiometricVault();
  return { ok: true };
}
