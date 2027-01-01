// Keep whole-word aliases aligned with Android CalendarIndex.java.
// The displayed calendar text and the liturgical rules are never rewritten.
const ALIASES = [
  "іван івана іванові івану іваном іване іоан іоана іоану іоанн іоанна йоан йоана йоанн йоанна john",
  "золотоустий золотоустого золотоустому златоуст златоуста chrysostom",
  "предтеча предтечі предтечу forerunner",
  "хреститель хрестителя хрестителеві baptist",
  "ліствичник ліствичника climacus",
  "богослов богослова theologian",
  "микола миколи миколаю миколай миколая николай николая nicholas nikolaos",
  "василь василя василій василія василю basil",
  "великий великого great",
  "марія марії марію маріє mary",
  "єгипетська єгипетської egypt",
  "юрій юрія юрію георгій георгія георґій георґія george",
  "григорій григорія григорію григоріє gregory",
  "палама палами palamas",
  "феодор феодора теодор теодора федір федора theodore",
  "петро петра петрові peter",
  "павло павла павлові paul",
  "андрей андрея андрій андрія андрію andrew",
  "михаїл михаїла михайло михайла michael",
  "гавриїл гавриїла гаврило гаврила gabriel",
  "олександр олександра александр александра alexander",
  "катерина катерини єкатерина єкатерини catherine katherine",
  "володимир володимира volodymyr vladimir",
  "ольга ольги olga olha",
  "димитрій димитрія дмитро дмитра demetrius dimitri",
  "ілля іллі ілія ілії elijah elias",
  "яків якова yakiv james",
  "єфрем єфрема єфрему ephrem ephraim",
  "могила могили могилою mohyla mogila",
  "київський київського київському kyiv kyivan",
  "кирил кирило кирила кирилу кирилові cyril",
  "мефодій мефодія мефодію methodius",
  "сирін сиріна сирин сирина syrian",
  "феодосій феодосія феодосію теодосій теодосія theodosius",
  "антоній антонія антонію anthony antony",
  "агапіт агапіта агапит агапита agapitus agapit",
  "печерський печерського печерських печерському caves",
  "нестор нестора нестору nestor",
  "літописець літописця chronicler",
  "філарет філарета філарету philaret filaret",
  "святитель святителя свт hierarch",
  "апостол апостола ап apostle",
  "великдень великодня пасха пасхи pascha easter",
  "вознесіння вознесення ascension",
  "благовіщення annunciation",
  "богоявлення водохреще водохреща йордан theophany epiphany",
  "успіння успення dormition",
  "пятидесятниця пятидесятниці трійця трійці тройця тройці pentecost trinity",
  "преображення переображення transfiguration",
  "воздвиження exaltation",
  "стрітення стрічення meeting",
  "покров покрова покрови protection",
  "різдво різдва nativity",
  "богородиця богородиці богородицю theotokos"
];
const keys = new Map();
for (const group of ALIASES) {
  const forms = group.split(' ');
  for (const form of forms) keys.set(form, forms[0]);
}
const fold = text => text.trim().toLowerCase()
  .replace(/[’ʼ'‘\u0301\u00ad]/g, '').replace(/‑/g, '-').replace(/[\u00a0\u202f]/g, ' ').trim();

function indexed(text) {
  const folded = fold(text);
  let line = folded + ' ';
  for (const word of folded.match(/[a-zа-яіїєґ0-9]+/g) || []) {
    const key = keys.get(word);
    if (key) line += key + ' ';
  }
  if (folded.includes('christmas') || (/(nativity|різдв)/.test(folded)
      && /(christ|our lord|господа|христ)/.test(folded))) line += 'christmas ';
  return line;
}

// rec() caches individual immutable day records by civil date, style and locale.
// WeakMap avoids retaining previous years when that cache is evicted.
const index = new WeakMap();
export function searchDays(state, api) {
  const {rec, exactTitles, jdnToGreg, gJdn, MIN_JDN, MAX_JDN} = api;
  const year = jdnToGreg(state.j)[0];
  const first = Math.max(MIN_JDN, gJdn(year, 1, 1));
  const last = Math.min(MAX_JDN, gJdn(year, 12, 31));
  const q = fold(state.q);
  const words = q.split(/[\s,;·]+/).filter(Boolean)
    .map(word => keys.has(word) ? ' ' + keys.get(word) + ' ' : word);
  const hits = [];
  if (q && !words.length) return hits;
  for (let j = first; j <= last; j++) {
    const e = rec(j);
    const titles = exactTitles(e);
    if (!q) {
      if (e.feast || (e.moving && !['Світлий тиждень','Bright Week'].includes(e.moving)))
        hits.push({e, label: titles[0] || e.moving || e.feast});
      continue;
    }
    let lines = index.get(e);
    if (!lines) {
      lines = [...new Set([...titles, e.note, ...e.saints].filter(Boolean))]
        .map(label => ({label, line: indexed(label)}));
      index.set(e, lines);
    }
    // Match all terms on a single line. Do not combine unrelated saints.
    const found = lines.find(({line}) => words.every(word => line.includes(word)));
    if (found) hits.push({e, label: found.label});
  }
  return hits;
}
