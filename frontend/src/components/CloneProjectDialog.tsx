import { useEffect } from 'react';
import { useForm } from 'react-hook-form';
import { zodResolver } from '@hookform/resolvers/zod';
import { z } from 'zod';
import { useTranslation } from 'react-i18next';
import { Dialog, DialogContent, DialogDescription, DialogFooter, DialogHeader, DialogTitle } from './ui/dialog';
import { Button } from './ui/button';
import { Input } from './ui/input';
import { Label } from './ui/label';
import { Textarea } from './ui/textarea';
import LoadingButton from './LoadingButton';
import projectService from '../services/projectService';
import { useToast } from '../contexts';
import { getUserFriendlyError } from '../utils/errorMessages';
import { generateProjectKey } from '../utils/projectKey';
import { Project } from '../types';

const INCLUDE_OPTIONS = [
  ['includeEpics', 'projects.clone.includeEpics'],
  ['includePitches', 'projects.clone.includePitches'],
  ['includeTasks', 'projects.clone.includeTasks'],
  ['includeCustomFields', 'projects.clone.includeCustomFields'],
] as const;

const schema = z.object({
  name: z.string().trim().min(2, 'projects.clone.nameTooShort').max(255),
  projectKey: z.string().regex(/^[A-Z0-9]{2,10}$/, 'projects.errors.keyFormat'),
  description: z.string(),
  includeEpics: z.boolean(),
  includePitches: z.boolean(),
  includeTasks: z.boolean(),
  includeCustomFields: z.boolean(),
});

type FormValues = z.infer<typeof schema>;

const EMPTY: FormValues = {
  name: '',
  projectKey: '',
  description: '',
  includeEpics: true,
  includePitches: true,
  includeTasks: true,
  includeCustomFields: true,
};

interface CloneProjectDialogProps {
  /** The project to copy; the dialog is open while this is set. */
  source: Project | null;
  onClose: () => void;
  onCloned: (created: Project) => void | Promise<void>;
}

export default function CloneProjectDialog({ source, onClose, onCloned }: CloneProjectDialogProps) {
  const { t } = useTranslation();
  const { showToast } = useToast();
  const {
    register,
    handleSubmit,
    reset,
    setValue,
    formState: { errors, isSubmitting, dirtyFields },
  } = useForm<FormValues>({ resolver: zodResolver(schema), defaultValues: EMPTY });

  useEffect(() => {
    if (source) {
      reset({ ...EMPTY, description: source.description || '' });
    }
  }, [source, reset]);

  const submit = handleSubmit(async (values) => {
    if (!source) return;
    try {
      const created = await projectService.clone(source.id, {
        ...values,
        description: values.description.trim() || undefined,
      });
      showToast(t('projects.clone.success'), 'success');
      await onCloned(created);
    } catch (error) {
      showToast(getUserFriendlyError(error, t('projects.clone.failed')), 'error');
    }
  });

  return (
    <Dialog open={!!source} onOpenChange={(open) => !open && !isSubmitting && onClose()}>
      <DialogContent className="sm:max-w-md max-h-[90vh] overflow-y-auto">
        <DialogHeader>
          <DialogTitle>{t('projects.clone.title')}</DialogTitle>
          <DialogDescription>{t('projects.clone.description', { name: source?.name })}</DialogDescription>
        </DialogHeader>
        <form onSubmit={submit} className="space-y-4" noValidate>
          <div className="space-y-2">
            <Label htmlFor="clone-name">{t('projects.projectName')} *</Label>
            <Input
              id="clone-name"
              {...register('name', {
                onChange: (e) => {
                  if (!dirtyFields.projectKey) {
                    setValue('projectKey', generateProjectKey(e.target.value));
                  }
                },
              })}
            />
            {errors.name?.message && <p className="text-xs text-destructive">{t(errors.name.message)}</p>}
          </div>
          <div className="space-y-2">
            <Label htmlFor="clone-key">{t('projects.projectKey')} *</Label>
            <Input
              id="clone-key"
              maxLength={10}
              className="uppercase"
              {...register('projectKey', { setValueAs: (v: string) => v.toUpperCase() })}
            />
            {errors.projectKey?.message ? (
              <p className="text-xs text-destructive">{t(errors.projectKey.message)}</p>
            ) : (
              <p className="text-xs text-muted-foreground">{t('projects.keyFormat')}</p>
            )}
          </div>
          <div className="space-y-2">
            <Label htmlFor="clone-description">{t('common.description')}</Label>
            <Textarea id="clone-description" rows={2} {...register('description')} />
          </div>
          <fieldset className="space-y-2">
            <legend className="text-sm font-medium mb-2">{t('projects.clone.include')}</legend>
            {INCLUDE_OPTIONS.map(([field, labelKey]) => (
              <label key={field} className="flex items-center gap-2 text-sm cursor-pointer">
                <input type="checkbox" className="h-4 w-4 accent-primary" {...register(field)} />
                {t(labelKey)}
              </label>
            ))}
          </fieldset>
          <p className="text-xs text-muted-foreground">{t('projects.clone.notCopied')}</p>
          <DialogFooter>
            <Button type="button" variant="outline" onClick={onClose} disabled={isSubmitting}>
              {t('common.cancel')}
            </Button>
            <LoadingButton type="submit" loading={isSubmitting} loadingText={t('projects.clone.cloning')}>
              {t('projects.clone.submit')}
            </LoadingButton>
          </DialogFooter>
        </form>
      </DialogContent>
    </Dialog>
  );
}
