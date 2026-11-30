package com.shlemko.upckpcalendar;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

final class CalendarIndex {
    final int year;
    final Edition edition;
    CalendarIndex(Edition edition,int year){this.edition=edition;this.year=year;}
    List<Result> find(String q,String category){
        org.json.JSONArray hits=edition.search(year,q,category);
        ArrayList<Result> rows=new ArrayList<>(hits.length());
        for(int i=0;i<hits.length();i++){org.json.JSONObject r=hits.optJSONObject(i);rows.add(new Result(new ChurchDate(r.optInt("jdn")),r.optString("title")));}
        return rows;
    }
    static final class Result {
        final ChurchDate date;
        final String label;
        Result(ChurchDate date, String label) { this.date = date; this.label = label; }
    }
}
