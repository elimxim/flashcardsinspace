import { loadBooleanCookie, saveCookie } from '@/shared/cookies.ts'

const COOKIE_CONTROL_PANEL_SIDEBAR_EXPANDED = 'controlPanelSidebarExpanded'

function setControlPanelSidebarExpandedToCookies(value: boolean) {
  saveCookie(COOKIE_CONTROL_PANEL_SIDEBAR_EXPANDED, value.toString(), 30)
}

function loadControlPanelSidebarExpandedFromCookies(): boolean {
  return loadBooleanCookie(COOKIE_CONTROL_PANEL_SIDEBAR_EXPANDED)
}

export { loadControlPanelSidebarExpandedFromCookies, setControlPanelSidebarExpandedToCookies }
