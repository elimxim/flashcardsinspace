import {
  specialStages,
  specialStageSet,
  type Stage,
} from '@/features/flashcards/flashcard-stages.ts'

export enum ReviewSessionType {
  LIGHTSPEED = 'LIGHTSPEED',
  WAITING_ROOM = 'WAITING_ROOM',
  ATTEMPTED = 'ATTEMPTED',
  OUTER_SPACE = 'OUTER_SPACE',
  QUIZ = 'QUIZ',
  SELECTED = 'SELECTED',
}

export class ReviewMode {
  constructor(
    public sessionType: ReviewSessionType,
    public topic: string,
  ) {}

  isLightspeed(): boolean {
    return this.sessionType === ReviewSessionType.LIGHTSPEED
  }
  isWaitingRoom(): boolean {
    return this.sessionType === ReviewSessionType.WAITING_ROOM
  }
  isAttempted(): boolean {
    return this.sessionType === ReviewSessionType.ATTEMPTED
  }
  isOuterSpace(): boolean {
    return this.sessionType === ReviewSessionType.OUTER_SPACE
  }
  isQuiz(): boolean {
    return this.sessionType === ReviewSessionType.QUIZ
  }
  isSelected(): boolean {
    return this.sessionType === ReviewSessionType.SELECTED
  }
  isSpecial(): boolean {
    return this.isWaitingRoom() || this.isAttempted() || this.isOuterSpace()
  }
}

export const reviewIcons = new Map<ReviewSessionType, string>([
  [ReviewSessionType.LIGHTSPEED, 'fa-solid fa-rocket'],
  [ReviewSessionType.QUIZ, 'fa-solid fa-q'],
  [ReviewSessionType.WAITING_ROOM, 'fa-solid fa-couch'],
  [ReviewSessionType.ATTEMPTED, 'fa-solid fa-rotate-right'],
  [ReviewSessionType.OUTER_SPACE, 'fa-solid fa-star'],
  [ReviewSessionType.SELECTED, 'fa-solid fa-filter'],
])

export function determineReviewMode(sessionType: string | undefined, stages: Stage[]): ReviewMode {
  if (sessionType) {
    const reviewMode = sessionToReviewMode(sessionType, stages)
    if (reviewMode) {
      return reviewMode
    }
  }

  return new ReviewMode(ReviewSessionType.LIGHTSPEED, '')
}

export function sessionToReviewMode(sessionType: string, stages: Stage[]): ReviewMode | undefined {
  switch (sessionType) {
    case ReviewSessionType.LIGHTSPEED:
      return new ReviewMode(ReviewSessionType.LIGHTSPEED, '')
    case ReviewSessionType.WAITING_ROOM:
      return new ReviewMode(ReviewSessionType.WAITING_ROOM, specialStages.WAITING_ROOM.displayName)
    case ReviewSessionType.ATTEMPTED:
      return new ReviewMode(ReviewSessionType.ATTEMPTED, specialStages.ATTEMPTED.displayName)
    case ReviewSessionType.OUTER_SPACE:
      return new ReviewMode(ReviewSessionType.OUTER_SPACE, '')
    case ReviewSessionType.QUIZ:
      if (stages.every((s) => specialStageSet.has(s))) {
        return new ReviewMode(ReviewSessionType.QUIZ, 'Quiz')
      }
      break
    case ReviewSessionType.SELECTED:
      return new ReviewMode(ReviewSessionType.SELECTED, 'Selected')
  }

  return undefined
}

export function specialStageToReviewSessionType(stage: Stage): ReviewSessionType | undefined {
  if (stage === specialStages.WAITING_ROOM) return ReviewSessionType.WAITING_ROOM
  if (stage === specialStages.ATTEMPTED) return ReviewSessionType.ATTEMPTED
  if (stage === specialStages.OUTER_SPACE) return ReviewSessionType.OUTER_SPACE
  return undefined
}

export function reviewSessionTypeToSpecialStage(sessionType: ReviewSessionType): Stage | undefined {
  if (sessionType === ReviewSessionType.WAITING_ROOM) return specialStages.WAITING_ROOM
  if (sessionType === ReviewSessionType.ATTEMPTED) return specialStages.ATTEMPTED
  if (sessionType === ReviewSessionType.OUTER_SPACE) return specialStages.OUTER_SPACE
  return undefined
}

const deckEmptyMessages = [
  'Mission complete!',
  'Orbit cleared. Well done!',
  'All cards safely landed!',
  'Deck empty. Time to refuel!',
  'Houston, all clear!',
  'Nothing left in orbit.',
  'Stellar work, astronaut!',
  'Galaxy explored. For today.',
  'Touchdown! All caught up.',
  'Clear skies ahead!',
  'Your brain is in hyperdrive!',
  'One more star in your sky!',
]

const deckNotEmptyMessages = [
  'Docking early? Cards will wait.',
  'Every light-year counts!',
  'Pit stop. Refuel and return!',
  'Cards still in orbit. No rush!',
  'Even rockets need a break.',
  'Houston, we have a pause.',
  'The galaxy will wait for you.',
  'Small step, giant leap!',
  'Brief orbit. Still counts!',
  'Saving fuel for next launch?',
  'Rest up, the stars stay put.',
  'Mission paused, not aborted.',
]

export const deckEmptyMessage = (): string => {
  const index = Math.floor(Math.random() * deckEmptyMessages.length)
  return deckEmptyMessages[index]
}

export const deckNotEmptyMessage = (): string => {
  const index = Math.floor(Math.random() * deckNotEmptyMessages.length)
  return deckNotEmptyMessages[index]
}
