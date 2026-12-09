package hrsystem;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Locale;

/**
 * Name: Nationalities
 * Purpose: Application-domain helper holding the full list of
 * nationalities shown in the Add / Edit Employee form, and grouping
 * each one as Bahraini, GCC National or Expatriate for the dashboard
 * chart, Bahrainisation rate, social insurance and end-of-service rules.
 *
 * @author Hussain Alaskari
 * @version 3.1
 */
public final class Nationalities {

    /** Nationality of Bahraini citizens. */
    public static final String BAHRAINI = "Bahraini";

    /** The other five GCC states. */
    private static final List<String> GCC = Arrays.asList("Emirati", "Kuwaiti", "Omani", "Qatari", "Saudi");

    /** Every nationality, alphabetical (Bahraini is listed first in the combo box). */
    private static final String[] ALL = {
        "Afghan", "Albanian", "Algerian", "American", "Andorran", "Angolan", "Antiguan", "Argentine",
        "Armenian", "Australian", "Austrian", "Azerbaijani", "Bahamian", "Bahraini", "Bangladeshi",
        "Barbadian", "Belarusian", "Belgian", "Belizean", "Beninese", "Bhutanese", "Bolivian", "Bosnian",
        "Botswanan", "Brazilian", "British", "Bruneian", "Bulgarian", "Burkinabe", "Burmese", "Burundian",
        "Cambodian", "Cameroonian", "Canadian", "Cape Verdean", "Central African", "Chadian", "Chilean",
        "Chinese", "Colombian", "Comoran", "Congolese", "Costa Rican", "Croatian", "Cuban", "Cypriot",
        "Czech", "Danish", "Djiboutian", "Dominican", "Dutch", "East Timorese", "Ecuadorian", "Egyptian",
        "Emirati", "Equatorial Guinean", "Eritrean", "Estonian", "Eswatini", "Ethiopian", "Fijian",
        "Filipino", "Finnish", "French", "Gabonese", "Gambian", "Georgian", "German", "Ghanaian", "Greek",
        "Grenadian", "Guatemalan", "Guinean", "Guyanese", "Haitian", "Honduran", "Hungarian", "Icelandic",
        "Indian", "Indonesian", "Iranian", "Iraqi", "Irish", "Italian", "Ivorian", "Jamaican", "Japanese",
        "Jordanian", "Kazakh", "Kenyan", "Kiribati", "Kosovar", "Kuwaiti", "Kyrgyz", "Lao", "Latvian",
        "Lebanese", "Liberian", "Libyan", "Liechtensteiner", "Lithuanian", "Luxembourgish", "Malagasy",
        "Malawian", "Malaysian", "Maldivian", "Malian", "Maltese", "Marshallese", "Mauritanian",
        "Mauritian", "Mexican", "Micronesian", "Moldovan", "Monegasque", "Mongolian", "Montenegrin",
        "Moroccan", "Mozambican", "Namibian", "Nauruan", "Nepali", "New Zealander", "Nicaraguan",
        "Nigerian", "Nigerien", "North Korean", "North Macedonian", "Norwegian", "Omani", "Pakistani",
        "Palauan", "Palestinian", "Panamanian", "Papua New Guinean", "Paraguayan", "Peruvian", "Polish",
        "Portuguese", "Qatari", "Romanian", "Russian", "Rwandan", "Saint Lucian", "Salvadoran", "Samoan",
        "Sammarinese", "Sao Tomean", "Saudi", "Senegalese", "Serbian", "Seychellois", "Sierra Leonean",
        "Singaporean", "Slovak", "Slovenian", "Solomon Islander", "Somali", "South African",
        "South Korean", "South Sudanese", "Spanish", "Sri Lankan", "Sudanese", "Surinamese", "Swedish",
        "Swiss", "Syrian", "Taiwanese", "Tajik", "Tanzanian", "Thai", "Togolese", "Tongan", "Trinidadian",
        "Tunisian", "Turkish", "Turkmen", "Tuvaluan", "Ugandan", "Ukrainian", "Uruguayan", "Uzbek",
        "Vanuatuan", "Venezuelan", "Vietnamese", "Yemeni", "Zambian", "Zimbabwean"
    };

    private Nationalities() {
    }

    /**
     * Name: all
     * Purpose: Returns every nationality with Bahraini first, then the
     * GCC nationalities, then the rest alphabetically.
     *
     * @return the list for the combo box
     */
    public static List<String> all() {
        List<String> list = new ArrayList<>();
        list.add(BAHRAINI);
        list.addAll(GCC);
        for (String n : ALL) {
            if (!list.contains(n)) {
                list.add(n);
            }
        }
        return Collections.unmodifiableList(list);
    }

    /**
     * Name: groupOf
     * Purpose: Groups a nationality for the chart and legal rules.
     * Country names used by older data ("Bahrain", "Saudi Arabia") are
     * also understood.
     *
     * @param nationality the nationality (or country)
     * @return the group, or null if empty
     */
    public static HrTypes.Nationality groupOf(String nationality) {
        if (nationality == null || nationality.trim().isEmpty()) {
            return null;
        }
        String n = nationality.trim().toLowerCase(Locale.ROOT);
        if (n.startsWith("bahrain")) {
            return HrTypes.Nationality.BAHRAINI;
        }
        for (String g : GCC) {
            if (n.equals(g.toLowerCase(Locale.ROOT))) {
                return HrTypes.Nationality.GCC;
            }
        }
        if (n.startsWith("saudi") || n.startsWith("kuwait") || n.startsWith("oman") || n.startsWith("qatar")
                || n.equals("uae") || n.startsWith("united arab emirates")) {
            return HrTypes.Nationality.GCC;
        }
        return HrTypes.Nationality.EXPATRIATE;
    }

    /**
     * Name: normalise
     * Purpose: Converts an older country name into the matching
     * nationality from the list (e.g. "India" to "Indian").
     *
     * @param value stored country or nationality
     * @return the nationality from the list, or the value unchanged
     */
    public static String normalise(String value) {
        if (value == null) {
            return "";
        }
        String v = value.trim();
        String[][] map = {{"Bahrain", "Bahraini"}, {"Saudi Arabia", "Saudi"}, {"Kuwait", "Kuwaiti"},
            {"Oman", "Omani"}, {"UAE", "Emirati"}, {"Qatar", "Qatari"}, {"India", "Indian"},
            {"Philippines", "Filipino"}, {"Pakistan", "Pakistani"}, {"Egypt", "Egyptian"},
            {"Jordan", "Jordanian"}, {"United Kingdom", "British"}, {"Sri Lanka", "Sri Lankan"},
            {"Nepal", "Nepali"}};
        for (String[] pair : map) {
            if (pair[0].equalsIgnoreCase(v)) {
                return pair[1];
            }
        }
        return v;
    }
}
