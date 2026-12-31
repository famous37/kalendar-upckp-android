import test from 'node:test';
import assert from 'node:assert/strict';
import {buildReadingScreen,withoutProvenance} from './readings-layout.mjs';
const esc=s=>String(s??'').replace(/[&<>"']/g,c=>({'&':'&amp;','<':'&lt;','>':'&gt;','"':'&quot;',"'":'&#39;'}[c]));
const t=(en=false)=>({tr:(uk,eng)=>en?eng:uk,esc,ico:name=>'<svg aria-hidden="true" data-icon="'+name+'"></svg>',j:2461500,kathismas:true});
const row=(text,kind='text',caption=text)=>({text,kind,caption});
const group=(title,rows,extra={})=>({title,rows,...extra});

test('ordered offices keep raw composite and conditional references clickable',()=>{
  const qualifier='Довідкові читання · не уставне призначення УПЦ КП';
  const plan={source:'Православна Церква Фінляндії · 2027',notices:['Звірте порядок у парафії.'],
    offices:[{id:1,title:'Вечірня',groups:[group('Вечірня',[row('Бут. 1:1–13')])]},
      {id:4,title:'Божественна літургія',groups:[group(qualifier,[row(qualifier,'cue'),
      row('Мф. 10:32–33, 37–38, 19:27–30','text','Євангеліє: Мф. 10:32–33, 37–38, 19:27–30')])]}],
    general:[],supplement:[group('Псалтир · рядовий устав',[row('Утреня: 2, 3')],{psalter:true})],guidance:'Устав дня\nТочне правило.'};
  const html=buildReadingScreen(plan,t());
  assert.ok(html.indexOf('Вечірня')<html.indexOf('Божественна літургія'));
  assert.ok(html.includes('data-reading="Мф. 10:32–33, 37–38, 19:27–30"'));
  assert.ok(html.includes('Євангеліє: Мф. 10:32–33, 37–38, 19:27–30'));
  assert.equal(html.split(qualifier).length-1,1);
  assert.match(html,/data-action="psalter:2461500"/);
  assert.ok(!html.includes('Утреня: 2, 3')); // schedule remains directly linked
  assert.doesNotMatch(html,/<strong>Устав дня<\/strong>/);
});
test('legitimate omission shows general instructions, no fictitious readings',()=>{
  const plan={source:'Reference Byzantine cycle',offices:[],general:[group('Order of services',[row('No Divine Liturgy on this day.')])],supplement:[]};
  const html=buildReadingScreen(plan,t(true));
  assert.ok(html.includes('reading-expand" open'));
  assert.ok(html.includes('No Divine Liturgy on this day.'));
  assert.ok(html.includes('No separate Scripture readings'));
  assert.ok(!html.includes('data-action="passage"'));
});
test('supplements are relocated to fasting screen, notices stay safe',()=>{
  const plan={offices:[],general:[],notices:['<script>bad</script>'],supplement:[
    group('Fasting',[row('No meat, fish or dairy')],{fasting:true}),group('Marriage',[row('Confirm with parish')])],
    guidance:'Forbidden detail'};
  const html=buildReadingScreen(plan,{...t(true),hide:true,fastLabel:'Great Lent'});
  assert.ok(!html.includes('Great Lent')&&!html.includes('Confirm with parish'));
  assert.ok(!html.includes('No meat')&&!html.includes('Forbidden detail'));
  assert.ok(html.includes('&lt;script&gt;bad&lt;/script&gt;')&&!html.includes('<script>'));
});

test('non-appointment warnings survive, source-only text stays in register',()=>{
 const en=t(true),p={source:'Reference Byzantine cycle · Gregorian Paschalion; not a published annual appointment.',offices:[],general:[],supplement:[]};
 assert.match(buildReadingScreen(p,en),/not a published annual appointment/);
 assert.doesNotMatch(buildReadingScreen({...p,source:'Orthodox Church of Finland · published calendar and liturgical guide for 2027.'},en),/Orthodox Church of Finland/);
 assert.equal(withoutProvenance('Reference only · Andreev, source ID · if no saint reading is appointed · not a UOC-KP appointment',en.tr),'Reference only · if no saint reading is appointed · not a UOC-KP appointment');
});
