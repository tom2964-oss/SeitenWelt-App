export function sanitizeHttpUrl(rawUrl: string): string {
  const trimmed = rawUrl.trim();
  if (!trimmed) return '';
  if (/^(https?:\/\/)/i.test(trimmed)) {
    return trimmed.slice(0, 500);
  }
  return `https://${trimmed}`.slice(0, 500);
}

export function normalizeInputToUrl(rawInput: string): string {
  const trimmed = rawInput.trim();
  if (!trimmed) return '';

  if (/^https?:\/\//i.test(trimmed)) {
    return trimmed;
  }

  const looksLikeDomain =
    !trimmed.includes(' ') &&
    (trimmed.includes('.') || trimmed.startsWith('localhost')) &&
    !trimmed.startsWith('.');

  if (looksLikeDomain) {
    return `https://${trimmed}`;
  }

  return `https://duckduckgo.com/?q=${encodeURIComponent(trimmed)}`;
}

export function extractHost(url: string): string {
  try {
    const parsed = new URL(url);
    return parsed.hostname.replace(/^www\./i, '');
  } catch {
    return url.replace(/^https?:\/\//i, '').split('/')[0] || url;
  }
}

export function isHttpsUrl(url: string): boolean {
  return /^https:\/\//i.test(url.trim());
}

export function makeId(): string {
  if (typeof crypto !== 'undefined' && typeof crypto.randomUUID === 'function') {
    return crypto.randomUUID();
  }
  return `${Date.now().toString(36)}-${Math.random().toString(36).slice(2, 10)}`;
}
