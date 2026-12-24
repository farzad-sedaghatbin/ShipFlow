import { useTranslation } from 'react-i18next';
import { useForm } from 'react-hook-form';
import { zodResolver } from '@hookform/resolvers/zod';
import { z } from 'zod';
import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query';
import { Trash2 } from 'lucide-react';
import { Button } from '../ui/button';
import { Input } from '../ui/input';
import { Label } from '../ui/label';
import guestService from '../../services/guestService';
import { useToast } from '../../contexts';
import { getUserFriendlyError } from '../../utils/errorMessages';

const schema = z.object({
  username: z.string().trim().min(1, 'guest.usernameRequired').max(100),
  email: z.union([z.literal(''), z.string().email('guest.emailInvalid')]),
  password: z.string().min(8, 'guest.passwordRule'),
});

/** Invite external stakeholders who may only read this project's shaped pitches and roadmap. */
export function ProjectGuestsTab({ projectId }: { projectId: number }) {
  const { t } = useTranslation();
  const { showSuccess, showError } = useToast();
  const queryClient = useQueryClient();
  const key = ['project-guests', projectId];
  const guests = useQuery({ queryKey: key, queryFn: () => guestService.list(projectId) });
  const {
    register,
    handleSubmit,
    reset,
    formState: { errors, isSubmitting },
  } = useForm({ resolver: zodResolver(schema), defaultValues: { username: '', email: '', password: '' } });

  const submit = handleSubmit(async ({ username, email, password }) => {
    try {
      await guestService.invite(projectId, { username, email: email || undefined, password });
      reset();
      queryClient.invalidateQueries({ queryKey: key });
      showSuccess(t('guest.invited'));
    } catch (error) {
      showError(getUserFriendlyError(error, t('guest.inviteFailed')));
    }
  });

  const remove = useMutation({
    mutationFn: (userId: number) => guestService.remove(projectId, userId),
    onSuccess: () => queryClient.invalidateQueries({ queryKey: key }),
    onError: (error) => showError(getUserFriendlyError(error, t('guest.removeFailed'))),
  });

  return (
    <div className="space-y-4">
      <p className="text-sm text-muted-foreground">{t('guest.explain')}</p>
      <form onSubmit={submit} className="grid gap-3 sm:grid-cols-3" noValidate>
        {(['username', 'email', 'password'] as const).map((field) => (
          <div key={field} className="space-y-1">
            <Label htmlFor={`guest-${field}`}>{t(`guest.${field}`)}</Label>
            <Input id={`guest-${field}`} type={field === 'password' ? 'password' : 'text'} autoComplete="off" {...register(field)} />
            {errors[field]?.message && <p className="text-xs text-destructive">{t(errors[field]!.message!)}</p>}
          </div>
        ))}
        <div className="sm:col-span-3">
          <Button type="submit" disabled={isSubmitting}>
            {t('guest.invite')}
          </Button>
        </div>
      </form>
      {guests.data?.length === 0 && <p className="text-sm text-muted-foreground">{t('guest.none')}</p>}
      <ul className="space-y-2">
        {guests.data?.map((guest) => (
          <li key={guest.id} className="flex items-center justify-between gap-2 rounded-md border p-3 text-sm">
            <span>
              {guest.username}
              {guest.email && <span className="block text-xs text-muted-foreground">{guest.email}</span>}
            </span>
            <Button variant="ghost" size="sm" onClick={() => remove.mutate(guest.id)} disabled={remove.isPending}>
              <Trash2 className="h-4 w-4 me-1" aria-hidden="true" />
              {t('guest.remove')}
            </Button>
          </li>
        ))}
      </ul>
    </div>
  );
}
