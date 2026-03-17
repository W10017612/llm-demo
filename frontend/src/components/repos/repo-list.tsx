import type { RepoListItem } from '@/types/api'
import { RepoCard } from './repo-card'
import { Skeleton } from '@/components/ui/skeleton'
import { FolderOpen } from 'lucide-react'

interface RepoListProps {
  repos: RepoListItem[]
  loading: boolean
  onDelete: (repoName: string) => Promise<void>
}

export function RepoList({ repos, loading, onDelete }: RepoListProps) {
  if (loading) {
    return (
      <div className="grid gap-3 sm:grid-cols-2">
        {[1, 2, 3, 4].map((i) => (
          <Skeleton key={i} className="h-32" />
        ))}
      </div>
    )
  }

  if (repos.length === 0) {
    return (
      <div className="flex flex-col items-center gap-2 py-16 text-muted-foreground">
        <FolderOpen className="h-10 w-10" />
        <p className="text-sm">등록된 레포지토리가 없습니다.</p>
        <p className="text-xs">위의 "레포지토리 등록" 버튼으로 OpenAPI 스펙을 등록해 보세요.</p>
      </div>
    )
  }

  return (
    <div className="grid gap-3 sm:grid-cols-2">
      {repos.map((repo) => (
        <RepoCard key={repo.repoName} repo={repo} onDelete={onDelete} />
      ))}
    </div>
  )
}
