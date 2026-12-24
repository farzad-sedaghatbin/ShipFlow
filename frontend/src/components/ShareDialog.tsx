import { useState } from 'react';
import { useTranslation } from 'react-i18next';
import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query';
import { Copy, Share2, Trash2 } from 'lucide-react';
import { Dialog, DialogContent, DialogDescription, DialogHeader, DialogTitle } from './ui/dialog';
import { Button } from './ui/button';
import { Input } from './ui/input';
import { Label } from './ui/label';
import { Select, SelectContent, SelectItem, SelectTrigger, SelectValue } from './ui/select';
import shareService, { ShareResourceType } from '../services/shareService';
import { useAuth, useToast } from '../contexts';
import { getUserFriendlyError } from '../utils/errorMessages';

/** "Share" button and dialog. Renders nothing for people who may not publish links. */
export default function ShareDialog({ resourceType, resourceId }: { resourceType: ShareResourceType; resourceId: number }) {
  const { t, i18n } = useTranslation();
  const { user } = useAuth();
  const { showSuccess, showError } = useToast();
  const queryClient = useQueryClient();
  const [open, setOpen] = useState(false);
  const [expiry, setExpiry] = useState('30');
  const [url, setUrl] = useState('');
  const key = ['share-links', resourceType, resourceId];
  const links = useQuery({ queryKey: key, queryFn: () => shareService.list(resourceType, resourceId), enabled: open });

  const fail = (error: unknown) => showError(getUserFriendlyError(error, t('share.failed')));
  const create = useMutation({
    mutationFn: () => shareService.create(resourceType, resourceId, expiry === 'never' ? undefined : Number(expiry)),
    onSuccess: (link) => {
      setUrl(`${window.location.origin}/share/${link.token}`);
      queryClient.invalidateQueries({ queryKey: key });
    },
    onError: fail,
  });
  const revoke = useMutation({
    mutationFn: shareService.revoke,
    onSuccess: () => {
      setUrl('');
      queryClient.invalidateQueries({ queryKey: key });
      showSuccess(t('share.revoked'));
    },
    onError: fail,
  });

  if (user?.role !== 'ADMIN' && user?.role !== 'MANAGER') return null;

  const date = (value: string) => new Date(value).toLocaleDateString(i18n.language);
  const copy = async () => {
    try {
      await navigator.clipboard.writeText(url);
      showSuccess(t('share.copied'));
    } catch {
      showError(t('share.copyFailed'));
    }
  };

  return (
    <>
      <Button
        variant="outline"
        size="sm"
        onClick={() => {
          setUrl('');
          setOpen(true);
        }}
      >
        <Share2 className="h-4 w-4 me-2" aria-hidden="true" />
        {t('share.button')}
      </Button>
      <Dialog open={open} onOpenChange={setOpen}>
        <DialogContent className="sm:max-w-lg max-h-[90vh] overflow-y-auto">
          <DialogHeader>
            <DialogTitle>{t('share.button')}</DialogTitle>
            <DialogDescription>{t(`share.warning.${resourceType}`)}</DialogDescription>
          </DialogHeader>

          <div className="flex flex-wrap items-end gap-2">
            <div className="space-y-1">
              <Label>{t('share.expires')}</Label>
              <Select value={expiry} onValueChange={setExpiry}>
                <SelectTrigger className="w-40" aria-label={t('share.expires')}>
                  <SelectValue />
                </SelectTrigger>
                <SelectContent>
                  {['7', '30', '90'].map((days) => (
                    <SelectItem key={days} value={days}>
                      {t('share.days', { days })}
                    </SelectItem>
                  ))}
                  <SelectItem value="never">{t('share.never')}</SelectItem>
                </SelectContent>
              </Select>
            </div>
            <Button onClick={() => create.mutate()} disabled={create.isPending}>
              {t('share.create')}
            </Button>
          </div>

          {url && (
            <div className="space-y-1">
              <div className="flex gap-2">
                <Input readOnly value={url} dir="ltr" aria-label={t('share.linkLabel')} onFocus={(e) => e.target.select()} />
                <Button variant="outline" size="icon" onClick={copy} aria-label={t('share.copy')}>
                  <Copy className="h-4 w-4" />
                </Button>
              </div>
              <p className="text-xs text-muted-foreground">{t('share.onlyOnce')}</p>
            </div>
          )}

          <div className="space-y-2">
            <h3 className="text-sm font-medium">{t('share.activeLinks')}</h3>
            {links.data?.length === 0 && <p className="text-sm text-muted-foreground">{t('share.noLinks')}</p>}
            <ul className="space-y-2">
              {links.data?.map((link) => (
                <li key={link.id} className="flex items-center justify-between gap-2 rounded-md border p-2 text-sm">
                  <span>
                    {t('share.createdBy', { name: link.createdByName ?? '?', date: date(link.createdAt) })}
                    <span className="block text-xs text-muted-foreground">
                      {link.expiresAt ? t('share.expiresOn', { date: date(link.expiresAt) }) : t('share.never')} ·{' '}
                      {t('share.views', { total: link.viewCount })}
                    </span>
                  </span>
                  <Button variant="ghost" size="sm" onClick={() => revoke.mutate(link.id)} disabled={revoke.isPending}>
                    <Trash2 className="h-4 w-4 me-1" aria-hidden="true" />
                    {t('share.revoke')}
                  </Button>
                </li>
              ))}
            </ul>
          </div>
        </DialogContent>
      </Dialog>
    </>
  );
}
