import React, { useEffect, useState } from 'react';
import { Home, FolderGit2, PlayCircle, Settings, Plus, Star, LogOut, Bell, Code2, Building2, Sun, Moon, WifiOff } from 'lucide-react';
import {
  getActiveAccount,
  ghFetch,
  loadAccounts,
  loadSettings,
  saveAccounts,
  saveSettings,
  StoredAccount,
  WebSettings
} from './api/github';
import { LoginView } from './components/LoginView';
import { RepoDetailView } from './components/RepoDetailView';
import { formatIstDateTime, formatRelativeTime } from './utils/time';

type NavTab = 'home' | 'repos' | 'actions' | 'settings' | 'gists' | 'notifications' | 'orgs';

export default function App() {
  const [accounts, setAccounts] = useState<StoredAccount[]>(() => loadAccounts());
  const [activeAccount, setActiveAccount] = useState<StoredAccount | null>(() => getActiveAccount());
  const [addingAccount, setAddingAccount] = useState(false);
  const [settings, setSettings] = useState<WebSettings>(() => loadSettings());
  const [tab, setTab] = useState<NavTab>('home');
  const [online, setOnline] = useState(navigator.onLine);

  const [repos, setRepos] = useState<any[]>([]);
  const [repoSearch, setRepoSearch] = useState('');
  const [repoFilter, setRepoFilter] = useState<'all' | 'public' | 'private' | 'archived' | 'favorites'>('all');
  const [selectedRepo, setSelectedRepo] = useState<{ owner: string; name: string } | null>(null);
  const [showCreateRepo, setShowCreateRepo] = useState(false);
  const [newRepoName, setNewRepoName] = useState('');
  const [newRepoPrivate, setNewRepoPrivate] = useState(false);
  const [gists, setGists] = useState<any[]>([]);
  const [notifications, setNotifications] = useState<any[]>([]);
  const [orgs, setOrgs] = useState<any[]>([]);
  const [statusMsg, setStatusMsg] = useState<string | null>(null);

  useEffect(() => {
    document.documentElement.classList.toggle('dark', settings.theme === 'dark');
    saveSettings(settings);
  }, [settings]);

  useEffect(() => {
    const on = () => setOnline(true);
    const off = () => setOnline(false);
    window.addEventListener('online', on);
    window.addEventListener('offline', off);
    return () => {
      window.removeEventListener('online', on);
      window.removeEventListener('offline', off);
    };
  }, []);

  async function refreshRepos() {
    if (!activeAccount) return;
    try {
      const { data } = await ghFetch<any[]>('/user/repos?sort=updated&per_page=50');
      setRepos(data);
    } catch (e: any) {
      setStatusMsg(e.message);
    }
  }

  useEffect(() => {
    refreshRepos();
  }, [activeAccount?.id]);

  useEffect(() => {
    if (!activeAccount) return;
    if (tab === 'gists') ghFetch<any[]>('/gists').then((r) => setGists(r.data)).catch(() => {});
    if (tab === 'notifications') ghFetch<any[]>('/notifications').then((r) => setNotifications(r.data)).catch(() => {});
    if (tab === 'orgs') ghFetch<any[]>('/user/orgs').then((r) => setOrgs(r.data)).catch(() => {});
  }, [tab, activeAccount?.id]);

  if (!activeAccount || addingAccount) {
    return (
      <LoginView
        onLoggedIn={(acct) => {
          setAccounts(loadAccounts());
          setActiveAccount(acct);
          setAddingAccount(false);
        }}
        onCancel={activeAccount ? () => setAddingAccount(false) : undefined}
      />
    );
  }

  const filteredRepos = repos.filter((r) => {
    const q = repoSearch.trim().toLowerCase();
    const matchesQ = !q || r.name.toLowerCase().includes(q) || (r.description || '').toLowerCase().includes(q);
    const isFav = settings.favorites.includes(r.id);
    if (!matchesQ) return false;
    if (repoFilter === 'public') return !r.private;
    if (repoFilter === 'private') return r.private;
    if (repoFilter === 'archived') return r.archived;
    if (repoFilter === 'favorites') return isFav;
    return true;
  });

  function toggleFavorite(id: number) {
    const exists = settings.favorites.includes(id);
    const favorites = exists ? settings.favorites.filter((x) => x !== id) : [...settings.favorites, id];
    setSettings({ ...settings, favorites });
  }

  return (
    <div className="min-h-screen flex flex-col md:flex-row">
      {/* Desktop Sidebar */}
      <aside className="hidden md:flex md:w-60 flex-col border-r border-slate-200 dark:border-ghborder bg-white dark:bg-ghsurface p-4 gap-2">
        <div className="flex items-center gap-2.5 pb-3 border-b border-slate-200 dark:border-ghborder">
          <img src={activeAccount.avatar_url} alt={activeAccount.login} className="w-9 h-9 rounded-full" />
          <div className="min-w-0">
            <p className="text-sm font-bold truncate">{activeAccount.name}</p>
            <p className="text-xs text-slate-500 truncate">@{activeAccount.login}</p>
          </div>
        </div>
        {(
          [
            ['home', 'Home', Home],
            ['repos', 'Repos', FolderGit2],
            ['actions', 'Actions', PlayCircle],
            ['notifications', 'Notifications', Bell],
            ['gists', 'Gists', Code2],
            ['orgs', 'Organizations', Building2],
            ['settings', 'Settings', Settings]
          ] as const
        ).map(([id, label, Icon]) => (
          <button
            key={id}
            onClick={() => {
              setSelectedRepo(null);
              setTab(id);
            }}
            className={`flex items-center gap-2.5 px-3 py-2 rounded-lg text-sm ${tab === id && !selectedRepo ? 'bg-blue-600 text-white font-medium' : 'hover:bg-slate-100 dark:hover:bg-ghbg'}`}
          >
            <Icon className="w-4 h-4" /> {label}
          </button>
        ))}
        <div className="mt-auto pt-3 border-t border-slate-200 dark:border-ghborder space-y-2">
          <button onClick={() => setAddingAccount(true)} className="w-full text-xs py-1.5 rounded border border-slate-300 dark:border-ghborder">
            + Switch / Add Account ({accounts.length})
          </button>
          <button
            onClick={() => {
              const remaining = accounts.filter((a) => a.id !== activeAccount.id);
              saveAccounts(remaining, remaining[0]?.id);
              setAccounts(remaining);
              setActiveAccount(remaining[0] || null);
            }}
            className="w-full flex items-center justify-center gap-1.5 text-xs py-1.5 rounded text-red-500 hover:bg-red-500/10"
          >
            <LogOut className="w-3.5 h-3.5" /> Sign Out
          </button>
        </div>
      </aside>

      {/* Main Content */}
      <main className="flex-1 p-4 md:p-6 pb-20 md:pb-6 max-w-5xl w-full mx-auto space-y-4">
        {!online && (
          <div className="rounded-lg bg-red-500/15 border border-red-500/40 px-4 py-2 text-xs text-red-400 flex items-center gap-2">
            <WifiOff className="w-4 h-4" /> Offline mode: reconnect to sync changes with GitHub.
          </div>
        )}
        {statusMsg && (
          <div className="rounded-lg bg-blue-500/10 border border-blue-500/30 px-4 py-2 text-sm flex justify-between">
            <span>{statusMsg}</span>
            <button onClick={() => setStatusMsg(null)} className="text-xs underline">Close</button>
          </div>
        )}

        {selectedRepo ? (
          <RepoDetailView
            owner={selectedRepo.owner}
            repo={selectedRepo.name}
            settings={settings}
            onBack={() => setSelectedRepo(null)}
            onDeleted={() => {
              setSelectedRepo(null);
              refreshRepos();
            }}
          />
        ) : tab === 'home' ? (
          <div className="space-y-4">
            <div className="flex items-center justify-between">
              <h1 className="text-2xl font-bold">Welcome, {activeAccount.name}</h1>
              <button onClick={() => setShowCreateRepo(true)} className="inline-flex items-center gap-1.5 px-3.5 py-2 rounded-lg bg-blue-600 text-white text-sm font-medium">
                <Plus className="w-4 h-4" /> New Repo
              </button>
            </div>
            <div className="grid sm:grid-cols-2 lg:grid-cols-3 gap-3">
              {repos.slice(0, 6).map((r) => (
                <button
                  key={r.id}
                  onClick={() => setSelectedRepo({ owner: r.owner.login, name: r.name })}
                  className="text-left p-4 rounded-xl border border-slate-200 dark:border-ghborder bg-white dark:bg-ghsurface hover:border-blue-500/60 space-y-1.5"
                >
                  <p className="font-semibold text-sm truncate">{r.full_name}</p>
                  <p className="text-xs text-slate-500 line-clamp-2">{r.description || 'No description'}</p>
                  <p className="text-[11px] text-slate-400">
                    {r.language || 'Code'} • ★ {r.stargazers_count} • {formatRelativeTime(r.updated_at)}
                  </p>
                </button>
              ))}
            </div>
          </div>
        ) : tab === 'repos' || tab === 'actions' ? (
          <div className="space-y-3">
            <div className="flex flex-wrap gap-2 items-center justify-between">
              <h1 className="text-xl font-bold">{tab === 'actions' ? 'Select Repository for Actions' : 'Repositories'}</h1>
              <button onClick={() => setShowCreateRepo(true)} className="inline-flex items-center gap-1 px-3 py-1.5 rounded-lg bg-blue-600 text-white text-sm">
                <Plus className="w-4 h-4" /> Create Repo
              </button>
            </div>
            <div className="flex flex-wrap gap-2">
              <input value={repoSearch} onChange={(e) => setRepoSearch(e.target.value)} placeholder="Search repositories..." className="flex-1 min-w-[200px] rounded-lg border border-slate-300 dark:border-ghborder bg-transparent px-3 py-2 text-sm" />
              {(['all', 'public', 'private', 'archived', 'favorites'] as const).map((f) => (
                <button key={f} onClick={() => setRepoFilter(f)} className={`px-3 py-1.5 rounded-lg text-xs capitalize border ${repoFilter === f ? 'bg-blue-600 text-white border-blue-600' : 'border-slate-300 dark:border-ghborder'}`}>
                  {f}
                </button>
              ))}
            </div>
            <div className="space-y-2">
              {filteredRepos.map((r) => (
                <div key={r.id} className="flex items-center justify-between p-3.5 rounded-xl border border-slate-200 dark:border-ghborder bg-white dark:bg-ghsurface">
                  <button onClick={() => setSelectedRepo({ owner: r.owner.login, name: r.name })} className="text-left flex-1">
                    <p className="font-semibold text-sm">{r.full_name} <span className="text-xs font-normal text-blue-500">({r.private ? 'Private' : 'Public'})</span></p>
                    <p className="text-xs text-slate-500">{r.description}</p>
                    <p className="text-[11px] text-slate-400">Updated {formatRelativeTime(r.updated_at)} • {formatIstDateTime(r.updated_at)}</p>
                  </button>
                  <button onClick={() => toggleFavorite(r.id)} className="p-2 text-amber-400" aria-label="Favorite">
                    <Star className={`w-4 h-4 ${settings.favorites.includes(r.id) ? 'fill-amber-400' : ''}`} />
                  </button>
                </div>
              ))}
            </div>
          </div>
        ) : tab === 'gists' ? (
          <div className="space-y-3">
            <h1 className="text-xl font-bold">Gists</h1>
            {gists.map((g) => (
              <a key={g.id} href={g.html_url} target="_blank" rel="noreferrer" className="block p-3 rounded-xl border border-slate-200 dark:border-ghborder bg-white dark:bg-ghsurface">
                <p className="font-semibold text-sm">{Object.keys(g.files || {})[0] || g.id}</p>
                <p className="text-xs text-slate-500">{g.description || 'No description'} • {formatRelativeTime(g.updated_at)}</p>
              </a>
            ))}
          </div>
        ) : tab === 'notifications' ? (
          <div className="space-y-3">
            <h1 className="text-xl font-bold">Notifications Inbox</h1>
            {notifications.length === 0 && <p className="text-sm text-slate-500">All caught up.</p>}
            {notifications.map((n) => (
              <div key={n.id} className="flex justify-between items-center p-3 rounded-xl border border-slate-200 dark:border-ghborder bg-white dark:bg-ghsurface">
                <div>
                  <p className="text-sm font-medium">{n.subject.title}</p>
                  <p className="text-xs text-slate-500">{n.repository.full_name} • {formatRelativeTime(n.updated_at)}</p>
                </div>
                <button
                  onClick={async () => {
                    await ghFetch(`/notifications/threads/${n.id}`, { method: 'PATCH' });
                    setNotifications(notifications.filter((x) => x.id !== n.id));
                  }}
                  className="text-xs text-blue-500"
                >
                  Mark Read
                </button>
              </div>
            ))}
          </div>
        ) : tab === 'orgs' ? (
          <div className="space-y-3">
            <h1 className="text-xl font-bold">Organizations</h1>
            {orgs.map((o) => (
              <div key={o.id} className="p-3 rounded-xl border border-slate-200 dark:border-ghborder bg-white dark:bg-ghsurface flex items-center gap-3">
                <img src={o.avatar_url} alt={o.login} className="w-8 h-8 rounded-full" />
                <div>
                  <p className="font-semibold text-sm">{o.login}</p>
                  <p className="text-xs text-slate-500">{o.description}</p>
                </div>
              </div>
            ))}
          </div>
        ) : (
          <div className="space-y-4 max-w-xl">
            <h1 className="text-xl font-bold">Settings</h1>
            <div className="p-4 rounded-xl border border-slate-200 dark:border-ghborder bg-white dark:bg-ghsurface space-y-3">
              <div className="flex items-center justify-between">
                <span className="text-sm font-medium">Theme</span>
                <button
                  onClick={() => setSettings({ ...settings, theme: settings.theme === 'dark' ? 'light' : 'dark' })}
                  className="inline-flex items-center gap-1.5 px-3 py-1.5 rounded-lg border border-slate-300 dark:border-ghborder text-xs"
                >
                  {settings.theme === 'dark' ? <Sun className="w-4 h-4" /> : <Moon className="w-4 h-4" />}
                  {settings.theme === 'dark' ? 'Switch to Light' : 'Switch to Dark'}
                </button>
              </div>
              <input value={settings.defaultBranch} onChange={(e) => setSettings({ ...settings, defaultBranch: e.target.value })} placeholder="Default branch" className="w-full rounded-lg border border-slate-300 dark:border-ghborder bg-transparent px-3 py-2 text-sm" />
              <input value={settings.authorName} onChange={(e) => setSettings({ ...settings, authorName: e.target.value })} placeholder="Commit author name" className="w-full rounded-lg border border-slate-300 dark:border-ghborder bg-transparent px-3 py-2 text-sm" />
              <input value={settings.authorEmail} onChange={(e) => setSettings({ ...settings, authorEmail: e.target.value })} placeholder="Commit author email" className="w-full rounded-lg border border-slate-300 dark:border-ghborder bg-transparent px-3 py-2 text-sm" />
              <button
                onClick={() => {
                  const exportData = { settings, accountsWithoutTokens: accounts.map(({ token: _t, ...rest }) => rest) };
                  navigator.clipboard?.writeText(JSON.stringify(exportData, null, 2));
                  setStatusMsg('Copied backup JSON (without tokens) to clipboard.');
                }}
                className="px-4 py-2 rounded-lg border border-slate-300 dark:border-ghborder text-sm"
              >
                Export Settings Backup (No Tokens)
              </button>
            </div>
          </div>
        )}
      </main>

      {/* Mobile Bottom Nav (4 tabs: Home, Repos, Actions, Settings) */}
      <nav className="md:hidden fixed bottom-0 inset-x-0 border-t border-slate-200 dark:border-ghborder bg-white dark:bg-ghsurface flex justify-around py-2">
        {(
          [
            ['home', 'Home', Home],
            ['repos', 'Repos', FolderGit2],
            ['actions', 'Actions', PlayCircle],
            ['settings', 'Settings', Settings]
          ] as const
        ).map(([id, label, Icon]) => (
          <button
            key={id}
            onClick={() => {
              setSelectedRepo(null);
              setTab(id);
            }}
            className={`flex flex-col items-center gap-0.5 text-xs ${tab === id && !selectedRepo ? 'text-blue-500 font-semibold' : 'text-slate-500'}`}
          >
            <Icon className="w-5 h-5" />
            <span>{label}</span>
          </button>
        ))}
      </nav>

      {/* Create Repo Modal */}
      {showCreateRepo && (
        <div className="fixed inset-0 bg-black/60 flex items-center justify-center p-4 z-50">
          <div className="w-full max-w-md rounded-2xl bg-white dark:bg-ghsurface border border-slate-200 dark:border-ghborder p-5 space-y-4">
            <h2 className="text-lg font-bold">Create Repository</h2>
            <input value={newRepoName} onChange={(e) => setNewRepoName(e.target.value)} placeholder="Repository name" className="w-full rounded-lg border border-slate-300 dark:border-ghborder bg-transparent px-3 py-2 text-sm" />
            <label className="flex items-center gap-2 text-sm">
              <input type="checkbox" checked={newRepoPrivate} onChange={(e) => setNewRepoPrivate(e.target.checked)} /> Private repository
            </label>
            <div className="flex justify-end gap-2">
              <button onClick={() => setShowCreateRepo(false)} className="px-4 py-2 rounded-lg border border-slate-300 dark:border-ghborder text-sm">Cancel</button>
              <button
                disabled={!newRepoName.trim()}
                onClick={async () => {
                  const { data } = await ghFetch<any>('/user/repos', {
                    method: 'POST',
                    headers: { 'Content-Type': 'application/json' },
                    body: JSON.stringify({ name: newRepoName.trim(), private: newRepoPrivate, auto_init: true })
                  });
                  setNewRepoName('');
                  setShowCreateRepo(false);
                  refreshRepos();
                  setSelectedRepo({ owner: data.owner.login, name: data.name });
                }}
                className="px-4 py-2 rounded-lg bg-blue-600 text-white text-sm"
              >
                Create
              </button>
            </div>
          </div>
        </div>
      )}
    </div>
  );
}
