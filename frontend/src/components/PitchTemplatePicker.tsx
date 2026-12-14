import { useEffect, useState } from 'react';
import { useTranslation } from 'react-i18next';
import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query';
import { Trash2 } from 'lucide-react';
import { Select, SelectContent, SelectItem, SelectTrigger, SelectValue } from './ui/select';
import {
  AlertDialog,
  AlertDialogAction,
  AlertDialogCancel,
  AlertDialogContent,
  AlertDialogDescription,
  AlertDialogFooter,
  AlertDialogHeader,
  AlertDialogTitle,
} from './ui/alert-dialog';
import { Button } from './ui/button';
import { Label } from './ui/label';
import pitchTemplateService from '../services/pitchTemplateService';
import { useAuth, useToast } from '../contexts';
import { getUserFriendlyError } from '../utils/errorMessages';
import { PitchTemplate } from '../types';

interface PitchTemplatePickerProps {
  projectId?: number;
  onApply: (template: PitchTemplate, previous: PitchTemplate | null) => void;
}

/** "Use a template" select for a new pitch. Renders nothing while there are no templates. */
export default function PitchTemplatePicker({ projectId, onApply }: PitchTemplatePickerProps) {
  const { t } = useTranslation();
  const { user } = useAuth();
  const { showSuccess, showError } = useToast();
  const queryClient = useQueryClient();
  const [selected, setSelected] = useState<PitchTemplate | null>(null);
  const [confirmOpen, setConfirmOpen] = useState(false);

  const { data: templates = [] } = useQuery({
    queryKey: ['pitch-templates', projectId ?? null],
    queryFn: () => pitchTemplateService.list(projectId),
  });

  useEffect(() => setSelected(null), [projectId]);

  const remove = useMutation({
    mutationFn: (id: number) => pitchTemplateService.delete(id),
    onSuccess: () => {
      setSelected(null);
      showSuccess(t('pitchTemplates.deleted'));
      queryClient.invalidateQueries({ queryKey: ['pitch-templates'] });
    },
    onError: (error) => showError(getUserFriendlyError(error, t('pitchTemplates.deleteFailed'))),
  });

  if (templates.length === 0) return null;

  // Templates shared by all projects can only be removed by an admin
  const canDelete =
    !!selected && (user?.role === 'ADMIN' || (user?.role === 'MANAGER' && selected.projectId != null));

  return (
    <div className="space-y-2">
      <Label htmlFor="pitch-template">{t('pitchTemplates.use')}</Label>
      <div className="flex items-center gap-2">
        <Select
          value={selected ? String(selected.id) : ''}
          onValueChange={(value) => {
            const template = templates.find((item) => String(item.id) === value);
            if (!template) return;
            onApply(template, selected);
            setSelected(template);
          }}
        >
          <SelectTrigger id="pitch-template" className="flex-1">
            <SelectValue placeholder={t('pitchTemplates.choose')} />
          </SelectTrigger>
          <SelectContent>
            {templates.map((template) => (
              <SelectItem key={template.id} value={String(template.id)}>
                {template.name}
              </SelectItem>
            ))}
          </SelectContent>
        </Select>
        {canDelete && (
          <Button
            type="button"
            variant="ghost"
            size="icon"
            className="text-destructive hover:text-destructive"
            aria-label={t('pitchTemplates.delete')}
            title={t('pitchTemplates.delete')}
            onClick={() => setConfirmOpen(true)}
          >
            <Trash2 className="h-4 w-4" aria-hidden="true" />
          </Button>
        )}
      </div>
      <p className="text-xs text-muted-foreground">{t('pitchTemplates.fillHint')}</p>

      <AlertDialog open={confirmOpen} onOpenChange={setConfirmOpen}>
        <AlertDialogContent>
          <AlertDialogHeader>
            <AlertDialogTitle>{t('pitchTemplates.delete')}</AlertDialogTitle>
            <AlertDialogDescription>
              {t('pitchTemplates.deleteConfirm', { name: selected?.name })}
            </AlertDialogDescription>
          </AlertDialogHeader>
          <AlertDialogFooter>
            <AlertDialogCancel>{t('common.cancel')}</AlertDialogCancel>
            <AlertDialogAction onClick={() => selected && remove.mutate(selected.id)}>
              {t('common.delete')}
            </AlertDialogAction>
          </AlertDialogFooter>
        </AlertDialogContent>
      </AlertDialog>
    </div>
  );
}
