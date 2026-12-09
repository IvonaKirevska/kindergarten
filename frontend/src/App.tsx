import { useCallback, useEffect, useMemo, useRef, useState, type FormEvent, type ReactNode } from 'react'
import {
  api,
  login,
  logout,
  readSession,
  saveSession,
  type Child,
  type DailyNote,
  type Meal,
  type Role,
  type Session,
  type Sleep,
} from './api'

type Page = 'overview' | 'children' | 'care'
type CareTab = 'meals' | 'sleep' | 'notes'
type CareData = { meals: Meal[]; sleep: Sleep[]; notes: DailyNote[] }

const demoAccounts = [
  { role: 'Administrator', email: 'admin@demo.kindergarten.test', initials: 'AD', color: 'lavender' },
  { role: 'Teacher', email: 'anna.teacher@demo.kindergarten.test', initials: 'AP', color: 'peach' },
  { role: 'Teacher', email: 'marko.teacher@demo.kindergarten.test', initials: 'MI', color: 'blue' },
  { role: 'Parent', email: 'mila.parent@demo.kindergarten.test', initials: 'MS', color: 'green' },
  { role: 'Parent', email: 'ivan.parent@demo.kindergarten.test', initials: 'IP', color: 'yellow' },
]

const roleTitles: Record<Role, string> = {
  ADMIN: 'Administrator',
  TEACHER: 'Teacher',
  PARENT: 'Parent',
}

const today = () => new Date().toISOString().slice(0, 10)
const localDateTime = () => {
  const date = new Date()
  date.setMinutes(date.getMinutes() - date.getTimezoneOffset())
  return date.toISOString().slice(0, 16)
}

function Icon({ name, size = 20 }: { name: string; size?: number }) {
  const common = { width: size, height: size, viewBox: '0 0 24 24', fill: 'none', stroke: 'currentColor', strokeWidth: 1.8, strokeLinecap: 'round' as const, strokeLinejoin: 'round' as const, 'aria-hidden': true as const }
  const paths: Record<string, ReactNode> = {
    grid: <><rect x="3" y="3" width="7" height="7" rx="1.5" /><rect x="14" y="3" width="7" height="7" rx="1.5" /><rect x="3" y="14" width="7" height="7" rx="1.5" /><rect x="14" y="14" width="7" height="7" rx="1.5" /></>,
    children: <><circle cx="9" cy="8" r="3" /><path d="M3 20c0-3.1 2.4-5 6-5s6 1.9 6 5" /><path d="M16 5.2a3 3 0 0 1 0 5.6M18 15c1.9.7 3 2.3 3 5" /></>,
    care: <><path d="M12 21s-8-4.4-8-11a4.5 4.5 0 0 1 8-2.8A4.5 4.5 0 0 1 20 10c0 6.6-8 11-8 11Z" /><path d="M12 8v7M8.5 11.5h7" /></>,
    search: <><circle cx="10.8" cy="10.8" r="6.8" /><path d="m16 16 4.5 4.5" /></>,
    bell: <><path d="M18 8a6 6 0 0 0-12 0c0 7-3 7-3 9h18c0-2-3-2-3-9" /><path d="M10 21h4" /></>,
    chevron: <path d="m9 18 6-6-6-6" />,
    arrow: <><path d="M5 12h14" /><path d="m13 6 6 6-6 6" /></>,
    logout: <><path d="M10 17l5-5-5-5M15 12H3" /><path d="M12 3h6a2 2 0 0 1 2 2v14a2 2 0 0 1-2 2h-6" /></>,
    meal: <><path d="M3 11h18M5 11a7 7 0 0 0 14 0M12 4v3M7 5l1.5 2M17 5l-1.5 2" /><path d="M6 20h12" /></>,
    sleep: <><path d="M19.5 15.5A8 8 0 0 1 8.5 4.5 8.5 8.5 0 1 0 19.5 15.5Z" /><path d="m16 5 .5 1.5L18 7l-1.5.5L16 9l-.5-1.5L14 7l1.5-.5L16 5Z" /></>,
    note: <><path d="M14 2H6a2 2 0 0 0-2 2v16a2 2 0 0 0 2 2h12a2 2 0 0 0 2-2V8z" /><path d="M14 2v6h6M8 13h8M8 17h8" /></>,
    plus: <><path d="M12 5v14M5 12h14" /></>,
    close: <><path d="m18 6-12 12M6 6l12 12" /></>,
    clock: <><circle cx="12" cy="12" r="9" /><path d="M12 7v5l3 2" /></>,
    sun: <><circle cx="12" cy="12" r="4" /><path d="M12 2v2m0 16v2M4.93 4.93l1.42 1.42m11.3 11.3 1.42 1.42M2 12h2m16 0h2M4.93 19.07l1.42-1.42m11.3-11.3 1.42-1.42" /></>,
    cloud: <><path d="M20 15.5A4.5 4.5 0 0 0 17 7h-1.3A6 6 0 1 0 5 15.5" /><path d="M8 19h8" /></>,
    heart: <path d="M20.8 8.7c0 5.5-8.8 10.3-8.8 10.3S3.2 14.2 3.2 8.7A4.7 4.7 0 0 1 12 6.1a4.7 4.7 0 0 1 8.8 2.6Z" />,
  }
  return <svg {...common}>{paths[name] ?? paths.grid}</svg>
}

function initials(name: string) {
  return name.split(/\s+/).slice(0, 2).map((part) => part[0]).join('').toUpperCase()
}

function displayDate(date: Date) {
  return date.toLocaleDateString('en', { weekday: 'long', month: 'long', day: 'numeric' })
}

function displayTime(value: string) {
  return new Date(value).toLocaleTimeString([], { hour: 'numeric', minute: '2-digit' })
}

function LoginScreen({ onLogin }: { onLogin: (session: Session) => void }) {
  const [email, setEmail] = useState('')
  const [password, setPassword] = useState('')
  const [showPassword, setShowPassword] = useState(false)
  const [busy, setBusy] = useState(false)
  const [error, setError] = useState('')
  const [demoMode, setDemoMode] = useState(false)

  async function submit(event: FormEvent<HTMLFormElement>) {
    event.preventDefault()
    setBusy(true)
    setError('')
    try {
      const session = await login(email.trim(), password)
      saveSession(session)
      onLogin(session)
    } catch (reason) {
      setError(reason instanceof Error && (reason as Error & { status?: number }).status === 401
        ? 'That email and password don’t match. Please try again.'
        : reason instanceof Error ? reason.message : 'We couldn’t sign you in. Please try again.')
    } finally {
      setBusy(false)
    }
  }

  function chooseDemo(accountEmail: string) {
    setEmail(accountEmail)
    setPassword('KindergartenDemo123!')
    setDemoMode(false)
    setError('')
  }

  return (
    <main className="login-screen">
      <section className="login-story" aria-label="Little Days welcome">
        <div className="story-top"><Brand /></div>
        <div className="story-content">
          <div className="story-kicker"><span className="sun-dot"><Icon name="sun" size={15} /></span> A little more connected</div>
          <h1>Good days<br />start <em>together.</em></h1>
          <p>Every little moment matters. Stay close to your child’s day, wherever you are.</p>
          <div className="story-illustration" aria-hidden="true">
            <div className="illustration-sun" />
            <div className="illustration-cloud cloud-one" />
            <div className="illustration-cloud cloud-two" />
            <div className="illustration-hill hill-back" />
            <div className="illustration-hill hill-front" />
            <div className="illustration-flower flower-one">✿</div>
            <div className="illustration-flower flower-two">✿</div>
            <div className="illustration-flower flower-three">✿</div>
            <div className="illustration-kid kid-one"><span className="kid-head">●</span><span className="kid-body" /></div>
            <div className="illustration-kid kid-two"><span className="kid-head">●</span><span className="kid-body" /></div>
            <div className="illustration-caption"><span className="caption-heart">♥</span> Little moments, made visible</div>
          </div>
        </div>
        <div className="story-footer"><span>Made for little people and their big people.</span><span>© Little Days 2026</span></div>
      </section>

      <section className="login-panel">
        <div className="login-mobile-brand"><Brand /></div>
        <div className="login-form-wrap">
          <div className="login-heading">
            <span className="eyebrow">WELCOME BACK</span>
            <h2>Let’s get you in.</h2>
            <p>Sign in to see the little things that make their day.</p>
          </div>
          <form className="login-form" onSubmit={submit}>
            {error && <div className="error-banner" role="alert">{error}</div>}
            <label htmlFor="email">Email address</label>
            <div className="input-wrap">
              <span className="input-icon"><Icon name="note" size={18} /></span>
              <input id="email" type="email" autoComplete="username" placeholder="you@example.com" value={email} onChange={(event) => setEmail(event.target.value)} required />
            </div>
            <div className="label-row"><label htmlFor="password">Password</label></div>
            <div className="input-wrap">
              <span className="input-icon"><Icon name="heart" size={18} /></span>
              <input id="password" type={showPassword ? 'text' : 'password'} autoComplete="current-password" placeholder="Enter your password" value={password} onChange={(event) => setPassword(event.target.value)} required />
              <button type="button" className="show-password" onClick={() => setShowPassword((value) => !value)}>{showPassword ? 'Hide' : 'Show'}</button>
            </div>
            <button type="submit" className="button button-primary login-submit" disabled={busy}>
              {busy ? <><span className="spinner" /> Signing you in…</> : <>Sign in <Icon name="arrow" size={17} /></>}
            </button>
            <div className="secure-note"><span className="secure-check">✓</span> Your little one’s moments are safe with us.</div>
          </form>

          <div className="demo-access">
            <button className="demo-toggle" type="button" onClick={() => setDemoMode((value) => !value)} aria-expanded={demoMode}>
              <span><span className="demo-sparkle">✳</span> Just exploring? <strong>Try a demo account</strong></span>
              <Icon name={demoMode ? 'close' : 'chevron'} size={18} />
            </button>
            {demoMode && (
              <div className="demo-options">
                <p>All demo accounts use <code>KindergartenDemo123!</code></p>
                {demoAccounts.map((account) => (
                  <button type="button" className="demo-option" key={account.email} onClick={() => chooseDemo(account.email)}>
                    <span className={`avatar avatar-${account.color}`}>{account.initials}</span>
                    <span><strong>{account.role}</strong><small>{account.email}</small></span>
                    <Icon name="arrow" size={16} />
                  </button>
                ))}
              </div>
            )}
          </div>
        </div>
        <div className="login-help">Need a hand? <a href="mailto:hello@littledays.example">We’re right here.</a></div>
      </section>
    </main>
  )
}

function Brand() {
  return <div className="brand-lockup"><span className="brand-mark"><span /><span /><span /></span><span className="brand-name">little<span>days</span><small>kindergarten</small></span></div>
}

function App() {
  const [session, setSession] = useState<Session | null>(() => readSession())
  const [page, setPage] = useState<Page>('overview')
  const [children, setChildren] = useState<Child[]>([])
  const [selectedChildId, setSelectedChildId] = useState('')
  const [search, setSearch] = useState('')
  const [careTab, setCareTab] = useState<CareTab>('meals')
  const [care, setCare] = useState<CareData>({ meals: [], sleep: [], notes: [] })
  const [loadingChildren, setLoadingChildren] = useState(false)
  const [loadingCare, setLoadingCare] = useState(false)
  const [pageError, setPageError] = useState('')
  const [careError, setCareError] = useState('')
  const [toast, setToast] = useState('')
  const careRequest = useRef(0)
  const selectedChild = children.find((child) => child.id === selectedChildId) ?? null
  const isStaff = session?.role === 'ADMIN' || session?.role === 'TEACHER'

  const loadChildren = useCallback(async () => {
    setLoadingChildren(true)
    setPageError('')
    try {
      const data = await api<Child[]>('/children')
      setChildren(data)
      setSelectedChildId((current) => data.some((child) => child.id === current) ? current : data[0]?.id ?? '')
    } catch (error) {
      setPageError(error instanceof Error ? error.message : 'Could not load children.')
    } finally {
      setLoadingChildren(false)
    }
  }, [])

  const loadCare = useCallback(async (childId: string) => {
    const requestId = ++careRequest.current
    setLoadingCare(true)
    setCareError('')
    try {
      const [meals, sleep, notes] = await Promise.all([
        api<Meal[]>(`/children/${childId}/meals`),
        api<Sleep[]>(`/children/${childId}/sleep`),
        api<DailyNote[]>(`/children/${childId}/notes`),
      ])
      if (requestId === careRequest.current) setCare({ meals, sleep, notes })
    } catch (error) {
      if (requestId === careRequest.current) {
        setCareError(error instanceof Error ? error.message : 'Could not load daily care.')
      }
    } finally {
      if (requestId === careRequest.current) setLoadingCare(false)
    }
  }, [])

  useEffect(() => {
    if (session) void loadChildren()
  }, [session, loadChildren])

  useEffect(() => {
    if (session && selectedChildId) void loadCare(selectedChildId)
  }, [session, selectedChildId, loadCare])

  useEffect(() => {
    if (!toast) return
    const timer = window.setTimeout(() => setToast(''), 3500)
    return () => window.clearTimeout(timer)
  }, [toast])

  useEffect(() => {
    const expireSession = () => setSession(null)
    window.addEventListener('session-expired', expireSession)
    return () => window.removeEventListener('session-expired', expireSession)
  }, [])

  const filteredChildren = useMemo(() => {
    const query = search.trim().toLowerCase()
    if (!query) return children
    return children.filter((child) => `${child.firstName} ${child.lastName} ${child.classGroupName ?? ''}`.toLowerCase().includes(query))
  }, [children, search])

  if (!session) return <LoginScreen onLogin={setSession} />

  async function signOut() {
    try {
      await logout()
    } finally {
      setSession(null)
      setChildren([])
      setCare({ meals: [], sleep: [], notes: [] })
    }
  }

  function openCare(child: Child) {
    setSelectedChildId(child.id)
    setCareTab('meals')
    setPage('care')
  }

  async function refreshCare(successMessage: string) {
    if (!selectedChild) return
    await loadCare(selectedChild.id)
    setToast(successMessage)
  }

  return (
    <div className="app-shell">
      <aside className="sidebar">
        <div className="sidebar-brand"><Brand /></div>
        <div className="sidebar-label">YOUR SPACE</div>
        <nav className="side-nav" aria-label="Main navigation">
          <NavButton icon="grid" label="Overview" active={page === 'overview'} onClick={() => setPage('overview')} />
          <NavButton icon="children" label="Children" active={page === 'children'} count={children.length} onClick={() => setPage('children')} />
          <NavButton icon="care" label="Daily care" active={page === 'care'} onClick={() => setPage('care')} />
        </nav>
        <div className="sidebar-lower">
          <div className="sidebar-note">
            <div className="note-sun"><Icon name="sun" size={20} /></div>
            <strong>Little moments matter.</strong>
            <p>See the small things that make a big day.</p>
            <span className="note-doodle">✳</span>
          </div>
          <div className="user-card">
            <span className={`avatar avatar-${session.role === 'PARENT' ? 'peach' : session.role === 'TEACHER' ? 'blue' : 'lavender'}`}>{initials(session.email.split('@')[0].replace(/[._-]/g, ' '))}</span>
            <span className="user-card-copy"><strong>{session.email.split('@')[0].replace(/[._-]/g, ' ')}</strong><small>{roleTitles[session.role]}</small></span>
            <button type="button" className="icon-button signout-button" onClick={() => void signOut()} aria-label="Sign out" title="Sign out"><Icon name="logout" size={18} /></button>
          </div>
        </div>
      </aside>

      <div className="main-column">
        <header className="topbar">
          <div className="mobile-brand"><Brand /></div>
          <div className="topbar-date"><span className="date-icon"><Icon name="sun" size={16} /></span>{displayDate(new Date())}</div>
          <div className="topbar-right">
            <span className="today-pill"><span /> All caught up</span>
            <span className="avatar avatar-lavender top-avatar">{initials(session.email.split('@')[0].replace(/[._-]/g, ' '))}</span>
          </div>
        </header>

        <main className="main-content">
          {pageError && <div className="error-banner page-error" role="alert">{pageError}<button type="button" onClick={() => void loadChildren()}>Try again</button></div>}
          {page === 'overview' && (
            <OverviewPage
              session={session}
              children={children}
              care={care}
              loading={loadingChildren}
              selectedChildId={selectedChildId}
              onOpenCare={openCare}
              onSeeAll={() => setPage('children')}
              pageError={pageError}
            />
          )}
          {page === 'children' && (
            <ChildrenPage
              children={filteredChildren}
              total={children.length}
              search={search}
              setSearch={setSearch}
              loading={loadingChildren}
              selectedChildId={selectedChildId}
              onOpenCare={openCare}
              onRefresh={() => void loadChildren()}
            />
          )}
          {page === 'care' && (
            <CarePage
              children={children}
              selectedChild={selectedChild}
              selectedChildId={selectedChildId}
              setSelectedChildId={setSelectedChildId}
              careTab={careTab}
              setCareTab={setCareTab}
              care={care}
              loading={loadingCare}
              error={careError}
              isStaff={isStaff}
              onRefresh={refreshCare}
            />
          )}
        </main>
        <footer className="app-footer"><span>little days <span className="footer-heart">♥</span> big memories</span><span>Made with care, for your little one.</span></footer>
      </div>

      <nav className="mobile-nav" aria-label="Mobile navigation">
        <NavButton icon="grid" label="Home" active={page === 'overview'} onClick={() => setPage('overview')} />
        <NavButton icon="children" label="Children" active={page === 'children'} onClick={() => setPage('children')} />
        <NavButton icon="care" label="Daily care" active={page === 'care'} onClick={() => setPage('care')} />
        <button type="button" className="mobile-nav-item" onClick={() => void signOut()}><Icon name="logout" size={20} /><span>Sign out</span></button>
      </nav>
      {toast && <div className="toast" role="status"><span>✓</span>{toast}</div>}
    </div>
  )
}

function NavButton({ icon, label, active, count, onClick }: { icon: string; label: string; active: boolean; count?: number; onClick: () => void }) {
  return <button type="button" className={`nav-item ${active ? 'active' : ''}`} onClick={onClick}><Icon name={icon} size={19} /><span>{label}</span>{count !== undefined && <span className="nav-count">{count}</span>}</button>
}

function OverviewPage({ session, children, care, loading, selectedChildId, onOpenCare, onSeeAll, pageError }: {
  session: Session
  children: Child[]
  care: CareData
  loading: boolean
  selectedChildId: string
  onOpenCare: (child: Child) => void
  onSeeAll: () => void
  pageError: string
}) {
  const firstName = session.email.split('@')[0].split(/[._-]/)[0]
  const selectedChild = children.find((child) => child.id === selectedChildId)
  const careMoments = care.meals.length + care.sleep.length + care.notes.length
  const recentChildren = children.slice(0, 4)
  const groups = new Set(children.map((child) => child.classGroupName).filter(Boolean)).size

  return (
    <div className="page-enter">
      <section className="welcome-banner">
        <div className="welcome-copy">
          <span className="eyebrow">YOUR LITTLE CORNER OF THE DAY</span>
          <h1>Good to see you, {firstName} <span className="wave">✦</span></h1>
          <p>Here’s a little look at what’s happening today.</p>
          <button type="button" className="button button-dark" onClick={onSeeAll}>Explore your space <Icon name="arrow" size={16} /></button>
        </div>
        <div className="welcome-art" aria-hidden="true">
          <div className="welcome-sun" /><div className="welcome-arc" />
          <div className="welcome-flower flower-left">✿</div><div className="welcome-flower flower-right">✿</div>
          <div className="welcome-character"><span className="character-face">◡</span><span className="character-bow">✦</span><span className="character-dress" /></div>
          <div className="welcome-star star-a">✳</div><div className="welcome-star star-b">✧</div>
          <div className="welcome-art-label">A lovely day<br />to grow together</div>
        </div>
        <span className="banner-sparkle sparkle-one">✳</span>
        <span className="banner-sparkle sparkle-two">✧</span>
      </section>

      <section className="stats-grid" aria-label="Kindergarten overview">
        <StatCard icon="children" color="lavender" value={loading ? '—' : String(children.length)} label="Little learners" foot="In your care" />
        <StatCard icon="care" color="peach" value={loading ? '—' : String(careMoments)} label="Care moments" foot={selectedChild ? `${selectedChild.firstName}’s records` : 'Little moments, remembered'} />
        <StatCard icon="grid" color="blue" value={loading ? '—' : String(groups)} label="Happy groups" foot="Growing together" />
        <StatCard icon="heart" color="green" value={roleTitles[session.role]} label="Your role" foot="Your view, your little ones" />
      </section>

      <section className="section-block">
        <div className="section-heading">
          <div><span className="eyebrow">YOUR LITTLE PEOPLE</span><h2>Children in your care <span className="heading-flower">✿</span></h2></div>
          <button type="button" className="text-button" onClick={onSeeAll}>See all <Icon name="arrow" size={16} /></button>
        </div>
        {loading && children.length === 0 ? <LoadingCards /> : pageError && children.length === 0 ? <EmptyState title="We couldn’t load your children" text="Please check your connection and try again." /> : children.length === 0 ? <EmptyState title="Your space is ready" text="There aren’t any children linked to this account yet." /> : (
          <div className="child-grid">
            {recentChildren.map((child, index) => <ChildCard key={child.id} child={child} index={index} onClick={() => onOpenCare(child)} />)}
          </div>
        )}
      </section>
      <section className="gentle-reminder"><span className="reminder-icon"><Icon name="heart" size={18} /></span><span><strong>Every day is full of little wins.</strong> You’re doing a wonderful job showing up for them.</span><span className="reminder-stars">✧ &nbsp; ✳</span></section>
    </div>
  )
}

function StatCard({ icon, color, value, label, foot }: { icon: string; color: string; value: string; label: string; foot: string }) {
  return <article className="stat-card"><span className={`stat-icon icon-${color}`}><Icon name={icon} size={19} /></span><span className="stat-value">{value}</span><span className="stat-label">{label}</span><span className="stat-foot">{foot}</span></article>
}

function ChildCard({ child, index, onClick }: { child: Child; index: number; onClick: () => void }) {
  const colors = ['peach', 'blue', 'green', 'lavender', 'yellow']
  const initialsColor = colors[index % colors.length]
  const age = child.birthDate ? Math.max(0, Math.floor((Date.now() - new Date(`${child.birthDate}T00:00:00`).getTime()) / 31_557_600_000)) : null
  return (
    <button type="button" className="child-card" onClick={onClick}>
      <div className={`child-portrait portrait-${initialsColor}`}><span className="portrait-sun">✳</span><span className="portrait-avatar">{initials(`${child.firstName} ${child.lastName}`)}</span><span className="portrait-flower">✿</span></div>
      <div className="child-card-info"><div className="child-name-row"><h3>{child.firstName} {child.lastName}</h3><span className="child-arrow"><Icon name="arrow" size={16} /></span></div>
        <p>{child.classGroupName ?? 'Little learner'}{age !== null ? ` · ${age} ${age === 1 ? 'year' : 'years'} old` : ''}</p>
        <span className="child-card-link">View their day <Icon name="chevron" size={14} /></span>
      </div>
    </button>
  )
}

function ChildrenPage({ children, total, search, setSearch, loading, selectedChildId, onOpenCare, onRefresh }: {
  children: Child[]
  total: number
  search: string
  setSearch: (value: string) => void
  loading: boolean
  selectedChildId: string
  onOpenCare: (child: Child) => void
  onRefresh: () => void
}) {
  return (
    <div className="page-enter">
      <div className="page-title-row">
        <div><span className="eyebrow">A GROWING LITTLE COMMUNITY</span><h1>Your children <span className="heading-flower">✿</span></h1><p className="page-description">All the little people who make every day special.</p></div>
        <button type="button" className="button button-outline" onClick={onRefresh}><Icon name="sun" size={17} /> Refresh</button>
      </div>
      <div className="children-toolbar"><div className="result-count"><strong>{total}</strong> {total === 1 ? 'little learner' : 'little learners'}</div><label className="search-box"><Icon name="search" size={18} /><input type="search" value={search} onChange={(event) => setSearch(event.target.value)} placeholder="Find a child or group…" aria-label="Find a child or group" /></label></div>
      {loading && children.length === 0 ? <LoadingCards /> : children.length === 0 ? <EmptyState title={search ? 'No little ones found' : 'Your space is ready'} text={search ? 'Try another name or group.' : 'There aren’t any children linked to this account yet.'} /> : <div className="child-grid children-full-grid">{children.map((child, index) => <ChildCard key={child.id} child={child} index={index + (selectedChildId ? 1 : 0)} onClick={() => onOpenCare(child)} />)}</div>}
    </div>
  )
}

function CarePage({ children, selectedChild, selectedChildId, setSelectedChildId, careTab, setCareTab, care, loading, error, isStaff, onRefresh }: {
  children: Child[]
  selectedChild: Child | null
  selectedChildId: string
  setSelectedChildId: (id: string) => void
  careTab: CareTab
  setCareTab: (tab: CareTab) => void
  care: CareData
  loading: boolean
  error: string
  isStaff: boolean
  onRefresh: (message: string) => Promise<void>
}) {
  if (children.length === 0) return <div className="page-enter"><div className="page-title-row"><div><span className="eyebrow">THE LITTLE THINGS</span><h1>Daily care <span className="heading-flower">✿</span></h1></div></div><EmptyState title="No children to show yet" text="Once children are linked to your account, their daily moments will show up here." /></div>
  return (
    <div className="page-enter care-page">
      <div className="page-title-row">
        <div><span className="eyebrow">THE LITTLE THINGS</span><h1>Daily care <span className="heading-flower">✿</span></h1><p className="page-description">A gentle little timeline of their day.</p></div>
        <label className="child-select-label"><span>Looking at</span><select value={selectedChildId} onChange={(event) => setSelectedChildId(event.target.value)} aria-label="Select child">{children.map((child) => <option value={child.id} key={child.id}>{child.firstName} {child.lastName}</option>)}</select></label>
      </div>
      {selectedChild && <div className="care-child-banner"><span className="care-child-avatar">{initials(`${selectedChild.firstName} ${selectedChild.lastName}`)}</span><span><strong>{selectedChild.firstName} {selectedChild.lastName}</strong><small>{selectedChild.classGroupName ?? 'Little learner'}{selectedChild.birthDate ? ` · Born ${new Date(`${selectedChild.birthDate}T00:00:00`).toLocaleDateString([], { month: 'long', year: 'numeric' })}` : ''}</small></span><span className="care-date-chip"><Icon name="sun" size={16} /> Today, {new Date().toLocaleDateString([], { month: 'short', day: 'numeric' })}</span></div>}
      <section className="care-workspace">
        <div className="care-tabs" role="tablist" aria-label="Daily care records">
          <CareTabButton tab="meals" active={careTab === 'meals'} icon="meal" label="Meals" count={care.meals.length} onClick={setCareTab} />
          <CareTabButton tab="sleep" active={careTab === 'sleep'} icon="sleep" label="Sleep" count={care.sleep.length} onClick={setCareTab} />
          <CareTabButton tab="notes" active={careTab === 'notes'} icon="note" label="Daily notes" count={care.notes.length} onClick={setCareTab} />
        </div>
        {error && <div className="error-banner care-error" role="alert">{error}</div>}
        <div className="care-content">
          {loading ? <div className="care-loading"><span className="spinner spinner-dark" /> Gathering the little moments…</div> : (
            <>
                  {careTab === 'meals' && <MealsPanel childId={selectedChildId} meals={care.meals} canWrite={isStaff} onRefresh={onRefresh} />}
                  {careTab === 'sleep' && <SleepPanel childId={selectedChildId} sleep={care.sleep} canWrite={isStaff} onRefresh={onRefresh} />}
                  {careTab === 'notes' && <NotesPanel childId={selectedChildId} notes={care.notes} canWrite={isStaff} onRefresh={onRefresh} />}
            </>
          )}
        </div>
      </section>
    </div>
  )
}

function CareTabButton({ tab, active, icon, label, count, onClick }: { tab: CareTab; active: boolean; icon: string; label: string; count: number; onClick: (tab: CareTab) => void }) {
  return <button type="button" role="tab" aria-selected={active} className={`care-tab ${active ? 'active' : ''}`} onClick={() => onClick(tab)}><Icon name={icon} size={18} /><span>{label}</span><span className="tab-count">{count}</span></button>
}

function MealsPanel({ childId, meals, canWrite, onRefresh }: { childId: string; meals: Meal[]; canWrite: boolean; onRefresh: (message: string) => Promise<void> }) {
  const [formOpen, setFormOpen] = useState(false)
  const [busy, setBusy] = useState(false)
  const [error, setError] = useState('')
  async function submit(event: FormEvent<HTMLFormElement>) {
    event.preventDefault()
    const form = new FormData(event.currentTarget)
    setBusy(true)
    setError('')
    try {
      await api(`/children/${childId}/meals`, { method: 'POST', body: JSON.stringify({ eatenAt: new Date(String(form.get('eatenAt'))).toISOString(), mealType: form.get('mealType'), amountEaten: form.get('amountEaten'), note: form.get('note') || null }) })
      setFormOpen(false)
      await onRefresh('Meal added to their day.')
    } catch (reason) {
      setError(reason instanceof Error ? reason.message : 'Could not save this meal.')
    } finally { setBusy(false) }
  }
  return <CareListPanel icon="meal" title="Little bites" subtitle="What they’ve been enjoying today." emptyTitle="No meals logged just yet" emptyText="When a meal is added, you’ll find all the details right here." actionLabel={canWrite ? 'Add a meal' : undefined} onAction={canWrite ? () => setFormOpen((value) => !value) : undefined}>
    {formOpen && <form className="care-form" onSubmit={submit}><div className="form-heading"><strong>Add a little bite</strong><button className="icon-button" type="button" onClick={() => setFormOpen(false)} aria-label="Close form"><Icon name="close" size={18} /></button></div>{error && <div className="error-banner" role="alert">{error}</div>}<div className="form-grid"><label>Meal type<select name="mealType" required><option value="BREAKFAST">Breakfast</option><option value="SNACK">Snack</option><option value="LUNCH">Lunch</option><option value="AFTERNOON_SNACK">Afternoon snack</option></select></label><label>How much did they eat?<select name="amountEaten" required><option value="ALL">All of it</option><option value="MOST">Most</option><option value="SOME">Some</option><option value="NONE">None</option></select></label><label className="form-wide">When?<input name="eatenAt" type="datetime-local" defaultValue={localDateTime()} required /></label><label className="form-wide">A little note (optional)<input name="note" maxLength={2000} placeholder="What did they enjoy?" /></label></div><button className="button button-primary form-submit" type="submit" disabled={busy}>{busy ? 'Saving…' : 'Save meal'}</button></form>}
    {meals.length === 0 && !formOpen ? <EmptyState title="No meals logged just yet" text="When a meal is added, you’ll find all the details right here." /> : <div className="timeline">{meals.map((meal) => <article className="timeline-row" key={meal.id}><span className="timeline-icon meal-timeline"><Icon name="meal" size={17} /></span><span className="timeline-main"><strong>{formatMeal(meal.mealType)}</strong><small>{meal.note || amountLabel(meal.amountEaten)}</small>{meal.note && <small className="subtle-text">{amountLabel(meal.amountEaten)}</small>}</span><span className="timeline-time">{displayTime(meal.eatenAt)}</span></article>)}</div>}
  </CareListPanel>
}

function SleepPanel({ childId, sleep, canWrite, onRefresh }: { childId: string; sleep: Sleep[]; canWrite: boolean; onRefresh: (message: string) => Promise<void> }) {
  const [formOpen, setFormOpen] = useState(false)
  const [busy, setBusy] = useState(false)
  const [error, setError] = useState('')
  const activeSleep = sleep.find((entry) => !entry.endTime)

  async function start(event: FormEvent<HTMLFormElement>) {
    event.preventDefault()
    const form = new FormData(event.currentTarget)
    setBusy(true)
    setError('')
    try {
      await api(`/children/${childId}/sleep`, { method: 'POST', body: JSON.stringify({ startTime: new Date(String(form.get('startTime'))).toISOString(), note: form.get('note') || null }) })
      setFormOpen(false)
      await onRefresh('Nap time has started.')
    } catch (reason) {
      setError(reason instanceof Error ? reason.message : 'Could not start this sleep entry.')
    } finally { setBusy(false) }
  }

  async function end(entry: Sleep) {
    setBusy(true)
    setError('')
    try {
      await api(`/children/${childId}/sleep/${entry.id}/end`, { method: 'POST', body: JSON.stringify({ endTime: new Date().toISOString() }) })
      await onRefresh('Sleep time has been recorded.')
    } catch (reason) {
      setError(reason instanceof Error ? reason.message : 'Could not end this sleep entry.')
    } finally { setBusy(false) }
  }

  return <CareListPanel icon="sleep" title="Rest & recharge" subtitle="Little pauses for growing minds." emptyTitle="No sleep logged yet" emptyText="Naps and quiet moments will appear here." actionLabel={canWrite && !activeSleep ? 'Start a nap' : undefined} onAction={canWrite && !activeSleep ? () => setFormOpen((value) => !value) : undefined}>
    {error && <div className="error-banner" role="alert">{error}</div>}
    {activeSleep && <div className="sleep-active-banner"><span className="sleep-moon"><Icon name="sleep" size={19} /></span><span><strong>Sweet dreams in progress</strong><small>Started at {displayTime(activeSleep.startTime)}</small></span>{canWrite && <button className="button button-outline button-small" disabled={busy} onClick={() => void end(activeSleep)}>Wake up</button>}</div>}
    {formOpen && <form className="care-form" onSubmit={start}><div className="form-heading"><strong>Start a little rest</strong><button className="icon-button" type="button" onClick={() => setFormOpen(false)} aria-label="Close form"><Icon name="close" size={18} /></button></div>{error && <div className="error-banner" role="alert">{error}</div>}<div className="form-grid"><label className="form-wide">Nap started at<input name="startTime" type="datetime-local" defaultValue={localDateTime()} required /></label><label className="form-wide">A little note (optional)<input name="note" maxLength={2000} placeholder="Anything to remember?" /></label></div><button className="button button-primary form-submit" type="submit" disabled={busy}>{busy ? 'Saving…' : 'Start nap'}</button></form>}
    {sleep.length === 0 && !formOpen ? <EmptyState title="No sleep logged yet" text="Naps and quiet moments will appear here." /> : <div className="timeline">{sleep.filter((entry) => entry.id !== activeSleep?.id).map((entry) => <article className="timeline-row" key={entry.id}><span className="timeline-icon sleep-timeline"><Icon name="sleep" size={17} /></span><span className="timeline-main"><strong>{entry.endTime ? `${displayTime(entry.startTime)} – ${displayTime(entry.endTime)}` : 'Resting now'}</strong><small>{entry.note || (entry.endTime ? 'A lovely little rest.' : 'Nap in progress')}</small></span>{entry.endTime && <span className="timeline-time">{duration(entry.startTime, entry.endTime)}</span>}</article>)}</div>}
  </CareListPanel>
}

function NotesPanel({ childId, notes, canWrite, onRefresh }: { childId: string; notes: DailyNote[]; canWrite: boolean; onRefresh: (message: string) => Promise<void> }) {
  const [formOpen, setFormOpen] = useState(false)
  const [busy, setBusy] = useState(false)
  const [error, setError] = useState('')
  async function submit(event: FormEvent<HTMLFormElement>) {
    event.preventDefault()
    const form = new FormData(event.currentTarget)
    setBusy(true)
    setError('')
    try {
      await api(`/children/${childId}/notes`, { method: 'POST', body: JSON.stringify({ noteDate: form.get('noteDate'), mood: form.get('mood') || null, text: form.get('text') || null }) })
      setFormOpen(false)
      await onRefresh('A little daily note has been added.')
    } catch (reason) {
      setError(reason instanceof Error ? reason.message : 'Could not save this note.')
    } finally { setBusy(false) }
  }
  return <CareListPanel icon="note" title="Little daily notes" subtitle="The moments worth remembering." emptyTitle="A fresh page, just for today" emptyText="Daily notes will appear here as the day unfolds." actionLabel={canWrite ? 'Add a note' : undefined} onAction={canWrite ? () => setFormOpen((value) => !value) : undefined}>
    {formOpen && <form className="care-form" onSubmit={submit}><div className="form-heading"><strong>Write a little note</strong><button className="icon-button" type="button" onClick={() => setFormOpen(false)} aria-label="Close form"><Icon name="close" size={18} /></button></div>{error && <div className="error-banner" role="alert">{error}</div>}<div className="form-grid"><label>Date<input name="noteDate" type="date" defaultValue={today()} required /></label><label>Today's mood<select name="mood"><option value="">Choose a mood…</option><option value="HAPPY">Happy</option><option value="CALM">Calm</option><option value="TIRED">Tired</option><option value="SAD">Sad</option><option value="UPSET">Upset</option></select></label><label className="form-wide">What made today special?<textarea name="text" maxLength={5000} rows={3} placeholder="Share a small moment from their day…" /></label></div><button className="button button-primary form-submit" type="submit" disabled={busy}>{busy ? 'Saving…' : 'Save note'}</button></form>}
    {notes.length === 0 && !formOpen ? <EmptyState title="A fresh page, just for today" text="Daily notes will appear here as the day unfolds." /> : <div className="notes-list">{notes.map((note) => <article className="note-card" key={note.id}><div className="note-card-date"><span>{new Date(`${note.noteDate}T00:00:00`).toLocaleDateString([], { weekday: 'short' })}</span><strong>{new Date(`${note.noteDate}T00:00:00`).getDate()}</strong></div><div className="note-card-copy"><div className="note-mood">{note.mood && <span className={`mood-dot mood-${note.mood.toLowerCase()}`} />}{note.mood ? moodLabel(note.mood) : 'A little moment'}</div><p>{note.text || 'A little note to remember today.'}</p></div><span className="note-heart">♡</span></article>)}</div>}
  </CareListPanel>
}

function CareListPanel({ icon, title, subtitle, actionLabel, onAction, children }: { icon: string; title: string; subtitle: string; emptyTitle: string; emptyText: string; actionLabel?: string; onAction?: () => void; children: ReactNode }) {
  return <section className="care-list-panel"><div className="care-panel-heading"><span className="care-panel-icon"><Icon name={icon} size={21} /></span><div><h2>{title}</h2><p>{subtitle}</p></div>{actionLabel && onAction && <button type="button" className="button button-primary add-button" onClick={onAction}><Icon name="plus" size={17} /><span>{actionLabel}</span></button>}</div>{children}</section>
}

function EmptyState({ title, text }: { title: string; text: string }) {
  return <div className="empty-state"><span className="empty-sun">✿</span><strong>{title}</strong><p>{text}</p></div>
}

function LoadingCards() {
  return <div className="child-grid">{[1, 2, 3].map((item) => <div className="skeleton-card" key={item}><span className="skeleton-picture" /><span className="skeleton-line" /><span className="skeleton-line short" /></div>)}</div>
}

function formatMeal(value: string) {
  return ({ BREAKFAST: 'Breakfast', SNACK: 'Snack', LUNCH: 'Lunch', AFTERNOON_SNACK: 'Afternoon snack' })[value] ?? value
}

function amountLabel(value: string) {
  return ({ ALL: 'Ate it all', MOST: 'Ate most of it', SOME: 'Ate a little', NONE: 'Didn’t eat' })[value] ?? value
}

function moodLabel(value: string) {
  return ({ HAPPY: 'Happy', CALM: 'Calm', TIRED: 'A little tired', SAD: 'Sad', UPSET: 'Upset' })[value] ?? value
}

function duration(start: string, end: string) {
  const minutes = Math.max(0, Math.round((new Date(end).getTime() - new Date(start).getTime()) / 60_000))
  const hours = Math.floor(minutes / 60)
  const remainder = minutes % 60
  return hours ? `${hours}h ${remainder}m` : `${remainder} min`
}

export default App
