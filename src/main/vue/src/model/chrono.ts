export interface Chronoday {
  id: number
  chronodate: string // "yyyy-MM-dd"
  seqNumber: number | null
  status: string
  stages: string[]
}

export interface DayStreak {
  streak: number
  lastDate: string // "yyyy-MM-dd"
}
