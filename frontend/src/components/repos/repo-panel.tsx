import type { RepoListItem, RepoRegisterRequest } from '@/types/api'
import { RepoList } from './repo-list'
import { RepoRegisterDialog } from './repo-register-dialog'
import { Button } from '@/components/ui/button'
import { Plus, RefreshCw } from 'lucide-react'
import { useState } from 'react'

interface RepoPanelProps {
  repos: RepoListItem[]
  loading: boolean
  register: (data: RepoRegisterRequest) => Promise<unknown>
  remove: (repoName: string) => Promise<void>
  refresh: () => Promise<void>
}

export function RepoPanel({ repos, loading, register, remove, refresh }: RepoPanelProps) {
  const [dialogOpen, setDialogOpen] = useState(false)

  return (
    <div className="space-y-4">
      <div className="flex items-center justify-between">
        <h2 className="text-xl font-semibold tracking-tight">등록된 레포지토리</h2>
        <div className="flex gap-2">
          <Button variant="outline" size="sm" onClick={refresh}>
            <RefreshCw className="h-4 w-4 mr-1" />
            새로고침
          </Button>
          <Button size="sm" onClick={() => setDialogOpen(true)}>
            <Plus className="h-4 w-4 mr-1" />
            레포지토리 등록
          </Button>
        </div>
      </div>

      <RepoList repos={repos} loading={loading} onDelete={remove} />

      <RepoRegisterDialog
        open={dialogOpen}
        onOpenChange={setDialogOpen}
        onRegister={register}
      />
    </div>
  )
}
