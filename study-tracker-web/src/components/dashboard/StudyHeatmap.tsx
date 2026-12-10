import { useEffect, useMemo, useRef } from 'react'
import { useApiData } from '../../hooks'
import { statsService } from '../../services/statsService'
import type { HeatmapDay } from '../../types'
import { formatDate, formatMinutes } from '../../utils/formatters'
import { buildHeatmapWeeks } from '../../utils/heatmap'
import { ErrorState } from '../common/StateViews'

const levelClasses: Record<HeatmapDay['level'], string> = {
  0: 'bg-slate-100',
  1: 'bg-[#feda77]',
  2: 'bg-ig-orange',
  3: 'bg-ig-pink',
  4: 'bg-ig-purple',
}

const WEEKDAY_LABELS = ['', 'Seg', '', 'Qua', '', 'Sex', '']

function describe(day: HeatmapDay, minStreakMinutes: number): string {
  const date = formatDate(day.date)
  if (day.minutes === 0) return `${date}: sem estudo`
  const parts = [formatMinutes(day.minutes)]
  if (day.questions > 0) parts.push(`${day.questions} questões`)
  if (!day.countsForStreak) parts.push(`abaixo de ${minStreakMinutes}min, não conta na ofensiva`)
  return `${date}: ${parts.join(' · ')}`
}

/** "Mapa de calor" do ultimo ano, no estilo do GitHub, com as cores do degrade da marca. */
export default function StudyHeatmap() {
  const { data, error, reload } = useApiData(() => statsService.heatmap(365))
  const scrollRef = useRef<HTMLDivElement>(null)
  const { weeks, monthLabels } = useMemo(
    () => (data ? buildHeatmapWeeks(data.days) : { weeks: [], monthLabels: [] }),
    [data],
  )

  // No celular, comeca mostrando as semanas mais recentes
  useEffect(() => {
    const element = scrollRef.current
    if (element) element.scrollLeft = element.scrollWidth
  }, [weeks])

  if (error && !data) return <ErrorState message={error} onRetry={reload} />

  return (
    <section className="rounded-2xl bg-surface p-5 shadow-sm ring-1 ring-slate-200">
      <div className="mb-4 flex flex-wrap items-baseline justify-between gap-2">
        <h2 className="text-lg font-semibold text-slate-900">Seu ano de estudos</h2>
        {data && (
          <p className="text-sm text-slate-500">
            <strong className="text-slate-800">{data.activeDays}</strong> dias estudados ·{' '}
            <strong className="text-slate-800">{formatMinutes(data.totalMinutes)}</strong> nos últimos 12 meses
          </p>
        )}
      </div>

      {!data ? (
        <div className="h-32 animate-pulse rounded-lg bg-slate-100" aria-label="Carregando mapa de estudos" />
      ) : (
        <>
          <div ref={scrollRef} className="overflow-x-auto pb-2">
            <div className="inline-flex gap-2">
              <div className="grid grid-rows-[repeat(8,0.75rem)] gap-[3px] pt-0 text-[10px] leading-3 text-slate-400" aria-hidden>
                <span />
                {WEEKDAY_LABELS.map((label, i) => (
                  <span key={i}>{label}</span>
                ))}
              </div>
              <div>
                <div className="relative mb-[3px] h-3 text-[10px] leading-3 text-slate-400" aria-hidden>
                  {monthLabels.map((m) => (
                    <span key={`${m.weekIndex}-${m.label}`} className="absolute" style={{ left: `${m.weekIndex * 15}px` }}>
                      {m.label}
                    </span>
                  ))}
                </div>
                <div className="flex gap-[3px]" role="img" aria-label={`Mapa de estudos: ${data.activeDays} dias estudados no último ano`}>
                  {weeks.map((week, wi) => (
                    <div key={wi} className="grid grid-rows-7 gap-[3px]">
                      {week.map((day, di) =>
                        day ? (
                          <span
                            key={day.date}
                            title={describe(day, data.minStreakMinutes)}
                            className={`h-3 w-3 rounded-[3px] ${levelClasses[day.level]} ${
                              day.date === data.endDate ? 'ring-1 ring-slate-500' : ''
                            }`}
                          />
                        ) : (
                          <span key={`empty-${di}`} className="h-3 w-3" />
                        ),
                      )}
                    </div>
                  ))}
                </div>
              </div>
            </div>
          </div>

          <div className="mt-3 flex flex-wrap items-center justify-between gap-2 text-xs text-slate-500">
            <span>Passe o mouse (ou toque) num dia para ver os detalhes.</span>
            <span className="flex items-center gap-1" aria-hidden>
              Menos
              {([0, 1, 2, 3, 4] as const).map((level) => (
                <span key={level} className={`h-3 w-3 rounded-[3px] ${levelClasses[level]}`} />
              ))}
              Mais
            </span>
          </div>
        </>
      )}
    </section>
  )
}
