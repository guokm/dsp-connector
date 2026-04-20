package org.tds.enterprise.domain.identity.integration;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import org.springframework.util.StringUtils;
import org.tds.enterprise.foundation.exception.BusinessException;

/**
 * 身份源配置解析器。
 *
 * <p>当前租户身份源配置存放在 configuration_summary 字段中，生产环境可以迁移为独立密文字段；
 * 这里先把 key=value;key=value 的摘要格式收口，避免业务服务直接解析字符串。</p>
 */
public record IdentitySourceConfig(Map<String, String> values) {

    public static IdentitySourceConfig parse(String configurationSummary) {
        if (!StringUtils.hasText(configurationSummary)) {
            return new IdentitySourceConfig(Collections.emptyMap());
        }
        var parsedValues = new LinkedHashMap<String, String>();
        for (var segment : configurationSummary.split(";")) {
            if (!StringUtils.hasText(segment) || !segment.contains("=")) {
                continue;
            }
            var pair = segment.split("=", 2);
            var key = pair[0].trim();
            var value = pair.length > 1 ? pair[1].trim() : "";
            if (StringUtils.hasText(key) && StringUtils.hasText(value)) {
                parsedValues.put(key, value);
            }
        }
        return new IdentitySourceConfig(Collections.unmodifiableMap(parsedValues));
    }

    public String get(String key) {
        return values.get(key);
    }

    public String getOrDefault(String key, String defaultValue) {
        var value = values.get(key);
        return StringUtils.hasText(value) ? value : defaultValue;
    }

    public String require(String key, String configName) {
        var value = values.get(key);
        if (!StringUtils.hasText(value)) {
            throw new BusinessException("身份源缺少必要配置：" + configName);
        }
        return value;
    }

    public boolean mockMode() {
        return "true".equalsIgnoreCase(values.get("mockMode"));
    }
}
