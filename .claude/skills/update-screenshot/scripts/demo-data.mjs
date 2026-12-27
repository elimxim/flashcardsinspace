// Made-up data for the public screenshot. See SKILL.md for how the numbers fit together.

const DAY = 100
const STREAK = 42

const languages = [
  { id: 1, name: 'Spanish', code: 'es' },
  { id: 2, name: 'Japanese', code: 'ja' },
  { id: 3, name: 'Georgian', code: 'ka' },
  { id: 4, name: 'English', code: 'en' },
]

// [stage, number of flashcards, days since the last review]
const flashcardGroups = [
  ['WR', 18, null],
  ['S1', 9, 1],
  ['S1', 6, 0], // attempted today
  ['S2', 31, 1],
  ['S3', 54, 2],
  ['S4', 27, 8], // due today
  ['S4', 49, 2],
  ['S5', 118, 4],
  ['S6', 93, 20],
  ['S7', 64, 30],
  ['SP', 73, 44],
]

// [name, language id, number of flashcards]; the first one is open
const sets = [
  ['Spanish for Aliens', 1, flashcardGroups.reduce((sum, [, count]) => sum + count, 0)],
  ['Uses for a Towel', 4, 42],
  ['Planets (RIP Pluto)', 4, 8],
  ['Cow Constellations', 4, 88],
  ['Kanji, Send Help', 2, 214],
  ['Georgian Toasts', 3, 33],
]

// A copy of lightspeedCfg in LightspeedSchedule.kt: [stage, delay, gap]
const schedule = [
  ['S7', -8, 64],
  ['S6', 8, 32],
  ['S5', 0, 16],
  ['S4', 4, 8],
  ['S3', 2, 4],
  ['S2', 1, 2],
  ['S1', 0, 1],
]

function stagesOn(day) {
  return schedule
    .filter(([, delay, gap]) => day >= delay + gap && (day - delay) % gap === 0)
    .map(([stage]) => stage)
}

// A timezone where it's about 10 in the morning now. The signs of Etc/GMT zones are inverted.
const offset = Math.max(10 - new Date().getUTCHours(), -12)
export const timezone = offset === 0 ? 'UTC' : `Etc/GMT${offset > 0 ? '-' : '+'}${Math.abs(offset)}`

const today = new Date(Date.now() + offset * 3_600_000)

function dateBefore(days) {
  return new Date(today.getTime() - days * 86_400_000).toISOString().slice(0, 10)
}

function statusOn(day) {
  if (day === 1) return 'INITIAL'
  if (day > DAY) return 'NOT_STARTED'
  if (day === DAY) return 'IN_PROGRESS'
  return day === DAY - STREAK - 1 ? 'NOT_STARTED' : 'COMPLETED'
}

const chronodays = Array.from({ length: DAY + 60 }, (_, i) => i + 1).map((day) => ({
  id: day,
  chronodate: dateBefore(DAY - day),
  seqNumber: day,
  status: statusOn(day),
  stages: stagesOn(day),
}))

const flashcards = flashcardGroups
  .flatMap(([stage, count, daysAgo]) => Array.from({ length: count }, () => ({ stage, daysAgo })))
  .map(({ stage, daysAgo }, i) => ({
    id: i + 1,
    frontSide: `la estrella ${i + 1}`,
    backSide: `the star ${i + 1}`,
    stage,
    timesReviewed: daysAgo === null ? 0 : 3,
    timesAttempted: 0,
    reviewHistory: { history: [] },
    creationDate: dateBefore(DAY),
    lastReviewDate: daysAgo === null ? null : dateBefore(daysAgo),
    lastUpdatedAt: null,
  }))

const startedAt = `${dateBefore(DAY - 1)}T10:00:00Z`

const flashcardSets = sets.map(([name, languageId], i) => ({
  id: i + 1,
  name,
  status: 'ACTIVE',
  languageId,
  createdAt: startedAt,
  startedAt,
  lastUpdatedAt: null,
}))

const user = {
  id: 1,
  email: 'demo@example.com',
  emailVerified: true,
  name: 'Demo',
  roles: ['ASTRONAUT'],
  registeredAt: startedAt,
  timezone,
  languageId: 4,
}

export const cookies = { selectedSetId: '1', controlPanelSidebarExpanded: 'true' }

/** What the backend would answer: [method, path, body]; a null body means 204 No Content */
export const answers = [
  ['GET', /\/users\/me$/, user],
  ['GET', /\/languages$/, languages],
  ['GET', /\/flashcard-sets$/, flashcardSets],
  [
    'GET',
    /\/flashcard-sets\/extra$/,
    sets.map(([, , flashcardsNumber], i) => ({ id: i + 1, flashcardsNumber })),
  ],
  ['GET', /\/flashcard-sets\/1\/flashcards$/, { content: flashcards, totalPages: 1, last: true }],
  [
    'POST',
    /\/flashcard-sets\/1\/chrono\/sync$/,
    {
      chronodays,
      currDay: chronodays[DAY - 1],
      dayStreak: { streak: STREAK, lastDate: dateBefore(1) },
    },
  ],
  ['GET', /\/flashcard-sets\/1\/(audios|pictures)\/metadata$/, []],
  ['GET', /\/flashcard-sets\/1\/review-sessions\/latest-uncompleted-quiz$/, null],
]
