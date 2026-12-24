import { useTranslation } from 'react-i18next';
import { Card, CardContent, CardHeader, CardTitle } from './ui/card';
import { Badge } from './ui/badge';
import { Markdown } from './ui/markdown';
import { SharedView } from '../services/shareService';
import { epicStatusLabel, pitchStatusLabel } from '../utils/statusLabel';

const SECTIONS = ['description', 'problemStatement', 'solution', 'rabbitHoles', 'risks', 'noGos'] as const;

/** Height of the hill at a position from 0 to 100, in SVG units (0 is the top). */
export const hillY = (position: number) => 110 - 90 * Math.sin((Math.min(100, Math.max(0, position)) / 100) * Math.PI);

function Hill({ scopes }: { scopes: NonNullable<SharedView['hillChart']> }) {
  const { t } = useTranslation();
  const curve = Array.from({ length: 51 }, (_, i) => `${i * 2 * 4},${hillY(i * 2)}`).join(' ');
  return (
    <Card>
      <CardHeader>
        <CardTitle className="text-base">{t('share.progress')}</CardTitle>
      </CardHeader>
      <CardContent className="space-y-3">
        {scopes.length === 0 ? (
          <p className="text-sm text-muted-foreground">{t('share.noScopes')}</p>
        ) : (
          <>
            {/* The hill reads left to right in every language */}
            <div dir="ltr">
            <svg viewBox="-10 0 420 130" className="w-full" role="img" aria-label={t('share.progress')}>
              <polyline points={curve} fill="none" stroke="currentColor" strokeOpacity="0.3" strokeWidth="2" />
              <line x1="200" x2="200" y1="10" y2="120" stroke="currentColor" strokeOpacity="0.2" strokeDasharray="4" />
              {scopes.map((scope, i) => (
                <g key={i} className="text-primary">
                  <circle cx={scope.position * 4} cy={hillY(scope.position)} r="8" fill="currentColor" />
                  <text x={scope.position * 4} y={hillY(scope.position) - 11} textAnchor="middle" fontSize="11" fill="currentColor">
                    {i + 1}
                  </text>
                </g>
              ))}
            </svg>
            </div>
            <ol className="list-decimal ps-5 text-sm space-y-1">
              {scopes.map((scope, i) => (
                <li key={i}>
                  {scope.name} <span className="text-muted-foreground">({scope.position}%)</span>
                </li>
              ))}
            </ol>
          </>
        )}
      </CardContent>
    </Card>
  );
}

function Roadmap({ epics }: { epics: NonNullable<SharedView['roadmap']> }) {
  const { t, i18n } = useTranslation();
  const date = (value?: string) => (value ? new Date(value).toLocaleDateString(i18n.language) : '?');
  if (epics.length === 0) {
    return <p className="text-sm text-muted-foreground">{t('share.noEpics')}</p>;
  }
  return (
    <div className="space-y-3">
      {epics.map((epic, i) => (
        <Card key={i} className="border-s-4" style={{ borderInlineStartColor: epic.color || undefined }}>
          <CardHeader className="pb-2">
            <CardTitle className="text-base flex flex-wrap items-center gap-2">
              {epic.name}
              <Badge variant="secondary">{epicStatusLabel(t, epic.status)}</Badge>
            </CardTitle>
            {(epic.startDate || epic.endDate) && (
              <p className="text-xs text-muted-foreground">
                {date(epic.startDate)} – {date(epic.endDate)}
              </p>
            )}
          </CardHeader>
          {epic.pitches.length > 0 && (
            <CardContent>
              <ul className="space-y-1 text-sm">
                {epic.pitches.map((pitch, j) => (
                  <li key={j} className="flex flex-wrap items-center gap-2">
                    <span>{pitch.title}</span>
                    <Badge variant="outline">{pitchStatusLabel(t, pitch.status)}</Badge>
                  </li>
                ))}
              </ul>
            </CardContent>
          )}
        </Card>
      ))}
    </div>
  );
}

/** Read-only rendering of a {@link SharedView}. Used by public share links and the guest portal. */
export default function SharedViewContent({ view }: { view: SharedView }) {
  const { t } = useTranslation();
  const { pitch } = view;
  return (
    <div className="space-y-4">
      <header>
        <p className="text-sm text-muted-foreground">{view.projectName}</p>
        <h1 className="text-2xl font-bold">{pitch ? pitch.title : t('share.roadmapTitle')}</h1>
        {pitch && (
          <div className="mt-2 flex flex-wrap gap-2">
            <Badge variant="secondary">{pitchStatusLabel(t, pitch.status)}</Badge>
            {pitch.appetiteDays ? <Badge variant="outline">{t('share.appetite', { days: pitch.appetiteDays })}</Badge> : null}
          </div>
        )}
      </header>

      {view.hillChart && <Hill scopes={view.hillChart} />}

      {pitch &&
        SECTIONS.map((key) =>
          pitch[key] ? (
            <Card key={key}>
              <CardHeader className="pb-2">
                <CardTitle className="text-base">{t(`share.section.${key}`)}</CardTitle>
              </CardHeader>
              <CardContent>
                <Markdown content={pitch[key] as string} preserveLineBreaks />
              </CardContent>
            </Card>
          ) : null,
        )}

      {view.roadmap && <Roadmap epics={view.roadmap} />}
    </div>
  );
}
