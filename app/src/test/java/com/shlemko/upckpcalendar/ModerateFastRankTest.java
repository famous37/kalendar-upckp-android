package com.shlemko.upckpcalendar;
import org.junit.Test;
import static org.junit.Assert.*;
public class ModerateFastRankTest {
    @Test public void allWeekdaysAndRanks(){
        for(int w=0;w<7;w++){
            for(ServiceRank.Rank rank:ServiceRank.Rank.values()){
                TypikonRules.FastDegree expected=w>=5||rank.vigil||rank.doxology&&(w==1||w==3)?TypikonRules.FastDegree.FISH:
                    rank.doxology||w==1||w==3?TypikonRules.FastDegree.OIL:TypikonRules.FastDegree.STRICT;
                assertEquals(expected,TypikonRules.moderateFastDegree(w,rank,false));
            }
            assertEquals(TypikonRules.FastDegree.FISH,TypikonRules.moderateFastDegree(w,null,true));
            assertEquals(w>=5?TypikonRules.FastDegree.FISH:w==1||w==3?TypikonRules.FastDegree.OIL:TypikonRules.FastDegree.STRICT,TypikonRules.moderateFastDegree(w,null,false));
        }
    }
}
