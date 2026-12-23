import React, { useEffect, useMemo, useRef, useState } from 'react'
import { createRoot } from 'react-dom/client'
import {
  Activity, ArrowRight, ArrowUpRight, CalendarDays, Check,
  ChevronDown, ChevronLeft, ChevronRight, CircleHelp, ClipboardList, Clock3, Dumbbell,
  LayoutGrid, LogIn, LogOut, Moon, Plus, RefreshCw, Sun, TrendingUp, Users, Utensils, X, Zap
} from 'lucide-react'
import {
  attachmentUrl, demoProfile, initialDemo, loadWorkspace, localDate, saveFeedback, saveRecord,
  shifted, supabase, unwrap
} from './data'
import './styles.css'

const icons = { Overview: LayoutGrid, Training: Dumbbell, 'Daily Logs': ClipboardList, Progress: TrendingUp, Roster: Users, Reviews: ClipboardList, Sessions: CalendarDays }
const nav = { client: ['Overview', 'Training', 'Daily Logs', 'Progress'], coach: ['Overview', 'Roster', 'Reviews', 'Sessions'], admin: ['Overview', 'Roster', 'Training', 'Sessions'] }
const demoKey = 'fitx-web-demo-v1'
const human = (date, options = { month: 'short', day: 'numeric' }) =>
  new Date(date.length === 10 ? date + 'T12:00:00' : date).toLocaleDateString(undefined, options)
const code = (workspace, id) => workspace.clients.find(item => item.id === id)?.client_code ?? 'Client'
const newId = () => globalThis.crypto.randomUUID()
const num = value => Number(value || 0)

function App() {
  const [demo, setDemo] = useState(() => {
    try { return JSON.parse(localStorage.getItem(demoKey)) ?? initialDemo() } catch { return initialDemo() }
  })
  const [demoRole, setDemoRole] = useState('client')
  const [mode, setMode] = useState('demo')
  const [cloud, setCloud] = useState(null)
  const [route, setRoute] = useState('Overview')
  const [theme, setTheme] = useState(() => localStorage.getItem('fitx-theme') || 'dark')
  const [modal, setModal] = useState(null)
  const [notice, setNotice] = useState('')
  const [refreshing, setRefreshing] = useState(false)
  const [profileMenu, setProfileMenu] = useState(false)
  const [preview, setPreview] = useState(null)

  useEffect(() => { document.documentElement.dataset.theme = theme; localStorage.setItem('fitx-theme', theme) }, [theme])
  useEffect(() => { localStorage.setItem(demoKey, JSON.stringify(demo)) }, [demo])
  useEffect(() => {
    if (!supabase) return
    let ignore = false
    supabase.auth.getSession().then(async ({ data }) => {
      if (!data.session || ignore) return
      try {
        const workspace = await loadWorkspace(data.session.user)
        if (!ignore) { setCloud(workspace); setMode('cloud') }
      } catch (error) { if (!ignore) setNotice(error.message) }
    })
    const { data } = supabase.auth.onAuthStateChange((event) => {
      if (event === 'SIGNED_OUT') { setCloud(null); setMode('demo'); setRoute('Overview') }
    })
    return () => { ignore = true; data.subscription.unsubscribe() }
  }, [])
  useEffect(() => {
    if (!notice) return
    const timeout = setTimeout(() => setNotice(''), 7000)
    return () => clearTimeout(timeout)
  }, [notice])

  const workspace = mode === 'cloud' && cloud ? cloud : { ...demo, role: demoRole, profile: demoProfile(demoRole) }
  const { role, profile } = workspace
  const current = nav[role].includes(route) ? route : 'Overview'
  const navigate = page => { setRoute(page); setProfileMenu(false); window.scrollTo({ top: 0 }) }
  const notify = message => setNotice(message)
  async function refresh() {
    if (mode !== 'cloud') { notify('Demo data is up to date.'); return }
    setRefreshing(true)
    try { setCloud(await loadWorkspace(unwrap(await supabase.auth.getUser()).user)) }
    catch (error) { notify(error.message) }
    finally { setRefreshing(false) }
  }

  async function signIn(values) {
    if (!supabase) throw new Error('Configure a Supabase project to use cloud sign-in.')
    const { user } = unwrap(await supabase.auth.signInWithPassword(values))
    try { setCloud(await loadWorkspace(user)) } catch (error) {
      await supabase.auth.signOut({ scope: 'local' })
      throw error
    }
    setMode('cloud'); navigate('Overview'); setModal(null)
  }

  async function signOut() {
    if (supabase) await supabase.auth.signOut({ scope: 'local' })
    setCloud(null); setMode('demo'); setDemoRole('client'); navigate('Overview')
  }

  async function create(table, values, file) {
    const row = { id: newId(), ...values }
    if (mode === 'cloud') await saveRecord(table, row, file)
    else {
      const demoRow = table === 'clients' ? { ...row, client_code: 'FX-CL-DEMO-' + String(demo.clients.length + 1) } : row
      setDemo(previous => ({ ...previous, [table]: [demoRow, ...previous[table]] }))
    }
    setModal(null); notify('Saved successfully.')
    if (mode === 'cloud') await refresh()
  }

  async function feedback(table, id, value) {
    if (mode === 'cloud') await saveFeedback(table, id, value)
    const update = previous => ({ ...previous, [table]: previous[table].map(row => row.id === id ? { ...row, coach_feedback: value } : row) })
    mode === 'cloud' ? setCloud(update) : setDemo(update)
    notify('Feedback saved.')
  }

  async function openAttachment(table, path) {
    try {
      const link = await attachmentUrl(table, path)
      setPreview({ link, video: /\.(mp4|webm|mov|3gp|mpeg|m4v|mkv)$/i.test(path) })
    } catch (error) { notify(error.message) }
  }

  const clientLogs = role === 'client' ? workspace.daily_gym_uploads.filter(r => r.client_id === profile.id) : workspace.daily_gym_uploads
  const clientMeals = role === 'client' ? workspace.daily_food_uploads.filter(r => r.client_id === profile.id) : workspace.daily_food_uploads
  const activePlan = workspace.training_plans.find(plan => role !== 'client' || plan.client_id === profile.id)
  const assignedCoach = role === 'client' ? workspace.coaches.find(coach => coach.id === profile.coach_id) : null
  const plannedSessions = workspace.one_on_one_sessions.filter(session => role !== 'client' || session.client_id === profile.id)
  const sidebarButtons = nav[role].map(name => {
    const Icon = icons[name]
    return <button key={name} className={'nav-item ' + (current === name ? 'active' : '')} aria-current={current === name ? 'page' : undefined} onClick={() => navigate(name)}><Icon size={19} /><span>{name}</span></button>
  })
  const initials = profile.full_name.split(' ').slice(0, 2).map(n => n[0]).join('')

  return <div className="shell">
    <aside className="sidebar">
      <button className="brand" onClick={() => navigate('Overview')}><span className="brand-icon"><Zap size={22} fill="currentColor" /></span>FIT<span>X</span></button>
      <div className="nav-label">WORKSPACE</div>
      <nav aria-label="Workspace">{sidebarButtons}</nav>
      <div className="sidebar-bottom">
        <button className="nav-item" onClick={() => setModal('help')}><CircleHelp size={19} /> Help &amp; access</button>
        <div className="sidebar-profile"><span className="avatar">{initials}</span><div><strong>{profile.full_name}</strong><small>{role === 'client' ? 'Athlete' : role === 'coach' ? 'Coach' : 'Admin'}</small></div></div>
      </div>
    </aside>
    <div className="work-area">
      <header className="topbar">
        <div className="desktop-breadcrumb">Workspace <ChevronRight size={15} /> <strong>{current}</strong></div>
        <button className="brand mobile-brand" onClick={() => navigate('Overview')}><span className="brand-icon"><Zap size={19} fill="currentColor" /></span>FIT<span>X</span></button>
        <div className="header-actions">
          {mode === 'demo' ? <button className="button quiet sign-in" onClick={() => setModal('signin')}><LogIn size={16} /> Sign in</button>
            : <button className="icon-button" aria-label="Refresh workspace" onClick={refresh} disabled={refreshing}><RefreshCw size={18} className={refreshing ? 'spinning' : ''} /></button>}
          <button className="icon-button" aria-label="Toggle color theme" onClick={() => setTheme(t => t === 'dark' ? 'light' : 'dark')}>{theme === 'dark' ? <Sun size={18} /> : <Moon size={18} />}</button>
          <div className="profile-control">
            <button className="profile-button" aria-label="Account menu" aria-expanded={profileMenu} onClick={() => setProfileMenu(v => !v)}><span className="avatar">{initials}</span><ChevronDown size={14} /></button>
            {profileMenu && <div className="profile-menu">
              <strong>{profile.full_name}</strong>
              {mode === 'demo' ? <><small>Switch demo role</small>{['client','coach','admin'].map(value => <button key={value} onClick={() => { setDemoRole(value); navigate('Overview') }}>{value[0].toUpperCase() + value.slice(1)} {role === value && <Check size={14} />}</button>)}</>
              : <button onClick={signOut}><LogOut size={15} /> Sign out</button>}
            </div>}
          </div>
        </div>
      </header>
      <main className="content" id="main">
      {role === 'client' && current === 'Overview' && <ClientOverview workspace={workspace} logs={clientLogs} meals={clientMeals} plan={activePlan} setModal={setModal} navigate={navigate} demo={mode === 'demo'} />}
      {role !== 'client' && current === 'Overview' && <TeamOverview workspace={workspace} navigate={navigate} demo={mode === 'demo'} />}
      {current === 'Progress' && <><PageTitle title="Your progress" description="Every day you show up counts." /><Consistency logs={clientLogs} /></>}
      {current === 'Training' && <><PageTitle title="Training plans" description={role === 'client' ? [profile.client_code, assignedCoach && 'Coach ' + assignedCoach.full_name].filter(Boolean).join(' · ') : 'Your assigned training and coaching sessions.'} />
        <div className="content-grid">
          {workspace.training_plans.filter(plan => role !== 'client' || plan.client_id === profile.id).map(plan => <PlanCard key={plan.id} plan={plan} onAction={role === 'client' ? () => setModal('gym') : undefined} />)}
          {!activePlan && <Empty text="No active training plans yet." />}
        </div>
        {role === 'client' && <Sessions sessions={plannedSessions} workspace={workspace} />}
      </>}
      {current === 'Daily Logs' && <><PageTitle title="Daily logs" description="Track your sessions, meals and coach feedback." action={<button className="button primary" onClick={() => setModal('gym')}><Plus size={17} /> Log workout</button>} />
        <Logs logs={clientLogs} meals={clientMeals} workspace={workspace} onAttachment={openAttachment} setModal={setModal} />
      </>}
      {current === 'Roster' && <Roster workspace={workspace} setModal={setModal} />}
      {current === 'Reviews' && <><PageTitle title="Client logs" description="Review workout and nutrition logs from your assigned clients." /><Logs logs={clientLogs} meals={clientMeals} workspace={workspace} onAttachment={openAttachment} onFeedback={feedback} /></>}
      {current === 'Sessions' && <><PageTitle title="Coaching sessions" description="Scheduled one-on-one check-ins." /><Sessions sessions={plannedSessions} workspace={workspace} /></>}
      </main>
      <nav className="mobile-nav" aria-label="Mobile workspace">{sidebarButtons}</nav>
    </div>
    {notice && <div className="toast" role="status">{notice}<button className="icon-button" aria-label="Dismiss message" onClick={() => setNotice('')}><X size={16} /></button></div>}
    {modal && <Dialog modal={modal} workspace={workspace} cloud={mode === 'cloud'} close={() => setModal(null)} signIn={signIn} create={create} />}
    {preview && <Modal title="Log attachment" close={() => setPreview(null)}>
      {preview.video ? <video className="media-preview" src={preview.link} controls playsInline /> : <img className="media-preview" src={preview.link} alt="Attachment from the log" />}
      <a className="button quiet" href={preview.link} target="_blank" rel="noreferrer">Open file <ArrowUpRight size={16} /></a>
    </Modal>}
  </div>
}

function PageTitle({ title, description, action }) {
  return <section className="page-title"><div><h1>{title}</h1>{description && <p>{description}</p>}</div>{action}</section>
}
function Empty({ text }) { return <div className="empty">{text}</div> }
function Stat({ icon: Icon, value, label, accent }) {
  return <div className="stat-card"><span className={'stat-icon ' + accent}><Icon size={18} /></span><span><strong>{value}</strong><small>{label}</small></span></div>
}
function dateCounts(logs) {
  const counts = new Map()
  logs.forEach(log => counts.set(log.session_date, (counts.get(log.session_date) || 0) + 1))
  return counts
}
function WeeklyProgress({ logs }) {
  const today = new Date()
  const start = shifted(today, -(today.getDay() + 6) % 7)
  const counts = dateCounts(logs)
  const days = Array.from({ length: 7 }, (_, index) => shifted(start, index))
  const [selected, setSelected] = useState(localDate(today))
  return <section className="panel weekly">
    <header className="section-header"><div><h2>Weekly progress</h2><p>{human(localDate(start))} – {human(localDate(days[6]))}</p></div><span className="week-count">{days.filter(day => counts.has(localDate(day))).length} / 7 days</span></header>
    <div className="week-days">{days.map(day => {
      const date = localDate(day)
      return <button key={date} className={'week-day ' + (selected === date ? 'selected ' : '') + (counts.get(date) ? 'complete' : '')} onClick={() => setSelected(date)} aria-label={date + (counts.get(date) ? ' workout logged' : ' no workout')} aria-pressed={selected === date}>
        <small>{day.toLocaleDateString(undefined, { weekday: 'short' })}</small><span className="week-dot">{counts.get(date) ? <Check size={15} strokeWidth={3} /> : <span />}</span><span className="week-date">{day.getDate()}</span>
      </button>
    })}</div>
    <p className="weekly-detail"><Activity size={15} /> {human(selected)} · {counts.get(selected) ? counts.get(selected) + ' workout(s) logged' : 'No workout logged'}</p>
  </section>
}

function ClientOverview({ workspace, logs, meals, plan, setModal, navigate, demo }) {
  const today = localDate()
  const start = localDate(shifted(new Date(), -(new Date().getDay() + 6) % 7))
  const thisWeek = logs.filter(log => log.session_date >= start && log.session_date <= today)
  const minutes = thisWeek.reduce((sum, row) => sum + row.duration_minutes, 0)
  const todayMeals = meals.filter(meal => meal.log_date === today)
  const protein = todayMeals.reduce((sum, meal) => sum + meal.protein_g, 0)
  return <>
    <PageTitle title={'Hey, ' + workspace.profile.full_name.split(' ')[0] + '.'} description="Here’s where your training stands today."
      action={<span className="today"><CalendarDays size={16} /> {human(today, { weekday: 'long', month: 'short', day: 'numeric' })}</span>} />
    {demo && <div className="mode-label"><span /> Demo workspace</div>}
    <div className="upper-grid">
      <PlanCard plan={plan} onAction={() => setModal('gym')} featured />
      <WeeklyProgress logs={logs} />
    </div>
    <div className="stats-grid">
      <Stat icon={Dumbbell} value={thisWeek.length} label="Workouts this week" accent="orange" />
      <Stat icon={Clock3} value={minutes + ' min'} label="Training this week" accent="violet" />
      <Stat icon={Utensils} value={protein + ' g'} label="Protein today" accent="teal" />
    </div>
    <section className="panel recent">
      <header className="section-header"><div><h2>Recent workouts</h2><p>Your latest training sessions</p></div><button className="button quiet" onClick={() => navigate('Daily Logs')}>View all <ArrowUpRight size={16} /></button></header>
      {logs.length ? logs.slice(0, 3).map(row => <div className="recent-row" key={row.id}><span className="stat-icon orange"><Dumbbell size={17} /></span><div><strong>{row.workout_title}</strong><small>{human(row.session_date)} · {row.effort_rpe ? 'RPE ' + row.effort_rpe + '/10' : 'Workout logged'}</small></div><span>{row.duration_minutes} min</span></div>) : <Empty text="Your workouts will appear here after you log them." />}
    </section>
    <Consistency logs={logs} />
  </>
}

function PlanCard({ plan, onAction, featured }) {
  const weeks = plan ? Math.min(plan.duration_weeks, Math.max(1, Math.floor((new Date(localDate() + 'T00:00:00') - new Date(plan.start_date + 'T00:00:00')) / 604800000) + 1)) : null
  return <article className={'plan-card ' + (featured ? 'featured' : 'panel')}>
    {featured && <img src={import.meta.env.BASE_URL + 'strength-training.jpg'} alt="" className="plan-image" />}
    <div className="plan-content">
      <div className="plan-label"><span /> {plan ? 'ACTIVE TRAINING PLAN' : 'TRAINING'}</div>
      <h2>{plan?.title || 'Your next workout'}</h2>
      <p>{plan?.goal_focus || 'Log a workout and build your consistency.'}</p>
      {plan && <div className="plan-meta"><CalendarDays size={15} /> Week {weeks} of {plan.duration_weeks}</div>}
      {onAction && <button className="button primary" onClick={onAction}><Plus size={17} /> Log workout <ArrowRight size={16} /></button>}
    </div>
  </article>
}

function Consistency({ logs }) {
  const counts = useMemo(() => dateCounts(logs), [logs])
  const [page, setPage] = useState(0)
  const weeks = 12
  const today = new Date()
  const end = shifted(today, -page * weeks * 7)
  const base = shifted(end, -(end.getDay() + 6) % 7 - (weeks - 1) * 7)
  const dates = Array.from({ length: weeks * 7 }, (_, i) => localDate(shifted(base, i)))
  const todayKey = localDate(today)
  const [selection, setSelection] = useState(todayKey)
  const active = dates.includes(selection) ? selection : localDate(end)
  const shown = dates.filter(date => date <= todayKey && counts.has(date)).length
  const total = dates.reduce((sum, date) => sum + (date <= todayKey ? (counts.get(date) || 0) : 0), 0)
  const selectedLogs = logs.filter(log => log.session_date === active)
  const days = ['M', 'T', 'W', 'T', 'F', 'S', 'S']
  const months = Array.from({ length: weeks }, (_, i) => dates[i * 7].slice(0, 7))
  return <section className="panel consistency" id="workout-consistency">
    <header className="section-header"><div><h2>Workout consistency</h2><p>Each dot represents a day. Select one to see what you logged.</p></div><div className="period-nav"><button className="icon-button" aria-label="Previous 12 weeks" onClick={() => setPage(n => n + 1)}><ChevronLeft size={18} /></button><button className="icon-button" aria-label="Next 12 weeks" disabled={page === 0} onClick={() => setPage(n => Math.max(n - 1, 0))}><ChevronRight size={18} /></button></div></header>
    <div className="calendar-stats"><strong>{shown} <small>active days</small></strong><strong>{total} <small>workouts</small></strong><span>{human(dates[0])} – {human(localDate(end))}</span></div>
    <div className="dot-calendar">
      <div className="month-labels">{months.map((month, i) => <span key={i}>{i === 0 || months[i - 1] !== month ? human(month + '-01', { month: 'short' }) : ''}</span>)}</div>
      <div className="day-labels">{days.map((day, i) => <span key={i}>{day}</span>)}</div>
      <div className="dot-grid">{dates.map(date => {
        const count = counts.get(date) || 0
        return <button key={date} disabled={date > todayKey} onClick={() => setSelection(date)} aria-pressed={date === active}
          className={'dot ' + (count ? (count > 1 ? 'multiple ' : 'logged ') : '') + (active === date ? 'chosen' : '')}
          title={human(date) + ' · ' + count + ' workouts'} aria-label={date + ', ' + count + ' workouts'}><span /></button>
      })}</div>
    </div>
    <div className="calendar-footer"><span><strong>{human(active)}</strong> · {counts.get(active) || 0} workout(s)</span><span className="legend"><i /> Rest day <i className="legend-logged" /> Workout</span></div>
    {selectedLogs.length > 0 && <ul className="calendar-detail">{selectedLogs.map(log => <li key={log.id}>{log.workout_title} · {log.duration_minutes} min</li>)}</ul>}
  </section>
}

function TeamOverview({ workspace, navigate, demo }) {
  return <>
    <PageTitle title={workspace.role === 'admin' ? 'Program overview' : 'Coach workspace'} description={'Welcome back, ' + workspace.profile.full_name.split(' ')[0] + '.'} action={demo && <span className="today">Demo workspace</span>} />
    <div className="stats-grid"><Stat icon={Users} value={workspace.clients.length} label="Clients" accent="orange" /><Stat icon={Dumbbell} value={workspace.training_plans.length} label="Active plans" accent="violet" /><Stat icon={ClipboardList} value={workspace.daily_gym_uploads.length + workspace.daily_food_uploads.length} label="Daily logs" accent="teal" /></div>
    <section className="panel recent"><header className="section-header"><div><h2>Client roster</h2><p>Coaching assignments and goals</p></div><button className="button quiet" onClick={() => navigate('Roster')}>Open roster <ArrowRight size={16} /></button></header>
      {workspace.clients.length ? workspace.clients.slice(0, 5).map(client => <div key={client.id} className="recent-row"><span className="avatar">{client.full_name[0]}</span><div><strong>{client.full_name}</strong><small>{client.goal}</small></div><span>{client.client_code}</span></div>) : <Empty text="No clients on this roster yet." />}
    </section>
    <Sessions sessions={workspace.one_on_one_sessions} workspace={workspace} />
  </>
}


function Roster({ workspace, setModal }) {
  return <>
    <PageTitle title="Client roster" description="Manage coaches and client assignments."
      action={workspace.role === 'admin' && <div className="button-group">
        <button className="button quiet" onClick={() => setModal('coach')}><Plus size={16} /> Add coach</button>
        <button className="button primary" disabled={!workspace.coaches.length} onClick={() => setModal('client')}><Plus size={16} /> Add client</button>
      </div>} />
    {workspace.role === 'admin' && <section className="panel recent"><header className="section-header"><h2>Coaches</h2></header>
      {workspace.coaches.length ? workspace.coaches.map(coach => <div className="recent-row" key={coach.id}><span className="avatar">{coach.full_name[0]}</span><div><strong>{coach.full_name}</strong><small>{coach.specialty} · {coach.email}</small></div><span>{workspace.clients.filter(c => c.coach_id === coach.id).length} clients</span></div>) : <Empty text="Add a coach to start building a roster." />}
    </section>}
    <div className="content-grid">{workspace.clients.map(client => <article key={client.id} className="panel record">
      <div className="record-heading"><span className="avatar">{client.full_name[0]}</span><div><h2>{client.full_name}</h2><p>{client.client_code}</p></div></div>
      <p>{client.goal}</p>{client.requirements_notes && <p>{client.requirements_notes}</p>}
      {workspace.role === 'admin' && <p>Coach · {workspace.coaches.find(coach => coach.id === client.coach_id)?.full_name || 'Unassigned'}</p>}
      {workspace.role === 'coach' && <div className="button-group">
        <button className="button primary" onClick={() => setModal({ type: 'plan', client })}>Assign plan</button>
        <button className="button quiet" onClick={() => setModal({ type: 'session', client })}>Book 1-on-1</button>
      </div>}
    </article>)}</div>
    {!workspace.clients.length && <Empty text="No clients assigned yet." />}
  </>
}

function Sessions({ sessions, workspace }) {
  return <section className="panel recent"><header className="section-header"><h2>One-on-one sessions</h2></header>
    {sessions.length ? sessions.map(session => <div className="recent-row" key={session.id}>
      <span className="stat-icon violet"><CalendarDays size={17} /></span><div><strong>{session.focus_topic}</strong>
      <small>{code(workspace, session.client_id)} · {human(session.scheduled_at, { month: 'short', day: 'numeric', hour: 'numeric', minute: '2-digit' })}</small></div><span>{session.duration_minutes} min</span>
    </div>) : <Empty text="No sessions scheduled." />}
  </section>
}

function Logs({ logs, meals, workspace, setModal, onFeedback, onAttachment }) {
  const [tab, setTab] = useState('gym')
  const table = tab === 'gym' ? 'daily_gym_uploads' : 'daily_food_uploads'
  const items = tab === 'gym' ? logs : meals
  const nutritionFields = [['calories', 'Calories', 'kcal'], ['protein_g', 'Protein', 'g'], ['carbs_g', 'Carbs', 'g'], ['fats_g', 'Fat', 'g'], ['water_liters', 'Water', 'L']]
  const todayMeals = setModal && tab === 'food' ? meals.filter(meal => meal.log_date === localDate()) : []
  return <section>
    <div className="log-tabs"><div className="segmented" aria-label="Log type">
      <button aria-pressed={tab === 'gym'} onClick={() => setTab('gym')}><Dumbbell size={16} /> Workouts</button>
      <button aria-pressed={tab === 'food'} onClick={() => setTab('food')}><Utensils size={16} /> Nutrition</button>
      </div>{setModal && <button className="button quiet" onClick={() => setModal('food')}><Plus size={17} /> Log meal</button>}
    </div>
    {todayMeals.length > 0 && <section className="panel nutrition-summary" aria-label="Today's nutrition totals">
      <h2>Today’s nutrition</h2>
      <dl>{nutritionFields.map(([field, label, unit]) => <div key={field}>
        <dt>{label}</dt><dd>{todayMeals.reduce((sum, meal) => sum + Number(meal[field] || 0), 0).toLocaleString(undefined, { maximumFractionDigits: 2 })} {unit}</dd>
      </div>)}</dl>
    </section>}
    <div className="content-grid">{items.map(row => <LogCard key={table + row.id} row={row} workout={tab === 'gym'} code={code(workspace, row.client_id)}
      onFeedback={onFeedback && (text => onFeedback(table, row.id, text))}
      onAttachment={onAttachment && (() => onAttachment(table, row.media_url || row.photo_url))} />)}</div>
    {!items.length && <Empty text={tab === 'gym' ? 'No workouts logged yet.' : 'No meals logged yet.'} />}
  </section>
}

function LogCard({ row, workout, code, onFeedback, onAttachment }) {
  const [draft, setDraft] = useState(row.coach_feedback || '')
  const [busy, setBusy] = useState(false)
  const [error, setError] = useState('')
  useEffect(() => setDraft(row.coach_feedback || ''), [row.coach_feedback])
  async function submit(event) {
    event.preventDefault()
    setError(''); setBusy(true)
    try { await onFeedback(draft.trim()) } catch (error) { setError(error.message) }
    finally { setBusy(false) }
  }
  return <article className="panel record">
    <div className="record-heading"><span className={'stat-icon ' + (workout ? 'orange' : 'teal')}>{workout ? <Dumbbell size={18} /> : <Utensils size={18} />}</span>
      <div><h2>{workout ? row.workout_title : row.meal_type[0].toUpperCase() + row.meal_type.slice(1)}</h2><p>{code} · {human(workout ? row.session_date : row.log_date)}</p></div></div>
    <p>{workout ? row.exercises_summary : row.food_items}</p>
    <p className="metadata">{workout ? row.duration_minutes + ' min' + (row.effort_rpe ? ' · RPE ' + row.effort_rpe + '/10' : '') : row.calories + ' kcal · P ' + row.protein_g + ' g · C ' + row.carbs_g + ' g · F ' + row.fats_g + ' g'}</p>
    {row.notes && <p>{row.notes}</p>}
    {(row.media_url || row.photo_url) && onAttachment && <button className="button quiet" onClick={onAttachment}>Open attachment <ArrowUpRight size={16} /></button>}
    {onFeedback ? <form onSubmit={submit} className="feedback-form">
      <label>Coach feedback<textarea rows="2" value={draft} onChange={event => setDraft(event.target.value)} /></label>
      <button className="button primary" disabled={busy || !draft.trim() || draft.trim() === (row.coach_feedback || '')}>{busy ? 'Saving…' : 'Save feedback'}</button>
      {error && <p role="alert" className="error">{error}</p>}
    </form> : row.coach_feedback && <p className="feedback"><strong>Coach feedback</strong>{row.coach_feedback}</p>}
  </article>
}

function Modal({ title, close, children, busy }) {
  const dialog = useRef(null)
  useEffect(() => {
    const element = dialog.current
    element.showModal()
    const old = document.body.style.overflow
    document.body.style.overflow = 'hidden'
    return () => { element.close(); document.body.style.overflow = old }
  }, [])
  return <dialog ref={dialog} className="modal panel" aria-label={title} onCancel={event => {
    event.preventDefault()
    if (!busy) close()
  }}>
    <header className="section-header"><h2>{title}</h2><button className="icon-button" aria-label="Close dialog" disabled={busy} onClick={close}><X size={21} /></button></header>
    {children}
  </dialog>
}
const titles = { signin:'Sign in to FitX', gym:'Log a workout', food:'Log a meal', coach:'Add coach', client:'Add client', plan:'Assign a training plan', session:'Book a session', help:'FitX access' }

function Dialog({ modal, workspace, cloud, close, signIn, create }) {
  const type = typeof modal === 'string' ? modal : modal.type
  const target = typeof modal === 'string' ? null : modal.client
  const [busy, setBusy] = useState(false)
  const [error, setError] = useState('')
  async function submit(event) {
    event.preventDefault()
    setBusy(true); setError('')
    const fields = new FormData(event.currentTarget)
    const v = Object.fromEntries(Array.from(fields, ([field, value]) => [field, typeof value === 'string' ? value.trim() : value]))
    const p = workspace.profile
    try {
      switch (type) {
        case 'signin': await signIn({ email: v.email, password: fields.get('password') }); break
        case 'gym': await create('daily_gym_uploads', { client_id:p.id, session_date:localDate(), workout_title:v.title, exercises_summary:v.summary, duration_minutes:num(v.minutes), effort_rpe:num(v.rpe), notes:v.notes }, v.attachment); break
        case 'food': await create('daily_food_uploads', { client_id:p.id, log_date:localDate(), meal_type:v.meal, food_items:v.items, calories:num(v.calories), protein_g:num(v.protein), carbs_g:num(v.carbs), fats_g:num(v.fats), water_liters:num(v.water), notes:v.notes }, v.attachment); break
        case 'coach': await create('coaches', { admin_id:p.id, full_name:v.name, email:v.email.toLowerCase(), specialty:v.specialty || 'Personal Training' }); break
        case 'client': await create('clients', { admin_id:p.id, coach_id:v.coach, full_name:v.name, goal:v.goal, requirements_notes:v.notes }); break
        case 'plan': await create('training_plans', { coach_id:p.id, client_id:target.id, title:v.title, duration_weeks:num(v.weeks), start_date:v.date, goal_focus:v.focus }); break
        case 'session': await create('one_on_one_sessions', { coach_id:p.id, client_id:target.id, scheduled_at:new Date(v.datetime).toISOString(), duration_minutes:num(v.minutes), focus_topic:v.title, client_requirements:v.notes }); break
        default: break
      }
    } catch (error) { setError(error.message) }
    finally { setBusy(false) }
  }
  const input = (label, name, options = {}) => <label>{label}<input name={name} {...options} /></label>
  const area = (label, name, required = false) => <label>{label}<textarea name={name} rows="2" required={required} /></label>
  const minutes = input('Duration in minutes', 'minutes', { type:'number', min:1, max:1440, required:true, defaultValue:45 })
  return <Modal title={titles[type]} close={close} busy={busy}>
    {type === 'help' ? <p className="help-copy">Use your FitX email and password to access your live workspace. Open the account menu to explore the sample Coach, Client, and Admin dashboards in demo mode.</p> :
    <form onSubmit={submit}>
      {target && <p className="metadata">{target.full_name} · {target.client_code}</p>}
      {type === 'signin' && <>{input('Email', 'email', { type:'email', autoComplete:'username', required:true })}{input('Password', 'password', { type:'password', autoComplete:'current-password', required:true })}</>}
      {type === 'gym' && <>{input('Workout title', 'title', { required:true })}{area('Exercises, sets and reps', 'summary', true)}
        <div className="field-grid">{minutes}{input('Effort (RPE)', 'rpe', { type:'number', min:1, max:10, defaultValue:7, required:true })}</div>
        {area('Notes', 'notes')}{cloud && input('Workout photo or video (optional)', 'attachment', { type:'file', accept:'image/*,video/*' })}</>}
      {type === 'food' && <><label>Meal<select name="meal">{['breakfast','lunch','dinner','snack'].map(value => <option key={value}>{value}</option>)}</select></label>
        {area('Foods and portions', 'items', true)}
        <div className="field-grid">{[['Calories','calories'],['Protein (g)','protein'],['Carbs (g)','carbs'],['Fat (g)','fats'],['Water (L)','water']].map(([label,name]) =>
          <React.Fragment key={name}>{input(label,name,{ type:'number', min:0, step:name === 'water' ? '.01' : '1', max:name === 'water' ? 99.99 : 10000 })}</React.Fragment>)}</div>
        {area('Notes','notes')}{cloud && input('Meal photo (optional)', 'attachment', { type:'file', accept:'image/*' })}</>}
      {type === 'coach' && <>{input('Full name','name',{required:true})}{input('Email','email',{required:true,type:'email'})}{input('Specialty','specialty')}</>}
      {type === 'client' && <>{input('Full name','name',{required:true})}<label>Coach<select name="coach" required>{workspace.coaches.map(coach => <option key={coach.id} value={coach.id}>{coach.full_name}</option>)}</select></label>{input('Goal','goal',{required:true})}{area('Requirements','notes')}</>}
      {type === 'plan' && <>{input('Plan title','title',{required:true})}<label>Duration<select name="weeks">{[4,8,12].map(week => <option key={week} value={week}>{week} weeks</option>)}</select></label>{input('Start date','date',{required:true,type:'date',defaultValue:localDate()})}{area('Goal and focus','focus')}</>}
      {type === 'session' && <>{input('Focus topic','title',{required:true})}{input('Date and local time','datetime',{required:true,type:'datetime-local'})}{minutes}{area('Client requirements','notes')}</>}
      {error && <p className="error" role="alert">{error}</p>}
      <button className="button primary" disabled={busy}>{busy ? 'Saving…' : type === 'signin' ? 'Sign in' : titles[type]}</button>
    </form>}
  </Modal>
}

createRoot(document.getElementById('root')).render(<App />)
