import { describe, it, expect, vi } from 'vitest';
import { render, screen } from '@testing-library/react';
import { createInstance } from 'i18next';
import { I18nextProvider } from 'react-i18next';
import { CycleHealthSummary } from '../components/CycleHealthSummary';
import { pitchHealthService, CycleHealthSummaryDTO } from '../services/pitchHealthService';
import en from '../i18n/locales/en.json';
import fa from '../i18n/locales/fa.json';

vi.mock('../contexts', () => ({
  useProject: () => ({ isScrumProject: false }),
}));

const summary = (daysLeft: number): CycleHealthSummaryDTO =>
  ({
    cycleName: 'Cycle 1',
    overallHealth: 'LOW',
    healthColor: 'green',
    daysLeft,
    cycleProgressPercent: 50,
    budgetUsedPercent: 10,
    totalActualHours: 1,
    totalAppetiteHours: 10,
    totalPitches: 0,
    healthyPitches: 0,
    atRiskPitches: 0,
    criticalPitches: 0,
    pitchHealthList: [],
  }) as unknown as CycleHealthSummaryDTO;

// The shipped locale files, so a broken plural key fails here.
const realI18n = () => {
  const i18n = createInstance();
  i18n.init({
    lng: 'en',
    initImmediate: false,
    resources: { en: { translation: en }, fa: { translation: fa } },
    interpolation: { escapeValue: false },
  });
  return i18n;
};

describe('CycleHealthSummary days left card', () => {
  it.each([
    [22, 'days left'],
    [1, 'day left'],
  ])('labels %i with "%s"', async (daysLeft, label) => {
    vi.spyOn(pitchHealthService, 'getCycleHealth').mockResolvedValue(summary(daysLeft));

    render(
      <I18nextProvider i18n={realI18n()}>
        <CycleHealthSummary cycleId={1} />
      </I18nextProvider>,
    );

    expect(await screen.findByText(label)).toBeInTheDocument();
    expect(screen.getByText(String(daysLeft))).toBeInTheDocument();
  });

  it.each(['en', 'fa'])('has no unparsed ICU syntax in the %s plural labels', (lng) => {
    const i18n = realI18n();
    for (const key of ['daysLeft', 'criticalStoriesMessage', 'atRiskStoriesMessage']) {
      for (const count of [1, 5]) {
        expect(i18n.t(`healthOverview.${key}`, { count, lng })).not.toMatch(/[{}]|plural/);
      }
    }
  });
});
