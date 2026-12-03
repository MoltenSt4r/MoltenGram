package com.exteragram.messenger.utils;

import android.text.TextUtils;

import java.util.HashMap;
import java.util.Locale;
import java.util.Map;

/**
 * Local ITU-T calling-code to country (ISO code, localized name, flag emoji) helper.
 * No external API or network calls.
 */
public final class PhoneCountryInfo {

    public static final class Country {
        public final String isoCode;
        public final String name;
        public final String flag;

        public Country(String isoCode, String name, String flag) {
            this.isoCode = isoCode;
            this.name = name;
            this.flag = flag;
        }
    }

    private static final Map<String, String> PREFIX_TO_ISO = new HashMap<>();

    static {
        // 1-digit
        PREFIX_TO_ISO.put("1", "US");
        PREFIX_TO_ISO.put("7", "RU");

        // 2-digit
        PREFIX_TO_ISO.put("20", "EG");
        PREFIX_TO_ISO.put("27", "ZA");
        PREFIX_TO_ISO.put("30", "GR");
        PREFIX_TO_ISO.put("31", "NL");
        PREFIX_TO_ISO.put("32", "BE");
        PREFIX_TO_ISO.put("33", "FR");
        PREFIX_TO_ISO.put("34", "ES");
        PREFIX_TO_ISO.put("36", "HU");
        PREFIX_TO_ISO.put("39", "IT");
        PREFIX_TO_ISO.put("40", "RO");
        PREFIX_TO_ISO.put("41", "CH");
        PREFIX_TO_ISO.put("43", "AT");
        PREFIX_TO_ISO.put("44", "GB");
        PREFIX_TO_ISO.put("45", "DK");
        PREFIX_TO_ISO.put("46", "SE");
        PREFIX_TO_ISO.put("47", "NO");
        PREFIX_TO_ISO.put("48", "PL");
        PREFIX_TO_ISO.put("49", "DE");
        PREFIX_TO_ISO.put("51", "PE");
        PREFIX_TO_ISO.put("52", "MX");
        PREFIX_TO_ISO.put("53", "CU");
        PREFIX_TO_ISO.put("54", "AR");
        PREFIX_TO_ISO.put("55", "BR");
        PREFIX_TO_ISO.put("56", "CL");
        PREFIX_TO_ISO.put("57", "CO");
        PREFIX_TO_ISO.put("58", "VE");
        PREFIX_TO_ISO.put("60", "MY");
        PREFIX_TO_ISO.put("61", "AU");
        PREFIX_TO_ISO.put("62", "ID");
        PREFIX_TO_ISO.put("63", "PH");
        PREFIX_TO_ISO.put("64", "NZ");
        PREFIX_TO_ISO.put("65", "SG");
        PREFIX_TO_ISO.put("66", "TH");
        PREFIX_TO_ISO.put("81", "JP");
        PREFIX_TO_ISO.put("82", "KR");
        PREFIX_TO_ISO.put("84", "VN");
        PREFIX_TO_ISO.put("86", "CN");
        PREFIX_TO_ISO.put("90", "TR");
        PREFIX_TO_ISO.put("91", "IN");
        PREFIX_TO_ISO.put("92", "PK");
        PREFIX_TO_ISO.put("93", "AF");
        PREFIX_TO_ISO.put("94", "LK");
        PREFIX_TO_ISO.put("95", "MM");
        PREFIX_TO_ISO.put("98", "IR");

        // 2-digit Kazakhstan sub-prefixes under +7
        PREFIX_TO_ISO.put("76", "KZ");
        PREFIX_TO_ISO.put("77", "KZ");

        // 3-digit
        PREFIX_TO_ISO.put("211", "SS");
        PREFIX_TO_ISO.put("212", "MA");
        PREFIX_TO_ISO.put("213", "DZ");
        PREFIX_TO_ISO.put("216", "TN");
        PREFIX_TO_ISO.put("218", "LY");
        PREFIX_TO_ISO.put("220", "GM");
        PREFIX_TO_ISO.put("221", "SN");
        PREFIX_TO_ISO.put("222", "MR");
        PREFIX_TO_ISO.put("223", "ML");
        PREFIX_TO_ISO.put("224", "GN");
        PREFIX_TO_ISO.put("225", "CI");
        PREFIX_TO_ISO.put("226", "BF");
        PREFIX_TO_ISO.put("227", "NE");
        PREFIX_TO_ISO.put("228", "TG");
        PREFIX_TO_ISO.put("229", "BJ");
        PREFIX_TO_ISO.put("230", "MU");
        PREFIX_TO_ISO.put("231", "LR");
        PREFIX_TO_ISO.put("232", "SL");
        PREFIX_TO_ISO.put("233", "GH");
        PREFIX_TO_ISO.put("234", "NG");
        PREFIX_TO_ISO.put("235", "TD");
        PREFIX_TO_ISO.put("236", "CF");
        PREFIX_TO_ISO.put("237", "CM");
        PREFIX_TO_ISO.put("238", "CV");
        PREFIX_TO_ISO.put("239", "ST");
        PREFIX_TO_ISO.put("240", "GQ");
        PREFIX_TO_ISO.put("241", "GA");
        PREFIX_TO_ISO.put("242", "CG");
        PREFIX_TO_ISO.put("243", "CD");
        PREFIX_TO_ISO.put("244", "AO");
        PREFIX_TO_ISO.put("245", "GW");
        PREFIX_TO_ISO.put("248", "SC");
        PREFIX_TO_ISO.put("249", "SD");
        PREFIX_TO_ISO.put("250", "RW");
        PREFIX_TO_ISO.put("251", "ET");
        PREFIX_TO_ISO.put("252", "SO");
        PREFIX_TO_ISO.put("253", "DJ");
        PREFIX_TO_ISO.put("254", "KE");
        PREFIX_TO_ISO.put("255", "TZ");
        PREFIX_TO_ISO.put("256", "UG");
        PREFIX_TO_ISO.put("257", "BI");
        PREFIX_TO_ISO.put("258", "MZ");
        PREFIX_TO_ISO.put("260", "ZM");
        PREFIX_TO_ISO.put("261", "MG");
        PREFIX_TO_ISO.put("262", "RE");
        PREFIX_TO_ISO.put("263", "ZW");
        PREFIX_TO_ISO.put("264", "NA");
        PREFIX_TO_ISO.put("265", "MW");
        PREFIX_TO_ISO.put("266", "LS");
        PREFIX_TO_ISO.put("267", "BW");
        PREFIX_TO_ISO.put("268", "SZ");
        PREFIX_TO_ISO.put("269", "KM");
        PREFIX_TO_ISO.put("291", "ER");
        PREFIX_TO_ISO.put("297", "AW");
        PREFIX_TO_ISO.put("298", "FO");
        PREFIX_TO_ISO.put("299", "GL");
        PREFIX_TO_ISO.put("350", "GI");
        PREFIX_TO_ISO.put("351", "PT");
        PREFIX_TO_ISO.put("352", "LU");
        PREFIX_TO_ISO.put("353", "IE");
        PREFIX_TO_ISO.put("354", "IS");
        PREFIX_TO_ISO.put("355", "AL");
        PREFIX_TO_ISO.put("356", "MT");
        PREFIX_TO_ISO.put("357", "CY");
        PREFIX_TO_ISO.put("358", "FI");
        PREFIX_TO_ISO.put("359", "BG");
        PREFIX_TO_ISO.put("370", "LT");
        PREFIX_TO_ISO.put("371", "LV");
        PREFIX_TO_ISO.put("372", "EE");
        PREFIX_TO_ISO.put("373", "MD");
        PREFIX_TO_ISO.put("374", "AM");
        PREFIX_TO_ISO.put("375", "BY");
        PREFIX_TO_ISO.put("376", "AD");
        PREFIX_TO_ISO.put("377", "MC");
        PREFIX_TO_ISO.put("378", "SM");
        PREFIX_TO_ISO.put("380", "UA");
        PREFIX_TO_ISO.put("381", "RS");
        PREFIX_TO_ISO.put("382", "ME");
        PREFIX_TO_ISO.put("383", "XK");
        PREFIX_TO_ISO.put("385", "HR");
        PREFIX_TO_ISO.put("386", "SI");
        PREFIX_TO_ISO.put("387", "BA");
        PREFIX_TO_ISO.put("389", "MK");
        PREFIX_TO_ISO.put("420", "CZ");
        PREFIX_TO_ISO.put("421", "SK");
        PREFIX_TO_ISO.put("423", "LI");
        PREFIX_TO_ISO.put("501", "BZ");
        PREFIX_TO_ISO.put("502", "GT");
        PREFIX_TO_ISO.put("503", "SV");
        PREFIX_TO_ISO.put("504", "HN");
        PREFIX_TO_ISO.put("505", "NI");
        PREFIX_TO_ISO.put("506", "CR");
        PREFIX_TO_ISO.put("507", "PA");
        PREFIX_TO_ISO.put("509", "HT");
        PREFIX_TO_ISO.put("591", "BO");
        PREFIX_TO_ISO.put("592", "GY");
        PREFIX_TO_ISO.put("593", "EC");
        PREFIX_TO_ISO.put("595", "PY");
        PREFIX_TO_ISO.put("597", "SR");
        PREFIX_TO_ISO.put("598", "UY");
        PREFIX_TO_ISO.put("670", "TL");
        PREFIX_TO_ISO.put("673", "BN");
        PREFIX_TO_ISO.put("674", "NR");
        PREFIX_TO_ISO.put("675", "PG");
        PREFIX_TO_ISO.put("676", "TO");
        PREFIX_TO_ISO.put("677", "SB");
        PREFIX_TO_ISO.put("678", "VU");
        PREFIX_TO_ISO.put("679", "FJ");
        PREFIX_TO_ISO.put("680", "PW");
        PREFIX_TO_ISO.put("685", "WS");
        PREFIX_TO_ISO.put("686", "KI");
        PREFIX_TO_ISO.put("688", "TV");
        PREFIX_TO_ISO.put("691", "FM");
        PREFIX_TO_ISO.put("692", "MH");
        PREFIX_TO_ISO.put("850", "KP");
        PREFIX_TO_ISO.put("852", "HK");
        PREFIX_TO_ISO.put("853", "MO");
        PREFIX_TO_ISO.put("855", "KH");
        PREFIX_TO_ISO.put("856", "LA");
        PREFIX_TO_ISO.put("880", "BD");
        PREFIX_TO_ISO.put("886", "TW");
        PREFIX_TO_ISO.put("960", "MV");
        PREFIX_TO_ISO.put("961", "LB");
        PREFIX_TO_ISO.put("962", "JO");
        PREFIX_TO_ISO.put("963", "SY");
        PREFIX_TO_ISO.put("964", "IQ");
        PREFIX_TO_ISO.put("965", "KW");
        PREFIX_TO_ISO.put("966", "SA");
        PREFIX_TO_ISO.put("967", "YE");
        PREFIX_TO_ISO.put("968", "OM");
        PREFIX_TO_ISO.put("970", "PS");
        PREFIX_TO_ISO.put("971", "AE");
        PREFIX_TO_ISO.put("972", "IL");
        PREFIX_TO_ISO.put("973", "BH");
        PREFIX_TO_ISO.put("974", "QA");
        PREFIX_TO_ISO.put("975", "BT");
        PREFIX_TO_ISO.put("976", "MN");
        PREFIX_TO_ISO.put("977", "NP");
        PREFIX_TO_ISO.put("992", "TJ");
        PREFIX_TO_ISO.put("993", "TM");
        PREFIX_TO_ISO.put("994", "AZ");
        PREFIX_TO_ISO.put("995", "GE");
        PREFIX_TO_ISO.put("996", "KG");
        PREFIX_TO_ISO.put("998", "UZ");
    }

    private PhoneCountryInfo() {
    }

    public static Country lookup(String rawPhone) {
        if (TextUtils.isEmpty(rawPhone)) {
            return null;
        }
        StringBuilder digits = new StringBuilder(rawPhone.length());
        for (int i = 0; i < rawPhone.length(); i++) {
            char c = rawPhone.charAt(i);
            if (c >= '0' && c <= '9') {
                digits.append(c);
            }
        }
        if (digits.length() == 0) {
            return null;
        }
        String normalized = digits.toString();
        if (normalized.startsWith("888")) {
            return null;
        }
        int maxLen = Math.min(3, normalized.length());
        String iso = null;
        for (int len = maxLen; len >= 1; len--) {
            iso = PREFIX_TO_ISO.get(normalized.substring(0, len));
            if (iso != null) {
                break;
            }
        }
        if (iso == null) {
            return null;
        }
        String name = new Locale("", iso).getDisplayCountry();
        if (TextUtils.isEmpty(name)) {
            name = iso;
        }
        return new Country(iso, name, isoToFlagEmoji(iso));
    }

    public static String isoToFlagEmoji(String isoCode) {
        if (isoCode == null || isoCode.length() != 2) {
            return "";
        }
        int first = Character.codePointAt(isoCode.toUpperCase(Locale.US), 0) - 'A' + 0x1F1E6;
        int second = Character.codePointAt(isoCode.toUpperCase(Locale.US), 1) - 'A' + 0x1F1E6;
        return new String(Character.toChars(first)) + new String(Character.toChars(second));
    }
}
