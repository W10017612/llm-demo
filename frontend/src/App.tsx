import { useState } from 'react'
import { Tabs, TabsContent, TabsList, TabsTrigger } from '@/components/ui/tabs'
import { Header } from '@/components/layout/header'
import { QueryPanel } from '@/components/query/query-panel'
import { RepoPanel } from '@/components/repos/repo-panel'
import { useRepos } from '@/hooks/use-repos'

function App() {
  const [tab, setTab] = useState('query')
  const reposState = useRepos()

  return (
    <div className="min-h-screen flex flex-col">
      <Header />
      <main className="flex-1 container mx-auto max-w-5xl px-4 py-6">
        <Tabs value={tab} onValueChange={setTab}>
          <TabsList className="mb-6">
            <TabsTrigger value="query">질의</TabsTrigger>
            <TabsTrigger value="repos">레포지토리</TabsTrigger>
          </TabsList>
          <TabsContent value="query">
            <QueryPanel repos={reposState.repos} />
          </TabsContent>
          <TabsContent value="repos">
            <RepoPanel {...reposState} />
          </TabsContent>
        </Tabs>
      </main>
    </div>
  )
}

export default App
