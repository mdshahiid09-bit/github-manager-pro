import React, { useState } from 'react';
import { KeyRound, ShieldAlert, ExternalLink, CheckCircle2 } from 'lucide-react';
import { ghFetch, loadAccounts, saveAccounts, StoredAccount } from '../api/github';

interface Props {
  onLoggedIn: (acct: StoredAccount) => void;
  onCancel?: () => void;
}

export const LoginView: React.FC<Props> = ({ onLoggedIn, onCancel }) => {
  const [token, setToken] = useState('');
  const [loading, setLoading] = useState(false);
  const [error, setError] = useState<string | null>(null);

  async function handleLogin(e: React.FormEvent) {
    e.preventDefault();
    const cleaned = token.trim();
    if (!cleaned) return;
    setLoading(true);
    setError(null);
    try {
      const { data: user, headers } = await ghFetch<any>('/user', { tokenOverride: cleaned });
      const rawScopes = headers.get('X-OAuth-Scopes') || '';
      const scopes = rawScopes.split(',').map((s) => s.trim()).filter(Boolean);
      const isFineGrained = cleaned.startsWith('github_pat_');
      if (!isFineGrained && rawScopes) {
        const missing = ['repo', 'workflow'].filter((req) => !scopes.includes(req));
        if (missing.length > 0) {
          setError(`Token is missing required scopes: ${missing.join(', ')}`);
          setLoading(false);
          return;
        }
      }
      const acct: StoredAccount = {
        id: user.id,
        login: user.login,
        name: user.name || user.login,
        avatar_url: user.avatar_url || '',
        email: user.email || '',
        token: cleaned,
        scopes: isFineGrained ? ['fine-grained'] : scopes
      };
      const existing = loadAccounts().filter((a) => a.id !== acct.id);
      saveAccounts([...existing, acct], acct.id);
      onLoggedIn(acct);
    } catch (err: any) {
      setError(err.message || 'Failed to validate token.');
    } finally {
      setLoading(false);
    }
  }

  return (
    <div className="min-h-screen flex items-center justify-center p-4">
      <div className="w-full max-w-lg rounded-2xl border border-slate-200 dark:border-ghborder bg-white dark:bg-ghsurface p-6 shadow-xl space-y-5">
        <div className="flex items-center gap-3">
          <div className="p-2.5 rounded-xl bg-blue-500/15 text-blue-500">
            <KeyRound className="w-6 h-6" />
          </div>
          <div>
            <h1 className="text-xl font-bold">GitHub Manager Pro</h1>
            <p className="text-sm text-slate-500 dark:text-slate-400">Sign in with your GitHub Personal Access Token</p>
          </div>
        </div>

        <div className="rounded-xl bg-slate-100 dark:bg-ghbg p-4 text-sm space-y-1.5 border border-slate-200 dark:border-ghborder">
          <p className="font-semibold flex items-center gap-2"><CheckCircle2 className="w-4 h-4 text-emerald-500" /> Required Scopes</p>
          <p className="text-slate-600 dark:text-slate-300">• <code>repo</code> — full repository, code, issues, PRs, and releases access</p>
          <p className="text-slate-600 dark:text-slate-300">• <code>workflow</code> — trigger GitHub Actions and Android APK builds</p>
        </div>

        <div className="rounded-xl bg-amber-500/10 border border-amber-500/30 p-3.5 text-xs text-amber-700 dark:text-amber-300 flex gap-2.5">
          <ShieldAlert className="w-5 h-5 shrink-0 mt-0.5" />
          <p>
            <strong>Browser Security Notice:</strong> This static GitHub Pages app stores your PAT only in your browser&apos;s{' '}
            <code>localStorage</code> and sends API requests directly to <code>api.github.com</code>. Never use this on a shared or untrusted computer, and sign out when finished.
          </p>
        </div>

        <form onSubmit={handleLogin} className="space-y-4">
          <div>
            <label className="block text-sm font-medium mb-1">Personal Access Token (Classic or Fine-Grained)</label>
            <input
              type="password"
              value={token}
              onChange={(e) => setToken(e.target.value)}
              placeholder="ghp_... or github_pat_..."
              className="w-full rounded-lg border border-slate-300 dark:border-ghborder bg-transparent px-3 py-2.5 text-sm focus:outline-none focus:ring-2 focus:ring-blue-500"
              required
            />
          </div>
          {error && <p className="text-sm text-red-500">{error}</p>}
          <div className="flex gap-2">
            {onCancel && (
              <button type="button" onClick={onCancel} className="px-4 py-2.5 rounded-lg border border-slate-300 dark:border-ghborder text-sm">
                Cancel
              </button>
            )}
            <button
              type="submit"
              disabled={loading || !token.trim()}
              className="flex-1 rounded-lg bg-blue-600 hover:bg-blue-700 disabled:opacity-50 text-white font-medium py-2.5 text-sm"
            >
              {loading ? 'Validating Token...' : 'Validate & Sign In'}
            </button>
          </div>
        </form>

        <a
          href="https://github.com/settings/tokens/new?scopes=repo,workflow&description=GitHub+Manager+Pro+Web"
          target="_blank"
          rel="noreferrer"
          className="inline-flex items-center gap-1.5 text-sm text-blue-500 hover:underline"
        >
          How to create a token on GitHub <ExternalLink className="w-4 h-4" />
        </a>
      </div>
    </div>
  );
};
