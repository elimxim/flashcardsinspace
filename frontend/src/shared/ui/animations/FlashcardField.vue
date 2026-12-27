<template>
  <div ref="field" class="flashcard-field" aria-hidden="true">
    <svg
      v-if="layout"
      class="flashcard-field-svg"
      :viewBox="`0 0 ${width} ${height}`"
      preserveAspectRatio="none"
    >
      <g
        v-for="card in layout.cards"
        :key="card.key"
        :transform="`translate(${card.x} ${card.y}) rotate(${layout.angle})`"
      >
        <rect
          class="flashcard-field-card"
          :class="{ 'flashcard-field-card--colored': progress >= card.threshold }"
          :x="-layout.cardWidth / 2 + layout.stroke / 2"
          :y="-layout.cardHeight / 2 + layout.stroke / 2"
          :width="layout.cardWidth - layout.stroke"
          :height="layout.cardHeight - layout.stroke"
          :rx="layout.radius"
          :stroke-width="layout.stroke"
          :style="{ '--card-color': card.color }"
        />
      </g>
    </svg>
  </div>
</template>

<script setup lang="ts">
import { computed, onMounted, onUnmounted, ref } from 'vue'

export type FieldDirection = 'vertical' | 'horizontal' | 'diagonal'

const COLORS = ['#9dcee2', '#4091c9', '#1368aa', '#033270']
const ANGLES: Record<FieldDirection, number> = { vertical: 0, horizontal: 0, diagonal: 45 }
const MAX_CARDS = 3000
const EPS = 0.5

const props = withDefaults(
  defineProps<{
    // 0..1: the share of the cards colored, sweeping from the left
    progress?: number
    direction?: FieldDirection
    // shifts every second row by half a card
    hexagonal?: boolean
    // draws the cards cut by the edges too; otherwise only whole cards are shown
    cropped?: boolean
    // how far behind its column a card may color, as a share of the field width; at 0 the
    // columns still fill one after another, but each in a random order
    scatter?: number
    // a fixed lattice, scaled to fit the field (nothing is ever cropped then)...
    columns?: number
    rows?: number
    // ...or a fixed card size in px, repeated to fill the field. Both are for an upright card:
    // horizontal lays it on its side, diagonal tilts it by 45°
    cardWidth?: number
    cardHeight?: number
    // height / width of an upright card, used with columns and rows
    aspect?: number
    // the space between cards, as a share of the card's short side
    gap?: number
    colors?: string[]
  }>(),
  {
    progress: 0,
    direction: 'vertical',
    hexagonal: false,
    cropped: false,
    scatter: 0.25,
    columns: undefined,
    rows: undefined,
    cardWidth: undefined,
    cardHeight: undefined,
    aspect: 1.4,
    gap: 0.2,
    colors: undefined,
  },
)

interface Spot {
  key: string
  x: number
  y: number
}

interface FieldCard extends Spot {
  threshold: number
  color: string
}

interface Layout {
  angle: number
  cardWidth: number
  cardHeight: number
  stroke: number
  radius: number
  cards: FieldCard[]
}

const field = ref<HTMLElement>()
const width = ref(0)
const height = ref(0)

const layout = computed<Layout | undefined>(() => {
  const W = width.value
  const H = height.value
  if (W <= 0 || H <= 0) return undefined

  const fixedLattice = (props.columns ?? 0) > 0 && (props.rows ?? 0) > 0
  const fixedCard = (props.cardWidth ?? 0) > 0 && (props.cardHeight ?? 0) > 0
  if (!fixedLattice && !fixedCard) return undefined

  const upright = fixedLattice
    ? { w: 1, h: props.aspect }
    : { w: props.cardWidth ?? 0, h: props.cardHeight ?? 0 }
  const horizontal = props.direction === 'horizontal'
  const cw = horizontal ? upright.h : upright.w
  const ch = horizontal ? upright.w : upright.h
  const gap = props.gap * Math.min(cw, ch)
  const px = cw + gap
  const py = ch + gap

  const angle = ANGLES[props.direction]
  const rad = (angle * Math.PI) / 180
  const cos = Math.cos(rad)
  const sin = Math.sin(rad)
  // half the size of a card's bounding box once it is turned
  const ex = (Math.abs(cos) * cw + Math.abs(sin) * ch) / 2
  const ey = (Math.abs(sin) * cw + Math.abs(cos) * ch) / 2

  // the lattice is laid out along the card's own axes, then turned with it
  function place(i: number, j: number, ox: number, oy: number): Spot {
    const lx = i * px + (props.hexagonal && Math.abs(j % 2) === 1 ? px / 2 : 0) + ox
    const ly = j * py + oy
    return { key: `${i}:${j}`, x: lx * cos - ly * sin, y: lx * sin + ly * cos }
  }

  let spots: Spot[]
  let scale = 1

  if (fixedLattice) {
    const columns = Math.floor(props.columns ?? 0)
    const rows = Math.floor(props.rows ?? 0)
    if (columns * rows > MAX_CARDS) return undefined
    spots = []
    for (let j = 0; j < rows; j++) {
      for (let i = 0; i < columns; i++) spots.push(place(i, j, 0, 0))
    }
    const box = boundingBox(spots, ex, ey)
    scale = Math.min(W / (box.maxX - box.minX), H / (box.maxY - box.minY))
    const cx = (box.minX + box.maxX) / 2
    const cy = (box.minY + box.maxY) / 2
    spots = spots.map((s) => ({ key: s.key, x: W / 2 + (s.x - cx) * scale, y: H / 2 + (s.y - cy) * scale }))
  } else {
    // enough of the lattice to cover the field however it is turned
    const reach = Math.hypot(W, H) / 2
    const ni = Math.ceil(reach / px) + 1
    const nj = Math.ceil(reach / py) + 1
    if ((2 * ni + 1) * (2 * nj + 1) > MAX_CARDS) return undefined

    const fits = (s: Spot) =>
      s.x - ex >= -EPS && s.x + ex <= W + EPS && s.y - ey >= -EPS && s.y + ey <= H + EPS
    const shows = (s: Spot) => intersectsField(s, W, H, cw, ch, cos, sin, ex, ey)

    // a card or a gap in the middle: whichever lets more whole cards in
    const anchors = !props.cropped
      ? [[0, 0], [px / 2, 0], [0, py / 2], [px / 2, py / 2]]
      : [[0, 0]]
    spots = []
    for (const [ox, oy] of anchors) {
      const candidate: Spot[] = []
      for (let j = -nj; j <= nj; j++) {
        for (let i = -ni; i <= ni; i++) {
          const s = place(i, j, ox, oy)
          const spot = { key: s.key, x: W / 2 + s.x, y: H / 2 + s.y }
          if (props.cropped ? shows(spot) : fits(spot)) candidate.push(spot)
        }
      }
      if (candidate.length > spots.length) spots = candidate
    }

    // whole cards rarely fill the field exactly: split what's left evenly between the sides
    if (!props.cropped && spots.length > 0) {
      const box = boundingBox(spots, ex, ey)
      const dx = W / 2 - (box.minX + box.maxX) / 2
      const dy = H / 2 - (box.minY + box.maxY) / 2
      spots = spots.map((s) => ({ key: s.key, x: s.x + dx, y: s.y + dy }))
    }
  }

  const cardWidth = cw * scale
  const cardHeight = ch * scale
  const short = Math.min(cardWidth, cardHeight)
  return {
    angle,
    cardWidth,
    cardHeight,
    stroke: Math.min(3, Math.max(1, short * 0.08)),
    radius: short * 0.12,
    cards: colorCards(spots),
  }
})

// The coloring sweeps from left to right, but each card takes its turn a random bit after
// its column's, so neighbouring columns fill together and in no set order. Every card is an
// equal step of the progress. The colors run across the field in bands, by column.
function colorCards(spots: Spot[]): FieldCard[] {
  const column = (s: Spot) => Math.round(s.x * 10) / 10
  const columns = [...new Set(spots.map(column))].sort((a, b) => a - b)
  const rank = new Map(columns.map((x, k) => [x, k]))
  const colors = props.colors?.length ? props.colors : COLORS
  const last = Math.max(1, columns.length - 1)
  const scatter = Math.max(0, props.scatter)

  const turns = spots.map((s) => {
    const k = rank.get(column(s)) ?? 0
    return {
      spot: s,
      color: colors[Math.floor((k * colors.length) / columns.length)],
      turn: k / last + Math.random() * scatter,
      tie: Math.random(),
    }
  })
  turns.sort((a, b) => a.turn - b.turn || a.tie - b.tie)
  return turns.map((t, n) => ({
    ...t.spot,
    color: t.color,
    threshold: (n + 1) / turns.length - 1e-9,
  }))
}

function boundingBox(spots: Spot[], ex: number, ey: number) {
  return {
    minX: Math.min(...spots.map((s) => s.x - ex)),
    maxX: Math.max(...spots.map((s) => s.x + ex)),
    minY: Math.min(...spots.map((s) => s.y - ey)),
    maxY: Math.max(...spots.map((s) => s.y + ey)),
  }
}

// whether any part of a turned card is inside the field (separating axis test)
function intersectsField(
  s: Spot, W: number, H: number, cw: number, ch: number,
  cos: number, sin: number, ex: number, ey: number,
): boolean {
  if (s.x + ex <= 0 || s.x - ex >= W || s.y + ey <= 0 || s.y - ey >= H) return false
  const corners = [[0, 0], [W, 0], [0, H], [W, H]].map(([x, y]) => [x - s.x, y - s.y])
  const alongU = corners.map(([x, y]) => x * cos + y * sin)
  const alongV = corners.map(([x, y]) => -x * sin + y * cos)
  return Math.min(...alongU) < cw / 2 && Math.max(...alongU) > -cw / 2 &&
    Math.min(...alongV) < ch / 2 && Math.max(...alongV) > -ch / 2
}

const resizeObserver = new ResizeObserver(([entry]) => {
  width.value = entry.contentRect.width
  height.value = entry.contentRect.height
})

onMounted(() => {
  if (field.value) resizeObserver.observe(field.value)
})

onUnmounted(() => {
  resizeObserver.disconnect()
})
</script>

<style scoped>
.flashcard-field {
  position: relative;
  width: 100%;
  height: 100%;
  overflow: hidden;
}

.flashcard-field-svg {
  position: absolute;
  inset: 0;
  width: 100%;
  height: 100%;
  overflow: hidden;
}

.flashcard-field-card {
  fill: var(--card-color);
  fill-opacity: 0;
  stroke: var(--card-color);
  transform-box: fill-box;
  transform-origin: center;
  transition: fill-opacity 0.2s ease;
}

.flashcard-field-card--colored {
  fill-opacity: 1;
  animation: flashcard-field-pop 0.3s ease-out;
}

@keyframes flashcard-field-pop {
  40% {
    transform: scale(1.12);
  }
  100% {
    transform: scale(1);
  }
}

@media (prefers-reduced-motion: reduce) {
  .flashcard-field-card {
    transition: none;
  }

  .flashcard-field-card--colored {
    animation: none;
  }
}
</style>
