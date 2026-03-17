import { useState, useEffect, useCallback } from 'react';
import { toast } from 'sonner';
import type { RepoListItem, RepoRegisterRequest } from '@/types/api';
import { listRepos, registerRepo, deleteRepo } from '@/api/repos';

export function useRepos() {
  const [repos, setRepos] = useState<RepoListItem[]>([]);
  const [loading, setLoading] = useState(true);

  const fetchRepos = useCallback(async () => {
    try {
      setLoading(true);
      const data = await listRepos();
      setRepos(data);
    } catch (e) {
      toast.error('레포지토리 목록을 불러오지 못했습니다.', {
        description: e instanceof Error ? e.message : undefined,
      });
    } finally {
      setLoading(false);
    }
  }, []);

  useEffect(() => {
    fetchRepos();
  }, [fetchRepos]);

  const register = async (data: RepoRegisterRequest) => {
    const res = await registerRepo(data);
    toast.success(`${res.repoName} 등록 완료 (문서 ${res.documentCount}개)`);
    await fetchRepos();
    return res;
  };

  const remove = async (repoName: string) => {
    await deleteRepo(repoName);
    toast.success(`${repoName} 삭제 완료`);
    await fetchRepos();
  };

  return { repos, loading, register, remove, refresh: fetchRepos };
}
