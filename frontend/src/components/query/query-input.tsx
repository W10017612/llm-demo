import { useState, type FormEvent } from 'react'
import { Input } from '@/components/ui/input'
import { Button } from '@/components/ui/button'
import {
  Select,
  SelectContent,
  SelectItem,
  SelectTrigger,
  SelectValue,
} from '@/components/ui/select'
import { RadioGroup, RadioGroupItem } from '@/components/ui/radio-group'
import { Search, Loader2 } from 'lucide-react'
import type { RepoListItem } from '@/types/api'

interface QueryInputProps {
  repos: RepoListItem[]
  loading: boolean
  onSubmit: (question: string, repoName?: string, responseType?: 'json' | 'text') => void
}

export function QueryInput({ repos, loading, onSubmit }: QueryInputProps) {
  const [question, setQuestion] = useState('')
  const [repoName, setRepoName] = useState<string>('__all__')
  const [responseType, setResponseType] = useState<'text' | 'json'>('text')

  const handleSubmit = (e: FormEvent) => {
    e.preventDefault()
    if (!question.trim() || loading) return
    onSubmit(
      question.trim(),
      repoName === '__all__' ? undefined : repoName,
      responseType,
    )
  }

  return (
    <form onSubmit={handleSubmit} className="w-full max-w-2xl space-y-3">
      <div className="flex gap-2">
        <Input
          placeholder="예: 사용자 인증 관련 API를 찾아주세요"
          value={question}
          onChange={(e) => setQuestion(e.target.value)}
          className="flex-1 h-12 text-base"
          disabled={loading}
        />
        <Button type="submit" size="lg" disabled={loading || !question.trim()}>
          {loading ? <Loader2 className="h-4 w-4 animate-spin" /> : <Search className="h-4 w-4" />}
          <span className="ml-2">검색</span>
        </Button>
      </div>

      <div className="flex items-center gap-4 flex-wrap">
        <div className="flex items-center gap-2">
          <span className="text-sm text-muted-foreground whitespace-nowrap">레포지토리:</span>
          <Select value={repoName} onValueChange={setRepoName}>
            <SelectTrigger className="w-[180px] h-8">
              <SelectValue placeholder="전체" />
            </SelectTrigger>
            <SelectContent>
              <SelectItem value="__all__">전체</SelectItem>
              {repos.map((r) => (
                <SelectItem key={r.repoName} value={r.repoName}>
                  {r.repoName}
                </SelectItem>
              ))}
            </SelectContent>
          </Select>
        </div>

        <div className="flex items-center gap-2">
          <span className="text-sm text-muted-foreground whitespace-nowrap">응답 형식:</span>
          <RadioGroup
            value={responseType}
            onValueChange={(v) => setResponseType(v as 'text' | 'json')}
            className="flex gap-3"
          >
            <div className="flex items-center gap-1.5">
              <RadioGroupItem value="text" id="type-text" />
              <label htmlFor="type-text" className="text-sm cursor-pointer">텍스트</label>
            </div>
            <div className="flex items-center gap-1.5">
              <RadioGroupItem value="json" id="type-json" />
              <label htmlFor="type-json" className="text-sm cursor-pointer">구조화 JSON</label>
            </div>
          </RadioGroup>
        </div>
      </div>
    </form>
  )
}
