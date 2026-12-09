package hrsystem;

import java.math.BigDecimal;
import java.math.RoundingMode;

/**
 * Name: AmountInWords
 * Purpose: Writes Bahraini Dinar amounts in words in English and Arabic
 * for letters and certificates, e.g. 1,250.500 becomes "One Thousand Two
 * Hundred Fifty Bahraini Dinars and 500 Fils Only" and
 * "فقط ألف ومائتان وخمسون دينارًا بحرينيًا و500 فلس لا غير". One dinar is
 * 1,000 fils, so amounts are rounded to 3 decimals with BigDecimal.
 *
 * @author Hussain Alaskari
 * @version 4.0
 */
public final class AmountInWords {

    private static final String[] EN_ONES = {"Zero", "One", "Two", "Three", "Four", "Five", "Six", "Seven",
        "Eight", "Nine", "Ten", "Eleven", "Twelve", "Thirteen", "Fourteen", "Fifteen", "Sixteen", "Seventeen",
        "Eighteen", "Nineteen"};
    private static final String[] EN_TENS = {"", "", "Twenty", "Thirty", "Forty", "Fifty", "Sixty", "Seventy",
        "Eighty", "Ninety"};

    private static final String[] AR_ONES = {"صفر", "واحد", "اثنان", "ثلاثة", "أربعة", "خمسة", "ستة", "سبعة",
        "ثمانية", "تسعة", "عشرة", "أحد عشر", "اثنا عشر", "ثلاثة عشر", "أربعة عشر", "خمسة عشر", "ستة عشر",
        "سبعة عشر", "ثمانية عشر", "تسعة عشر"};
    private static final String[] AR_TENS = {"", "", "عشرون", "ثلاثون", "أربعون", "خمسون", "ستون", "سبعون",
        "ثمانون", "تسعون"};
    private static final String[] AR_HUNDREDS = {"", "مائة", "مائتان", "ثلاثمائة", "أربعمائة", "خمسمائة",
        "ستمائة", "سبعمائة", "ثمانمائة", "تسعمائة"};

    private AmountInWords() {
    }

    /**
     * Name: round
     * Purpose: Rounds an amount to whole fils.
     *
     * @param amount the amount in BHD
     * @return amount with 3 decimals
     */
    public static BigDecimal round(double amount) {
        return BigDecimal.valueOf(amount).setScale(3, RoundingMode.HALF_UP);
    }

    /**
     * Name: format
     * Purpose: Formats an amount as "BHD 1,250.500".
     *
     * @param amount amount in BHD
     * @return formatted text
     */
    public static String format(double amount) {
        return String.format("BHD %,.3f", round(amount));
    }

    /**
     * Name: english
     * Purpose: Writes a BHD amount in English words.
     *
     * @param amount the amount (0 to 999,999,999.999)
     * @return the words
     */
    public static String english(double amount) {
        BigDecimal value = check(amount);
        long dinars = value.longValue();
        int fils = value.subtract(BigDecimal.valueOf(dinars)).movePointRight(3).intValue();
        StringBuilder sb = new StringBuilder(englishNumber(dinars)).append(dinars == 1 ? " Bahraini Dinar"
                : " Bahraini Dinars");
        if (fils > 0) {
            sb.append(" and ").append(fils).append(" Fils");
        }
        return sb.append(" Only").toString();
    }

    /**
     * Name: arabic
     * Purpose: Writes a BHD amount in Arabic words.
     *
     * @param amount the amount (0 to 999,999,999.999)
     * @return the words
     */
    public static String arabic(double amount) {
        BigDecimal value = check(amount);
        long dinars = value.longValue();
        int fils = value.subtract(BigDecimal.valueOf(dinars)).movePointRight(3).intValue();
        StringBuilder sb = new StringBuilder("فقط ");
        long lastTwo = dinars % 100;
        if (dinars == 1) {
            sb.append("دينار بحريني واحد");
        } else if (dinars == 2) {
            sb.append("ديناران بحرينيان");
        } else {
            sb.append(arabicNumber(dinars));
            if (lastTwo >= 3 && lastTwo <= 10) {
                sb.append(" دنانير بحرينية");
            } else if (lastTwo >= 11 && lastTwo <= 99) {
                sb.append(" دينارًا بحرينيًا");
            } else {
                sb.append(" دينار بحريني");
            }
        }
        if (fils > 0) {
            sb.append(" و").append(fils).append(" فلس");
        }
        return sb.append(" لا غير").toString();
    }

    private static BigDecimal check(double amount) {
        BigDecimal value = round(amount);
        if (value.signum() < 0 || value.compareTo(new BigDecimal("999999999.999")) > 0) {
            throw new IllegalArgumentException("The amount is out of range.");
        }
        return value;
    }

    /**
     * Name: englishNumber
     * Purpose: Writes a whole number in English words.
     *
     * @param n the number
     * @return the words
     */
    public static String englishNumber(long n) {
        if (n == 0) {
            return EN_ONES[0];
        }
        StringBuilder sb = new StringBuilder();
        long[] scales = {1000000000L, 1000000L, 1000L, 1L};
        String[] names = {" Billion", " Million", " Thousand", ""};
        for (int i = 0; i < scales.length; i++) {
            int part = (int) (n / scales[i] % 1000);
            if (part > 0) {
                if (sb.length() > 0) {
                    sb.append(' ');
                }
                sb.append(englishHundreds(part)).append(names[i]);
            }
        }
        return sb.toString();
    }

    private static String englishHundreds(int n) {
        StringBuilder sb = new StringBuilder();
        if (n >= 100) {
            sb.append(EN_ONES[n / 100]).append(" Hundred");
            n %= 100;
            if (n > 0) {
                sb.append(' ');
            }
        }
        if (n >= 20) {
            sb.append(EN_TENS[n / 10]);
            if (n % 10 > 0) {
                sb.append('-').append(EN_ONES[n % 10]);
            }
        } else if (n > 0) {
            sb.append(EN_ONES[n]);
        }
        return sb.toString();
    }

    /**
     * Name: arabicNumber
     * Purpose: Writes a whole number in Arabic words (standard written
     * form, joined with "و").
     *
     * @param n the number
     * @return the words
     */
    public static String arabicNumber(long n) {
        if (n == 0) {
            return AR_ONES[0];
        }
        StringBuilder sb = new StringBuilder();
        int millions = (int) (n / 1000000 % 1000);
        int thousands = (int) (n / 1000 % 1000);
        int rest = (int) (n % 1000);
        if (millions > 0) {
            sb.append(arabicScale(millions, "مليون", "مليونان", "ملايين", "مليونًا"));
        }
        if (thousands > 0) {
            join(sb, arabicScale(thousands, "ألف", "ألفان", "آلاف", "ألفًا"));
        }
        if (rest > 0) {
            join(sb, arabicHundreds(rest));
        }
        return sb.toString();
    }

    private static void join(StringBuilder sb, String part) {
        if (sb.length() > 0) {
            sb.append(" و");
        }
        sb.append(part);
    }

    private static String arabicScale(int count, String one, String two, String plural, String accusative) {
        if (count == 1) {
            return one;
        }
        if (count == 2) {
            return two;
        }
        int lastTwo = count % 100;
        if (lastTwo >= 3 && lastTwo <= 10) {
            return arabicHundreds(count) + " " + plural;
        }
        if (lastTwo >= 11) {
            return arabicHundreds(count) + " " + accusative;
        }
        return arabicHundreds(count) + " " + one;
    }

    private static String arabicHundreds(int n) {
        StringBuilder sb = new StringBuilder();
        if (n >= 100) {
            sb.append(AR_HUNDREDS[n / 100]);
            n %= 100;
        }
        if (n == 0) {
            return sb.toString();
        }
        String small;
        if (n < 20) {
            small = AR_ONES[n];
        } else if (n % 10 == 0) {
            small = AR_TENS[n / 10];
        } else {
            small = AR_ONES[n % 10] + " و" + AR_TENS[n / 10];
        }
        join(sb, small);
        return sb.toString();
    }
}
