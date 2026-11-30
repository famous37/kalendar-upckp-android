/* Offline church calendar, shared unchanged by Android and the website.
 * A JDN is an integer civil day, independent of local time and DST.
 */
(function (root) {
    "use strict";
    var style="julian", western=false, language="uk";
    var data = {}, cachedYears = {}, nameIndex = {}, nameForms = {}, searchYear, searchRows, floor = Math.floor;
    function mod(n, k) { return ((n % k) + k) % k; }
    function pad(n) { return (n < 10 ? "0" : "") + n; }
    function iso(a) { return a[0] + "-" + pad(a[1]) + "-" + pad(a[2]); }
    function key(a) { return pad(a[1]) + "-" + pad(a[2]); }
    function jdn(y,m,d,old) {
        var a=floor((14-m)/12), yr=y+4800-a, mo=m+12*a-3;
        return d+floor((153*mo+2)/5)+365*yr+floor(yr/4)+(old?-32083:-floor(yr/100)+floor(yr/400)-32045);
    }
    function parts(j,old) {
        var a=j+32044,b=floor((4*a+3)/146097),c=old?j+32082:a-floor(146097*b/4);
        var d=floor((4*c+3)/1461),e=c-floor(1461*d/4),m=floor((5*e+2)/153);
        return [(old?0:100*b)+d-4800+floor(m/10),m+3-12*floor(m/10),e-floor((153*m+2)/5)+1];
    }
    function revisedLeap(y){return mod(y,4)===0 && (mod(y,100)!==0 || mod(y,900)===200 || mod(y,900)===600);}
    function leapsBefore(y){var n=y-1;return floor(n/4)-floor(n/100)+floor((n+700)/900)+floor((n+300)/900);}
    function revisedStart(y){return jdn(2000,1,1,false)+365*(y-2000)+leapsBefore(y)-leapsBefore(2000);}
    function fixedJdn(y,m,d){
        if(style==="julian")return jdn(y,m,d,true);
        if(style==="gregorian")return jdn(y,m,d,false);
        var offsets=[0,31,59,90,120,151,181,212,243,273,304,334];
        return revisedStart(y)+offsets[m-1]+(m>2&&revisedLeap(y)?1:0)+d-1;
    }
    function fixedParts(j){
        if(style==="julian")return parts(j,true);
        if(style==="gregorian")return parts(j,false);
        var y=parts(j,false)[0];while(j<revisedStart(y))y--;while(j>=revisedStart(y+1))y++;
        var m=1;while(m<12&&j>=fixedJdn(y,m+1,1))m++;
        return [y,m,j-fixedJdn(y,m,1)+1];
    }
    function fixedLeap(y){return fixedJdn(y+1,1,1)-fixedJdn(y,1,1)===366;}
    function configure(s,p,lang){
        var nextLang=lang===undefined?language:lang==="en"?"en":"uk";
        var next=["julian","revised","gregorian"].indexOf(s)>=0?s:"julian", w=p==="western";
        if(next!==style||w!==western||nextLang!==language){style=next;western=w;language=nextLang;cachedYears={};searchYear=null;}
        return true;
    }
    function pascha(y) {
        if(western){
            var a=mod(y,19),b=floor(y/100),cc=mod(y,100),d1=floor(b/4),e1=mod(b,4),f=floor((b+8)/25),g=floor((b-f+1)/3),h=mod(19*a+b-d1-g+15,30),i=floor(cc/4),k=mod(cc,4),l=mod(32+2*e1+2*i-h-k,7),m=floor((a+11*h+22*l)/451),n1=h+l-7*m+114;
            return jdn(y,floor(n1/31),mod(n1,31)+1,false);
        }
        var d=mod(19*mod(y,19)+15,30), e=mod(2*mod(y,4)+4*mod(y,7)-d+34,7), n=d+e+114;
        return jdn(y,floor(n/31),mod(n,31)+1,true);
    }
    function table(y) {
        var p=pascha(y),start=p+57,stop=fixedJdn(y,6,29);
        return {year:y,pascha:p,old:parts(p,true),lent:p-48,palm:p-7,ascension:p+39,pentecost:p+49,apostles:start,days:Math.max(0,stop-start)};
    }
    function observed(keyValue,oldYear) {
        var a=keyValue.split("-"),m=+a[0],d=+a[1];
        if(m===2 && d===29 && !fixedLeap(oldYear))d=28;
        var j=fixedJdn(oldYear,m,d),back=fixedParts(j);
        return m===back[1] && d===back[2]?j:0;
    }
    function onWeek(j,w,dir) {
        var forward=mod(w-mod(j,7),7);
        if(dir==="before")return j+(forward===0?-7:forward-7);
        if(dir==="after")return j+(forward||7);
        return j+(forward>3?forward-7:forward);
    }
    function ruleDate(rule,y) {
        var t=rule[0],m=rule[1],d=rule[2],j;
        if(t==="julian" || t==="gregorian")return t==="julian"?fixedJdn(y,m,d):jdn(y,m,d,false);
        if(t==="pascha")return pascha(y)+m;
        if(t==="weekday")return onWeek(fixedJdn(y,m,d),rule[3],rule[4])+(rule[5]||0);
        if(t==="relative")return fixedJdn(y,m,d)+rule[3];
        if(t==="monthWeekday") {
            if(rule[3]===-1){j=jdn(y+(m===12?1:0),m===12?1:m+1,1,false)-1;return j-mod(mod(j,7)-d,7);}
            j=jdn(y,m,1,false);return j+mod(d-mod(j,7),7)+7*(rule[3]-1);
        }
        if(t==="kinsmen"){j=fixedJdn(y,m,d);return mod(j,7)===6?j+1:onWeek(j,6,"after");}
        return null;
    }
    function normalize(s){return (s||"").toLowerCase().replace(/['’ʼ]/g,"").replace(/i/g,"і").replace(/[-‑–]/g," ").replace(/\s+/g," ").trim();}
    function install(id,obj) {
        data[id]=obj;if(/^[A-Z0-9]{3}(?:@en)?$/.test(id))return;cachedYears={};searchYear=null;
        if(id==="names"){
            nameIndex={};nameForms={};
            obj.forEach(function(n){
                n.forms.concat(n.aliases).forEach(function(a){nameIndex[normalize(a)]=n;});
                n.forms.slice(1).forEach(function(a){nameForms[normalize(a)]=n;});
            });
        }
    }
    function years(y) {
        if(cachedYears[y])return cachedYears[y];
        var map={}, events=(data.events||{}).events||[], first=jdn(y,1,1,false),end=jdn(y+1,1,1,false),rules=data.events||{};
        function add(j,row){if(j>=first && j<end)(map[j]||(map[j]=[])).push(row);}
        function special(anchor,idx,kind,title,priority){
            return {id:anchor.id+"-"+kind+(kind==="after"||kind==="fore"?"-"+idx:""),title:title,type:"phase",priority:priority,source:anchor.source,page:anchor.page,related:anchor.id};
        }
        for(var sy=y-1;sy<=y+1;sy++){
            var when={},p=pascha(sy);
            events.forEach(function(ev){
                var j=ruleDate(ev.rule,sy);
                (rules.exceptions||[]).forEach(function(ex){if(style==="julian" && !western && ex.event===ev.id && ex.year===sy)j=jdn(ex.civil[0],ex.civil[1],ex.civil[2],false);});
                when[ev.id]={date:j,event:ev};
                if(j===null || ev.id==="apostles-fast" && j>=fixedJdn(sy,6,29))return;
                add(j,ev);
            });
            (rules.periods||[]).forEach(function(row){
                var anchor=when[row[0]],day=anchor.date,fore=row[1],after=row[2],label=row[3],n;
                if(row[0]==="annunciation" && day>=p-6 && day<=p+6){fore=0;after=0;}
                if(row[0]==="meeting"){
                    // The printed 2018 cycle ends on Forgiveness Sunday. No extension into Lent.
                    after=Math.max(0,Math.min(after,p-49-day));
                }
                for(n=1;n<=fore;n++)add(day-n,special(anchor.event,-n,"fore","Передсвято "+label,63));
                for(n=1;n<=after;n++){
                    if(n===after && ["midpentecost","ascension","pentecost"].indexOf(row[0])!==-1)continue;
                    add(day+n,special(anchor.event,n,n===after?"leave":"after",(n===after?"Віддання ":"Післясвято ")+label,60));
                }
            });
        }
        Object.keys(map).forEach(function(k){map[k].sort(function(a,b){return a.priority-b.priority || (a.id<b.id?-1:1);});});
        if(Object.keys(cachedYears).length>6)cachedYears={};
        cachedYears[y]=map;return map;
    }
    function saints(old) {
        var book=data.saints||{},row=book[key(old)],list=row?row.saints:[];
        if(old[1]===2 && old[2]===28 && !fixedLeap(old[0]) && book["02-29"])list=list.concat(book["02-29"].saints);
        return list;
    }
    function has(list,id){return list.some(function(e){return e.id===id;});}
    function details(delta,w,p,j,y) {
        var n;
        if(delta>=-48 && delta<=-9){n=floor((delta+48)/7)+1;return {number:n,cycle:w===6?"lent-sunday":"lent-week",text:(w===6?"Неділя ":"Седмиця ")+["перша","друга","третя","четверта","п’ята","шоста"][n-1]+" Великого посту"};}
        if(delta===-8||delta===-7)return {cycle:"transition",text:delta===-8?"Лазарева субота":"Вербна неділя"};
        if(delta>=-6 && delta<0)return {cycle:"holy",text:"Страсна седмиця"};
        if(delta>=0 && delta<=6)return {cycle:"bright",text:"Світла седмиця"};
        if(delta>=7 && delta<=49){
            n=floor((delta-1)/7)+1+(w===6?1:0);
            return {cycle:w===6?"paschal-sunday":"paschal-week",number:n,text:(w===6?"Неділя ":"Седмиця ")+n+" після Пасхи"};
        }
        if(delta>=-70 && delta<-48){
            var phase=delta===-70?"Неділя про митаря і фарисея":delta<-63?"Седмиця після неділі про митаря і фарисея":delta===-63?"Неділя про блудного сина":delta<-56?"М’ясопусна седмиця":delta===-56?"Неділя м’ясопусна":delta===-49?"Неділя сиропусна":"Сирна седмиця";
            return {cycle:"prelent",text:phase};
        }
        if(j<p+50)p=pascha(y-1);
        n=w===6?floor((j-(p+49))/7):floor((j-(p+50))/7)+1;
        return {cycle:w===6?"pentecost-sunday":"pentecost-week",number:n,text:(w===6?"Неділя ":"Седмиця ")+n+" після П’ятидесятниці"};
    }
    function tone(j,y,delta,events) {
        if(delta>=0 && delta<=6)return {value:[1,2,3,4,5,6,8][delta],kind:"bright",label:"Пасхальний глас"};
        if(delta>=-8 && delta<0)return null;
        var p=pascha(y); if(j<p+7)p=pascha(y-1);
        return {value:mod(floor((j-p-7)/7),8)+1,kind:"ordinary",label:"Глас Октоїха"};
    }
    function fast(j,old,delta,w,events) {
        var md=old[1]*100+old[2],p=j-delta,fri=w===2||w===4;
        function result(type,label,degree,start){return {type:type,label:label,degree:degree||"",start:!!start};}
        if(md===106)return result("free","Богоявлення · посту немає","Посту немає");
        if(md>=1225||md<=104)return result("free","Святки","Посту немає");
        if(md===105||md===829||md===914)return result("fast","Одноденний піст","Їжа з олією");
        if(delta>=0&&delta<=6||delta>=49&&delta<=55||delta>=-69&&delta<=-63)return result("free","Суцільна седмиця","Посту немає");
        if(delta>=-55&&delta<=-49)return result("cheese","Сирна седмиця","Без м’яса");
        var label="",start=false,degree="";
        if(delta>=-48&&delta<0){label=delta>=-6?"Страсна седмиця":delta===-8?"Лазарева субота":delta===-7?"Вербна неділя":"Великий піст";start=delta===-48;
            if(delta===-7 || md===325&&delta<-6)degree="Дозволяється риба";
        } else if(md>=801&&md<=814){label="Успенський піст";start=md===801;if(md===806)degree="Дозволяється риба";}
        else if(md>=1115 && md<=1224){label="Різдвяний піст";start=md===1115;if(md===1224)degree="Їжа з олією";}
        else if(delta>=57 && j<fixedJdn(old[0],6,29)){label="Петрів піст";start=delta===57;}
        else if(fri){label=w===2?"Пісна середа":"Пісна п’ятниця";
            if(delta>6&&delta<49||[202,806,908,1001,1121,815,624,629,508,926].indexOf(md)!==-1)degree="Дозволяється риба";
        }
        return label?result("fast",label,degree,start):result("ordinary","Посту немає","Посту немає");
    }
    function notes(events,old,delta) {
        var out=[];
        if(has(events,"annunciation")){
            if(delta===0)out.push("Киріопасха. Благовіщення і Пасха святкуються разом.");
            else if(delta>=-6&&delta<0)out.push("Благовіщення припадає на Страсну седмицю. Передсвята і післясвята немає (календар УПЦ КП, PDF 27).");
            else if(delta>=-48&&delta<0)out.push("Поєднуються служби Благовіщення і Тріоді.");
        }
        if(events.some(function(e){return e.type==="memorial";}) && events.some(function(e){return !!e.rank;}))
            out.push("Пам’ять дня збережено. Порядок поминальної служби при цьому збігу потребує звірки з річними богослужбовими вказівками.");
        if(delta>=-48&&delta<=-9){
            var w=mod(pascha(old[0])+delta,7);
            if((w===2||w===4) && !has(events,"annunciation"))out.push("За звичайним порядком седмиці — Літургія Ранішосвячених Дарів.");
        }
        return out;
    }
    function getNames(subjects) {
        var seen={},result=[];
        subjects.forEach(function(s){
            if(s.type!=="saint")return;
            var label=s.title.split(/, (?:матері|батька|сина|дочки|дружини) /)[0];
            var tokens=normalize(label).split(/[^а-яіїєґ]+/);
            tokens.forEach(function(t){var n=nameForms[t] || (s.rule && nameIndex[t]);if(n&&!seen[n.name]){seen[n.name]=1;result.push(n.name);}});
        });
        return result;
    }
    function quote(j){var q=data.quotes||[];return q.length?q[mod(j-2451545,q.length)]:null;}
    function localizedDay(row) {
        if(language!=="en")return row;
        var tr=data.localization||{}, labels=tr.labels||{}, en=tr.events||{};
        row.events=row.events.map(function(e){
            var copy={};Object.keys(e).forEach(function(k){copy[k]=e[k];});
            if(en[e.id])copy.title=en[e.id];
            else if(e.related&&en[e.related])copy.title=(e.id.indexOf("-fore")!==-1?"Forefeast of ":e.id.indexOf("-leave")!==-1?"Leavetaking of ":"Afterfeast of ")+en[e.related];
            return copy;
        });
        var catalogue=data["english-saints"]||{};
        row.saints=row.saints.map(function(entry){
            var title=catalogue[entry.id];if(!title)return entry;
            return {id:entry.id,title:title,original:entry.title,type:entry.type,page:entry.page,source:entry.source};
        });
        row.title=(row.events[0]||row.saints[0]||{title:"Church day"}).title;
        if(row.names)row.names=row.names.map(function(n){return (tr.nameDays||{})[n]||n;});
        if(row.fast){row.fast.label=labels[row.fast.label]||row.fast.label;row.fast.degree=labels[row.fast.degree]||row.fast.degree;}
        if(row.tone)row.tone.label=labels[row.tone.label]||row.tone.label;
        var week=row.week,n=week.number;
        if(week.cycle==="lent-sunday")week.text="Sunday "+n+" of Great Lent";
        else if(week.cycle==="lent-week")week.text="Week "+n+" of Great Lent";
        else if(week.cycle==="paschal-sunday")week.text="Sunday "+n+" of Pascha";
        else if(week.cycle==="paschal-week")week.text="Week "+n+" of Pascha";
        else if(week.cycle==="pentecost-sunday")week.text="Sunday "+n+" after Pentecost";
        else if(week.cycle==="pentecost-week")week.text="Week "+n+" after Pentecost";
        else week.text=labels[week.text]||week.text;
        if(row.quote&&data["english-scripture"]){var q=data["english-scripture"].quotes[row.quote.id];if(q)row.quote=q;}
        row.notes=row.notes.map(function(t){return labels[t]||t;});
        if(row.hymns)row.hymns.forEach(function(h){var match=row.events.filter(function(e){return e.title===h.event;});if(!match.length){Object.keys(en).some(function(id){var orig=(data.events||{}).events||[];for(var i=0;i<orig.length;i++)if(orig[i].id===id&&orig[i].title===h.event){h.event=en[id];return true;}return false;});}});
        if(row.lives)row.lives=row.lives.map(function(l){var v=(tr.lives||{})[l.id];if(v){Object.keys(v).forEach(function(k){l[k]=v[k];});}return l;});
        if(row.hymns)row.hymns=row.hymns.map(function(h){var id=h.id,v=(tr.hymns||{})[id];if(v){var copy={};Object.keys(h.hymn).forEach(function(k){copy[k]=h.hymn[k];});Object.keys(v).forEach(function(k){copy[k]=v[k];});h.hymn=copy;h.editorialEnglish=true;}return h;});
        return row;
    }
    function day(j,full) {
        var civil=parts(j,false),old=fixedParts(j),y=civil[0],p=pascha(y),delta=j-p,w=mod(j,7),ev=(years(y)[j]||[]).slice();
        var appointments=lookupPlan(j,old,civil);
        if(w===6 && appointments && delta<=-70 && delta>=-133 && appointments.some(function(id){
            var r=data.lectionary.readings[id];return r.service==="Літургія · Євангеліє" && !r.assignment && r.ref==="Лк. 19:1–10";
        }))
            ev.push({id:"zacchaeus",type:"weekday",title:"Неділя про Закхея",priority:31,source:"orthocal"});
        ev.sort(function(a,b){return a.priority-b.priority;});
        var subjects=saints(old),art=null;
        ev.some(function(e){art=e.icon;return !!art;});
        var row={jdn:j,civil:civil,old:old,key:key(old),weekday:w,week:details(delta,w,p,j,y),tone:tone(j,y,delta,ev),events:ev,saints:subjects,fast:fast(j,old,delta,w,ev),memorial:ev.some(function(e){return e.type==="memorial";}),great:ev.some(function(e){return !!e.rank;}),icon:art||"",notes:notes(ev,old,delta),title:(ev[0]||subjects[0]||{title:"Церковний день"}).title};
        if(full){row.names=getNames(subjects.concat(ev));row.quote=quote(j);
            if(style==="julian"&&!western&&data.reference2027)row.reference2027=data.reference2027[iso(civil)]||null;
            row.hymns=ev.filter(function(e){return (data.hymns||{})[e.id];}).map(function(e){return {id:e.id,event:e.title,hymn:data.hymns[e.id]};});
            row.lives=(data.lives||[]).filter(function(l){return l.dates.indexOf(row.key)!==-1 || subjects.some(function(s){return l.match.length>1 && l.match.every(function(m){return normalize(s.title).indexOf(normalize(m))!==-1;});});});
            row.lives=row.lives.map(function(l){
                var result={};Object.keys(l).forEach(function(k){result[k]=l[k];});
                var source=(data.sources||{})[l.source];result.credit=source?source[0]:"";return result;
            });
        }
        return localizedDay(row);
    }
    var alphabet="ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz0123456789+/";
    function planGroup(db,year,index) {
        var bytes=db.plans[mod(year-db.first,db.period)],byte=index*2,off=floor(byte/3)*4,shift=byte%3;
        function get(i){return alphabet.indexOf(bytes.charAt(i));}
        function at(n){var k=floor(n/3)*4,r=n%3;return r===0?(get(k)<<2)|(get(k+1)>>4):r===1?((get(k+1)&15)<<4)|(get(k+2)>>2):((get(k+2)&3)<<6)|get(k+3);}
        return at(byte)+256*at(byte+1);
    }
    function lookupPlan(j,old,civil) {
        if(western||!data.lectionary)return null;
        var db=style==="julian"?data.lectionary:data["modern-plans"];
        if(!db)return null;
        var y=style==="julian"?old[0]:civil[0];
        if(style!=="julian"&&(y<db.first||y>=db.end))return null;
        return db.groups[planGroup(db,y,j-jdn(y,1,1,style==="julian"))];
    }
    function readingRow(id) {
        var r=data.lectionary.readings[id], catalog=data["english-scripture"];
        if(language!=="en"||!catalog||!catalog.readings[id])return r;
        var en=catalog.readings[id],copy={};Object.keys(r).forEach(function(k){copy[k]=r[k];});
        copy.ref=en[0];copy.service=en[1];copy.occasion=en[2];copy.numberLabel=r.number?"Pericope "+r.number:"";
        return copy;
    }
    function readings(j) {
        var old=fixedParts(j),civil=parts(j,false),archive=style==="julian"&&!western?(data.source2018||{})[iso(civil)]:null;
        var known=(data.localization||{}).readings||{}, eventReadings=(years(civil[0])[j]||[]).filter(function(e){return !!known[e.id];}).map(function(e){var k=known[e.id];return {id:e.id,title:language==="en"?((data.localization||{}).events||{})[e.id]||e.title:e.title,ref:language==="en"?k.ref.replace(/Гал\./g,"Gal.").replace(/Мф\./g,"Matt.").replace(/Тит\./g,"Titus").replace(/Євр\./g,"Heb.").replace(/Лк\./g,"Luke").replace(/Тим\./g,"Tim.").replace(/Кор\./g,"Cor.").replace(/Рим\./g,"Rom.").replace(/Ін\./g,"John").replace(/Мк\./g,"Mark").replace(/Флп\./g,"Phil.").replace(/Діян\./g,"Acts").replace(/Пет\./g,"Pet."):k.ref,page:k.page,date:k.date};});
        var group=lookupPlan(j,old,civil);
        return {archive:archive||null,selected:eventReadings,rows:group?group.map(readingRow):[],unverifiedStyle:!group&&(style!=="julian"||western)};
    }
    function search(y,q,cat) {
        if(searchYear!==y){
            searchRows=[];
            for(var j=jdn(y,1,1,false),end=jdn(y+1,1,1,false);j<end;j++){
                var d=day(j,false);
                d.events.concat(d.saints).forEach(function(r){
                    var translated=(data["english-saints"]||{})[r.id]||((data.localization||{}).events||{})[r.id]||"";
                    var t=normalize([r.title,r.original||"",translated].join(" "));
                    searchRows.push({jdn:d.jdn,id:r.id,title:r.title,type:r.type,defaultRow:!!r.rule,text:t,words:t.split(/[^a-zа-яіїєґ]+/)});
                });
            }
            searchYear=y;
        }
        q=normalize(q);
        var terms=q?q.split(" "):[], name=nameIndex[q], forms=name?name.forms.map(normalize):[];
        return searchRows.filter(function(r){
            if(cat==="feast" && ["feast","cycle","eve","weekday"].indexOf(r.type)===-1)return false;
            if(cat && cat!=="feast" && cat!==r.type)return false;
            if(!q && !cat && !r.defaultRow)return false;
            return terms.every(function(t){return r.text.indexOf(t)!==-1;}) ||
                (r.type==="saint" && forms.some(function(t){return r.words.indexOf(t)!==-1;}));
        }).map(function(r){return {jdn:r.jdn,title:r.title,id:r.id,type:r.type};});
    }
    function passage(r,books,englishCache) {
        if(!r.ranges.length)return "";
        var lines=[];
        for(var i=0;i<r.ranges.length;i++){
            var span=r.ranges[i],book=books[span[0]+(englishCache?"@en":"")],start=span[1],end=span[2];
            if(!book || end<start)return "";
            for(var ch=floor(start/1000);ch<=floor(end/1000);ch++){
                var chapter=book[ch];
                if(!chapter)return "";
                var first=ch===floor(start/1000)?start%1000:1;
                var last=ch===floor(end/1000)?end%1000:Math.max.apply(null,Object.keys(chapter).map(Number));
                for(var v=first;v<=last;v++){
                    if(!chapter[v])return "";
                    lines.push(ch+":"+v+"  "+chapter[v]);
                }
            }
        }
        return lines.join("\n");
    }
    function notify(j,types) {
        var d=day(j,true),out=[];
        if(types.indexOf("day")!==-1)out.push(d.title);
        if(types.indexOf("great")!==-1 && d.great && out.indexOf(d.title)===-1)out.push(d.title);
        if(types.indexOf("fast")!==-1 && d.fast.start)out.push(d.fast.label);
        if(types.indexOf("memorial")!==-1 && d.memorial)d.events.forEach(function(e){if(e.type==="memorial"&&out.indexOf(e.title)===-1)out.push(e.title);});
        if(types.indexOf("names")!==-1 && d.names.length)out.push((language==="en"?"Name days: ":"Іменини: ")+d.names.join(", "));
        if(types.indexOf("quote")!==-1 && d.quote)out.push(d.quote.text+" — "+d.quote.by);
        return out.join("\n");
    }
    var api={configure:configure,fixedJdn:fixedJdn,fixedParts:fixedParts,passage:passage,install:install,data:data,jdn:jdn,parts:parts,iso:iso,key:key,mod:mod,pascha:pascha,table:table,day:day,readingRow:readingRow,observed:observed,readings:readings,search:search,notify:notify,normalize:normalize,ruleDate:ruleDate,getNames:getNames,planGroup:planGroup};
    root.CalendarBook=api;
    root.calendarDispatch=function(op,j,arg){
        if(op==="configure"){var cfg=JSON.parse(arg);return JSON.stringify(configure(cfg[0],cfg[1],cfg[2]));}
        if(op==="day")return JSON.stringify(day(j,!!arg));
        if(op==="readings")return JSON.stringify(readings(j));
        if(op==="passage")return JSON.stringify(passage(data.lectionary.readings[j],data,language==="en"));
        if(op==="notify")return JSON.stringify(notify(j,String(arg).split(",")));
        if(op==="search"){var opts=JSON.parse(arg);return JSON.stringify(search(j,opts[0],opts[1]));}
        return JSON.stringify(table(j));
    };
    if(typeof module!=="undefined" && module.exports)module.exports=api;
}(this));
