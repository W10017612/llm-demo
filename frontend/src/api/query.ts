import { apiFetch } from './client';
import type { QueryRequest, QueryResponse } from '@/types/api';

export function queryEndpoints(data: QueryRequest): Promise<QueryResponse> {
  return apiFetch<QueryResponse>('/api/query', {
    method: 'POST',
    body: JSON.stringify(data),
  });
}
