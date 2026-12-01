export interface StoredAccount {
  id: number;
  login: string;
  name: string;
  avatar_url: string;
  email: string;
  token: string;
  scopes: string[];
}

export interface WebSettings {
  theme: 'dark' | 'light';
  defaultBranch: string;
  authorName: string;
  authorEmail: string;
  favorites: number[];
}

const ACCOUNTS_KEY = 'ghmp_web_accounts_v1';
const ACTIVE_KEY = 'ghmp_web_active_account_v1';
const SETTINGS_KEY = 'ghmp_web_settings_v1';

export function loadAccounts(): StoredAccount[] {
  try {
    return JSON.parse(localStorage.getItem(ACCOUNTS_KEY) || '[]');
  } catch {
    return [];
  }
}

export function saveAccounts(accounts: StoredAccount[], activeId?: number) {
  localStorage.setItem(ACCOUNTS_KEY, JSON.stringify(accounts));
  if (activeId !== undefined) {
    localStorage.setItem(ACTIVE_KEY, String(activeId));
  }
}

export function getActiveAccount(): StoredAccount | null {
  const accounts = loadAccounts();
  const activeId = Number(localStorage.getItem(ACTIVE_KEY));
  return accounts.find((a) => a.id === activeId) || accounts[0] || null;
}

export function loadSettings(): WebSettings {
  try {
    const raw = JSON.parse(localStorage.getItem(SETTINGS_KEY) || '{}');
    return {
      theme: raw.theme === 'light' ? 'light' : 'dark',
      defaultBranch: raw.defaultBranch || 'main',
      authorName: raw.authorName || '',
      authorEmail: raw.authorEmail || '',
      favorites: Array.isArray(raw.favorites) ? raw.favorites : []
    };
  } catch {
    return { theme: 'dark', defaultBranch: 'main', authorName: '', authorEmail: '', favorites: [] };
  }
}

export function saveSettings(s: WebSettings) {
  localStorage.setItem(SETTINGS_KEY, JSON.stringify(s));
}

export class GitHubApiError extends Error {
  status: number;
  isRateLimited: boolean;
  isUnauthorized: boolean;
  isConflict: boolean;
  constructor(status: number, message: string, opts?: { rateLimited?: boolean; conflict?: boolean }) {
    super(message);
    this.status = status;
    this.isRateLimited = Boolean(opts?.rateLimited);
    this.isUnauthorized = status === 401;
    this.isConflict = Boolean(opts?.conflict || status === 409);
  }
}

export async function ghFetch<T = any>(
  path: string,
  options: RequestInit & { tokenOverride?: string; rawText?: boolean } = {}
): Promise<{ data: T; hasNextPage: boolean; headers: Headers }> {
  const token = options.tokenOverride ?? getActiveAccount()?.token;
  const headers = new Headers(options.headers || {});
  headers.set('Accept', headers.get('Accept') || 'application/vnd.github+json');
  headers.set('X-GitHub-Api-Version', '2022-11-28');
  if (token) headers.set('Authorization', `Bearer ${token}`);

  const url = path.startsWith('http') ? path : `https://api.github.com${path}`;
  const res = await fetch(url, { ...options, headers });

  if (!res.ok) {
    const text = await res.text().catch(() => '');
    if (res.status === 401) {
      throw new GitHubApiError(401, 'Token expired or revoked (401). Please sign in again.');
    }
    if (res.status === 403 && res.headers.get('X-RateLimit-Remaining') === '0') {
      const reset = Number(res.headers.get('X-RateLimit-Reset') || 0);
      const waitSec = Math.max(0, reset - Math.floor(Date.now() / 1000));
      throw new GitHubApiError(403, `GitHub API rate limit reached. Resets in ${waitSec}s.`, { rateLimited: true });
    }
    if (res.status === 403) {
      throw new GitHubApiError(403, 'Access denied or missing required PAT scopes (repo, workflow).');
    }
    if (res.status === 404) throw new GitHubApiError(404, 'Resource not found (404).');
    if (res.status === 409) throw new GitHubApiError(409, 'Conflict detected (non-fast-forward or stale SHA). Reload latest file.', { conflict: true });
    if (res.status === 422) throw new GitHubApiError(422, `Validation error: ${text.slice(0, 180)}`);
    throw new GitHubApiError(res.status, `GitHub API error (${res.status}): ${text.slice(0, 180)}`);
  }

  const link = res.headers.get('Link') || '';
  const hasNextPage = link.includes('rel="next"');
  if (res.status === 204) {
    return { data: undefined as T, hasNextPage, headers: res.headers };
  }
  const data = options.rawText ? ((await res.text()) as T) : ((await res.json()) as T);
  return { data, hasNextPage, headers: res.headers };
}

export function utf8ToBase64(str: string): string {
  const bytes = new TextEncoder().encode(str);
  let bin = '';
  bytes.forEach((b) => (bin += String.fromCharCode(b)));
  return btoa(bin);
}

export function base64ToUtf8(b64: string): string {
  const bin = atob(b64.replace(/\s/g, ''));
  const bytes = new Uint8Array(bin.length);
  for (let i = 0; i < bin.length; i++) bytes[i] = bin.charCodeAt(i);
  return new TextDecoder().decode(bytes);
}
