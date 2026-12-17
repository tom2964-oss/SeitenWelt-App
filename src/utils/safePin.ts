const PIN_HASH_KEY = 'seitenwelt_safe_pin_hash';
const PIN_SALT_KEY = 'seitenwelt_safe_pin_salt';

function toBase64(bytes: Uint8Array): string {
  let binary = '';
  for (let i = 0; i < bytes.length; i++) {
    binary += String.fromCharCode(bytes[i]);
  }
  return btoa(binary);
}

function fromBase64(encoded: string): Uint8Array {
  const binary = atob(encoded);
  const out = new Uint8Array(binary.length);
  for (let i = 0; i < binary.length; i++) {
    out[i] = binary.charCodeAt(i);
  }
  return out;
}

async function hashPin(pin: string, saltBytes: Uint8Array): Promise<string> {
  const encoder = new TextEncoder();
  const pinBytes = encoder.encode(pin);
  const combined = new Uint8Array(saltBytes.length + pinBytes.length);
  combined.set(saltBytes, 0);
  combined.set(pinBytes, saltBytes.length);

  if (typeof crypto !== 'undefined' && crypto.subtle) {
    const digest = await crypto.subtle.digest('SHA-256', combined);
    return toBase64(new Uint8Array(digest));
  }

  // Deterministic fallback if SubtleCrypto is unavailable in insecure HTTP context
  let h = 2166136261;
  for (let i = 0; i < combined.length; i++) {
    h ^= combined[i];
    h = Math.imul(h, 16777619);
  }
  return `fallback_${(h >>> 0).toString(16)}`;
}

export function isValidSafePin(pin: string): boolean {
  return /^\d{4}$/.test(pin);
}

export function hasSafePin(): boolean {
  try {
    return Boolean(
      localStorage.getItem(PIN_HASH_KEY) && localStorage.getItem(PIN_SALT_KEY)
    );
  } catch {
    return false;
  }
}

export async function saveSafePin(pin: string): Promise<boolean> {
  if (!isValidSafePin(pin)) return false;
  const salt = new Uint8Array(16);
  if (typeof crypto !== 'undefined' && crypto.getRandomValues) {
    crypto.getRandomValues(salt);
  } else {
    for (let i = 0; i < salt.length; i++) salt[i] = Math.floor(Math.random() * 256);
  }
  const hash = await hashPin(pin, salt);
  localStorage.setItem(PIN_SALT_KEY, toBase64(salt));
  localStorage.setItem(PIN_HASH_KEY, hash);
  return true;
}

export async function verifySafePin(pin: string): Promise<boolean> {
  if (!isValidSafePin(pin)) return false;
  const storedHash = localStorage.getItem(PIN_HASH_KEY);
  const storedSalt = localStorage.getItem(PIN_SALT_KEY);
  if (!storedHash || !storedSalt) return false;
  const candidate = await hashPin(pin, fromBase64(storedSalt));
  if (candidate.length !== storedHash.length) return false;
  let diff = 0;
  for (let i = 0; i < candidate.length; i++) {
    diff |= candidate.charCodeAt(i) ^ storedHash.charCodeAt(i);
  }
  return diff === 0;
}
