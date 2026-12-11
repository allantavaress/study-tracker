export type MetricType = 'HORAS' | 'QUESTOES'
export type GoalStatus = 'EM_ANDAMENTO' | 'CONCLUIDA' | 'PAUSADA'

export interface Goal {
  id: number
  title: string
  category: string
  metricType: MetricType
  targetValue: number
  currentValue: number
  progressPercentage: number
  deadline: string | null
  status: GoalStatus
  createdAt: string
}

export interface GoalRequest {
  title: string
  category: string
  metricType: MetricType
  targetValue: number
  deadline: string | null
}

export interface GoalUpdateRequest {
  title: string
  category?: string
  targetValue: number
  deadline: string | null
}

export interface StudyLog {
  id: number
  goalId: number
  goalTitle: string
  goalCategory: string
  studyDate: string
  durationMinutes: number
  questionsDone: number
  questionsRight: number
  topic: string
  notes: string | null
  createdAt: string
}

export interface StudyLogRequest {
  goalId: number
  studyDate: string
  durationMinutes: number
  questionsDone: number
  questionsRight: number
  topic: string
  notes: string | null
}

export interface Achievement {
  code: string
  title: string
  description: string
  icon: string
  unlocked: boolean
  unlockedAt: string | null
}

export interface StudyLogCreated {
  studyLog: StudyLog
  goalProgressPercentage: number
  goalCurrentValue: number
  goalStatus: GoalStatus
  goalCompleted: boolean
  streakIncreased: boolean
  currentStreak: number
  encouragementMessage: string
  newAchievements: Achievement[]
}

export interface Dashboard {
  currentStreak: number
  longestStreak: number
  /** Ofensiva viva, mas hoje ainda nao foi estudado o minimo: zera amanha */
  streakAtRisk: boolean
  minStreakMinutes: number
  studiedMinutesToday: number
  studiedMinutesWeek: number
  questionsToday: number
  questionsWeek: number
  activeGoals: Goal[]
  completedGoals: number
  recentLogs: StudyLog[]
  recentAchievements: Achievement[]
}

export interface Page<T> {
  content: T[]
  page: number
  size: number
  totalElements: number
  totalPages: number
}

export interface StudyLogFilters {
  goalId?: number
  category?: string
  startDate?: string
  endDate?: string
  page?: number
  size?: number
}

export interface ApiError {
  status: number
  message: string
  fieldErrors?: Record<string, string>
}

export interface User {
  id: number
  name: string
  email: string
  /** Pode gerenciar o ranking (participantes e títulos) */
  admin?: boolean
  /** Entrou com senha provisória (gerada pelo admin) e ainda não trocou */
  mustChangePassword?: boolean
}

export interface AuthResponse {
  token: string
  tokenType: string
  expiresAt: string
  user: User
}

export interface AuthConfig {
  registrationEnabled: boolean
}

export interface HeatmapDay {
  date: string
  minutes: number
  questions: number
  /** 0 = nada, 1 = abaixo do mínimo da ofensiva, 2 = até 1h, 3 = até 2h, 4 = mais de 2h */
  level: 0 | 1 | 2 | 3 | 4
  countsForStreak: boolean
}

export interface Heatmap {
  startDate: string
  endDate: string
  minStreakMinutes: number
  activeDays: number
  totalMinutes: number
  days: HeatmapDay[]
}

export interface ImportResult {
  goalsImported: number
  studyLogsImported: number
  /** O arquivo tinha cronograma e ele substituiu o atual */
  scheduleImported: boolean
  newAchievements: Achievement[]
}

export type RankingPeriod = 'WEEK' | 'MONTH' | 'ALL'

export interface RankingEntry {
  position: number
  userId: number
  name: string
  minutes: number
  currentStreak: number
  isCurrentUser: boolean
  /** Título do 1º ou do último lugar, definido pelo admin */
  title: string | null
}

export interface Ranking {
  period: RankingPeriod
  /** null no periodo ALL */
  from: string | null
  to: string | null
  generatedAt: string
  entries: RankingEntry[]
  /** Situacao do usuario logado; gapToNext = minutos ate quem esta logo acima */
  me: { position: number; minutes: number; gapToNext: number; gapToLeader: number } | null
}

/** SEMANAL: cada matéria tem dia fixo. SEQUENCIAL: fila sem dia fixo, a matéria da vez só muda quando é estudada. */
export type ScheduleMode = 'SEMANAL' | 'SEQUENCIAL'

export interface ScheduleItem {
  id: number
  position: number
  subject: string
  goalId: number | null
  goalTitle: string | null
  /** 1 = segunda ... 7 = domingo; null no sequencial */
  dayOfWeek: number | null
}

export interface ScheduleEntry {
  itemId: number
  subject: string
  goalId: number | null
  /** Há sessão registrada no dia que corresponde a esta matéria */
  done: boolean
}

export interface ScheduleDay {
  date: string
  dayOfWeek: number
  entries: ScheduleEntry[]
}

export interface Schedule {
  mode: ScheduleMode
  today: string
  items: ScheduleItem[]
  /** SEMANAL: matérias de hoje; SEQUENCIAL: a matéria da vez */
  todayItems: ScheduleEntry[]
  /** Só no SEMANAL: segunda a domingo da semana atual */
  week: ScheduleDay[]
  currentPosition: number | null
  completedCycles: number | null
}

export interface ScheduleItemRequest {
  subject: string
  goalId: number | null
  dayOfWeek: number | null
}

export interface ScheduleRequest {
  mode: ScheduleMode
  items: ScheduleItemRequest[]
}

export interface RankingMember {
  id: number
  name: string
  email: string
  inRanking: boolean
}

/** Painel do admin do ranking */
export interface RankingAdmin {
  firstTitle: string | null
  lastTitle: string | null
  members: RankingMember[]
}

/** Senha provisória gerada pelo admin (mostrada uma única vez) */
export interface TemporaryPassword {
  userId: number
  name: string
  email: string
  temporaryPassword: string
}
