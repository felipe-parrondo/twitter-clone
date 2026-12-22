const colors = [
  '#0f766e',
  '#1d4ed8',
  '#7c3aed',
  '#be185d',
  '#b45309',
  '#15803d',
  '#b91c1c',
  '#475569',
]

type AvatarProps = { username: string; displayName: string; className?: string }

/** Placeholder picture: initials on a color that is always the same for a username. */
export function Avatar({ username, displayName, className = 'size-11 text-base' }: AvatarProps) {
  const hash = [...username].reduce((sum, letter) => sum * 31 + letter.charCodeAt(0), 7)
  const initials = displayName
    .split(/\s+/)
    .slice(0, 2)
    .map((word) => [...word][0])
    .join('')

  return (
    <span
      aria-hidden
      style={{ backgroundColor: colors[Math.abs(hash) % colors.length] }}
      className={`grid shrink-0 place-items-center rounded-full font-bold text-white uppercase select-none ${className}`}
    >
      {initials}
    </span>
  )
}
