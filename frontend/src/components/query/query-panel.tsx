import type { RepoListItem } from '@/types/api'
import { useQuery } from '@/hooks/use-query'
import { QueryInput } from './query-input'
import { QueryResultText } from './query-result-text'
import { QueryResultJson } from './query-result-json'
import { Skeleton } from '@/components/ui/skeleton'
import { Search } from 'lucide-react'

interface QueryPanelProps {
  repos: RepoListItem[]
}

export function QueryPanel({ repos }: QueryPanelProps) {
  const { result, loading, execute } = useQuery()

  return (
    <div className="space-y-8">
      <div className="flex flex-col items-center gap-6 pt-8 pb-4">
        <div className="flex flex-col items-center gap-2">
          <Search className="h-10 w-10 text-muted-foreground" />
          <h2 className="text-2xl font-semibold tracking-tight">API 엔드포인트 검색</h2>
          <p className="text-muted-foreground text-sm">자연어로 원하는 API를 찾아보세요</p>
        </div>
        <QueryInput repos={repos} loading={loading} onSubmit={execute} />
      </div>

      {loading && (
        <div className="space-y-4 max-w-2xl mx-auto">
          <Skeleton className="h-24 w-full" />
          <Skeleton className="h-20 w-full" />
          <Skeleton className="h-20 w-full" />
        </div>
      )}

      {!loading && result && (
        <div className="space-y-6 max-w-2xl mx-auto">
          {result.answer && <QueryResultText answer={result.answer} />}
          {result.endpoints && result.endpoints.length > 0 && (
            <QueryResultJson endpoints={result.endpoints} />
          )}
        </div>
      )}

      {!loading && !result && (
        <div className="text-center text-muted-foreground text-sm pt-8">
          질의 결과가 여기에 표시됩니다.
        </div>
      )}
    </div>
  )
}
