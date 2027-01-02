const channel = new BroadcastChannel('session')

export function announceLogin(userId: number) {
  channel.postMessage(userId)
}

export function announceLogout() {
  channel.postMessage(null)
}

/** The handler gets the id of the user who logged in, or null after a logout */
export function onSessionChangedInAnotherTab(handler: (userId: number | null) => void) {
  channel.onmessage = (event: MessageEvent<number | null>) => handler(event.data)
}
