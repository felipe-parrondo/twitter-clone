export function PageHeader({ title }: { title: string }) {
  return (
    <div className="sticky top-0 z-10 border-b border-line bg-surface/90 px-4 py-3 backdrop-blur">
      <title>{`${title} · Chirp`}</title>
      <h1 className="truncate text-lg font-bold">{title}</h1>
    </div>
  )
}
