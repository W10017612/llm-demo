import { useState } from 'react';
import { toast } from 'sonner';
import type { QueryResponse } from '@/types/api';
import { queryEndpoints } from '@/api/query';

export function useQuery() {
  const [result, setResult] = useState<QueryResponse | null>(null);
  const [loading, setLoading] = useState(false);

  const execute = async (
    question: string,
    repoName?: string,
    responseType?: 'json' | 'text',
  ) => {
    try {
      setLoading(true);
      setResult(null);
      const data = await queryEndpoints({
        question,
        repoName: repoName || undefined,
        responseType,
      });
      setResult(data);
    } catch (e) {
      toast.error('질의에 실패했습니다.', {
        description: e instanceof Error ? e.message : undefined,
      });
    } finally {
      setLoading(false);
    }
  };

  return { result, loading, execute };
}
