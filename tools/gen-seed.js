// Transforms yuhonas/free-exercise-db (public domain) into Anvil's seed asset.
// Adds: day-type buckets (UPPER/PUSH/PULL/LEGS), per-hand flag, plate increment.
const fs = require('fs');
const src = JSON.parse(fs.readFileSync('tmp/exercises.json', 'utf8'));

const LEG = new Set(['quadriceps', 'hamstrings', 'glutes', 'calves', 'adductors', 'abductors']);
// Only true midline work floats to every day. Lower back is posterior chain --
// it belongs with hinges and rows, not on a push day.
const CORE = new Set(['abdominals']);
const POSTERIOR = new Set(['lower back']);
const PUSH = new Set(['chest', 'shoulders', 'triceps']);
const PULL = new Set(['lats', 'middle back', 'biceps', 'traps', 'forearms', 'neck']);

const KEEP_CATEGORY = new Set(['strength', 'powerlifting', 'olympic weightlifting', 'strongman']);
const DROP_EQUIP = new Set(['foam roll', 'exercise ball', 'medicine ball']);

// Per-hand load: the number you log is the weight of ONE implement.
const PER_HAND = new Set(['dumbbell', 'kettlebells']);

function increment(equipment) {
  switch (equipment) {
    case 'dumbbell': case 'kettlebells': return 2.0;   // typical DB rack step
    case 'barbell': case 'e-z curl bar': return 2.5;   // 1.25kg plate per side
    case 'machine': case 'cable': return 2.5;
    default: return 2.5;                                // added weight on bodyweight
  }
}

function dayTypes(e) {
  const m = e.primaryMuscles || [];
  const out = new Set();
  if (m.some(x => LEG.has(x))) out.add('LEGS');
  if (m.some(x => PUSH.has(x))) { out.add('PUSH'); out.add('UPPER'); }
  if (m.some(x => PULL.has(x))) { out.add('PULL'); out.add('UPPER'); }
  if (m.some(x => POSTERIOR.has(x))) { out.add('LEGS'); out.add('PULL'); }
  // Core fits into any session, so it shows up everywhere rather than nowhere.
  if (m.some(x => CORE.has(x))) ['UPPER', 'PUSH', 'PULL', 'LEGS'].forEach(d => out.add(d));
  return [...out];
}

// Names in the source dataset are technically precise but wordy on a phone.
const RENAME = {
  'Barbell_Bench_Press_-_Medium_Grip': 'Bench Press',
  'Barbell_Squat': 'Squat',
  'Barbell_Deadlift': 'Deadlift',
  'Barbell_Incline_Bench_Press_-_Medium_Grip': 'Incline Bench Press',
  'Pullups': 'Pull-Up',
  'Chin-Up': 'Chin-Up',
};

const out = src
  .filter(e => KEEP_CATEGORY.has(e.category))
  .filter(e => !DROP_EQUIP.has(e.equipment))
  .map(e => ({
    id: e.id,
    name: RENAME[e.id] || e.name,
    // 77 rows upstream have a null equipment, and a few have null mechanic or
    // force. Defaulting here keeps the app's schema non-nullable.
    equipment: e.equipment || 'other',
    primaryMuscle: (e.primaryMuscles || ['other'])[0],
    mechanic: e.mechanic || 'compound',
    force: e.force || 'push',
    perHand: PER_HAND.has(e.equipment),
    increment: increment(e.equipment || 'other'),
    dayTypes: dayTypes(e),
    instructions: (e.instructions || []).join(' '),
  }))
  .filter(e => e.dayTypes.length > 0)
  .sort((a, b) => a.name.localeCompare(b.name));

fs.writeFileSync('app/src/main/assets/exercises.json', JSON.stringify(out));
const nulls = out.filter(e => Object.values(e).some(v => v == null));
if (nulls.length) throw new Error(`${nulls.length} rows still contain nulls, e.g. ${nulls[0].id}`);

const by = d => out.filter(e => e.dayTypes.includes(d)).length;
console.log(`wrote ${out.length} exercises  UPPER=${by('UPPER')} PUSH=${by('PUSH')} PULL=${by('PULL')} LEGS=${by('LEGS')}`);
for (const id of ['Barbell_Bench_Press_-_Medium_Grip','Incline_Dumbbell_Press','Dumbbell_Shoulder_Press','Barbell_Squat']) {
  const e = out.find(x => x.id === id);
  console.log('  pinned:', e ? `${e.name} perHand=${e.perHand} inc=${e.increment} days=${e.dayTypes}` : 'MISSING ' + id);
}
