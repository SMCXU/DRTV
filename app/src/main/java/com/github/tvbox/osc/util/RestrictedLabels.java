package com.github.tvbox.osc.util;

import java.text.Normalizer;
import java.util.regex.Pattern;

final class RestrictedLabels {
    private static final Pattern GAP = Pattern.compile("[\\s\\p{P}\\p{Z}\\p{Cf}]+");
    private static final Pattern LABEL = Pattern.compile(
            "[伦倫]理|成人(片|[电電]影|[专專][区區]|影[视視]|[视視][频頻])|三[级級]片|情色片");

    static boolean matches(String value) {
        if (value == null) return false;
        String normalized = Normalizer.normalize(value, Normalizer.Form.NFKC);
        return LABEL.matcher(GAP.matcher(normalized).replaceAll("")).find();
    }
}
