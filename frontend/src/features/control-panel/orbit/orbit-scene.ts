import { mulberry32 } from '@/shared/random.ts'

/** All colors are hex: #rgb or #rrggbb */
export interface OrbitScenePalette {
  /** The sky's upper half (the navbar's color) and where it meets the planet */
  sky: string
  horizon: string
  /** Fills of the cards in orbit and adrift */
  cards: string[]
  /** Orbits, their names, the cards' outlines and glow */
  line: string
  stars: string
  outerSpace: string
  call: string
  /** The light of whatever is lit: around it, on it, and on its lines and names */
  warm: string
  warmLight: string
  warmPale: string
  planetFace: string
  planetRim: string
  planetShadow: string
  planetShine: string
  planetDust: string
  planetGlow: string
}

export interface OrbitSceneOptions {
  /** Room kept free along the panel's edges, in px */
  margin: number
  /** The planet's radius as a share of the panel's smaller side */
  planetSize: number
  /** How far below the panel its center is, and how much of it the left edge cuts off, in radii */
  planetCenterBelow: number
  planetCutLeft: number
  /** How far its glow reaches at rest and lit, in radii from its center */
  glow: number
  glowLit: number
  /** How much narrower each gap between orbits is than the one below it */
  gapShrink: number
  /** How much wider than high the first and the last orbit are */
  flattening: [number, number]
  /** Size of cards, size of names and opacity on the last orbit, against the first */
  farScale: number
  farLabelScale: number
  farFade: number
  /** How high a lit orbit's light rises, as a share of the gap to the next orbit */
  orbitGlowRise: number
  /** How fast a card goes along the first and the last orbit, in planet radii a second */
  speed: [number, number]
  /** How fast cards tumble, in degrees a second, either way */
  spin: [number, number]
  /** Cards adrift in outer space: all of them in a panel this wide in px, fewer in a narrower one */
  floaters: number
  floatersWidth: number
  /** How far the planet shifts with the pointer at the scene's edge, in px */
  parallax: number
  /** How far the other layers shift, against the planet */
  depth: {
    stars: number
    floaters: number
    outerSpace: number
    farOrbit: number
    nearOrbit: number
    stacy: number
  }
  /** Craters over the whole planet and how wide the biggest are, in radii */
  craters: number
  craterSize: number
  craterSeed: number
  /** How many dark seas of dust across the planet, how much they show, and its grain */
  dustSeas: number
  dustOpacity: number
  grainOpacity: number
  dustSeed: number
}

export const DEFAULT_PALETTE: OrbitScenePalette = {
  sky: '#1a1f2e',
  horizon: '#1b2a42',
  cards: ['#9dcee2', '#4091c9', '#1368aa', '#033270'],
  line: '#9dcee2',
  stars: '#9dcee2',
  outerSpace: '#4091c9',
  call: '#f5f5f5',
  warm: '#ff9f43',
  warmLight: '#ffb870',
  warmPale: '#ffd8b0',
  planetFace: '#64728f',
  planetRim: '#333d57',
  planetShadow: '#0a0e1a',
  planetShine: '#c9d0e0',
  planetDust: '#242938',
  planetGlow: '#6aa8ff',
}

export const DEFAULT_OPTIONS: OrbitSceneOptions = {
  margin: 24,
  planetSize: 0.9,
  planetCenterBelow: 0.7,
  planetCutLeft: 0.8,
  glow: 1.3,
  glowLit: 1.42,
  gapShrink: 0.86,
  flattening: [1.02, 1.42],
  farScale: 0.4,
  farLabelScale: 0.65,
  farFade: 0.8,
  orbitGlowRise: 0.8,
  speed: [0.1, 0.01],
  spin: [6, 30],
  floaters: 16,
  floatersWidth: 900,
  parallax: 100,
  depth: { stars: 0.1, floaters: 0.2, outerSpace: 0.16, farOrbit: 0.3, nearOrbit: 0.7, stacy: 0.8 },
  craters: 900,
  craterSize: 0.09,
  craterSeed: 11,
  dustSeas: 1.4,
  dustOpacity: 0.6,
  grainOpacity: 0.12,
  dustSeed: 7,
}

/** The sun, a little to the left of the eye, and how many angles of it the craters are shaded for */
const SUN = { x: -0.87, y: -0.5 }
export const CRATER_TURNS = 24

/** The sun as a crater turned by each of the crater turns sees it */
export const CRATER_LIGHTS = Array.from({ length: CRATER_TURNS }, (_, i) => {
  const turn = (-i * 2 * Math.PI) / CRATER_TURNS
  return {
    x: Math.cos(turn) * SUN.x - Math.sin(turn) * SUN.y,
    y: Math.sin(turn) * SUN.x + Math.cos(turn) * SUN.y,
  }
})

export interface Point {
  x: number
  y: number
}

interface Ellipse {
  a: number
  b: number
}

export interface Orbit extends Ellipse {
  name: string
  path: string
  /** The distance to the next orbit up */
  gap: number
  /** Its light: the gradient's radius, and where the orbit itself is in it */
  glowRadius: number
  glowStart: number
  labelOffset: number
  labelSize: number
  fade: number
  cardHeight: number
  /** Radians a second */
  speed: number
}

export interface Crater {
  x: number
  y: number
  rx: number
  ry: number
  turn: number
  light: number
}

/**
 * The planet and what is drawn on it, in a box of its own from the panel's top left corner.
 * It doesn't depend on the panel's width while the planet fits in, so a panel growing wider
 * or narrower, e.g. as the sidebar slides, never paints its filters again.
 */
export interface Planet {
  /** Whatever it was built from: the same key builds the same planet */
  key: string
  width: number
  height: number
  cx: number
  cy: number
  R: number
  call: { path: string; offset: number; size: number }
  craters: Crater[]
  dustBox: { x: number; y: number; width: number; height: number }
}

export interface Stacy extends Point {
  width: number
}

export interface Geometry {
  width: number
  height: number
  cx: number
  cy: number
  R: number
  planet: Planet
  orbits: Orbit[]
  outerSpace: { path: string; offset: number; size: number; hit: string }
  floaterHeight: number
  floaters: number
  stacy: Stacy
}

const clamp = (min: number, value: number, max: number) => Math.min(max, Math.max(min, value))

/** Share of the way from the nearest orbit (0) to the furthest one (1) */
export function orbitDepth(k: number, count: number): number {
  return count > 1 ? k / (count - 1) : 0
}

/** The top of an orbit at x, or the panel's bottom where it has come down already */
export function orbitTopAt(cx: number, cy: number, H: number, { a, b }: Ellipse, x: number): number {
  const u = (x - cx) / a
  return Math.abs(u) < 1 ? cy - b * Math.sqrt(1 - u * u) : H
}

/** The rect of a card this high, centred on its origin */
export function cardRect(height: number) {
  const width = height * 0.72
  return { x: -width / 2, y: -height / 2, width, height, rx: height * 0.1 }
}

/** The previous geometry's planet is kept when it would come out the same */
export function buildGeometry(
  W: number,
  H: number,
  stages: string[],
  o: OrbitSceneOptions,
  previous?: Geometry,
): Geometry | undefined {
  if (W <= 0 || H <= 0 || stages.length === 0) return undefined
  const count = stages.length

  const R = o.planetSize * Math.min(W, H)
  const cx = (1 - o.planetCutLeft) * R
  const cy = H + o.planetCenterBelow * R
  const outerSpaceSize = clamp(28, W * 0.055, 60)
  // the name of outer space rises into the dark above: the orbits keep only a strip of it
  const outerSpaceRoom = clamp(28, W * 0.048, 56)

  // the room above the planet holds a gap for each orbit and one for outer space
  const room = cy - R - o.margin - outerSpaceRoom
  const firstGap = (room * (1 - o.gapShrink)) / (1 - Math.pow(o.gapShrink, count + 1))
  const heightOf = (k: number) =>
    R + (firstGap * (1 - Math.pow(o.gapShrink, k + 1))) / (1 - o.gapShrink)
  const ellipse = (k: number): Ellipse => {
    const b = heightOf(k)
    const [first, last] = o.flattening
    return { a: b * (first + ((last - first) * k) / count), b }
  }


  const arc = (e: Ellipse, x: number) => arcOf(cx, cy, e, x)

  const cardHeight = clamp(14, R * 0.04, 30)
  const labelSize = clamp(11, R * 0.02, 14)
  const orbits = stages.map((name, k): Orbit => {
    const e = ellipse(k)
    const depth = orbitDepth(k, count)
    const gap = heightOf(k + 1) - heightOf(k)
    const glowRadius = e.a + (gap * o.orbitGlowRise * e.a) / e.b
    const label = arc(e, o.margin)
    const [firstSpeed, lastSpeed] = o.speed
    return {
      ...e,
      name: name.toUpperCase(),
      path: label.path,
      gap,
      glowRadius,
      glowStart: e.a / glowRadius,
      labelOffset: label.offset,
      labelSize: labelSize * (1 - (1 - o.farLabelScale) * depth),
      fade: 1 - (1 - o.farFade) * depth,
      cardHeight: cardHeight * (1 - (1 - o.farScale) * depth),
      speed: (firstSpeed * Math.pow(lastSpeed / firstSpeed, depth) * R) / e.a,
    }
  })

  // outer space can be pointed at anywhere above the last orbit's band, past the panel's
  // edges by the parallax's reach
  const last = orbits[count - 1]
  const hitB = last.b + last.gap / 2
  const hitA = (last.a * hitB) / last.b
  const P = o.parallax
  const outerSpaceHit =
    `M ${-P} ${-P} L ${W + P} ${-P} L ${W + P} ${cy} L ${cx + hitA} ${cy} ` +
    `A ${hitA} ${hitB} 0 0 0 ${cx - hitA} ${cy} L ${-P} ${cy} Z`

  // the call runs just above the rim, centred over the part of the dome in view
  const domeRight = Math.min(W, cx + Math.sqrt(Math.max(0, R * R - (cy - H) ** 2)))
  const planetKey = `${R} ${H} ${domeRight} ${JSON.stringify(o)}`
  const planet =
    previous?.planet.key === planetKey ? previous.planet : buildPlanet(planetKey, cx, cy, R, H, domeRight, o)

  // Stacy floats right of the planet, where the scene is emptiest: over the first orbit, or
  // above the bottom where that has come down already
  const stacyWidth = clamp(110, Math.min(W, H) * 0.24, 240)
  const stacyX = W * 0.8
  const stacyY = Math.min(
    orbitTopAt(cx, cy, H, orbits[0], stacyX),
    H - o.margin - stacyWidth / 2,
  )

  return {
    width: W,
    height: H,
    cx,
    cy,
    R,
    planet,
    orbits,
    outerSpace: { ...arc(ellipse(count), W / 2), size: outerSpaceSize, hit: outerSpaceHit },
    floaterHeight: cardHeight * o.farScale * 0.85,
    floaters: Math.round(o.floaters * Math.min(1, W / o.floatersWidth)),
    stacy: { x: stacyX, y: stacyY, width: stacyWidth },
  }
}

// the top half of an ellipse, left to right so text on it stands upright, and the length
// along it to the point above x
function arcOf(cx: number, cy: number, e: Ellipse, x: number) {
  const path = `M ${cx - e.a} ${cy} A ${e.a} ${e.b} 0 0 1 ${cx + e.a} ${cy}`
  const mark = Math.acos(clamp(-1, (x - cx) / e.a, 1))
  const steps = 400
  let offset = 0
  let prev = { x: cx - e.a, y: cy }
  for (let i = 1; i <= steps; i++) {
    const t = Math.PI - ((Math.PI - mark) * i) / steps
    const p = { x: cx + e.a * Math.cos(t), y: cy - e.b * Math.sin(t) }
    offset += Math.hypot(p.x - prev.x, p.y - prev.y)
    prev = p
  }
  return { path, offset }
}

function buildPlanet(
  key: string,
  cx: number,
  cy: number,
  R: number,
  H: number,
  domeRight: number,
  o: OrbitSceneOptions,
): Planet {
  const callSize = clamp(11, R * 0.024, 15)
  const callRadius = R + callSize * 0.9
  const dustX = Math.max(cx - R, -o.parallax)
  const dustY = cy - R
  return {
    key,
    width: cx + R * Math.max(o.glow, o.glowLit),
    height: H,
    cx,
    cy,
    R,
    call: { ...arcOf(cx, cy, { a: callRadius, b: callRadius }, domeRight / 2), size: callSize },
    craters: scatterCraters(cx, cy, R, H, o),
    dustBox: {
      x: dustX,
      y: dustY,
      width: cx + R - dustX,
      height: Math.min(cy + R, H + o.parallax) - dustY,
    },
  }
}

/**
 * Craters scattered evenly over the planet, the same way every time, mostly small. Only those
 * facing the eye and above the panel's bottom are kept, each squashed by how far it faces away.
 */
function scatterCraters(cx: number, cy: number, R: number, H: number, o: OrbitSceneOptions) {
  const random = mulberry32(o.craterSeed)
  const pad = o.parallax + o.craterSize * R
  const craters: Crater[] = []
  for (let i = 0; i < o.craters; i++) {
    const ny = random() * 2 - 1
    const around = random() * 2 * Math.PI
    const size = o.craterSize * (0.15 + 0.85 * random() ** 3) * R
    const ring = Math.sqrt(1 - ny * ny)
    const nx = ring * Math.cos(around)
    const nz = ring * Math.sin(around)
    const x = cx + nx * R
    const y = cy - ny * R
    if (nz <= 0.02 || x < -pad || y > H + pad) continue
    const turn = (Math.atan2(-nx, -ny) * 180) / Math.PI
    const normalized = (turn + 360) % 360
    craters.push({
      x,
      y,
      rx: size / 2,
      ry: (Math.max(0.08, nz) * size) / 2,
      turn,
      light: Math.round((normalized / 360) * CRATER_TURNS) % CRATER_TURNS,
    })
  }
  return craters
}
