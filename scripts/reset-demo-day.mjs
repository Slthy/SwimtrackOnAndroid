import fs from 'node:fs';
import { createRequire } from 'node:module';
import path from 'node:path';

const apiRoot = '/home/aborsato/random/swIA-mobile-demo-api';
process.loadEnvFile(path.join(apiRoot, '.env.local'));
const { createClient } = createRequire(path.join(apiRoot, 'package.json'))('@supabase/supabase-js');
const url = process.env.NEXT_PUBLIC_SUPABASE_URL;
if (new URL(url).hostname !== 'geymluycyzewxbofdpia.supabase.co') throw Error('Wrong backend');
const db = createClient(url, process.env.SUPABASE_SERVICE_ROLE_KEY);
const date = '2026-12-01';
const athlete = 'e374fd47-3767-420a-8c34-641738772f5e';
async function rows(query) {
  const result = await query;
  if (result.error) throw result.error;
  return result.data;
}
const profile = await rows(db.from('profiles').select('id,username,role').eq('id', athlete).single());
if (profile.username !== 'alessandro.borsato' || profile.role !== 'athlete') throw Error('Wrong athlete');
const occurrences = await rows(db.from('practice_occurrences').select('*').eq('activity_date', date));
const ids = occurrences.map(r => r.id);
async function snapshot() {
  const data = {};
  for (const table of ['athlete_logs', 'reaction_sessions', 'form_submissions']) {
    data[table] = await rows(db.from(table).select('*').eq('athlete_id', athlete).eq('activity_date', date));
  }
  for (const table of ['athlete_lift_submissions', 'athlete_lift_drafts']) {
    data[table] = ids.length ? await rows(db.from(table).select('*').eq('athlete_id', athlete).in('occurrence_id', ids)) : [];
  }
  for (const [child, parent] of [['athlete_lift_set_results', 'athlete_lift_submissions'], ['form_submission_revisions', 'form_submissions']]) {
    const parentIds = data[parent].map(r => r.id);
    data[child] = parentIds.length ? await rows(db.from(child).select('*').in('submission_id', parentIds)) : [];
  }
  return data;
}
const data = await snapshot();
console.log(JSON.stringify({date, profile, counts: Object.fromEntries(Object.entries(data).map(([k,v]) => [k,v.length])), schedule: occurrences.map(r => ({id:r.id,label:r.label,kind:r.session_kind}))}, null, 2));
if (process.argv.includes('--execute')) {
  const dir = path.resolve('demo-output', 'backups');
  fs.mkdirSync(dir, { recursive:true, mode:0o700 });
  const backup = path.join(dir, `dec01-${Date.now()}.json`);
  fs.writeFileSync(backup, JSON.stringify({date,profile,occurrences,data},null,2), {mode:0o600,flag:'wx'});
  if (JSON.stringify(JSON.parse(fs.readFileSync(backup)).data) !== JSON.stringify(data)) throw Error('Backup verification failed');
  for (const table of ['athlete_logs','reaction_sessions','form_submissions','athlete_lift_submissions']) {
    const targetIds = data[table].map(r => r.id);
    if (!targetIds.length) continue;
    const deleted = await rows(db.from(table).delete().eq('athlete_id',athlete).in('id',targetIds).select('id'));
    if (deleted.length !== targetIds.length) throw Error(`Deletion count mismatch: ${table}`);
  }
  const remaining = await snapshot();
  if (Object.entries(remaining).some(([table,r]) => table !== 'athlete_lift_drafts' && r.length)) throw Error('Reset verification failed');
  if (JSON.stringify(remaining.athlete_lift_drafts) !== JSON.stringify(data.athlete_lift_drafts)) throw Error('Draft changed');
  const after = await rows(db.from('practice_occurrences').select('*').eq('activity_date',date));
  if (JSON.stringify(after.sort((a,b)=>a.id.localeCompare(b.id))) !== JSON.stringify(occurrences.sort((a,b)=>a.id.localeCompare(b.id)))) throw Error('Schedule changed');
  console.log(`Reset verified. Recoverable backup: ${backup}`);
}
