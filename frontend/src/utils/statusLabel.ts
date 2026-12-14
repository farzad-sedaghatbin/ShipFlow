import { TFunction } from 'i18next';

/** Translated label of a pitch status such as IN_PROGRESS, falling back to the plain words. */
export const pitchStatusLabel = (t: TFunction, status: string) => {
  const key = status.toLowerCase().replace(/_(\w)/g, (_, letter: string) => letter.toUpperCase());
  return t(`pitches.status.${key}`, status.replace(/_/g, ' '));
};

/** Translated label of an epic status, falling back to the plain words. */
export const epicStatusLabel = (t: TFunction, status: string) =>
  t(`epics.statusValues.${status}`, status.replace(/_/g, ' '));
