import { useEffect, useRef, useState, type ReactNode, type ButtonHTMLAttributes } from 'react'
import { ArrowLeft, X, Check, Circle, AlertCircle } from 'lucide-react'
import { motion } from 'motion/react'

export function Button({
  primary,
  active,
  children,
  ...props
}: ButtonHTMLAttributes<HTMLButtonElement> & { primary?: boolean; active?: boolean }) {
  return (
    <button
      type="button"
      {...props}
      aria-pressed={active}
      className={'btn ' + (primary || active ? 'solid ' : '') + (props.className || '')}
    >
      {children}
    </button>
  )
}
export function Heading({
  title,
  meta,
  back,
  children,
}: {
  title: string
  meta?: string
  back?: () => void
  children?: ReactNode
}) {
  return (
    <div className="heading">
      <div className="row">
        {back && (
          <Button onClick={back}>
            <ArrowLeft />
            Back
          </Button>
        )}
        <h1>{title}</h1>
        {meta && <small>{meta}</small>}
      </div>
      <div className="row">{children}</div>
    </div>
  )
}
export function Panel({ title, children }: { title?: string; children: ReactNode }) {
  return (
    <section className="panel">
      {title && <h2>{title}</h2>}
      {children}
    </section>
  )
}
export function Empty({ title, children }: { title: string; children?: ReactNode }) {
  return (
    <div className="empty" role="status">
      <AlertCircle size={32} />
      <h2>{title}</h2>
      {children}
    </div>
  )
}
export function Dialog({
  title,
  close,
  children,
}: {
  title: string
  close: () => void
  children: ReactNode
}) {
  const dialog = useRef<HTMLDialogElement>(null)
  useEffect(() => {
    const el = dialog.current!
    el.showModal()
    return () => el.close()
  }, [])
  return (
    <dialog ref={dialog} aria-label={title} onCancel={close}>
      <div className="row between">
        <h2>{title}</h2>
        <Button aria-label="Close dialog" onClick={close}>
          <X />
        </Button>
      </div>
      {children}
    </dialog>
  )
}
export function Progress({
  title,
  steps,
  cancel,
  finish,
  simulate = true,
}: {
  title: string
  steps: string[]
  cancel: () => void
  finish?: () => void
  simulate?: boolean
}) {
  const [value, set] = useState(0)
  const [paused, pause] = useState(false)
  useEffect(() => {
    if (!simulate || paused || value >= 100) return
    const timer = setTimeout(() => set((v) => Math.min(100, v + 4)), 100)
    return () => clearTimeout(timer)
  }, [value, paused, simulate])
  useEffect(() => {
    if (value === 100) finish?.()
  }, [value])
  const stage = simulate ? Math.floor((value * steps.length) / 100) : 0
  return (
    <div className="center">
      <Panel title={title}>
        <div className="row between">
          <small>{simulate ? 'Simulated progress' : 'Waiting for response'}</small>
          {simulate && <h2>{value}%</h2>}
        </div>
        <progress aria-label={title} max={100} value={simulate ? value : undefined} />
        {steps.map((s, i) => (
          <div key={s} className="row">
            <span>{i < stage ? <Check /> : <Circle />}</span>
            {s}
            <small className="ml-auto">{i < stage ? 'Done' : i === stage ? 'Active' : 'Waiting'}</small>
          </div>
        ))}
        <div className="row">
          {simulate && <Button onClick={() => pause(!paused)}>{paused ? 'Resume' : 'Pause'}</Button>}
          <Button onClick={cancel}>Cancel</Button>
        </div>
      </Panel>
    </div>
  )
}
export function Splash({ done }: { done: () => void }) {
  return (
    <motion.div
      className="splash"
      initial={{ opacity: 0 }}
      animate={{ opacity: 1 }}
      exit={{ opacity: 0 }}
      transition={{ duration: 0.18 }}
      onAnimationComplete={done}
    >
      <strong>F</strong>
      <h1>Fashyy</h1>
    </motion.div>
  )
}
