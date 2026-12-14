import api from './api';
import { PitchTemplate } from '../types';

export const pitchTemplateService = {
  /** Templates shared by all projects plus, when given, that project's own. */
  list: async (projectId?: number): Promise<PitchTemplate[]> => {
    const response = await api.get<PitchTemplate[]>('/pitch-templates', { params: { projectId } });
    return response.data;
  },

  create: async (template: Omit<PitchTemplate, 'id'>): Promise<PitchTemplate> => {
    const response = await api.post<PitchTemplate>('/pitch-templates', template);
    return response.data;
  },

  delete: async (id: number): Promise<void> => {
    await api.delete(`/pitch-templates/${id}`);
  },
};

export default pitchTemplateService;
