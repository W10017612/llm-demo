import { Card, CardContent } from '@/components/ui/card'
import { Badge } from '@/components/ui/badge'
import type { EndpointInfo } from '@/types/api'
import { cn } from '@/lib/utils'

const METHOD_STYLES: Record<string, string> = {
  GET: 'bg-green-100 text-green-700 dark:bg-green-900/30 dark:text-green-400',
  POST: 'bg-blue-100 text-blue-700 dark:bg-blue-900/30 dark:text-blue-400',
  PUT: 'bg-orange-100 text-orange-700 dark:bg-orange-900/30 dark:text-orange-400',
  DELETE: 'bg-red-100 text-red-700 dark:bg-red-900/30 dark:text-red-400',
  PATCH: 'bg-purple-100 text-purple-700 dark:bg-purple-900/30 dark:text-purple-400',
}

interface EndpointCardProps {
  endpoint: EndpointInfo
}

export function EndpointCard({ endpoint }: EndpointCardProps) {
  const method = endpoint.method.toUpperCase()

  return (
    <Card>
      <CardContent className="py-3 px-4">
        <div className="flex items-start gap-3">
          <Badge
            variant="secondary"
            className={cn('font-mono text-xs shrink-0 mt-0.5', METHOD_STYLES[method])}
          >
            {method}
          </Badge>
          <div className="flex-1 min-w-0">
            <code className="text-sm font-medium font-mono">{endpoint.path}</code>
            {endpoint.summary && (
              <p className="text-sm text-muted-foreground mt-1">{endpoint.summary}</p>
            )}
            {endpoint.description && endpoint.description !== endpoint.summary && (
              <p className="text-xs text-muted-foreground mt-1">{endpoint.description}</p>
            )}
            <Badge variant="outline" className="mt-2 text-xs">
              {endpoint.repoName}
            </Badge>
          </div>
        </div>
      </CardContent>
    </Card>
  )
}
