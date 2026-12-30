// Use the author's source numbering, including joined verses and disjoint readings.
// Parse only reference labels. No generated or externally fetched prose.
const reference = /(?:[1-4]\s*)?[A-Za-zА-Яа-яІіЄєЇїҐґ]{1,6}\.?\s+(?:\d+:\d+(?:[-–](?:\d+:)?\d+)?(?:[,;]\s*(?:\d+:)?\d+(?:[-–](?:\d+:)?\d+)?(?!\d|\s*[A-Za-zА-Яа-яІіЄєЇїҐґ]))*|1[-–]4(?!\d))/g;
export function readingKeys(text) {
  return (text.match(reference) || []).map(s => s.replace(/[.\s]/g, '').replace(/–/g, '-'));
}
export function hasReading(text) {
  return readingKeys(text).length > 0;
}
const cache = new Map();
export function resolveReading(text, pack) {
  const keys = readingKeys(text);
  const sections = [];
  for (const key of keys) {
    if (!Object.hasOwn(pack, key)) return [];
    const [heading, verses] = pack[key];
    if (!heading || !Array.isArray(verses) || !verses.length) return [];
    sections.push({heading, verses});
  }
  return sections;
}
export async function readPassage(text, lang) {
  const id = lang === 'en' ? 'en' : 'uk';
  if (!cache.has(id)) {
    const url = new URL('./data/readings-' + id + '.json', import.meta.url);
    cache.set(id, fetch(url).then(r => {
      if (!r.ok) throw new Error('No local readings pack');
      return r.json();
    }).catch(() => { cache.delete(id); return {}; }));
  }
  return resolveReading(text, await cache.get(id));
}
