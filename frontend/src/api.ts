export type TokenPair = {
  accessToken: string
  refreshToken: string
  expiresIn: number
}

export type Role = 'ADMIN' | 'TEACHER' | 'PARENT'

export type Session = TokenPair & {
  email: string
  role: Role
}

export type Child = {
  id: string
  firstName: string
  lastName: string
  birthDate: string | null
  photoConsent: boolean
  classGroupId: string | null
  classGroupName: string | null
  leftAt: string | null
}

export type Meal = {
  id: string
  eatenAt: string
  mealType: string
  amountEaten: string
  note: string | null
}

export type Sleep = {
  id: string
  startTime: string
  endTime: string | null
  note: string | null
}

export type DailyNote = {
  id: string
  noteDate: string
  mood: string | null
  text: string | null
}

type ApiError = Error & { status?: number }

const SESSION_KEY = 'little-days-session'
const API_BASE = '/api'

let refreshInFlight: Promise<TokenPair | null> | null = null

export function readSession(): Session | null {
  const serialized = sessionStorage.getItem(SESSION_KEY)
  if (!serialized) return null

  try {
    const session = JSON.parse(serialized) as Session
    if (!session.accessToken || !session.refreshToken || !session.email || !session.role) {
      sessionStorage.removeItem(SESSION_KEY)
      return null
    }
    return session
  } catch {
    sessionStorage.removeItem(SESSION_KEY)
    return null
  }
}

export function saveSession(session: Session | null) {
  if (session) sessionStorage.setItem(SESSION_KEY, JSON.stringify(session))
  else sessionStorage.removeItem(SESSION_KEY)
}

function decodeRole(token: string): Role {
  try {
    const payload = token.split('.')[1]
    const decoded = JSON.parse(atob(payload.replace(/-/g, '+').replace(/_/g, '/'))) as { role?: string }
    if (decoded.role === 'ADMIN' || decoded.role === 'TEACHER' || decoded.role === 'PARENT') {
      return decoded.role
    }
  } catch {
    // The backend verifies the token; role decoding is only for role-aware display.
  }
  throw new Error('The server returned an invalid sign-in token. Please sign in again.')
}

async function parseResponse<T>(response: Response): Promise<T> {
  if (response.status === 204) return undefined as T
  const text = await response.text()
  let data: unknown
  try {
    data = text ? JSON.parse(text) : undefined
  } catch {
    data = text
  }

  if (!response.ok) {
    const message =
      typeof data === 'object' && data !== null && 'detail' in data
        ? String(data.detail)
        : typeof data === 'object' && data !== null && 'message' in data
          ? String(data.message)
          : typeof data === 'string' && data
            ? data
            : `Something went wrong (${response.status}). Please try again.`
    const error = new Error(message) as ApiError
    error.status = response.status
    throw error
  }
  return data as T
}

export async function login(email: string, password: string): Promise<Session> {
  const response = await fetch(`${API_BASE}/auth/login`, {
    method: 'POST',
    headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify({ email, password }),
  })
  const tokens = await parseResponse<TokenPair>(response)
  return { ...tokens, email, role: decodeRole(tokens.accessToken) }
}

async function refreshSession(): Promise<TokenPair | null> {
  if (refreshInFlight) return refreshInFlight
  refreshInFlight = (async () => {
    const current = readSession()
    if (!current?.refreshToken) return null
    try {
      const response = await fetch(`${API_BASE}/auth/refresh`, {
        method: 'POST',
        headers: { 'Content-Type': 'application/json' },
        body: JSON.stringify({ refreshToken: current.refreshToken }),
      })
      if (!response.ok) {
        saveSession(null)
        window.dispatchEvent(new Event('session-expired'))
        return null
      }
      const tokens = (await response.json()) as TokenPair
      saveSession({ ...current, ...tokens })
      return tokens
    } catch {
      saveSession(null)
      window.dispatchEvent(new Event('session-expired'))
      return null
    } finally {
      refreshInFlight = null
    }
  })()
  return refreshInFlight
}

export async function api<T>(path: string, options: RequestInit = {}): Promise<T> {
  const current = readSession()
  if (!current) throw new Error('Your session has ended. Please sign in again.')

  const makeRequest = (accessToken: string) => {
    const headers = new Headers(options.headers)
    headers.set('Authorization', `Bearer ${accessToken}`)
    if (options.body && !headers.has('Content-Type')) {
      headers.set('Content-Type', 'application/json')
    }
    return fetch(`${API_BASE}${path}`, { ...options, headers })
  }

  let response = await makeRequest(current.accessToken)
  if (response.status === 401) {
    const tokens = await refreshSession()
    if (!tokens) throw new Error('Your session expired. Please sign in again.')
    response = await makeRequest(tokens.accessToken)
  }
  return parseResponse<T>(response)
}

export async function logout() {
  const current = readSession()
  if (current?.refreshToken) {
    try {
      await fetch(`${API_BASE}/auth/logout`, {
        method: 'POST',
        headers: { 'Content-Type': 'application/json' },
        body: JSON.stringify({ refreshToken: current.refreshToken }),
      })
    } finally {
      saveSession(null)
    }
  } else {
    saveSession(null)
  }
}
