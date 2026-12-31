package com.github.tvbox.osc.util;

import java.text.Normalizer;
import java.util.regex.Pattern;

final class RestrictedLabels {
    private static final Pattern GAP = Pattern.compile("[\\s\\p{P}\\p{Z}\\p{Cf}]+");
    private static final Pattern LABEL = Pattern.compile(
            "[伦倫]理|成人(片|[电電]影|[专專][区區]|影[视視]|[视視][频頻]|[动動]漫)|三[级級]片|情色片"
            + "|理[论論]片|港[台臺]三[级級]|[两兩]性[课課]堂|[写寫]真[热熱]舞"
            + "|[里裏裡]番|擦[边邊]|色情片|情色[电電]影|成人向[动動]漫");
    private static final Pattern SCIENCE = Pattern.compile("科普[学學][习習]");

    private static String normalize(String value) {
        return GAP.matcher(Normalizer.normalize(value, Normalizer.Form.NFKC)).replaceAll("");
    }

    static boolean matches(String value) {
        return matches(null, value);
    }

    static boolean matches(String source, String value) {
        if (value == null || value.isEmpty()) return false;
        String normalized = normalize(value);
        return LABEL.matcher(normalized).find()
                || ("builtin_zd".equals(source) && SCIENCE.matcher(normalized).find());
    }

    static boolean sensitiveQuery(String value) {
        return matches("builtin_zd", value);
    }

    // Cross-site search can return only a numeric type before the site's directory loads.
    static boolean knownCategory(String source, String id) {
        if (source == null || id == null) return false;
        switch (source) {
            case "builtin_jl": return "190".equals(id) || "191".equals(id) || "590".equals(id);
            case "builtin_ff":
            case "builtin_lz":
            case "builtin_dytt": return "34".equals(id);
            case "builtin_md": return "6".equals(id) || "39".equals(id);
            case "builtin_uk": return "25".equals(id);
            case "builtin_bf": return "29".equals(id);
            case "builtin_wj": return "20".equals(id) || "62".equals(id)
                    || "47".equals(id) || "48".equals(id) || "49".equals(id)
                    || "50".equals(id) || "51".equals(id) || "52".equals(id);
            case "builtin_zd": return "55".equals(id) || "56".equals(id) || "57".equals(id)
                    || "58".equals(id) || "59".equals(id) || "60".equals(id)
                    || "61".equals(id) || "73".equals(id) || "74".equals(id);
            case "builtin_ty": return "55".equals(id);
            default: return false;
        }
    }
}
