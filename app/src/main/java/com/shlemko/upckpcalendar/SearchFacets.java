package com.shlemko.upckpcalendar;

/** Search only documented service ranks and explicit fasting degrees. */
final class SearchFacets {
    static int rank(int j,CalendarStyle style){
        if(style==CalendarStyle.GREGORIAN)return 0;
        ServiceRank.Rank r=ServiceRank.serviceRank(j,style);
        return r==null?0:r.ordinal()+1;
    }
    static int fasting(int j,CalendarStyle style){
        if(style==CalendarStyle.GREGORIAN)return 0;
        switch(TypikonRules.fastingDegree(j,style)){
            case FREE:return 1;
            case CHEESE:return 2;
            case FISH:return 3;
            case OIL:return 4;
            case ROE:return 5;
            case DRY:return 6;
            case COOKED_NO_OIL:return 7;
            case STRICT:case HOLY_SATURDAY:return 8;
            default:return 0;
        }
    }
    private SearchFacets(){}
}
