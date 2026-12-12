import { Task } from '../types';

/** Human-readable task number: `KEY-12` when the project key is known, otherwise `#12`. */
export const taskKey = (t: Pick<Task, 'id' | 'projectKey'>): string =>
  t.projectKey ? `${t.projectKey}-${t.id}` : `#${t.id}`;

/** True when `query` matches the task's number (`KEY-12`, `12`, `#12`) or its title. */
export const taskMatchesQuery = (t: Pick<Task, 'id' | 'projectKey' | 'title'>, query: string): boolean => {
  const q = query.trim().toLowerCase();
  if (!q) return true;
  const key = taskKey(t).toLowerCase();
  const id = String(t.id);
  const bare = q.replace(/^#/, '');
  return (
    t.title.toLowerCase().includes(q) ||
    key.includes(q) ||
    id === bare ||
    (/^\d+$/.test(bare) && id.startsWith(bare))
  );
};
