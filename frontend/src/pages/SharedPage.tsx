import { useParams } from 'react-router-dom';
import { useTranslation } from 'react-i18next';
import { useQuery } from '@tanstack/react-query';
import { Link2Off } from 'lucide-react';
import shareService from '../services/shareService';
import SharedViewContent from '../components/SharedViewContent';
import { Skeleton } from '../components/ui/skeleton';
import { useSeo } from '../hooks/useSeo';

/** The anonymous page behind a public share link. Read-only and never indexed. */
export default function SharedPage() {
  const { token = '' } = useParams<{ token: string }>();
  const { t } = useTranslation();
  useSeo({ title: t('share.pageTitle'), description: t('share.pageDescription'), path: '/share', noindex: true });
  const { data, isLoading, isError } = useQuery({
    queryKey: ['shared-view', token],
    queryFn: () => shareService.open(token),
    retry: false,
  });

  if (isLoading) {
    return (
      <div className="mx-auto max-w-3xl space-y-4 p-6" aria-busy="true">
        <Skeleton className="h-8 w-1/2" />
        <Skeleton className="h-64 w-full" />
      </div>
    );
  }

  return (
    <main className="min-h-screen bg-background text-foreground">
      <div className="mx-auto max-w-3xl p-4 sm:p-6">
        {isError || !data ? (
          <div className="py-24 text-center space-y-3">
            <Link2Off className="mx-auto h-10 w-10 text-muted-foreground" aria-hidden="true" />
            <h1 className="text-xl font-semibold">{t('share.unavailableTitle')}</h1>
            <p className="text-muted-foreground">{t('share.unavailableText')}</p>
          </div>
        ) : (
          <SharedViewContent view={data} />
        )}
        <p className="mt-8 text-center text-xs text-muted-foreground">{t('share.footer')}</p>
      </div>
    </main>
  );
}
