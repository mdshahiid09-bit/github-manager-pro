export function formatRelativeTime(iso?: string | null): string {
  if (!iso) return 'Unknown';
  const date = new Date(iso);
  if (Number.isNaN(date.getTime())) return 'Unknown';
  const sec = Math.max(0, Math.floor((Date.now() - date.getTime()) / 1000));
  if (sec < 45) return 'Just now';
  if (sec < 90) return '1 min ago';
  if (sec < 3600) return `${Math.floor(sec / 60)} min ago`;
  if (sec < 5400) return '1 hr ago';
  if (sec < 86400) return `${Math.floor(sec / 3600)} hr ago`;
  if (sec < 172800) return '1 day ago';
  if (sec < 2592000) return `${Math.floor(sec / 86400)} days ago`;
  return `${Math.floor(sec / 2592000)} mo ago`;
}

export function formatIstDateTime(iso?: string | null): string {
  if (!iso) return 'Unknown time';
  const date = new Date(iso);
  if (Number.isNaN(date.getTime())) return 'Unknown time';
  return (
    new Intl.DateTimeFormat('en-IN', {
      timeZone: 'Asia/Kolkata',
      day: '2-digit',
      month: 'short',
      year: 'numeric',
      hour: '2-digit',
      minute: '2-digit',
      hour12: true
    }).format(date) + ' IST'
  );
}
