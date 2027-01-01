package asama;

import java.awt.Font;
import java.util.Locale;
import java.util.Map;

/** Presentation only. Never use these labels for lookup, sorting or file operations. */
final class Kanbun {
    static final String LABEL = "漢文訓讀體";
    static final String KEY = "kanbun.unlocked";
    static final String GREETING = "汝、遂ニ此處ニ至レリ。\n今ヨリ漢文訓讀體ヲ用フルヲ得。";
    private static final String DIGITS = "〇一二三四五六七八九";
    private static final Map<String,String> NAMES = Map.of(
        "mtr_tobu_10000_series", "東武一萬系",
        "mtr_tobu_30000_series", "東武三萬系",
        "mtr_tobu_50000_series", "東武五萬系",
        "mtr_tobu_70000_70090", "東武七萬系・七萬九十型",
        "mtr_tobu_n100_spacia_x", "東武 N一〇〇系　スペーシアＸ",
        "mtr_tokyu_2020_series", "東急二千二十系",
        "mtr_keikyu_2100_series", "京急二千百形",
        "mtr_kihae130-100_kururi", "久留里線　キハＥ一三〇形百番臺",
        "mtr_toei_bus_mp38fk", "都營乘合自動車　MP三八FK"
    );

    static String digits(String value) {
        StringBuilder text = new StringBuilder();
        for (char ch : value.toCharArray()) {
            text.append(ch >= '0' && ch <= '9' ? DIGITS.charAt(ch - '0') : ch);
        }
        return text.toString();
    }

    static String pack(String id, String original) {
        return NAMES.getOrDefault(id, digits(original));
    }

    static String version(String version) {
        return digits(version).replace('.', '・');
    }

    // Japanese Mincho families on Windows, macOS and Linux, then logical serif.
    static Font mincho() {
        for (String family : new String[]{"Yu Mincho", "MS Mincho", "BIZ UDMincho",
                "Hiragino Mincho ProN", "Noto Serif CJK JP", "Noto Serif JP",
                "IPA明朝", "Noto Serif CJK SC", "SimSun"}) {
            Font f = new Font(family, Font.PLAIN, 15);
            if (!Font.DIALOG.equalsIgnoreCase(f.getFamily(Locale.ROOT))
                    && f.canDisplayUpTo("淺間急行車輛更新ノ器漢文訓讀體汝舊萬〇") == -1) return f;
        }
        return new Font(Font.SERIF, Font.PLAIN, 15);
    }

    static final class Sequence {
        private long previous;
        private int count;

        boolean click(long when, boolean left) {
            if (!left || when < previous || when - previous > 1000) count = 0;
            previous = when;
            if (left && ++count == 7) {
                count = 0;
                return true;
            }
            return false;
        }
    }
}
