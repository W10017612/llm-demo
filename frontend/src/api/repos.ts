import { apiFetch } from './client';
import type {
  RepoRegisterRequest,
  RepoRegisterResponse,
  RepoListItem,
} from '@/types/api';

export function listRepos(): Promise<RepoListItem[]> {
  return apiFetch<RepoListItem[]>('/api/repos');
}

export function registerRepo(
  data: RepoRegisterRequest,
): Promise<RepoRegisterResponse> {
  return apiFetch<RepoRegisterResponse>('/api/repos', {
    method: 'POST',
    body: JSON.stringify(data),
  });
}

export function deleteRepo(repoName: string): Promise<void> {
  return apiFetch<void>(`/api/repos/${encodeURIComponent(repoName)}`, {
    method: 'DELETE',
  });
}
