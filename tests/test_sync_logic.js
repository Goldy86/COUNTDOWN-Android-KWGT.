const fs = require('fs');
const vm = require('vm');
const kotlin = fs.readFileSync(__dirname + '/../app/src/main/java/com/countdown/app/CountdownKwgtSync.kt', 'utf8');
const match = kotlin.match(/val READ_COUNTDOWN_STATE_JS = """([\s\S]*?)"""\.trimIndent\(\)/);
if (!match) throw new Error('Cannot extract JS from Kotlin bridge');
const js = match[1].split('\n').map(line => line.replace(/^            /, '')).join('\n');
function run(events, theme = '#123456', now = Date.parse('2026-12-28T12:00:00Z')) {
  const context = {
    localStorage: { getItem(key) { return key === 'countdown-events-v1' ? JSON.stringify(events) : key === 'countdown-theme-v1' ? theme : null; } },
    Date: class extends Date { constructor(value) { super(value === undefined ? now : value); } static now() { return now; } },
    Number, String, Array, Math, JSON
  };
  return vm.runInNewContext(js, context);
}
const sample = [
  { id: 'past', title: 'Прошло', date: '2026-12-27T12:00:00Z' },
  { id: 'later', title: 'Позже', date: '2027-02-01T00:00:00Z' },
  { id: 'soon', title: 'Скоро', date: '2027-01-01T00:00:00Z' }
];
const result = run(sample);
if (result.event_title !== 'Скоро') throw new Error('Nearest future event selection failed');
if (result.event_timestamp !== String(Date.parse('2027-01-01T00:00:00Z') / 1000)) throw new Error('Timestamp failed');
if (result.event_color !== '#123456' || result.has_event !== '1') throw new Error('Theme/has_event failed');
const empty = run([{ title: 'Past', date: '2020-01-01T00:00:00Z' }]);
if (empty.has_event !== '0' || empty.event_title !== '') throw new Error('No-future-event case failed');
const malformed = (() => {
  const context = { localStorage: { getItem: () => '{bad json' }, Date, Number, String, Array, Math, JSON };
  return vm.runInNewContext(js, context);
})();
if (malformed.has_event !== '0') throw new Error('Malformed storage fallback failed');
console.log('PASS: nearest future event');
console.log('PASS: timestamp');
console.log('PASS: theme color and has_event');
console.log('PASS: no future event');
console.log('PASS: malformed localStorage fallback');
