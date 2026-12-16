package com.shlemko.upckpcalendar;

/** Only show works depicting the actual commemoration of the selected day. */
final class FeastIcon {
    private FeastIcon() {}
    static String forDate(ChurchDate date) {
        String movable=movableForDate(date);
        return movable!=null?movable:fixedForDate(date);
    }
    static String movableForDate(ChurchDate date) {
        int delta = date.jdn - date.calendarStyle.pascha(date.civil[0]);
        switch (delta) {
            case -43: return "theodore_tiron";
            case -42: return "triumph_orthodoxy";
            case -21: return "john_climacus";
            case -14: return "mary_egypt";
            case -35: return "gregory_palamas";
            case -15: return "akathist";
            case -3: return "last_supper";
            case -2: return "crucifixion";
            case -1: return "lamentation";
            case 7: return "thomas_sunday";
            case 14: return "myrrhbearers";
            case 28: return "photina_samaritan";
            case -8: return "lazarus_raising";
            case -7: return "palm";
            case 0: return "pascha";
            case 39: return "ascension";
            case 49: return "pentecost";
            case 56: return "all_saints";
        }
        return null;
    }
    static String fixedForDate(ChurchDate date) {
        switch (date.old[1] * 100 + date.old[2]) {
            case 101: return "circumcision";
            case 301: return "eudokia_heliopolis";
            case 313: return "nikephoros_constantinople";
            case 602: return "nikephoros_constantinople";
            case 317: return "alexius_rome";
            case 320: return "photina_samaritan";
            case 209: return "innocent_irkutsk";
            case 1126: return "innocent_irkutsk";
            case 221: return "eustathius_antioch";
            case 311: return "sophronius_jerusalem";
            case 314: return "feodorovskaya";
            case 816: return "feodorovskaya";
            case 308: return "kursk_root";
            case 213: return "simeon_myrrhstreaming";
            case 304: return "gerasimus_jordan";
            case 312: return "gregory_dialogist";
            case 318: return "cyril_jerusalem";
            case 226: return "porphyry_gaza";
            case 203: return "simeon_anna";
            case 205: return "agatha";
            case 206: return "photios";
            case 207: return "luke_steiris";
            case 211: return "blaise";
            case 212: return "iveron";
            case 218: return "leo_great";
            case 223: return "polycarp";
            case 225: return "tarasios";
            case 122: return "timothy_apostle";
            case 201: return "tryphon";
            case 204: return "isidore_pelusium";
            case 210: return "charalambos";
            case 214: return "cyril_methodius";
            case 224: return "john";
            case 227: return "basil_procopius";
            case 228: return "basil_procopius";
            case 525: return "john";
            case 103: return "malachi";
            case 104: return "james_just";
            case 105: return "syncletica";
            case 108: return "domnica";
            case 111: return "theodosius_cenobiarch";
            case 114: return "nino";
            case 115: return "paul_thebes";
            case 116: return "peter_chains";
            case 119: return "macarius_great";
            case 121: return "maximus_confessor";
            case 124: return "xenia_rome";
            case 126: return "xenophon_family";
            case 131: return "cyrus_john";
            case 628: return "cyrus_john";
            case 813: return "maximus_confessor";
            case 102: return "seraphim_sarov";
            case 107: return "john";
            case 110: return "gregory_nyssa";
            case 112: return "tatiana";
            case 127: return "chrysostom";
            case 128: return "ephrem_syrian";
            case 129: return "ignatius_antioch";
            case 502: return "boris_gleb";
            case 509: return "nicholas";
            case 719: return "seraphim_sarov";
            case 915: return "stephen";
            case 1220: return "ignatius_antioch";
            case 711: return "olga";
            case 829: return "beheading_john";
            case 1204: return "barbara";
            case 117: return "anthony_great";
            case 217: return "theodore_tiron";
            case 612: return "onuphrius_great";
            case 1205: return "sabbas_sanctified";
            case 508: case 926: return "john_theologian";
            case 1026: return "demetrius";
            case 1124: return "mercurius";
            case 726: return "paraskeva_rome";
            case 1113: return "chrysostom";
            case 901: return "simeon_stylites";
            case 401: return "mary_egypt";
            case 727: return "panteleimon";
            case 1212: return "spyridon";
            case 118: return "athanasius_cyril";
            case 130: return "three_hierarchs";
            case 1130: return "andrew";
            case 125: return "gregory_theologian";
            case 1108: return "archangel_michael";
            case 1227: return "stephen";
            case 425: return "mark_evangelist";
            case 1018: return "luke_evangelist";
            case 1114: return "gregory_palamas";
            case 1116: return "matthew_evangelist";
            case 1028: return "paraskeva_iconium";
            case 720: return "elijah";
            case 1001: return "pokrov";
            case 1006: return "thomas_apostle";
            case 1023: return "james_just";
            case 208: case 608: return "theodore_stratelates";
            case 330: return "john_climacus";
            case 120: return "euthymius_great";
            case 309: return "forty_martyrs";
            case 326: case 713: return "gabriel";
            case 511: return "cyril_methodius";
            case 724: return "boris_gleb";
            case 925: return "sergius_radonezh";
            // No generic group portraits or references to unbundled works.
            // Days without their own verified icon use the existing small cross.
            case 106: return "baptism";
            case 202: return "meeting";
            case 325: return "annunciation";
            case 423: return "george";
            case 624: return "john";
            case 629: return "peter_paul";
            case 630: return "apostles";
            case 806: return "transfiguration";
            case 815: return "dormition";
            case 908: return "nativity_mary";
            case 914: return "cross";
            case 1121: return "presentation";
            case 1206: return "nicholas";
            case 1225: return "nativity";
            default: return null;
        }
    }
}
