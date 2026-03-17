import { Search } from 'lucide-react'

export function Header() {
  return (
    <header className="border-b bg-background/95 backdrop-blur supports-[backdrop-filter]:bg-background/60">
      <div className="container mx-auto max-w-5xl flex items-center gap-2 px-4 h-14">
        <Search className="h-5 w-5 text-primary" />
        <h1 className="text-lg font-semibold tracking-tight">API Explorer</h1>
      </div>
    </header>
  )
}
