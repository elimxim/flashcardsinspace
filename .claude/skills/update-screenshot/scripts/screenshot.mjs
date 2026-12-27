// Takes the public screenshot with demo data: node screenshot.mjs <output.png>
import { spawn } from 'node:child_process'
import { existsSync, mkdtempSync, readFileSync, rmSync, writeFileSync } from 'node:fs'
import { tmpdir } from 'node:os'
import { join } from 'node:path'
import { answers, cookies, timezone } from './demo-data.mjs'

const CHROME = '/Applications/Google Chrome.app/Contents/MacOS/Google Chrome'
const SITE = 'http://localhost:5174'
const WIDTH = 1280
const HEIGHT = 740

const STAGES = '.stages-widget'
const STAGES_EXPANDED = '.stages-widget--expanded'
const BOTTOM_PANEL = '.control-outer-space-panel'
const DEV_TOOLS_BUTTON = '#__vue-devtools-container__'

const output = process.argv[2]
if (!output) {
  console.error('Usage: node screenshot.mjs <output.png>')
  process.exit(1)
}
if (!(await fetch(SITE).catch(() => undefined))?.ok) {
  console.error(`The dev server isn't running at ${SITE}. Ask the user to start it.`)
  process.exit(1)
}

const problems = []
const profile = mkdtempSync(join(tmpdir(), 'screenshot-profile-'))
const chrome = spawn(
  CHROME,
  [
    '--headless=new',
    '--remote-debugging-port=0',
    `--user-data-dir=${profile}`,
    '--no-first-run',
    '--hide-scrollbars',
    'about:blank',
  ],
  { stdio: 'ignore' },
)
const closed = new Promise((resolve) => chrome.once('close', resolve))

try {
  await takeScreenshot(await connect())
} finally {
  chrome.kill()
  await closed
  rmSync(profile, { recursive: true, force: true, maxRetries: 5, retryDelay: 200 })
}
console.log(problems.length ? `problems:\n- ${problems.join('\n- ')}` : 'no problems')
process.exit(problems.length ? 1 : 0)

async function takeScreenshot(send) {
  const run = async (expression) => {
    const { result } = await send('Runtime.evaluate', {
      expression,
      awaitPromise: true,
      returnByValue: true,
    })
    return result.value
  }
  const waitFor = async (selector) => {
    const found = await until(() => run(`!!document.querySelector('${selector}')`))
    if (!found) problems.push(`not found: ${selector} (at ${await run('location.pathname')})`)
    return found
  }

  await send('Runtime.enable')
  // Every request made by the code of the page, so none can reach the backend
  await send('Fetch.enable', {
    patterns: ['XHR', 'Fetch'].map((resourceType) => ({ urlPattern: '*', resourceType })),
  })
  await send('Emulation.setTimezoneOverride', { timezoneId: timezone })
  await send('Emulation.setDeviceMetricsOverride', {
    width: WIDTH,
    height: HEIGHT,
    deviceScaleFactor: 2,
    mobile: false,
  })
  for (const [name, value] of Object.entries(cookies)) {
    await send('Network.setCookie', { name, value, url: SITE })
  }

  await send('Page.navigate', { url: `${SITE}/control-panel` })
  if (await waitFor(STAGES)) {
    await run(`document.querySelector('${STAGES}').click()`)
    await waitFor(STAGES_EXPANDED)
  }
  await run('document.fonts.ready.then(() => true)')
  await sleep(2500) // the loader, the widgets and the stages finish their animations

  // It's shown only by the dev server
  await run(`document.querySelector('${DEV_TOOLS_BUTTON}')?.remove()`)

  const bottom = await run(
    `Math.ceil(document.querySelector('${BOTTOM_PANEL}')?.getBoundingClientRect().bottom ?? 0)`,
  )
  if (!bottom) problems.push(`not found: ${BOTTOM_PANEL}`)
  if (bottom > HEIGHT) problems.push(`Outer Space is cut off: set HEIGHT to ${bottom + 10}`)

  const { data } = await send('Page.captureScreenshot', { format: 'png' })
  writeFileSync(output, Buffer.from(data, 'base64'))
  console.log(`${output}: ${WIDTH * 2}x${HEIGHT * 2}`)
}

/** Connects to the tab of the new Chrome and answers its requests with the demo data */
async function connect() {
  const portFile = join(profile, 'DevToolsActivePort')
  if (!(await until(() => existsSync(portFile) && readFileSync(portFile, 'utf8').includes('\n')))) {
    throw new Error("Chrome didn't start")
  }
  const port = readFileSync(portFile, 'utf8').split('\n')[0]
  const tabs = await (await fetch(`http://127.0.0.1:${port}/json`)).json()
  const socket = new WebSocket(tabs.find((tab) => tab.type === 'page').webSocketDebuggerUrl)
  await new Promise((resolve, reject) => {
    socket.onopen = resolve
    socket.onerror = () => reject(new Error("Can't connect to Chrome"))
  })

  let lastId = 0
  const pending = new Map()
  const send = (method, params = {}) =>
    new Promise((resolve, reject) => {
      pending.set(++lastId, { resolve, reject })
      socket.send(JSON.stringify({ id: lastId, method, params }))
    })

  socket.onmessage = ({ data }) => {
    const { id, result, error, method, params } = JSON.parse(data)
    if (id) {
      const { resolve, reject } = pending.get(id)
      pending.delete(id)
      if (error) reject(new Error(error.message))
      else resolve(result)
    } else if (method === 'Fetch.requestPaused') {
      send('Fetch.fulfillRequest', answer(params)).catch((e) => problems.push(e.message))
    } else if (method === 'Runtime.exceptionThrown') {
      const { exception, text } = params.exceptionDetails
      problems.push(`page error: ${exception?.description ?? text}`)
    }
  }
  return send
}

function answer({ requestId, request }) {
  const { pathname } = new URL(request.url)
  const found = answers.find(([method, path]) => method === request.method && path.test(pathname))
  if (!found) {
    problems.push(`no demo answer: ${request.method} ${pathname}`)
    return { requestId, responseCode: 500 }
  }
  const body = found[2]
  if (body === null) return { requestId, responseCode: 204 }
  return {
    requestId,
    responseCode: 200,
    responseHeaders: [{ name: 'content-type', value: 'application/json' }],
    body: Buffer.from(JSON.stringify(body)).toString('base64'),
  }
}

async function until(check, timeout = 15_000) {
  for (const end = Date.now() + timeout; Date.now() < end; await sleep(200)) {
    if (await check()) return true
  }
  return false
}

function sleep(ms) {
  return new Promise((resolve) => setTimeout(resolve, ms))
}
