import { CreatePitchRequest, PitchTemplate } from '../types';

const FIELDS = ['problemStatement', 'solution', 'rabbitHoles', 'risks', 'noGos', 'appetiteDays'] as const;

/**
 * Pre-fills the shaping fields of a new pitch from a template without overwriting the user's
 * work: a field is filled only when it is empty, or still holds exactly what the previously
 * chosen template put there (so switching templates replaces untouched template text).
 */
export function applyPitchTemplate(
  pitch: CreatePitchRequest,
  template: PitchTemplate,
  previous?: PitchTemplate | null,
): CreatePitchRequest {
  const next: Record<string, unknown> = { ...pitch };
  for (const field of FIELDS) {
    const current = next[field];
    const isEmpty = typeof current === 'string' ? !current.trim() : !current;
    const isUntouched = !!previous?.[field] && current === previous[field];
    if (isEmpty || isUntouched) {
      next[field] = template[field] ?? (isUntouched ? (field === 'appetiteDays' ? undefined : '') : current);
    }
  }
  return next as unknown as CreatePitchRequest;
}
