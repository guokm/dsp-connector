package org.tds.market.domain.application;

import java.util.LinkedHashMap;
import java.util.Map;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

@Component
public class LocalEnterpriseAssetDetailClient implements EnterpriseAssetDetailClient {
    @Override
    public DetailFetchResult fetch(DetailFetchCommand command) {
        if (StringUtils.hasText(command.detailUrl()) && command.detailUrl().startsWith("file://")) {
            return new DetailFetchResult("FAILED", Map.of(), "private file detailUrl is not allowed");
        }
        var payload = new LinkedHashMap<String, Object>();
        if (command.fallbackPayload() != null) {
            payload.putAll(command.fallbackPayload());
        }
        payload.putIfAbsent("detailUrl", command.detailUrl());
        payload.putIfAbsent("detailApi", command.detailApi());
        payload.putIfAbsent("summary", payload.getOrDefault("summary", "企业详情已同步到市场脱敏快照。"));
        payload.putIfAbsent("fields", payload.getOrDefault("fields", payload.get("fieldSummary")));
        payload.putIfAbsent("policySummary", payload.getOrDefault("policySummary", "企业审批通过后可在市场查看脱敏详情。"));
        return new DetailFetchResult("SYNCED", payload, null);
    }
}
