package com.shlemko.upckpcalendar;

/** Verified corrections and presentation normalization; source JSON stays intact. */
public final class TextCorrections {
    private TextCorrections(){}
    public static String display(String text){
        return text==null?"":text.replace('i','і');
    }
    public static String saints(int julianMonth,int julianDay,String original){
        if(original==null)return "";
        String result=original;
        if(julianMonth==8&&julianDay==2){
            result=result.replace("архидияк;Стефана","архідиякона Стефана");
        }
        result=display(result);
        // Fixed commemorations witnessed by the 2019 UOC-KP calendar and
        // the bundled English table. Never rewrite the underlying editions.
        switch (julianMonth*100+julianDay) {
            case 307:
                if (!result.contains("Споручниця грішних"))
                    result+=";Ікони Божої Матері «Споручниця грішних»";
                break;
            case 403:
                if (!result.contains("Нев’янучий цвіт"))
                    result+=";Ікони Божої Матері «Нев’янучий цвіт»";
                break;
            case 316:
                // UOC-KP annual editions: 2018 PDF p. 25 and 2019 PDF p. 29.
                result=result.replace("Юліана Аназаврського (305)", "Юліана Аназаврського (305–311)");
                break;
            case 419:
                result=result.replace("Антиохії Писидій ської","Антіохії Пісідійської");
                break;
            case 630:
                if (!result.contains("Волинської"))
                    result=result.replace("Баликінської (1711)", "Волинської (ХХ ст.), Баликінської (1711)");
                break;
            case 908:
                if (!result.contains("Кам’янка-Струмилової"))
                    result=result.replace("Холмської, Курської “Знамення” (1295);Почаївської (1559), Ліснінської та Домницької (1696)",
                            "Курської «Знамення» (1295), Почаївської (1559), Домницької (1696), Холмської, Ліснинської та Кам’янка-Струмилової (XVII)");
                break;
            case 1013:
                if (!result.contains("Семиозерної"))
                    result+=";Семиозерної ікони Божої Матері (ХVІІ)";
                break;
            case 1119:
                // Join the name divided at the end of a printed line.
                result=result.replace("Прп. Вар лаама та Іоасафа", "Прп. Варлаама та Іоасафа");
                break;
        }
        return result;
    }
}
