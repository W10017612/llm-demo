import { useState } from 'react'
import { Card, CardContent, CardHeader, CardTitle } from '@/components/ui/card'
import { Button } from '@/components/ui/button'
import { Trash2, Loader2, FileText, Users } from 'lucide-react'
import type { RepoListItem } from '@/types/api'

interface RepoCardProps {
  repo: RepoListItem
  onDelete: (repoName: string) => Promise<void>
}

export function RepoCard({ repo, onDelete }: RepoCardProps) {
  const [deleting, setDeleting] = useState(false)

  const handleDelete = async () => {
    if (!confirm(`"${repo.repoName}" 레포지토리를 삭제하시겠습니까?`)) return
    setDeleting(true)
    try {
      await onDelete(repo.repoName)
    } finally {
      setDeleting(false)
    }
  }

  return (
    <Card>
      <CardHeader className="pb-2">
        <div className="flex items-start justify-between gap-2">
          <CardTitle className="text-base">{repo.repoName}</CardTitle>
          <Button
            variant="ghost"
            size="icon"
            className="h-7 w-7 text-muted-foreground hover:text-destructive shrink-0"
            onClick={handleDelete}
            disabled={deleting}
          >
            {deleting ? (
              <Loader2 className="h-4 w-4 animate-spin" />
            ) : (
              <Trash2 className="h-4 w-4" />
            )}
          </Button>
        </div>
      </CardHeader>
      <CardContent className="space-y-2">
        <p className="text-sm text-muted-foreground line-clamp-2">{repo.description}</p>
        <div className="flex items-center gap-3 text-xs text-muted-foreground">
          <span className="flex items-center gap-1">
            <Users className="h-3 w-3" />
            {repo.team}
          </span>
          <span className="flex items-center gap-1">
            <FileText className="h-3 w-3" />
            문서 {repo.documentCount}개
          </span>
        </div>
      </CardContent>
    </Card>
  )
}
