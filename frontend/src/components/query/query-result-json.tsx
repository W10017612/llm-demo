import type { EndpointInfo } from '@/types/api'
import { EndpointCard } from './endpoint-card'
import { List } from 'lucide-react'

interface QueryResultJsonProps {
  endpoints: EndpointInfo[]
}

export function QueryResultJson({ endpoints }: QueryResultJsonProps) {
  return (
    <div className="space-y-3">
      <h3 className="text-sm font-medium text-muted-foreground flex items-center gap-2">
        <List className="h-4 w-4" />
        검색된 엔드포인트 ({endpoints.length}건)
      </h3>
      <div className="space-y-2">
        {endpoints.map((ep, i) => (
          <EndpointCard key={`${ep.method}-${ep.path}-${i}`} endpoint={ep} />
        ))}
      </div>
    </div>
  )
}
