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
            case -70: return "publican_pharisee";
            case -63: return "prodigal_son";
            case -56: return "last_judgment_sinai";
            case -49: return "expulsion_eden_florence";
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
            case 21: return "healing_bethesda";
            case 24: return "mid_pentecost";
            case 35: return "healing_man_born_blind";
            case 28: return "photina_samaritan";
            case -8: return "lazarus_raising";
            case -7: return "palm";
            case -6: return "cursing_fig_tree_roslin";
            case -5: return "ten_virgins_millais";
            case -4: return "judas_thirty_silver_planpinet";
            case 0: return "pascha";
            case 39: return "ascension";
            case 42: return "nicaea_first_council";
            case 49: return "pentecost";
            case 56: return "all_saints";
        }
        return null;
    }
    static String fixedForDate(ChurchDate date) {
        switch (date.old[1] * 100 + date.old[2]) {
            case 1103: return "acepsimas_joseph_aithalas";
            case 420: return "anastasius_antioch";
            case 418: return "cosmas_auxentius";
            case 331: return "hypatius_gangra";
            case 329: return "mark_arethusa";
            case 328: return "eustratius_kyiv_caves";
            case 327: return "john_egypt_clairvoyant";
            case 324: return "james_confessor_march24";
            case 323: return "nikon_kyiv_caves";
            case 321: return "thomas_constantinople";
            case 319: return "chrysanthus_daria";
            case 316: return "sabinus_martyr";
            case 315: return "nicander_martyr";
            case 310: return "quadratus_nicomedia";
            case 307: return "basil_ephrem_cherson";
            case 222: return "maurice_martyr";
            case 1228: return "nicanor_deacon";
            case 220: return "leo_catania";
            case 216: return "pamphilus_caesarea";
            case 123: return "clement_ancyra";
            case 507: return "nilus_sora";
            case 913: return "cornelius_centurion";
            case 302: return "arsenius_tver";
            case 229: return "john_cassian";
            case 215: return "onesimus_apostle";
            case 113: return "hermylus_stratonicus";
            case 1127: return "theotokos_sign_novgorod";
            case 306: return "czestochowa_historical_copy";
            case 529: return "nicaea_first_council";
            case 607: return "theodotus_ancyra";
            
            
            
            
            case 101: return "circumcision";
            case 902: return "theodosius_caves";
            
            
            case 905: return "zechariah_baptist_father";
            case 906: return "michael_chonae";
            
            case 909: return "joachim_anna";
            case 910: return "menodora_metrodora_nymphodora";
            
            
            
            case 917: return "sophia_faith_hope_love";
            
            case 919: return "trophimus_sabbatius_dorymedon";
            case 920: return "eustathius_placidas_family";
            
            
            case 923: return "conception_john_baptist";
            
            
            case 928: return "chariton_confessor";
            case 929: return "cyriacus_anchorite";
            case 930: return "gregory_illuminator";
            case 1002: return "cyprian_justina";
            
            
            case 1005: return "damian_kyiv_caves";
            case 1007: return "sergius_bacchus";
            
            
            case 1010: return "eulampius_eulampia";
            
            case 1012: return "probus_tarachus_andronicus";
            case 1013: return "carpus_papylus";
            case 1014: return "nazarius_companions";
            
            
            
            
            
            
            
            
            case 1025: return "marcian_martyrius";
            case 1027: return "nestor_chronicler";
            
            case 1030: return "zenobius_zenobia";
            case 1031: return "spyridon_nicodemus_caves";
            case 1101: return "cosmas_damian_asia";
            case 1102: return "acindynus_pegasius";
            case 1104: return "joannicius_great";
            case 1105: return "galacteon_episteme";
            
            
            case 1109: return "onesiphorus_porphyrius";
            
            
            
            case 1115: return "gurias_samonas_abibus";
            
            
            
            
            
            
            
            
            
            
            
            
            
            
            case 1209: return "conception_theotokos";
            
            case 1211: return "nikon_dry_kyiv_caves";
            case 1213: return "eustratius_companions";
            case 1214: return "thyrsus_leucius";
            
            
            case 1217: return "three_holy_youths";
            
            
            
            
            case 1223: return "ten_martyrs_crete";
            
            case 1226: return "synaxis_theotokos";
            case 1229: return "mark_theophilus_john_caves";
            
            
            
            
            
            
            
            
            
            
            
            case 710: return "anthony_theodosius_chernihiv";
            
            
            
            
            
            
            
            
            case 723: return "pochaiv_theotokos_vetka";
            
            case 728: return "nicanor_deacon";
            
            case 730: return "andronicus_apostle";
            
            case 801: return "procession_cross";
            
            case 803: return "isaac_dalmatius_faustus";
            case 804: return "seven_sleepers";
            
            
            
            
            
            
            
            case 814: return "micah_prophet";
            
            case 818: return "florus_laurus";
            
            
            
            
            
            
            
            case 826: return "adrian_natalia";
            
            case 828: return "job_pochaiv";
            case 830: return "three_constantinople_patriarchs";
            case 831: return "cincture_theotokos";
            case 501: return "jeremiah";
            case 503: return "theodosius_caves";
            
            
            case 506: return "job_pochaiv";
            
            
            case 513: return "glyceria";
            
            
            case 516: return "theodore_sanctified";
            case 517: return "andronicus_apostle";
            case 518: return "theodotus_ancyra";
            case 519: return "patricius_prusa";
            case 520: return "thalelaeus";
            case 521: return "constantine_helena";
            
            
            case 524: return "nicetas_stolpnik";
            case 526: return "carpus_apostle";
            
            
            
            case 531: return "hermias_comana";
            case 601: return "agapitus_kyiv_caves";
            
            case 604: return "metrophanes_constantinople";
            case 605: return "dorotheus_tyre";
            
            
            
            case 611: return "bartholomew_barnabas";
            
            
            case 615: return "amos_prophet";
            case 616: return "tikhon_amathus";
            case 617: return "manuel_sabel_ismael";
            
            case 619: return "jude_apostle";
            
            
            
            
            case 625: return "febronia_nisibis";
            case 626: return "david_thessalonica";
            
            
            case 402: return "titus_wonderworker";
            case 403: return "nicetas_medikion";
            
            case 405: return "agathopodes_theodulus";
            case 406: return "eutychios_constantinople";
            case 407: return "george_mytilene";
            
            case 409: return "eupsychius";
            case 410: return "terence_pompeius";
            
            
            
            
            case 415: return "aristarchus_pudens_trophimus";
            case 416: return "agape_irene_chionia";
            
            
            
            
            case 424: return "sabbas_stratelates";
            
            
            case 428: return "jason_sosipater";
            case 429: return "nine_cyzicus";
            case 430: return "james_zebedee";
            
            case 313: return "nikephoros_constantinople";
            case 602: return "nikephoros_constantinople";
            case 317: return "alexius_rome";
            case 320: return "photina_samaritan";
            case 209: return "innocent_irkutsk";
            case 1126: return "innocent_irkutsk";
            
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
            case 205: return "theodosius_chernihiv";
            case 206: return "photios";
            case 207: return "luke_steiris";
            case 211: return "blaise";
            case 212: return "iveron";
            case 218: return "leo_great";
            case 223: return "polycarp";
            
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
