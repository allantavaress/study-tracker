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
  passwordResetEnabled?: boolean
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
  /** Posições ganhas desde ontem (positivo subiu, negativo desceu); null = sem comparação */
  positionChange: number | null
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
  /** Meta semanal do grupo (sempre a semana atual); null = sem meta */
  groupGoal: GroupGoal | null
}

export interface GroupGoal {
  targetMinutes: number
  totalMinutes: number
  from: string
  to: string
}

export interface HallOfFamePerson {
  userId: number
  name: string
  minutes: number
}

export interface HallOfFameWeek {
  from: string
  to: string
  first: HallOfFamePerson[]
  last: HallOfFamePerson[]
}

export interface HallOfFameStanding {
  userId: number
  name: string
  firsts: number
  lasts: number
  /** Semanas seguidas em 1º, terminando na última semana fechada */
  firstStreak: number
  isCurrentUser: boolean
}

/** Semanas já fechadas: quem terminou em 1º e em último */
export interface HallOfFame {
  firstTitle: string | null
  lastTitle: string | null
  /** Mais recente primeiro */
  weeks: HallOfFameWeek[]
  standings: HallOfFameStanding[]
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
  groupWeeklyGoalMinutes: number | null
  members: RankingMember[]
}

/** Senha provisória gerada pelo admin (mostrada uma única vez) */
export interface TemporaryPassword {
  userId: number
  name: string
  email: string
  temporaryPassword: string
}

export interface AppNotification {
  id: number
  message: string
  createdAt: string
}

export interface PushStatus {
  enabled: boolean
  publicKey: string | null
  subscribed: boolean
}

// ---------------------------------------------------------------- Desafios, reações e perfil

export type ChallengeMetric = 'MINUTES' | 'QUESTIONS'

export interface ChallengeProgress {
  userId: number
  name: string
  value: number
  done: boolean
  isCurrentUser: boolean
}

export interface Challenge {
  id: number
  title: string
  metric: ChallengeMetric
  /** minutos (MINUTES) ou questões (QUESTIONS) */
  target: number
  myValue: number
  myDone: boolean
  completedCount: number
  participants: ChallengeProgress[]
}

export interface ChallengeWeek {
  from: string
  to: string
  items: Challenge[]
}

export interface ReactionItem {
  userId: number
  counts: Record<string, number>
  /** as que você já deu hoje (tocar de novo tira) */
  mine: string[]
}

export interface Reactions {
  from: string
  to: string
  emojis: string[]
  items: ReactionItem[]
}

export interface ProfileBadge {
  code: string
  title: string
  description: string
  icon: string
  unlockedAt: string
}

export interface Profile {
  userId: number
  name: string
  isCurrentUser: boolean
  currentStreak: number
  longestStreak: number
  weekPosition: number | null
  participants: number
  weekMinutes: number
  monthMinutes: number
  totalMinutes: number
  firsts: number
  lasts: number
  firstStreak: number
  firstTitle: string | null
  lastTitle: string | null
  currentTitle: string | null
  reactionsThisWeek: Record<string, number>
  achievements: ProfileBadge[]
}

// ---------------------------------------------------------------- Revisões, simulados e gráficos

export interface ReviewItem {
  id: number
  studyLogId: number
  topic: string
  intervalDays: number
  dueDate: string
}

export interface Reviews {
  due: ReviewItem[]
  upcoming: ReviewItem[]
}

export interface MockExam {
  id: number
  title: string
  examDate: string
  totalQuestions: number
  correctAnswers: number
  durationMinutes: number | null
  notes: string | null
  percentage: number
}

export interface MockExamPayload {
  title: string
  examDate: string
  totalQuestions: number
  correctAnswers: number
  durationMinutes: number | null
  notes: string | null
}

export interface StatsWeek {
  from: string
  minutes: number
  questions: number
  right: number
  accuracy: number | null
}

export interface StatsCategory {
  category: string
  minutes: number
  questions: number
}

export interface StatsOverview {
  from: string
  to: string
  weeks: StatsWeek[]
  categories: StatsCategory[]
  totalMinutes: number
  totalQuestions: number
  totalRight: number
  accuracy: number | null
}
