import { useState, useRef, type FormEvent } from 'react'
import {
  Dialog,
  DialogContent,
  DialogDescription,
  DialogFooter,
  DialogHeader,
  DialogTitle,
} from '@/components/ui/dialog'
import { Input } from '@/components/ui/input'
import { Textarea } from '@/components/ui/textarea'
import { Button } from '@/components/ui/button'
import { Loader2, Upload } from 'lucide-react'
import { toast } from 'sonner'
import type { RepoRegisterRequest } from '@/types/api'

interface RepoRegisterDialogProps {
  open: boolean
  onOpenChange: (open: boolean) => void
  onRegister: (data: RepoRegisterRequest) => Promise<unknown>
}

export function RepoRegisterDialog({ open, onOpenChange, onRegister }: RepoRegisterDialogProps) {
  const [repoName, setRepoName] = useState('')
  const [description, setDescription] = useState('')
  const [team, setTeam] = useState('')
  const [jsonText, setJsonText] = useState('')
  const [submitting, setSubmitting] = useState(false)
  const fileRef = useRef<HTMLInputElement>(null)

  const reset = () => {
    setRepoName('')
    setDescription('')
    setTeam('')
    setJsonText('')
  }

  const handleFileUpload = async (e: React.ChangeEvent<HTMLInputElement>) => {
    const file = e.target.files?.[0]
    if (!file) return
    try {
      const text = await file.text()
      JSON.parse(text) // validate
      setJsonText(text)
    } catch {
      toast.error('유효한 JSON 파일이 아닙니다.')
    }
    if (fileRef.current) fileRef.current.value = ''
  }

  const handleSubmit = async (e: FormEvent) => {
    e.preventDefault()
    if (!repoName.trim() || !description.trim() || !team.trim() || !jsonText.trim()) return

    let parsed: unknown
    try {
      parsed = JSON.parse(jsonText)
    } catch {
      toast.error('OpenAPI JSON이 유효하지 않습니다.')
      return
    }

    setSubmitting(true)
    try {
      await onRegister({
        repoName: repoName.trim(),
        description: description.trim(),
        team: team.trim(),
        openApiJson: parsed,
      })
      reset()
      onOpenChange(false)
    } catch (err) {
      toast.error('등록에 실패했습니다.', {
        description: err instanceof Error ? err.message : undefined,
      })
    } finally {
      setSubmitting(false)
    }
  }

  return (
    <Dialog open={open} onOpenChange={onOpenChange}>
      <DialogContent className="sm:max-w-lg">
        <DialogHeader>
          <DialogTitle>레포지토리 등록</DialogTitle>
          <DialogDescription>OpenAPI 스펙을 등록하여 API 검색에 포함시킵니다.</DialogDescription>
        </DialogHeader>

        <form onSubmit={handleSubmit} className="space-y-4">
          <div className="space-y-2">
            <label className="text-sm font-medium">레포지토리 이름</label>
            <Input
              placeholder="예: user-service"
              value={repoName}
              onChange={(e) => setRepoName(e.target.value)}
              required
            />
          </div>
          <div className="space-y-2">
            <label className="text-sm font-medium">설명</label>
            <Input
              placeholder="예: 사용자 인증 및 관리 서비스"
              value={description}
              onChange={(e) => setDescription(e.target.value)}
              required
            />
          </div>
          <div className="space-y-2">
            <label className="text-sm font-medium">팀</label>
            <Input
              placeholder="예: platform"
              value={team}
              onChange={(e) => setTeam(e.target.value)}
              required
            />
          </div>
          <div className="space-y-2">
            <div className="flex items-center justify-between">
              <label className="text-sm font-medium">OpenAPI JSON</label>
              <Button
                type="button"
                variant="ghost"
                size="sm"
                className="h-7 text-xs"
                onClick={() => fileRef.current?.click()}
              >
                <Upload className="h-3 w-3 mr-1" />
                파일 업로드
              </Button>
              <input
                ref={fileRef}
                type="file"
                accept=".json"
                className="hidden"
                onChange={handleFileUpload}
              />
            </div>
            <Textarea
              placeholder='{"openapi": "3.0.0", ...}'
              value={jsonText}
              onChange={(e) => setJsonText(e.target.value)}
              rows={8}
              className="font-mono text-xs"
              required
            />
          </div>

          <DialogFooter>
            <Button type="button" variant="outline" onClick={() => onOpenChange(false)}>
              취소
            </Button>
            <Button type="submit" disabled={submitting}>
              {submitting && <Loader2 className="h-4 w-4 mr-1 animate-spin" />}
              등록
            </Button>
          </DialogFooter>
        </form>
      </DialogContent>
    </Dialog>
  )
}
