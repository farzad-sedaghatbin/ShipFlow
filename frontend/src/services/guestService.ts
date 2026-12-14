import api from './api';
import { SharedView } from './shareService';

export interface Guest {
  id: number;
  username: string;
  email?: string;
  createdAt: string;
}

export interface GuestProject {
  projectName: string;
  pitches: { id: number; title: string; status: string }[];
}

export const guestService = {
  list: async (projectId: number): Promise<Guest[]> =>
    (await api.get<Guest[]>(`/projects/${projectId}/guests`)).data,

  invite: async (projectId: number, guest: { username: string; email?: string; password: string }): Promise<Guest> =>
    (await api.post<Guest>(`/projects/${projectId}/guests`, guest)).data,

  remove: async (projectId: number, userId: number): Promise<void> => {
    await api.delete(`/projects/${projectId}/guests/${userId}`);
  },

  project: async (): Promise<GuestProject> => (await api.get<GuestProject>('/guest/project')).data,
  roadmap: async (): Promise<SharedView> => (await api.get<SharedView>('/guest/roadmap')).data,
  pitch: async (id: number): Promise<SharedView> => (await api.get<SharedView>(`/guest/pitches/${id}`)).data,

  changePassword: async (currentPassword: string, newPassword: string): Promise<void> => {
    await api.put('/guest/password', { currentPassword, newPassword });
  },
};

export default guestService;
