import api from './api';
import { TaskSuggestionResponse } from '../types';

export const projectTaskSuggestionService = {
  generate: (projectId: number, focus?: string) =>
    api
      .post<TaskSuggestionResponse>(`/ai/project-task-suggestions/${projectId}/generate`, {
        focus: focus?.trim() || null,
      })
      .then(r => r.data),
  getStatus: () =>
    api.get<{ available: boolean }>('/ai/project-task-suggestions/status').then(r => r.data),
};
