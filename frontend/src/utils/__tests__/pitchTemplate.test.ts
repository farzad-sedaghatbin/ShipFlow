import { describe, it, expect } from 'vitest';
import { applyPitchTemplate } from '../pitchTemplate';
import { CreatePitchRequest, PitchTemplate } from '../../types';

const blank = {
  title: '',
  appetiteDays: undefined,
  problemStatement: '',
  solution: '',
  rabbitHoles: '',
  risks: '',
  noGos: '',
} as CreatePitchRequest;

const bugFix: PitchTemplate = {
  id: 1,
  name: 'Bug batch',
  problemStatement: 'Bugs pile up',
  solution: 'Fix them',
  risks: null,
  appetiteDays: 10,
};

const spike: PitchTemplate = { id: 2, name: 'Spike', problemStatement: 'Unknown', appetiteDays: 5 };

describe('applyPitchTemplate', () => {
  it('fills empty fields and the appetite', () => {
    const result = applyPitchTemplate(blank, bugFix);
    expect(result).toMatchObject({
      problemStatement: 'Bugs pile up',
      solution: 'Fix them',
      risks: '',
      appetiteDays: 10,
    });
  });

  it('never overwrites what the user typed', () => {
    const typed = { ...blank, solution: 'My own idea', appetiteDays: 3 };
    const result = applyPitchTemplate(typed, bugFix);
    expect(result.solution).toBe('My own idea');
    expect(result.appetiteDays).toBe(3);
    expect(result.problemStatement).toBe('Bugs pile up');
  });

  it('replaces untouched template text when another template is picked, keeping edits', () => {
    const first = applyPitchTemplate(blank, bugFix);
    const edited = { ...first, problemStatement: 'Edited by me' };
    const result = applyPitchTemplate(edited, spike, bugFix);
    expect(result.problemStatement).toBe('Edited by me');
    expect(result.solution).toBe('');
    expect(result.appetiteDays).toBe(5);
  });
});
