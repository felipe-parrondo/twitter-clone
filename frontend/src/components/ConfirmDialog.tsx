import { useEffect, useId, useRef } from 'react'
import { Button } from '@/components/Button'

type ConfirmDialogProps = {
  title: string
  detail: string
  confirmLabel: string
  onConfirm: () => void
  onClose: () => void
}

/** Render it to open it. The browser's own dialog traps focus and closes on Escape. */
export function ConfirmDialog(props: ConfirmDialogProps) {
  const ref = useRef<HTMLDialogElement>(null)
  const titleId = useId()

  useEffect(() => ref.current!.showModal(), [])

  return (
    <dialog
      ref={ref}
      aria-labelledby={titleId}
      onClose={props.onClose}
      className="m-auto w-[min(22rem,calc(100vw-2rem))] rounded-2xl bg-surface p-6 text-ink backdrop:bg-black/50"
    >
      <h2 id={titleId} className="text-lg font-bold">
        {props.title}
      </h2>
      <p className="mt-1 text-muted">{props.detail}</p>
      <div className="mt-6 flex justify-end gap-3">
        <Button variant="outline" onClick={() => ref.current!.close()}>
          Cancel
        </Button>
        <Button
          variant="danger"
          onClick={() => {
            props.onConfirm()
            ref.current!.close()
          }}
        >
          {props.confirmLabel}
        </Button>
      </div>
    </dialog>
  )
}
