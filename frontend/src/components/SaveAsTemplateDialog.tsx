import { useState } from 'react';
import { useForm } from 'react-hook-form';
import { zodResolver } from '@hookform/resolvers/zod';
import { z } from 'zod';
import { useTranslation } from 'react-i18next';
import { useQueryClient } from '@tanstack/react-query';
import { LayoutTemplate } from 'lucide-react';
import { Dialog, DialogContent, DialogDescription, DialogFooter, DialogHeader, DialogTitle } from './ui/dialog';
import { Button } from './ui/button';
import { Input } from './ui/input';
import { Label } from './ui/label';
import LoadingButton from './LoadingButton';
import pitchTemplateService from '../services/pitchTemplateService';
import { useToast } from '../contexts';
import { getUserFriendlyError } from '../utils/errorMessages';
import { Pitch } from '../types';

const schema = z.object({
  name: z.string().trim().min(1, 'pitchTemplates.nameRequired').max(255),
});

/** Button + dialog that saves a pitch's shaping fields as a template of its project. */
export default function SaveAsTemplateDialog({ pitch }: { pitch: Pitch & { projectId: number } }) {
  const { t } = useTranslation();
  const { showSuccess, showError } = useToast();
  const queryClient = useQueryClient();
  const [open, setOpen] = useState(false);
  const {
    register,
    handleSubmit,
    reset,
    formState: { errors, isSubmitting },
  } = useForm({ resolver: zodResolver(schema), defaultValues: { name: '' } });

  const submit = handleSubmit(async ({ name }) => {
    try {
      await pitchTemplateService.create({
        name,
        projectId: pitch.projectId,
        problemStatement: pitch.problemStatement,
        solution: pitch.solution,
        rabbitHoles: pitch.rabbitHoles,
        risks: pitch.risks,
        noGos: pitch.noGos,
        // The server rejects 0; a pitch that has no appetite yet saves none
        appetiteDays: pitch.appetiteDays || undefined,
      });
      queryClient.invalidateQueries({ queryKey: ['pitch-templates'] });
      showSuccess(t('pitchTemplates.saved'));
      setOpen(false);
    } catch (error) {
      showError(getUserFriendlyError(error, t('pitchTemplates.saveFailed')));
    }
  });

  return (
    <>
      <Button
        variant="outline"
        size="sm"
        onClick={() => {
          reset({ name: pitch.title });
          setOpen(true);
        }}
      >
        <LayoutTemplate className="h-4 w-4 mr-2" aria-hidden="true" />
        {t('pitchTemplates.saveAs')}
      </Button>
      <Dialog open={open} onOpenChange={setOpen}>
        <DialogContent className="sm:max-w-md">
          <DialogHeader>
            <DialogTitle>{t('pitchTemplates.saveAs')}</DialogTitle>
            <DialogDescription>{t('pitchTemplates.saveDescription')}</DialogDescription>
          </DialogHeader>
          <form onSubmit={submit} className="space-y-4" noValidate>
            <div className="space-y-2">
              <Label htmlFor="template-name">{t('pitchTemplates.name')} *</Label>
              <Input id="template-name" maxLength={255} {...register('name')} />
              {errors.name?.message && <p className="text-xs text-destructive">{t(errors.name.message)}</p>}
            </div>
            <DialogFooter>
              <Button type="button" variant="outline" onClick={() => setOpen(false)} disabled={isSubmitting}>
                {t('common.cancel')}
              </Button>
              <LoadingButton type="submit" loading={isSubmitting} loadingText={t('projects.saving')}>
                {t('common.save')}
              </LoadingButton>
            </DialogFooter>
          </form>
        </DialogContent>
      </Dialog>
    </>
  );
}
