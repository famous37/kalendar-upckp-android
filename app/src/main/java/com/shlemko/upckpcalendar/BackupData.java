package com.shlemko.upckpcalendar;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.regex.Pattern;

/** Version 1 records can be merged independently of optional version 2 preferences. */
final class BackupData {
    static final String FORMAT="upckp-calendar";
    static final int VERSION=2;
    static final int MAX_BYTES=2097152, MAX_KEYS=512;
    private static final Pattern DATE=Pattern.compile("[0-9]{1,2}-[0-9]{1,2}");
    private static final Pattern PASCHA=Pattern.compile("pascha:(?:canon|-?(?:0|[1-9][0-9]?))");
    private static final Pattern ID=Pattern.compile("[A-Za-z0-9_-]{1,80}");
    static final String[] STYLES={"julian","revised","gregorian"};

    final List<PersonalEntry> entries;
    final Set<String> favourites;
    final BackupOptions options;
    BackupData(List<PersonalEntry> records,java.util.Collection<String> keys){this(records,keys,null);}
    BackupData(List<PersonalEntry> records,java.util.Collection<String> keys,BackupOptions options){
        this.options=options;
        if(records.size()>PersonalEntry.LIMIT||keys.size()>MAX_KEYS)throw new IllegalArgumentException();
        HashSet<String> ids=new HashSet<>();
        for(PersonalEntry p:records){
            if(!ID.matcher(p.id).matches()||!ids.add(p.id)||!text(p.name)||!text(p.saint))throw new IllegalArgumentException();
        }
        entries=new ArrayList<>(records);
        favourites=new LinkedHashSet<>();
        for(String key:keys)favourites.add(normalise(key));
    }
    private static boolean text(String value){
        for(int i=0;i<value.length();){
            int cp=value.codePointAt(i);
            if((cp<32&&cp!=9&&cp!=10&&cp!=13)||(cp>=0xd800&&cp<=0xdfff)||cp==127)return false;
            i+=Character.charCount(cp);
        }
        return true;
    }
    static String normalise(String key){
        if(PASCHA.matcher(key).matches()){
            if(key.equals("pascha:canon"))return key;
            int n=Integer.parseInt(key.substring(7));
            if(n>=-77&&n<=63)return "pascha:"+n;
        }else if(DATE.matcher(key).matches()){
            String[] parts=key.split("-");
            int m=Integer.parseInt(parts[0]),d=Integer.parseInt(parts[1]);
            if(m>=1&&m<=12&&d>=1&&d<=CalendarStyle.GREGORIAN.daysInMonth(2000,m))
                return String.format(Locale.ROOT,"%02d-%02d",m,d);
        }
        throw new IllegalArgumentException();
    }
    private static List<?> content(PersonalEntry p){
        return Arrays.asList(p.type,p.name,p.saint,p.jdn,p.style);
    }
    static final class Merge {
        final BackupData combined;
        final int added,bookmarks,conflicts,duplicates;
        Merge(BackupData local,BackupData incoming){
            HashMap<String,List<?>> byId=new HashMap<>();
            Set<List<?>> known=new HashSet<>();
            List<PersonalEntry> list=new ArrayList<>(local.entries);
            for(PersonalEntry p:list){
                List<?> fields=content(p);known.add(fields);byId.put(p.id,fields);
            }
            int changed=0,repeated=0;
            for(PersonalEntry p:incoming.entries){
                List<?> fields=content(p);
                if(byId.containsKey(p.id)&&!byId.get(p.id).equals(fields)){changed++;continue;}
                if(!known.add(fields)){repeated++;continue;}
                list.add(p);
            }
            Set<String> keys=new LinkedHashSet<>(local.favourites);
            keys.addAll(incoming.favourites);
            combined=new BackupData(list,keys);
            added=list.size()-local.entries.size();
            bookmarks=keys.size()-local.favourites.size();
            conflicts=changed;
            duplicates=repeated;
        }
    }
}
