import { describe, it, expect } from 'vitest';
import { taskKey, taskMatchesQuery } from '../taskKey';

const task = { id: 42, projectKey: 'SUP', title: 'Fix the login redirect' };

describe('taskKey', () => {
  it('uses the project key when known', () => {
    expect(taskKey(task)).toBe('SUP-42');
  });
  it('falls back to #id', () => {
    expect(taskKey({ id: 7 })).toBe('#7');
  });
});

describe('taskMatchesQuery', () => {
  it('matches everything for an empty query', () => {
    expect(taskMatchesQuery(task, '  ')).toBe(true);
  });
  it('matches by full key, bare number and #number', () => {
    expect(taskMatchesQuery(task, 'SUP-42')).toBe(true);
    expect(taskMatchesQuery(task, 'sup-42')).toBe(true);
    expect(taskMatchesQuery(task, '42')).toBe(true);
    expect(taskMatchesQuery(task, '#42')).toBe(true);
  });
  it('matches a number prefix but not an unrelated number', () => {
    expect(taskMatchesQuery(task, '4')).toBe(true);
    expect(taskMatchesQuery(task, '43')).toBe(false);
  });
  it('still matches by title', () => {
    expect(taskMatchesQuery(task, 'login')).toBe(true);
    expect(taskMatchesQuery(task, 'zzz')).toBe(false);
  });
});
