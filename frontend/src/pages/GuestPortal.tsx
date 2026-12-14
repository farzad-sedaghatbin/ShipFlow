import { useState } from 'react';
import { useSearchParams } from 'react-router-dom';
import { useTranslation } from 'react-i18next';
import { useForm } from 'react-hook-form';
import { zodResolver } from '@hookform/resolvers/zod';
import { z } from 'zod';
import { useQuery } from '@tanstack/react-query';
import { ArrowLeft, KeyRound, LogOut } from 'lucide-react';
import guestService from '../services/guestService';
import SharedViewContent from '../components/SharedViewContent';
import { Button } from '../components/ui/button';
import { Card } from '../components/ui/card';
import { Badge } from '../components/ui/badge';
import { Input } from '../components/ui/input';
import { Label } from '../components/ui/label';
import { Skeleton } from '../components/ui/skeleton';
import { Dialog, DialogContent, DialogFooter, DialogHeader, DialogTitle } from '../components/ui/dialog';
import { useAuth, useToast } from '../contexts';
import { getUserFriendlyError } from '../utils/errorMessages';
import { pitchStatusLabel } from '../utils/statusLabel';

const passwordSchema = z.object({
  currentPassword: z.string().min(1, 'guest.currentRequired'),
  newPassword: z.string().min(8, 'guest.passwordRule'),
});

function PasswordDialog({ open, onClose }: { open: boolean; onClose: () => void }) {
  const { t } = useTranslation();
  const { showSuccess, showError } = useToast();
  const {
    register,
    handleSubmit,
    reset,
    formState: { errors, isSubmitting },
  } = useForm({ resolver: zodResolver(passwordSchema), defaultValues: { currentPassword: '', newPassword: '' } });

  const close = () => {
    reset();
    onClose();
  };
  const submit = handleSubmit(async ({ currentPassword, newPassword }) => {
    try {
      await guestService.changePassword(currentPassword, newPassword);
      showSuccess(t('guest.passwordChanged'));
      close();
    } catch (error) {
      showError(getUserFriendlyError(error, t('guest.passwordFailed')));
    }
  });

  return (
    <Dialog open={open} onOpenChange={(next) => !next && close()}>
      <DialogContent className="sm:max-w-md">
        <DialogHeader>
          <DialogTitle>{t('guest.changePassword')}</DialogTitle>
        </DialogHeader>
        <form onSubmit={submit} className="space-y-4" noValidate>
          {(['currentPassword', 'newPassword'] as const).map((field) => (
            <div key={field} className="space-y-1">
              <Label htmlFor={field}>{t(`guest.${field}`)}</Label>
              <Input id={field} type="password" {...register(field)} />
              {errors[field]?.message && <p className="text-xs text-destructive">{t(errors[field]!.message!)}</p>}
            </div>
          ))}
          <DialogFooter>
            <Button type="button" variant="outline" onClick={close}>
              {t('common.cancel')}
            </Button>
            <Button type="submit" disabled={isSubmitting}>
              {t('common.save')}
            </Button>
          </DialogFooter>
        </form>
      </DialogContent>
    </Dialog>
  );
}

/** Everything a guest account sees: one project's shaped pitches and its roadmap, read-only. */
export default function GuestPortal() {
  const { t } = useTranslation();
  const { logout } = useAuth();
  const [params, setParams] = useSearchParams();
  const [passwordOpen, setPasswordOpen] = useState(false);
  const pitchId = Number(params.get('pitch')) || null;
  const roadmapTab = params.get('tab') === 'roadmap';

  const project = useQuery({ queryKey: ['guest', 'project'], queryFn: guestService.project, retry: false });
  const view = useQuery({
    queryKey: ['guest', pitchId ?? 'roadmap'],
    queryFn: () => (pitchId ? guestService.pitch(pitchId) : guestService.roadmap()),
    enabled: pitchId != null || roadmapTab,
    retry: false,
  });

  const loading = <Skeleton className="h-64 w-full" />;
  const unavailable = <p className="text-muted-foreground">{t('guest.unavailable')}</p>;

  return (
    <div className="min-h-screen bg-background text-foreground">
      <header className="border-b">
        <div className="mx-auto flex max-w-3xl flex-wrap items-center justify-between gap-2 p-4">
          <div className="font-semibold">{project.data?.projectName ?? 'ShipFlow'}</div>
          <div className="flex gap-1">
            <Button variant="ghost" size="sm" onClick={() => setPasswordOpen(true)}>
              <KeyRound className="h-4 w-4 me-1" aria-hidden="true" />
              {t('guest.changePassword')}
            </Button>
            <Button variant="ghost" size="sm" onClick={logout}>
              <LogOut className="h-4 w-4 me-1" aria-hidden="true" />
              {t('guest.signOut')}
            </Button>
          </div>
        </div>
      </header>

      <main className="mx-auto max-w-3xl space-y-4 p-4">
        {pitchId ? (
          <>
            <Button variant="ghost" size="sm" onClick={() => setParams({})}>
              <ArrowLeft className="h-4 w-4 me-1 rtl:rotate-180" aria-hidden="true" />
              {t('guest.back')}
            </Button>
            {view.isLoading ? loading : view.data ? <SharedViewContent view={view.data} /> : unavailable}
          </>
        ) : (
          <>
            <div className="flex gap-2">
              <Button variant={roadmapTab ? 'ghost' : 'default'} size="sm" onClick={() => setParams({})}>
                {t('guest.pitches')}
              </Button>
              <Button variant={roadmapTab ? 'default' : 'ghost'} size="sm" onClick={() => setParams({ tab: 'roadmap' })}>
                {t('share.roadmapTitle')}
              </Button>
            </div>
            {roadmapTab ? (
              view.isLoading ? loading : view.data ? <SharedViewContent view={view.data} /> : unavailable
            ) : project.isLoading ? (
              loading
            ) : !project.data ? (
              unavailable
            ) : project.data.pitches.length === 0 ? (
              <p className="text-muted-foreground">{t('guest.noPitches')}</p>
            ) : (
              <ul className="space-y-2">
                {project.data.pitches.map((pitch) => (
                  <li key={pitch.id}>
                    <Card>
                      <button
                        type="button"
                        className="flex w-full items-center justify-between gap-2 p-4 text-start"
                        onClick={() => setParams({ pitch: String(pitch.id) })}
                      >
                        <span>{pitch.title}</span>
                        <Badge variant="secondary">{pitchStatusLabel(t, pitch.status)}</Badge>
                      </button>
                    </Card>
                  </li>
                ))}
              </ul>
            )}
          </>
        )}
      </main>
      <PasswordDialog open={passwordOpen} onClose={() => setPasswordOpen(false)} />
    </div>
  );
}
