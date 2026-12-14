import api from './api';

export type ShareResourceType = 'PITCH' | 'HILL_CHART' | 'ROADMAP';

export interface ShareLink {
  id: number;
  resourceType: ShareResourceType;
  resourceId: number;
  /** Present only in the response that creates the link; the server does not keep it. */
  token?: string;
  createdByName?: string;
  createdAt: string;
  expiresAt?: string;
  lastViewedAt?: string;
  viewCount: number;
}

/** The read-only projection behind share links and guest accounts. */
export interface SharedView {
  type: ShareResourceType;
  projectName: string;
  pitch?: {
    id: number;
    title: string;
    status: string;
    appetiteDays?: number;
    description?: string;
    problemStatement?: string;
    solution?: string;
    rabbitHoles?: string;
    risks?: string;
    noGos?: string;
  } | null;
  hillChart?: { name: string; position: number }[] | null;
  roadmap?:
    | {
        name: string;
        status: string;
        color?: string;
        startDate?: string;
        endDate?: string;
        pitches: { title: string; status: string }[];
      }[]
    | null;
}

export const shareService = {
  list: async (resourceType: ShareResourceType, resourceId: number): Promise<ShareLink[]> =>
    (await api.get<ShareLink[]>('/share-links', { params: { resourceType, resourceId } })).data,

  create: async (resourceType: ShareResourceType, resourceId: number, expiresInDays?: number): Promise<ShareLink> =>
    (await api.post<ShareLink>('/share-links', { resourceType, resourceId, expiresInDays })).data,

  revoke: async (id: number): Promise<void> => {
    await api.delete(`/share-links/${id}`);
  },

  open: async (token: string): Promise<SharedView> =>
    (await api.get<SharedView>(`/public/share/${encodeURIComponent(token)}`)).data,
};

export default shareService;
