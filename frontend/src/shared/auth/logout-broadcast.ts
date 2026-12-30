const channel = new BroadcastChannel('logout')

export function announceLogout() {
  channel.postMessage(null)
}

export function onLogoutInAnotherTab(handler: () => void) {
  channel.onmessage = handler
}
