package org.tds.market.domain.application;

import java.util.LinkedHashMap;
import java.util.Map;

final class MapBuilder {
    private MapBuilder() {
    }

    static Map<String, Object> of(Object... pairs) {
        var map = new LinkedHashMap<String, Object>();
        for (int index = 0; index + 1 < pairs.length; index += 2) {
            var key = String.valueOf(pairs[index]);
            var value = pairs[index + 1];
            if (value != null) {
                map.put(key, value);
            }
        }
        return map;
    }
}
