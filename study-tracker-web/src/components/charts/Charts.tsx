import { useEffect, useRef, useState, type ReactNode } from 'react'

/**
 * Gráficos simples em SVG (uma série cada, sem biblioteca). Uma só cor, a azul da marca,
 * com contraste conferido nos dois temas. Toda leitura tem tooltip e tabela.
 */

const MARK = 'var(--color-brand-link)'
const GRID = 'var(--color-slate-200)'
const AXIS_TEXT = 'var(--color-slate-500)'
const SURFACE = 'var(--color-surface)'

export interface Point {
  /** rótulo do eixo X (curto) */
  label: string
  /** rótulo completo no tooltip e na tabela */
  fullLabel: string
  value: number | null
  /** valor formatado ("2h 30m", "75%") */
  display: string
  /** detalhe extra só no tooltip/tabela */
  detail?: string
}

/** Largura real do contêiner (os textos do SVG não esticam). */
function useWidth<T extends HTMLElement>(): [React.RefObject<T | null>, number] {
  const ref = useRef<T>(null)
  const [width, setWidth] = useState(600)
  useEffect(() => {
    const el = ref.current
    if (!el || typeof ResizeObserver === 'undefined') return
    const obs = new ResizeObserver(([entry]) => setWidth(Math.max(240, Math.round(entry.contentRect.width))))
    obs.observe(el)
    return () => obs.disconnect()
  }, [])
  return [ref, width]
}

/** Ticks redondos de 0 até cobrir o máximo. */
function niceTicks(max: number, count = 4): number[] {
  if (max <= 0) return [0, 1]
  const raw = max / count
  const pow = 10 ** Math.floor(Math.log10(raw))
  const step = [1, 2, 2.5, 5, 10].map((m) => m * pow).find((s) => s >= raw) ?? raw
  const ticks = []
  for (let v = 0; v <= max + step * 0.001; v += step) ticks.push(Math.round(v * 100) / 100)
  if (ticks[ticks.length - 1] < max) ticks.push(Math.round((ticks[ticks.length - 1] + step) * 100) / 100)
  return ticks
}

function Tooltip({ x, y, point, width }: { x: number; y: number; point: Point; width: number }) {
  const left = Math.min(Math.max(x, 70), width - 70)
  return (
    <div
      role="status"
      className="pointer-events-none absolute z-10 -translate-x-1/2 -translate-y-full rounded-lg bg-surface px-3 py-2 text-xs shadow-lg ring-1 ring-slate-200"
      style={{ left, top: y - 8 }}
    >
      <p className="text-sm font-bold text-slate-900 tabular-nums">{point.display}</p>
      <p className="text-slate-500">{point.fullLabel}</p>
      {point.detail && <p className="text-slate-500">{point.detail}</p>}
    </div>
  )
}

/** Cartão do gráfico com o botão "Ver tabela". */
export function ChartCard({
  title,
  subtitle,
  points,
  valueHeader,
  children,
}: {
  title: string
  subtitle?: string
  points: Point[]
  valueHeader: string
  children: ReactNode
}) {
  const [table, setTable] = useState(false)
  return (
    <section className="rounded-2xl bg-surface p-5 shadow-sm ring-1 ring-slate-200" aria-label={title}>
      <div className="flex flex-wrap items-start justify-between gap-2">
        <div>
          <h3 className="font-semibold text-slate-900">{title}</h3>
          {subtitle && <p className="text-xs text-slate-500">{subtitle}</p>}
        </div>
        <button
          type="button"
          className="text-xs font-medium text-brand-link hover:underline"
          aria-pressed={table}
          onClick={() => setTable((t) => !t)}
        >
          {table ? 'Ver gráfico' : 'Ver tabela'}
        </button>
      </div>
      <div className="mt-3">
        {table ? (
          <div className="max-h-64 overflow-auto">
            <table className="w-full text-sm">
              <thead>
                <tr className="text-left text-xs text-slate-500">
                  <th className="py-1 font-medium">Período</th>
                  <th className="py-1 text-right font-medium">{valueHeader}</th>
                </tr>
              </thead>
              <tbody className="divide-y divide-slate-100">
                {points.map((p) => (
                  <tr key={p.fullLabel}>
                    <td className="py-1.5 text-slate-700">{p.fullLabel}</td>
                    <td className="py-1.5 text-right font-medium text-slate-900 tabular-nums">
                      {p.display}
                      {p.detail && <span className="block text-xs font-normal text-slate-500">{p.detail}</span>}
                    </td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        ) : (
          children
        )}
      </div>
    </section>
  )
}

const H = 200
const PAD = { top: 20, right: 12, bottom: 26, left: 40 }

/** Colunas (uma por período): horas por semana. */
/** `unit`: os ticks saem redondos nessa unidade (ex.: 60 = horas inteiras para valores em minutos). */
export function ColumnChart({ points, tick, unit = 1 }: { points: Point[]; tick: (v: number) => string; unit?: number }) {
  const [ref, width] = useWidth<HTMLDivElement>()
  const [hover, setHover] = useState<number | null>(null)
  const max = Math.max(...points.map((p) => p.value ?? 0))
  const ticks = niceTicks(max / unit).map((t) => t * unit)
  const top = ticks[ticks.length - 1]
  const innerW = width - PAD.left - PAD.right
  const innerH = H - PAD.top - PAD.bottom
  const band = innerW / points.length
  const barW = Math.min(24, Math.max(4, band - 6))
  const y = (v: number) => PAD.top + innerH - (v / top) * innerH
  const labelEvery = Math.ceil(points.length / Math.max(1, Math.floor(innerW / 44)))
  const lastWithValue = points.map((p) => p.value ?? 0).lastIndexOf(Math.max(...points.map((p) => p.value ?? 0)))

  return (
    <div ref={ref} className="relative" onPointerLeave={() => setHover(null)}>
      <svg width={width} height={H} role="img" aria-label="Gráfico de colunas" className="block">
        {ticks.map((t) => (
          <g key={t}>
            <line x1={PAD.left} x2={width - PAD.right} y1={y(t)} y2={y(t)} stroke={GRID} strokeWidth={1} />
            <text x={PAD.left - 6} y={y(t)} dy="0.32em" textAnchor="end" fontSize={11} fill={AXIS_TEXT}>
              {tick(t)}
            </text>
          </g>
        ))}
        {points.map((p, i) => {
          const v = p.value ?? 0
          const cx = PAD.left + band * i + band / 2
          const x0 = cx - barW / 2
          const yTop = y(v)
          const h = PAD.top + innerH - yTop
          const r = Math.min(4, h, barW / 2)
          const path =
            h <= 0
              ? ''
              : `M${x0},${PAD.top + innerH} V${yTop + r} Q${x0},${yTop} ${x0 + r},${yTop} H${x0 + barW - r} Q${x0 + barW},${yTop} ${x0 + barW},${yTop + r} V${PAD.top + innerH} Z`
          return (
            <g key={p.fullLabel}>
              {path && <path d={path} fill={MARK} opacity={hover === null || hover === i ? 1 : 0.55} />}
              {i === lastWithValue && v > 0 && (
                <text x={cx} y={yTop - 6} textAnchor="middle" fontSize={11} fontWeight={600} fill="var(--color-slate-700)">
                  {p.display}
                </text>
              )}
              {i % labelEvery === 0 && (
                <text x={cx} y={H - 8} textAnchor="middle" fontSize={11} fill={AXIS_TEXT}>
                  {p.label}
                </text>
              )}
              {/* Alvo do mouse/teclado: a faixa inteira, maior que a barra */}
              <rect
                x={PAD.left + band * i}
                y={PAD.top}
                width={band}
                height={innerH}
                fill="transparent"
                tabIndex={0}
                aria-label={`${p.fullLabel}: ${p.display}`}
                onPointerEnter={() => setHover(i)}
                onFocus={() => setHover(i)}
                onBlur={() => setHover(null)}
                className="outline-none"
              />
            </g>
          )
        })}
      </svg>
      {hover !== null && (
        <Tooltip
          x={PAD.left + band * hover + band / 2}
          y={y(points[hover].value ?? 0)}
          point={points[hover]}
          width={width}
        />
      )}
    </div>
  )
}

/** Linha com marcadores e cruz de leitura: percentual (0–100). Pontos nulos viram buraco. */
export function LineChart({ points, tick = (v) => `${v}%` }: { points: Point[]; tick?: (v: number) => string }) {
  const [ref, width] = useWidth<HTMLDivElement>()
  const [hover, setHover] = useState<number | null>(null)
  const ticks = [0, 25, 50, 75, 100]
  const innerW = width - PAD.left - PAD.right
  const innerH = H - PAD.top - PAD.bottom
  const x = (i: number) => (points.length === 1 ? PAD.left + innerW / 2 : PAD.left + (innerW * i) / (points.length - 1))
  const y = (v: number) => PAD.top + innerH - (v / 100) * innerH
  const labelEvery = Math.ceil(points.length / Math.max(1, Math.floor(innerW / 52)))

  // Segmentos contínuos (sem atravessar semanas sem dado)
  const segments: string[] = []
  let current = ''
  points.forEach((p, i) => {
    if (p.value === null) {
      if (current) segments.push(current)
      current = ''
    } else {
      current += `${current ? 'L' : 'M'}${x(i)},${y(p.value)} `
    }
  })
  if (current) segments.push(current)
  const lastIndex = points.map((p) => p.value !== null).lastIndexOf(true)

  function onMove(event: React.PointerEvent<SVGSVGElement>) {
    const box = event.currentTarget.getBoundingClientRect()
    const px = event.clientX - box.left
    let best = 0
    points.forEach((_, i) => {
      if (Math.abs(x(i) - px) < Math.abs(x(best) - px)) best = i
    })
    setHover(best)
  }

  return (
    <div ref={ref} className="relative">
      <svg
        width={width}
        height={H}
        role="img"
        aria-label="Gráfico de linha"
        className="block"
        onPointerMove={onMove}
        onPointerLeave={() => setHover(null)}
        tabIndex={0}
        onKeyDown={(e) => {
          if (e.key === 'ArrowRight') setHover((h) => Math.min(points.length - 1, (h ?? -1) + 1))
          if (e.key === 'ArrowLeft') setHover((h) => Math.max(0, (h ?? points.length) - 1))
        }}
        onBlur={() => setHover(null)}
      >
        {ticks.map((t) => (
          <g key={t}>
            <line x1={PAD.left} x2={width - PAD.right} y1={y(t)} y2={y(t)} stroke={GRID} strokeWidth={1} />
            <text x={PAD.left - 6} y={y(t)} dy="0.32em" textAnchor="end" fontSize={11} fill={AXIS_TEXT}>
              {tick(t)}
            </text>
          </g>
        ))}
        {hover !== null && (
          <line x1={x(hover)} x2={x(hover)} y1={PAD.top} y2={PAD.top + innerH} stroke="var(--color-slate-400)" strokeWidth={1} />
        )}
        {segments.map((d) => (
          <path key={d} d={d} fill="none" stroke={MARK} strokeWidth={2} strokeLinejoin="round" strokeLinecap="round" />
        ))}
        {points.map((p, i) =>
          p.value === null ? null : (
            <circle
              key={p.fullLabel}
              cx={x(i)}
              cy={y(p.value)}
              r={hover === i ? 5.5 : 4}
              fill={MARK}
              stroke={SURFACE}
              strokeWidth={2}
            />
          ),
        )}
        {lastIndex >= 0 && hover === null && (
          <text
            x={x(lastIndex)}
            y={y(points[lastIndex].value!) - 10}
            textAnchor={lastIndex === points.length - 1 ? 'end' : 'middle'}
            fontSize={11}
            fontWeight={600}
            fill="var(--color-slate-700)"
          >
            {points[lastIndex].display}
          </text>
        )}
        {points.map((p, i) =>
          i % labelEvery === 0 ? (
            <text key={`l-${p.fullLabel}`} x={x(i)} y={H - 8} textAnchor="middle" fontSize={11} fill={AXIS_TEXT}>
              {p.label}
            </text>
          ) : null,
        )}
      </svg>
      {hover !== null && (
        <Tooltip x={x(hover)} y={points[hover].value === null ? PAD.top + innerH / 2 : y(points[hover].value!)} point={points[hover]} width={width} />
      )}
    </div>
  )
}

/** Barras horizontais com o valor na ponta: minutos por matéria. */
export function BarList({ points }: { points: Point[] }) {
  const max = Math.max(1, ...points.map((p) => p.value ?? 0))
  return (
    <ul className="space-y-2.5">
      {points.map((p) => {
        const pct = ((p.value ?? 0) / max) * 100
        return (
          <li key={p.fullLabel} title={`${p.fullLabel}: ${p.display}${p.detail ? ` · ${p.detail}` : ''}`}>
            <div className="mb-1 flex justify-between gap-2 text-sm">
              <span className="truncate text-slate-700">{p.label}</span>
              <span className="shrink-0 font-semibold text-slate-900 tabular-nums">{p.display}</span>
            </div>
            <div className="h-2.5 rounded-full bg-slate-100">
              <div className="h-full rounded-full" style={{ width: `${Math.max(pct, 2)}%`, background: MARK }} />
            </div>
          </li>
        )
      })}
    </ul>
  )
}
