import React, { useEffect, useState } from 'react';
import { ArrowLeft, Folder, FileCode, Play, Plus, Trash2, Download, Shield, Key, RefreshCw, Share2, Search } from 'lucide-react';
import { base64ToUtf8, ghFetch, utf8ToBase64, WebSettings } from '../api/github';
import { formatIstDateTime, formatRelativeTime } from '../utils/time';
import { generateAndroidBuildYaml, validateYaml } from '../utils/workflowGenerator';
import { encryptGitHubSecret } from '../utils/crypto';

interface Props {
  owner: string;
  repo: string;
  settings: WebSettings;
  onBack: () => void;
  onDeleted: () => void;
}

const TABS = ['Files', 'Branches', 'Commits', 'Actions', 'Issues', 'Pull Requests', 'Releases', 'Security & Secrets', 'Settings'] as const;

export const RepoDetailView: React.FC<Props> = ({ owner, repo, settings, onBack, onDeleted }) => {
  const [tab, setTab] = useState<(typeof TABS)[number]>('Files');
  const [repoInfo, setRepoInfo] = useState<any>(null);
  const [branch, setBranch] = useState('main');
  const [message, setMessage] = useState<string | null>(null);

  // Files & Code Editor
  const [path, setPath] = useState('');
  const [files, setFiles] = useState<any[]>([]);
  const [editorFile, setEditorFile] = useState<{ path: string; content: string; sha: string | null; undo: string[]; redo: string[] } | null>(null);
  const [commitMsg, setCommitMsg] = useState('');
  const [findText, setFindText] = useState('');
  const [replaceText, setReplaceText] = useState('');
  const [mdPreview, setMdPreview] = useState(false);

  // Branches, Commits, Actions, Issues, PRs, Releases, Security, Secrets
  const [branches, setBranches] = useState<any[]>([]);
  const [newBranch, setNewBranch] = useState('');
  const [commits, setCommits] = useState<any[]>([]);
  const [commitDiff, setCommitDiff] = useState<any>(null);
  const [workflows, setWorkflows] = useState<any[]>([]);
  const [runs, setRuns] = useState<any[]>([]);
  const [activeRun, setActiveRun] = useState<any>(null);
  const [artifacts, setArtifacts] = useState<any[]>([]);
  const [issues, setIssues] = useState<any[]>([]);
  const [newIssueTitle, setNewIssueTitle] = useState('');
  const [pulls, setPulls] = useState<any[]>([]);
  const [releases, setReleases] = useState<any[]>([]);
  const [relTag, setRelTag] = useState('v1.0.0');
  const [relNotes, setRelNotes] = useState('');
  const [secrets, setSecrets] = useState<any[]>([]);
  const [variables, setVariables] = useState<any[]>([]);
  const [secName, setSecName] = useState('');
  const [secVal, setSecVal] = useState('');
  const [varName, setVarName] = useState('');
  const [varVal, setVarVal] = useState('');
  const [alertsCount, setAlertsCount] = useState({ dependabot: 0, code: 0, secret: 0 });
  const [codeQuery, setCodeQuery] = useState('');
  const [codeResults, setCodeResults] = useState<any[]>([]);

  // Settings & Delete
  const [editDesc, setEditDesc] = useState('');
  const [deleteTyped, setDeleteTyped] = useState('');

  useEffect(() => {
    ghFetch<any>(`/repos/${owner}/${repo}`).then(({ data }) => {
      setRepoInfo(data);
      setBranch(data.default_branch || 'main');
      setEditDesc(data.description || '');
    }).catch((e) => setMessage(e.message));
  }, [owner, repo]);

  useEffect(() => {
    if (tab === 'Files') loadDir(path);
    if (tab === 'Branches') ghFetch<any[]>(`/repos/${owner}/${repo}/branches`).then((r) => setBranches(r.data)).catch((e) => setMessage(e.message));
    if (tab === 'Commits') ghFetch<any[]>(`/repos/${owner}/${repo}/commits?sha=${encodeURIComponent(branch)}`).then((r) => setCommits(r.data)).catch((e) => setMessage(e.message));
    if (tab === 'Actions') loadActions();
    if (tab === 'Issues') ghFetch<any[]>(`/repos/${owner}/${repo}/issues?state=all`).then((r) => setIssues(r.data.filter((i) => !i.pull_request))).catch((e) => setMessage(e.message));
    if (tab === 'Pull Requests') ghFetch<any[]>(`/repos/${owner}/${repo}/pulls?state=open`).then((r) => setPulls(r.data)).catch((e) => setMessage(e.message));
    if (tab === 'Releases') ghFetch<any[]>(`/repos/${owner}/${repo}/releases`).then((r) => setReleases(r.data)).catch((e) => setMessage(e.message));
    if (tab === 'Security & Secrets') loadSecurityAndSecrets();
  }, [tab, branch]);

  // 15s live polling when viewing an active run
  useEffect(() => {
    if (!activeRun) return;
    const timer = setInterval(async () => {
      try {
        const { data } = await ghFetch<any>(`/repos/${owner}/${repo}/actions/runs/${activeRun.id}`);
        setActiveRun(data);
        const arts = await ghFetch<any>(`/repos/${owner}/${repo}/actions/runs/${activeRun.id}/artifacts`);
        setArtifacts(arts.data.artifacts || []);
      } catch {
        // ignore transient poll errors
      }
    }, 15000);
    return () => clearInterval(timer);
  }, [activeRun?.id]);

  async function loadDir(targetPath: string) {
    try {
      const encoded = targetPath ? `/${targetPath}` : '';
      const { data } = await ghFetch<any[]>(`/repos/${owner}/${repo}/contents${encoded}?ref=${encodeURIComponent(branch)}`);
      setPath(targetPath);
      setFiles(Array.isArray(data) ? data.sort((a, b) => (a.type === b.type ? a.name.localeCompare(b.name) : a.type === 'dir' ? -1 : 1)) : []);
    } catch (e: any) {
      setMessage(e.message);
    }
  }

  async function openFile(filePath: string) {
    try {
      const { data } = await ghFetch<any>(`/repos/${owner}/${repo}/contents/${filePath}?ref=${encodeURIComponent(branch)}`);
      const content = data.content ? base64ToUtf8(data.content) : '';
      setEditorFile({ path: filePath, content, sha: data.sha, undo: [], redo: [] });
      setCommitMsg(`Update ${filePath}`);
      setMdPreview(false);
    } catch (e: any) {
      setMessage(e.message);
    }
  }

  async function commitEditorFile() {
    if (!editorFile) return;
    try {
      if (editorFile.sha) {
        const remote = await ghFetch<any>(`/repos/${owner}/${repo}/contents/${editorFile.path}?ref=${encodeURIComponent(branch)}`);
        if (remote.data.sha !== editorFile.sha) {
          setMessage('Conflict detected (non-fast-forward): file changed remotely. Reload before committing.');
          return;
        }
      }
      const body: any = {
        message: commitMsg || `Update ${editorFile.path}`,
        content: utf8ToBase64(editorFile.content),
        branch,
        sha: editorFile.sha || undefined
      };
      if (settings.authorName && settings.authorEmail) {
        body.committer = { name: settings.authorName, email: settings.authorEmail };
      }
      const { data } = await ghFetch<any>(`/repos/${owner}/${repo}/contents/${editorFile.path}`, {
        method: 'PUT',
        headers: { 'Content-Type': 'application/json' },
        body: JSON.stringify(body)
      });
      setEditorFile({ ...editorFile, sha: data.content?.sha || editorFile.sha });
      setMessage(`Committed ${editorFile.path} to ${branch}`);
      loadDir(path);
    } catch (e: any) {
      setMessage(e.message);
    }
  }

  async function loadActions() {
    try {
      const [wfRes, runRes] = await Promise.all([
        ghFetch<any>(`/repos/${owner}/${repo}/actions/workflows`),
        ghFetch<any>(`/repos/${owner}/${repo}/actions/runs?per_page=15`)
      ]);
      setWorkflows(wfRes.data.workflows || []);
      setRuns(runRes.data.workflow_runs || []);
    } catch (e: any) {
      setMessage(e.message);
    }
  }

  async function triggerApkBuild() {
    try {
      const existingPaths = workflows.map((w) => w.path);
      const generated = generateAndroidBuildYaml({ jdkVersion: '17', moduleName: 'app', variant: 'Debug', branch }, existingPaths);
      if (!existingPaths.includes(generated.filePath)) {
        await ghFetch(`/repos/${owner}/${repo}/contents/${generated.filePath}`, {
          method: 'PUT',
          headers: { 'Content-Type': 'application/json' },
          body: JSON.stringify({
            message: 'Add GitHub Manager Pro Android APK build workflow',
            content: utf8ToBase64(generated.content),
            branch
          })
        });
      }
      const wfName = generated.filePath.split('/').pop()!;
      await ghFetch(`/repos/${owner}/${repo}/actions/workflows/${wfName}/dispatches`, {
        method: 'POST',
        headers: { 'Content-Type': 'application/json' },
        body: JSON.stringify({ ref: branch, inputs: { variant: 'Debug', module: 'app', jdk_version: '17' } })
      });
      setMessage(`APK build workflow dispatched (${generated.filePath})`);
      loadActions();
    } catch (e: any) {
      setMessage(e.message);
    }
  }

  async function loadSecurityAndSecrets() {
    const [sec, vars, dep, code, scrt] = await Promise.allSettled([
      ghFetch<any>(`/repos/${owner}/${repo}/actions/secrets`),
      ghFetch<any>(`/repos/${owner}/${repo}/actions/variables`),
      ghFetch<any[]>(`/repos/${owner}/${repo}/dependabot/alerts`),
      ghFetch<any[]>(`/repos/${owner}/${repo}/code-scanning/alerts`),
      ghFetch<any[]>(`/repos/${owner}/${repo}/secret-scanning/alerts`)
    ]);
    if (sec.status === 'fulfilled') setSecrets(sec.value.data.secrets || []);
    if (vars.status === 'fulfilled') setVariables(vars.value.data.variables || []);
    setAlertsCount({
      dependabot: dep.status === 'fulfilled' ? dep.value.data.length : 0,
      code: code.status === 'fulfilled' ? code.value.data.length : 0,
      secret: scrt.status === 'fulfilled' ? scrt.value.data.length : 0
    });
  }

  async function saveSecret() {
    if (!secName.trim() || !secVal) return;
    try {
      const { data: pk } = await ghFetch<any>(`/repos/${owner}/${repo}/actions/secrets/public-key`);
      const encrypted_value = encryptGitHubSecret(pk.key, secVal);
      await ghFetch(`/repos/${owner}/${repo}/actions/secrets/${secName.trim().toUpperCase()}`, {
        method: 'PUT',
        headers: { 'Content-Type': 'application/json' },
        body: JSON.stringify({ encrypted_value, key_id: pk.key_id })
      });
      setSecName('');
      setSecVal('');
      setMessage('Encrypted secret saved.');
      loadSecurityAndSecrets();
    } catch (e: any) {
      setMessage(e.message);
    }
  }

  const yamlWarnings = editorFile && /\.ya?ml$/i.test(editorFile.path) ? validateYaml(editorFile.content) : [];

  return (
    <div className="space-y-4">
      <div className="flex flex-wrap items-center justify-between gap-2">
        <div className="flex items-center gap-3">
          <button onClick={onBack} className="p-2 rounded-lg border border-slate-300 dark:border-ghborder"><ArrowLeft className="w-4 h-4" /></button>
          <div>
            <h2 className="text-lg font-bold">{owner}/{repo}</h2>
            <p className="text-xs text-slate-500">Branch: {branch} • {repoInfo?.private ? 'Private' : 'Public'}</p>
          </div>
        </div>
        <div className="flex items-center gap-2">
          <input
            value={codeQuery}
            onChange={(e) => setCodeQuery(e.target.value)}
            placeholder="Search repo code..."
            className="rounded-lg border border-slate-300 dark:border-ghborder bg-transparent px-3 py-1.5 text-sm"
          />
          <button
            onClick={async () => {
              if (!codeQuery.trim()) return;
              const { data } = await ghFetch<any>(`/search/code?q=${encodeURIComponent(`${codeQuery} repo:${owner}/${repo}`)}`);
              setCodeResults(data.items || []);
            }}
            className="p-2 rounded-lg bg-blue-600 text-white"
            aria-label="Search code"
          >
            <Search className="w-4 h-4" />
          </button>
        </div>
      </div>

      {message && (
        <div className="rounded-lg bg-blue-500/10 border border-blue-500/30 px-4 py-2 text-sm flex justify-between items-center">
          <span>{message}</span>
          <button onClick={() => setMessage(null)} className="text-xs underline">Dismiss</button>
        </div>
      )}

      {codeResults.length > 0 && (
        <div className="rounded-xl border border-slate-200 dark:border-ghborder p-3 space-y-1">
          <div className="flex justify-between items-center">
            <span className="text-xs font-semibold">Code Search Results ({codeResults.length})</span>
            <button onClick={() => setCodeResults([])} className="text-xs text-blue-500">Clear</button>
          </div>
          {codeResults.map((item) => (
            <button key={item.sha} onClick={() => { openFile(item.path); setTab('Files'); setCodeResults([]); }} className="block text-left text-xs text-blue-500 hover:underline">
              {item.path}
            </button>
          ))}
        </div>
      )}

      <div className="flex gap-1.5 overflow-x-auto pb-1 border-b border-slate-200 dark:border-ghborder">
        {TABS.map((t) => (
          <button
            key={t}
            onClick={() => setTab(t)}
            className={`px-3 py-2 text-sm rounded-t-lg whitespace-nowrap ${tab === t ? 'bg-blue-600 text-white font-medium' : 'text-slate-600 dark:text-slate-300 hover:bg-slate-200/50 dark:hover:bg-ghsurface'}`}
          >
            {t}
          </button>
        ))}
      </div>

      {tab === 'Files' && (
        <div className="space-y-3">
          {editorFile ? (
            <div className="rounded-xl border border-slate-200 dark:border-ghborder bg-white dark:bg-ghsurface p-4 space-y-3">
              <div className="flex flex-wrap items-center justify-between gap-2">
                <span className="font-mono text-sm font-semibold">{editorFile.path}</span>
                <div className="flex flex-wrap gap-2">
                  <button
                    disabled={editorFile.undo.length === 0}
                    onClick={() => {
                      const prev = editorFile.undo[editorFile.undo.length - 1];
                      setEditorFile({ ...editorFile, content: prev, undo: editorFile.undo.slice(0, -1), redo: [...editorFile.redo, editorFile.content] });
                    }}
                    className="px-2.5 py-1 text-xs rounded border border-slate-300 dark:border-ghborder disabled:opacity-40"
                  >
                    Undo
                  </button>
                  <button
                    disabled={editorFile.redo.length === 0}
                    onClick={() => {
                      const next = editorFile.redo[editorFile.redo.length - 1];
                      setEditorFile({ ...editorFile, content: next, undo: [...editorFile.undo, editorFile.content], redo: editorFile.redo.slice(0, -1) });
                    }}
                    className="px-2.5 py-1 text-xs rounded border border-slate-300 dark:border-ghborder disabled:opacity-40"
                  >
                    Redo
                  </button>
                  {editorFile.path.endsWith('.md') && (
                    <button onClick={() => setMdPreview(!mdPreview)} className="px-2.5 py-1 text-xs rounded border border-slate-300 dark:border-ghborder">
                      {mdPreview ? 'Edit' : 'Preview MD'}
                    </button>
                  )}
                  <button onClick={() => setEditorFile(null)} className="px-2.5 py-1 text-xs rounded border border-slate-300 dark:border-ghborder">Close</button>
                </div>
              </div>

              <div className="flex flex-wrap gap-2">
                <input value={findText} onChange={(e) => setFindText(e.target.value)} placeholder="Find..." className="rounded border border-slate-300 dark:border-ghborder bg-transparent px-2 py-1 text-xs" />
                <input value={replaceText} onChange={(e) => setReplaceText(e.target.value)} placeholder="Replace with..." className="rounded border border-slate-300 dark:border-ghborder bg-transparent px-2 py-1 text-xs" />
                <button
                  onClick={() => {
                    if (!findText) return;
                    setEditorFile({ ...editorFile, undo: [...editorFile.undo, editorFile.content], content: editorFile.content.split(findText).join(replaceText) });
                  }}
                  className="px-2.5 py-1 text-xs rounded bg-slate-700 text-white"
                >
                  Replace All
                </button>
              </div>

              {yamlWarnings.length > 0 && (
                <div className="text-xs text-red-400 bg-red-500/10 p-2 rounded">{yamlWarnings.join(' | ')}</div>
              )}

              {mdPreview ? (
                <div className="prose dark:prose-invert max-w-none p-4 rounded-lg bg-slate-50 dark:bg-ghbg whitespace-pre-wrap text-sm">
                  {editorFile.content}
                </div>
              ) : (
                <textarea
                  value={editorFile.content}
                  onChange={(e) => setEditorFile({ ...editorFile, undo: [...editorFile.undo.slice(-30), editorFile.content], redo: [], content: e.target.value })}
                  rows={18}
                  className="w-full font-mono text-xs rounded-lg border border-slate-300 dark:border-ghborder bg-slate-50 dark:bg-ghbg p-3 focus:outline-none focus:ring-2 focus:ring-blue-500"
                />
              )}

              <div className="flex flex-wrap gap-2">
                <input
                  value={commitMsg}
                  onChange={(e) => setCommitMsg(e.target.value)}
                  placeholder="Commit message"
                  className="flex-1 rounded-lg border border-slate-300 dark:border-ghborder bg-transparent px-3 py-2 text-sm"
                />
                <button onClick={commitEditorFile} className="px-4 py-2 rounded-lg bg-emerald-600 hover:bg-emerald-700 text-white text-sm font-medium">
                  Commit & Push
                </button>
              </div>
            </div>
          ) : (
            <div className="space-y-2">
              <div className="flex flex-wrap items-center justify-between gap-2">
                <div className="flex items-center gap-2">
                  {path && (
                    <button onClick={() => loadDir(path.split('/').slice(0, -1).join('/'))} className="px-2.5 py-1 rounded border border-slate-300 dark:border-ghborder text-xs">
                      ..
                    </button>
                  )}
                  <span className="font-mono text-xs text-slate-500">/{path}</span>
                </div>
                <div className="flex gap-2">
                  <button
                    onClick={() => {
                      const name = prompt('New file path (relative to current directory):');
                      if (name) {
                        const full = path ? `${path}/${name}` : name;
                        setEditorFile({ path: full, content: '', sha: null, undo: [], redo: [] });
                        setCommitMsg(`Create ${full}`);
                      }
                    }}
                    className="inline-flex items-center gap-1 px-3 py-1.5 rounded-lg bg-blue-600 text-white text-xs"
                  >
                    <Plus className="w-3.5 h-3.5" /> New File
                  </button>
                  <a
                    href={`https://github.com/${owner}/${repo}/archive/refs/heads/${branch}.zip`}
                    target="_blank"
                    rel="noreferrer"
                    className="inline-flex items-center gap-1 px-3 py-1.5 rounded-lg border border-slate-300 dark:border-ghborder text-xs"
                  >
                    <Download className="w-3.5 h-3.5" /> Export ZIP
                  </a>
                </div>
              </div>

              <div className="divide-y divide-slate-200 dark:divide-ghborder rounded-xl border border-slate-200 dark:border-ghborder bg-white dark:bg-ghsurface">
                {files.map((item) => (
                  <div key={item.path} className="flex items-center justify-between p-3 hover:bg-slate-50 dark:hover:bg-ghbg/50">
                    <button
                      onClick={() => (item.type === 'dir' ? loadDir(item.path) : openFile(item.path))}
                      className="flex items-center gap-2.5 text-sm text-left flex-1"
                    >
                      {item.type === 'dir' ? <Folder className="w-4 h-4 text-blue-500" /> : <FileCode className="w-4 h-4 text-slate-400" />}
                      <span>{item.name}</span>
                    </button>
                    {item.type !== 'dir' && (
                      <button
                        onClick={async () => {
                          if (!confirm(`Delete ${item.path}?`)) return;
                          await ghFetch(`/repos/${owner}/${repo}/contents/${item.path}`, {
                            method: 'DELETE',
                            headers: { 'Content-Type': 'application/json' },
                            body: JSON.stringify({ message: `Delete ${item.path}`, sha: item.sha, branch })
                          });
                          loadDir(path);
                        }}
                        className="p-1.5 text-red-500 hover:bg-red-500/10 rounded"
                      >
                        <Trash2 className="w-4 h-4" />
                      </button>
                    )}
                  </div>
                ))}
              </div>
            </div>
          )}
        </div>
      )}

      {tab === 'Branches' && (
        <div className="space-y-3">
          <div className="flex gap-2">
            <input value={newBranch} onChange={(e) => setNewBranch(e.target.value)} placeholder="New branch name" className="flex-1 rounded-lg border border-slate-300 dark:border-ghborder bg-transparent px-3 py-2 text-sm" />
            <button
              onClick={async () => {
                if (!newBranch.trim() || branches.length === 0) return;
                const baseSha = branches.find((b) => b.name === branch)?.commit?.sha || branches[0].commit.sha;
                await ghFetch(`/repos/${owner}/${repo}/git/refs`, {
                  method: 'POST',
                  headers: { 'Content-Type': 'application/json' },
                  body: JSON.stringify({ ref: `refs/heads/${newBranch.trim()}`, sha: baseSha })
                });
                setNewBranch('');
                const r = await ghFetch<any[]>(`/repos/${owner}/${repo}/branches`);
                setBranches(r.data);
              }}
              className="px-4 py-2 rounded-lg bg-blue-600 text-white text-sm"
            >
              Create Branch
            </button>
          </div>
          {branches.map((b) => (
            <div key={b.name} className="flex items-center justify-between p-3 rounded-xl border border-slate-200 dark:border-ghborder bg-white dark:bg-ghsurface">
              <button onClick={() => setBranch(b.name)} className="text-left">
                <p className="font-medium text-sm">{b.name} {b.name === branch && <span className="text-xs text-emerald-500">(active)</span>}</p>
                <p className="text-xs text-slate-500">{b.commit.sha.slice(0, 7)} • {b.protected ? 'Protected' : 'Unprotected'}</p>
              </button>
              {b.name !== branch && (
                <button
                  onClick={async () => {
                    if (!confirm(`Delete branch ${b.name}?`)) return;
                    await ghFetch(`/repos/${owner}/${repo}/git/refs/heads/${encodeURIComponent(b.name)}`, { method: 'DELETE' });
                    setBranches(branches.filter((x) => x.name !== b.name));
                  }}
                  className="text-red-500 p-1.5"
                >
                  <Trash2 className="w-4 h-4" />
                </button>
              )}
            </div>
          ))}
        </div>
      )}

      {tab === 'Commits' && (
        <div className="space-y-3">
          {commitDiff && (
            <div className="rounded-xl border border-blue-500/40 bg-white dark:bg-ghsurface p-4 space-y-2">
              <div className="flex justify-between items-center">
                <span className="font-semibold text-sm">Commit Diff: {commitDiff.sha.slice(0, 7)}</span>
                <button onClick={() => setCommitDiff(null)} className="text-xs text-blue-500">Close</button>
              </div>
              {(commitDiff.files || []).map((f: any) => (
                <div key={f.filename} className="space-y-1">
                  <p className="text-xs font-mono font-semibold">{f.filename} (+{f.additions}/-{f.deletions})</p>
                  {f.patch && <pre className="text-xs bg-slate-100 dark:bg-ghbg p-2 rounded overflow-x-auto">{f.patch.slice(0, 1500)}</pre>}
                </div>
              ))}
            </div>
          )}
          {commits.map((c) => (
            <button
              key={c.sha}
              onClick={async () => {
                const { data } = await ghFetch<any>(`/repos/${owner}/${repo}/commits/${c.sha}`);
                setCommitDiff(data);
              }}
              className="w-full text-left p-3 rounded-xl border border-slate-200 dark:border-ghborder bg-white dark:bg-ghsurface hover:border-blue-500/50"
            >
              <p className="text-sm font-medium">{c.commit.message.split('\n')[0]}</p>
              <p className="text-xs text-slate-500">
                {c.commit.author.name} • {c.sha.slice(0, 7)} • {formatRelativeTime(c.commit.author.date)} ({formatIstDateTime(c.commit.author.date)})
              </p>
            </button>
          ))}
        </div>
      )}

      {tab === 'Actions' && (
        <div className="space-y-4">
          <div className="flex flex-wrap gap-2">
            <button onClick={triggerApkBuild} className="inline-flex items-center gap-1.5 px-4 py-2 rounded-lg bg-emerald-600 text-white text-sm font-medium">
              <Play className="w-4 h-4" /> Generate & Build Android APK
            </button>
            <button onClick={loadActions} className="inline-flex items-center gap-1.5 px-3 py-2 rounded-lg border border-slate-300 dark:border-ghborder text-sm">
              <RefreshCw className="w-4 h-4" /> Refresh
            </button>
          </div>

          {activeRun && (
            <div className="rounded-xl border border-blue-500/40 bg-white dark:bg-ghsurface p-4 space-y-2">
              <div className="flex justify-between items-center">
                <p className="font-semibold">Run #{activeRun.run_number}: {activeRun.name}</p>
                <span className="text-xs px-2 py-0.5 rounded bg-blue-500/20 text-blue-400">{activeRun.status} ({activeRun.conclusion || 'live polling 15s'})</span>
              </div>
              <div className="flex gap-2">
                <button onClick={() => ghFetch(`/repos/${owner}/${repo}/actions/runs/${activeRun.id}/rerun`, { method: 'POST' })} className="px-3 py-1 rounded border border-slate-300 dark:border-ghborder text-xs">Re-run</button>
                <button onClick={() => ghFetch(`/repos/${owner}/${repo}/actions/runs/${activeRun.id}/cancel`, { method: 'POST' })} className="px-3 py-1 rounded border border-red-500 text-red-500 text-xs">Cancel</button>
              </div>
              {artifacts.length > 0 && (
                <div className="pt-2 space-y-1">
                  <p className="text-xs font-semibold">Artifacts (Click to Download):</p>
                  {artifacts.map((art) => (
                    <div key={art.id} className="flex justify-between items-center text-xs bg-slate-100 dark:bg-ghbg p-2 rounded">
                      <span>{art.name} ({Math.round(art.size_in_bytes / 1024)} KB)</span>
                      <a href={art.archive_download_url} target="_blank" rel="noreferrer" className="text-blue-500 hover:underline">Download</a>
                    </div>
                  ))}
                </div>
              )}
            </div>
          )}

          <div className="space-y-2">
            <h3 className="text-sm font-semibold">Workflows ({workflows.length})</h3>
            {workflows.map((wf) => (
              <div key={wf.id} className="flex items-center justify-between p-3 rounded-xl border border-slate-200 dark:border-ghborder bg-white dark:bg-ghsurface">
                <div>
                  <p className="text-sm font-medium">{wf.name}</p>
                  <p className="text-xs text-slate-500">{wf.path}</p>
                </div>
                <button
                  onClick={async () => {
                    await ghFetch(`/repos/${owner}/${repo}/actions/workflows/${wf.id}/dispatches`, {
                      method: 'POST',
                      headers: { 'Content-Type': 'application/json' },
                      body: JSON.stringify({ ref: branch })
                    });
                    setMessage(`Dispatched ${wf.name}`);
                    loadActions();
                  }}
                  className="px-3 py-1.5 rounded-lg bg-blue-600 text-white text-xs"
                >
                  Run
                </button>
              </div>
            ))}
          </div>

          <div className="space-y-2">
            <h3 className="text-sm font-semibold">Recent Runs</h3>
            {runs.map((r) => (
              <button
                key={r.id}
                onClick={async () => {
                  setActiveRun(r);
                  const arts = await ghFetch<any>(`/repos/${owner}/${repo}/actions/runs/${r.id}/artifacts`);
                  setArtifacts(arts.data.artifacts || []);
                }}
                className="w-full text-left p-3 rounded-xl border border-slate-200 dark:border-ghborder bg-white dark:bg-ghsurface"
              >
                <p className="text-sm font-medium">#{r.run_number} • {r.name || r.display_title}</p>
                <p className="text-xs text-slate-500">
                  {r.status} ({r.conclusion || 'in progress'}) • {r.head_branch} • {formatRelativeTime(r.updated_at)} ({formatIstDateTime(r.updated_at)})
                </p>
              </button>
            ))}
          </div>
        </div>
      )}

      {tab === 'Issues' && (
        <div className="space-y-3">
          <div className="flex gap-2">
            <input value={newIssueTitle} onChange={(e) => setNewIssueTitle(e.target.value)} placeholder="New issue title..." className="flex-1 rounded-lg border border-slate-300 dark:border-ghborder bg-transparent px-3 py-2 text-sm" />
            <button
              onClick={async () => {
                if (!newIssueTitle.trim()) return;
                await ghFetch(`/repos/${owner}/${repo}/issues`, {
                  method: 'POST',
                  headers: { 'Content-Type': 'application/json' },
                  body: JSON.stringify({ title: newIssueTitle.trim() })
                });
                setNewIssueTitle('');
                const r = await ghFetch<any[]>(`/repos/${owner}/${repo}/issues?state=all`);
                setIssues(r.data.filter((i) => !i.pull_request));
              }}
              className="px-4 py-2 rounded-lg bg-blue-600 text-white text-sm"
            >
              Create Issue
            </button>
          </div>
          {issues.map((i) => (
            <div key={i.id} className="flex items-center justify-between p-3 rounded-xl border border-slate-200 dark:border-ghborder bg-white dark:bg-ghsurface">
              <div>
                <p className="text-sm font-medium">#{i.number} {i.title}</p>
                <p className="text-xs text-slate-500">{i.state.toUpperCase()} • {formatRelativeTime(i.updated_at)}</p>
              </div>
              <button
                onClick={async () => {
                  const next = i.state === 'open' ? 'closed' : 'open';
                  await ghFetch(`/repos/${owner}/${repo}/issues/${i.number}`, {
                    method: 'PATCH',
                    headers: { 'Content-Type': 'application/json' },
                    body: JSON.stringify({ state: next })
                  });
                  setIssues(issues.map((x) => (x.id === i.id ? { ...x, state: next } : x)));
                }}
                className="px-3 py-1 rounded border border-slate-300 dark:border-ghborder text-xs"
              >
                {i.state === 'open' ? 'Close' : 'Reopen'}
              </button>
            </div>
          ))}
        </div>
      )}

      {tab === 'Pull Requests' && (
        <div className="space-y-3">
          {pulls.map((pr) => (
            <div key={pr.id} className="p-3 rounded-xl border border-slate-200 dark:border-ghborder bg-white dark:bg-ghsurface space-y-2">
              <p className="text-sm font-semibold">#{pr.number} {pr.title}</p>
              <p className="text-xs text-slate-500">{pr.head.ref} → {pr.base.ref} • {formatRelativeTime(pr.updated_at)}</p>
              <div className="flex gap-2">
                <button
                  onClick={async () => {
                    await ghFetch(`/repos/${owner}/${repo}/pulls/${pr.number}/reviews`, {
                      method: 'POST',
                      headers: { 'Content-Type': 'application/json' },
                      body: JSON.stringify({ event: 'APPROVE', body: 'Approved via GitHub Manager Pro' })
                    });
                    setMessage(`Approved PR #${pr.number}`);
                  }}
                  className="px-3 py-1 rounded bg-emerald-600 text-white text-xs"
                >
                  Approve
                </button>
                <button
                  onClick={async () => {
                    if (!confirm(`Merge PR #${pr.number}?`)) return;
                    await ghFetch(`/repos/${owner}/${repo}/pulls/${pr.number}/merge`, { method: 'PUT', headers: { 'Content-Type': 'application/json' }, body: JSON.stringify({ merge_method: 'merge' }) });
                    setPulls(pulls.filter((x) => x.id !== pr.id));
                    setMessage(`Merged PR #${pr.number}`);
                  }}
                  className="px-3 py-1 rounded bg-blue-600 text-white text-xs"
                >
                  Merge
                </button>
              </div>
            </div>
          ))}
        </div>
      )}

      {tab === 'Releases' && (
        <div className="space-y-3">
          <div className="rounded-xl border border-slate-200 dark:border-ghborder bg-white dark:bg-ghsurface p-4 space-y-2">
            <h3 className="text-sm font-semibold">Create Release</h3>
            <div className="flex gap-2">
              <input value={relTag} onChange={(e) => setRelTag(e.target.value)} placeholder="v1.0.0" className="w-36 rounded-lg border border-slate-300 dark:border-ghborder bg-transparent px-3 py-2 text-sm" />
              <input value={relNotes} onChange={(e) => setRelNotes(e.target.value)} placeholder="Release notes..." className="flex-1 rounded-lg border border-slate-300 dark:border-ghborder bg-transparent px-3 py-2 text-sm" />
              <button
                onClick={async () => {
                  await ghFetch(`/repos/${owner}/${repo}/releases`, {
                    method: 'POST',
                    headers: { 'Content-Type': 'application/json' },
                    body: JSON.stringify({ tag_name: relTag, name: relTag, body: relNotes })
                  });
                  setRelNotes('');
                  const r = await ghFetch<any[]>(`/repos/${owner}/${repo}/releases`);
                  setReleases(r.data);
                }}
                className="px-4 py-2 rounded-lg bg-blue-600 text-white text-sm"
              >
                Publish
              </button>
            </div>
          </div>
          {releases.map((rel) => (
            <div key={rel.id} className="p-3 rounded-xl border border-slate-200 dark:border-ghborder bg-white dark:bg-ghsurface flex justify-between items-center">
              <div>
                <p className="text-sm font-semibold">{rel.tag_name} • {rel.name}</p>
                <p className="text-xs text-slate-500">{formatRelativeTime(rel.published_at || rel.created_at)} ({formatIstDateTime(rel.published_at || rel.created_at)})</p>
              </div>
              <div className="flex gap-2">
                <button
                  onClick={() => {
                    navigator.clipboard?.writeText(rel.html_url);
                    setMessage('Release link copied to clipboard');
                  }}
                  className="p-1.5 text-blue-500"
                >
                  <Share2 className="w-4 h-4" />
                </button>
                <button
                  onClick={async () => {
                    if (!confirm(`Delete release ${rel.tag_name}?`)) return;
                    await ghFetch(`/repos/${owner}/${repo}/releases/${rel.id}`, { method: 'DELETE' });
                    setReleases(releases.filter((x) => x.id !== rel.id));
                  }}
                  className="p-1.5 text-red-500"
                >
                  <Trash2 className="w-4 h-4" />
                </button>
              </div>
            </div>
          ))}
        </div>
      )}

      {tab === 'Security & Secrets' && (
        <div className="space-y-4">
          <div className="grid grid-cols-3 gap-3">
            <div className="p-3 rounded-xl border border-slate-200 dark:border-ghborder bg-white dark:bg-ghsurface">
              <p className="text-xs text-slate-500 flex items-center gap-1"><Shield className="w-3.5 h-3.5" /> Dependabot</p>
              <p className="text-xl font-bold">{alertsCount.dependabot}</p>
            </div>
            <div className="p-3 rounded-xl border border-slate-200 dark:border-ghborder bg-white dark:bg-ghsurface">
              <p className="text-xs text-slate-500">Code Scanning</p>
              <p className="text-xl font-bold">{alertsCount.code}</p>
            </div>
            <div className="p-3 rounded-xl border border-slate-200 dark:border-ghborder bg-white dark:bg-ghsurface">
              <p className="text-xs text-slate-500">Secret Scanning</p>
              <p className="text-xl font-bold">{alertsCount.secret}</p>
            </div>
          </div>

          <div className="p-4 rounded-xl border border-slate-200 dark:border-ghborder bg-white dark:bg-ghsurface space-y-2">
            <h3 className="text-sm font-semibold flex items-center gap-1.5"><Key className="w-4 h-4" /> Repository Secrets (Write-only, Sealed Box Encrypted)</h3>
            <div className="flex flex-wrap gap-2">
              <input value={secName} onChange={(e) => setSecName(e.target.value)} placeholder="SECRET_NAME" className="rounded border border-slate-300 dark:border-ghborder bg-transparent px-3 py-1.5 text-sm" />
              <input type="password" value={secVal} onChange={(e) => setSecVal(e.target.value)} placeholder="Secret value" className="flex-1 rounded border border-slate-300 dark:border-ghborder bg-transparent px-3 py-1.5 text-sm" />
              <button onClick={saveSecret} className="px-4 py-1.5 rounded bg-blue-600 text-white text-sm">Save Secret</button>
            </div>
            {secrets.map((s) => (
              <div key={s.name} className="flex justify-between items-center text-xs pt-1">
                <span className="font-mono">{s.name}</span>
                <button
                  onClick={async () => {
                    await ghFetch(`/repos/${owner}/${repo}/actions/secrets/${s.name}`, { method: 'DELETE' });
                    loadSecurityAndSecrets();
                  }}
                  className="text-red-500"
                >
                  Delete
                </button>
              </div>
            ))}
          </div>

          <div className="p-4 rounded-xl border border-slate-200 dark:border-ghborder bg-white dark:bg-ghsurface space-y-2">
            <h3 className="text-sm font-semibold">Repository Variables</h3>
            <div className="flex flex-wrap gap-2">
              <input value={varName} onChange={(e) => setVarName(e.target.value)} placeholder="VAR_NAME" className="rounded border border-slate-300 dark:border-ghborder bg-transparent px-3 py-1.5 text-sm" />
              <input value={varVal} onChange={(e) => setVarVal(e.target.value)} placeholder="Value" className="flex-1 rounded border border-slate-300 dark:border-ghborder bg-transparent px-3 py-1.5 text-sm" />
              <button
                onClick={async () => {
                  await ghFetch(`/repos/${owner}/${repo}/actions/variables`, {
                    method: 'POST',
                    headers: { 'Content-Type': 'application/json' },
                    body: JSON.stringify({ name: varName.trim().toUpperCase(), value: varVal })
                  });
                  setVarName('');
                  setVarVal('');
                  loadSecurityAndSecrets();
                }}
                className="px-4 py-1.5 rounded bg-blue-600 text-white text-sm"
              >
                Add Variable
              </button>
            </div>
            {variables.map((v) => (
              <div key={v.name} className="flex justify-between items-center text-xs pt-1">
                <span className="font-mono">{v.name} = {v.value}</span>
                <button
                  onClick={async () => {
                    await ghFetch(`/repos/${owner}/${repo}/actions/variables/${v.name}`, { method: 'DELETE' });
                    loadSecurityAndSecrets();
                  }}
                  className="text-red-500"
                >
                  Delete
                </button>
              </div>
            ))}
          </div>
        </div>
      )}

      {tab === 'Settings' && (
        <div className="space-y-4">
          <div className="p-4 rounded-xl border border-slate-200 dark:border-ghborder bg-white dark:bg-ghsurface space-y-3">
            <h3 className="font-semibold text-sm">Repository Metadata</h3>
            <input value={editDesc} onChange={(e) => setEditDesc(e.target.value)} placeholder="Description" className="w-full rounded-lg border border-slate-300 dark:border-ghborder bg-transparent px-3 py-2 text-sm" />
            <div className="flex gap-2">
              <button
                onClick={async () => {
                  await ghFetch(`/repos/${owner}/${repo}`, {
                    method: 'PATCH',
                    headers: { 'Content-Type': 'application/json' },
                    body: JSON.stringify({ description: editDesc })
                  });
                  setMessage('Repository description updated.');
                }}
                className="px-4 py-2 rounded-lg bg-blue-600 text-white text-sm"
              >
                Save Changes
              </button>
              <button
                onClick={async () => {
                  await ghFetch(`/repos/${owner}/${repo}/pages/builds`, { method: 'POST' });
                  setMessage('Triggered GitHub Pages deploy.');
                }}
                className="px-4 py-2 rounded-lg border border-slate-300 dark:border-ghborder text-sm"
              >
                Trigger Pages Deploy
              </button>
            </div>
          </div>

          <div className="p-4 rounded-xl border border-red-500/40 bg-red-500/5 space-y-2">
            <h3 className="font-semibold text-sm text-red-500">Danger Zone: Delete Repository</h3>
            <p className="text-xs text-slate-500">Type <code>{repo}</code> to confirm permanent deletion.</p>
            <div className="flex gap-2">
              <input value={deleteTyped} onChange={(e) => setDeleteTyped(e.target.value)} placeholder={repo} className="flex-1 rounded-lg border border-red-500/50 bg-transparent px-3 py-2 text-sm" />
              <button
                disabled={deleteTyped !== repo}
                onClick={async () => {
                  await ghFetch(`/repos/${owner}/${repo}`, { method: 'DELETE' });
                  onDeleted();
                }}
                className="px-4 py-2 rounded-lg bg-red-600 disabled:opacity-40 text-white text-sm"
              >
                Delete Repository
              </button>
            </div>
          </div>
        </div>
      )}
    </div>
  );
};
