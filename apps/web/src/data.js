import { createClient } from '@supabase/supabase-js'

const url = import.meta.env.VITE_SUPABASE_URL
const key = import.meta.env.VITE_SUPABASE_PUBLISHABLE_KEY
export const supabase = url?.startsWith('https://') && key?.startsWith('sb_publishable_')
  ? createClient(url, key)
  : null

export function localDate(date = new Date()) {
  return new Date(date.getTime() - date.getTimezoneOffset() * 60000).toISOString().slice(0, 10)
}

export function shifted(date, days) {
  const result = new Date(date)
  result.setDate(result.getDate() + days)
  return result
}

export function unwrap({ data, error }) {
  if (error) throw error
  return data
}

const rows = {
  coaches: 'id,admin_id,full_name,email,specialty,is_active',
  clients: 'id,admin_id,coach_id,full_name,client_code,goal,requirements_notes',
  training_plans: 'id,coach_id,client_id,title,duration_weeks,goal_focus,start_date,status',
  one_on_one_sessions: 'id,coach_id,client_id,scheduled_at,duration_minutes,focus_topic,client_requirements,meeting_location,status',
  daily_gym_uploads: 'id,client_id,session_date,workout_title,exercises_summary,duration_minutes,effort_rpe,media_url,notes,coach_feedback',
  daily_food_uploads: 'id,client_id,log_date,meal_type,food_items,calories,protein_g,carbs_g,fats_g,water_liters,photo_url,notes,coach_feedback',
}

async function readTable(table) {
  const data = []
  for (let offset = 0; ; offset += 250) {
    let query = supabase.from(table).select(rows[table])
    if (table === 'training_plans') query = query.eq('status', 'active')
    const page = unwrap(await query.order('created_at', { ascending: false }).order('id').range(offset, offset + 249))
    data.push(...page)
    if (page.length < 250) return data
  }
}

export async function loadWorkspace(user) {
  const admin = unwrap(await supabase.from('admins')
    .select('id,full_name,email,brand_name').eq('auth_user_id', user.id).maybeSingle())
  const coach = admin ? null : unwrap(await supabase.from('coaches')
    .select(rows.coaches).eq('auth_user_id', user.id).eq('is_active', true).maybeSingle())
  const client = admin || coach ? null : unwrap(await supabase.from('clients')
    .select(rows.clients).eq('auth_user_id', user.id).maybeSingle())
  const profile = admin || coach || client
  if (!profile) throw new Error('This login has no active FitX profile. Ask your admin to link it.')
  const role = admin ? 'admin' : coach ? 'coach' : 'client'
  const entries = await Promise.all(Object.keys(rows).map(async table => [table, await readTable(table)]))
  return { role, profile, ...Object.fromEntries(entries) }
}

const media = {
  daily_gym_uploads: { bucket: 'gym-session-media', field: 'media_url' },
  daily_food_uploads: { bucket: 'daily-food-photos', field: 'photo_url' },
}

export async function saveRecord(table, row, file) {
  let uploaded
  if (file?.name) {
    const { bucket, field } = media[table]
    if (!file.size) throw new Error('The selected attachment is empty.')
    if (file.size > 20 * 1024 * 1024) throw new Error('Choose an attachment up to 20 MB.')
    const supported = file.type.startsWith('image/') && file.type !== 'image/svg+xml'
      || table === 'daily_gym_uploads' && file.type.startsWith('video/')
    if (!supported) throw new Error('Choose a supported photo or workout video.')
    const extension = file.name.match(/\.([a-z0-9]{1,8})$/i)?.[1]?.toLowerCase() || 'media'
    const path = `${row.client_id}/${localDate()}/${row.id}.${extension}`
    unwrap(await supabase.storage.from(bucket).upload(path, file, { contentType: file.type }))
    uploaded = { bucket, path }
    row = { ...row, [field]: path }
  }
  const result = await supabase.from(table).insert(row)
  if (result.error) {
    // A transport failure can leave the insert's outcome unknown.
    if (uploaded && result.status >= 400 && result.status < 500) {
      await supabase.storage.from(uploaded.bucket).remove([uploaded.path]).catch(() => {})
    }
    throw result.error
  }
}

export async function saveFeedback(table, id, feedback) {
  const rpc = table === 'daily_gym_uploads' ? 'save_gym_feedback' : 'save_food_feedback'
  unwrap(await supabase.rpc(rpc, { upload_id: id, feedback }))
}

export async function attachmentUrl(table, path) {
  const { signedUrl } = unwrap(await supabase.storage.from(media[table].bucket).createSignedUrl(path, 180))
  return signedUrl
}

const demoCoach = { id: 'coach', full_name: 'Maya Patel', email: 'maya@example.test', specialty: 'Strength & conditioning', is_active: true }
const demoClient = { id: 'client', coach_id: 'coach', full_name: 'Alex Morgan', client_code: 'FX-CL-DEMO', goal: 'Build strength and stay consistent' }
const demoAdmin = { id: 'admin', full_name: 'Jordan Lee', brand_name: 'FitX' }

export function initialDemo() {
  const today = new Date()
  const training = [-49,-46,-43,-39,-36,-33,-30,-27,-25,-22,-20,-17,-14,-12,-11,-8,-7,-5,-4,-2,-1]
  const workouts = ['Upper body strength', 'Lower body power', 'Core & conditioning']
  return {
    coaches: [demoCoach],
    clients: [demoClient],
    training_plans: [{ id: 'plan', client_id: 'client', coach_id: 'coach', title: 'Upper body strength', duration_weeks: 8, start_date: localDate(shifted(today, -23)), goal_focus: 'Build strength with steady progression', status: 'active' }],
    one_on_one_sessions: [{ id: 'session', client_id: 'client', coach_id: 'coach', scheduled_at: shifted(today, 3).toISOString(), duration_minutes: 30, focus_topic: 'Training check-in' }],
    daily_gym_uploads: training.reverse().map((day, i) => ({
      id: `gym-${i}`, client_id: 'client', session_date: localDate(shifted(today, day)), workout_title: workouts[i % 3],
      exercises_summary: 'Strength training and a short cooldown', effort_rpe: 7, duration_minutes: 42 + i % 4 * 5,
      coach_feedback: i === 0 ? 'Good control on your sets. Keep the same pace next session.' : '',
    })),
    daily_food_uploads: [{ id: 'food', client_id: 'client', log_date: localDate(today), meal_type: 'lunch', food_items: 'Chicken, rice and vegetables', calories: 560, protein_g: 38, carbs_g: 61, fats_g: 17, water_liters: 1.2 }],
  }
}

export function demoProfile(role) {
  return { admin: demoAdmin, coach: demoCoach, client: demoClient }[role]
}
