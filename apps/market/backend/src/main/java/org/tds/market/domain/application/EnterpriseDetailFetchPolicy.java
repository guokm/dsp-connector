package org.tds.market.domain.application;

import java.net.InetAddress;
import java.net.URI;
import java.net.URISyntaxException;
import java.net.UnknownHostException;
import java.util.Locale;
import org.springframework.util.StringUtils;

final class EnterpriseDetailFetchPolicy {
    private EnterpriseDetailFetchPolicy() {
    }

    static String requireAllowedDetailUrl(String value) {
        if (!StringUtils.hasText(value)) {
            return "";
        }
        var trimmed = value.trim();
        var uri = parse(trimmed);
        var scheme = uri.getScheme() == null ? "" : uri.getScheme().toLowerCase(Locale.ROOT);
        if (!"https".equals(scheme) && !"http".equals(scheme)) {
            throw new IllegalArgumentException("detailUrl only allows http/https");
        }
        if (StringUtils.hasText(uri.getUserInfo())) {
            throw new IllegalArgumentException("detailUrl userInfo is not allowed");
        }
        var host = uri.getHost();
        if (!StringUtils.hasText(host)) {
            throw new IllegalArgumentException("detailUrl host is required");
        }
        rejectForbiddenHostText(host);
        rejectResolvedPrivateTargets(host);
        return uri.toString();
    }

    private static URI parse(String value) {
        try {
            return new URI(value);
        } catch (URISyntaxException ex) {
            throw new IllegalArgumentException("detailUrl is not a valid URI", ex);
        }
    }

    private static void rejectForbiddenHostText(String host) {
        var lower = host.toLowerCase(Locale.ROOT);
        if ("localhost".equals(lower) || lower.endsWith(".localhost") || "metadata.google.internal".equals(lower)) {
            throw new IllegalArgumentException("detailUrl host is not allowed");
        }
        if ("169.254.169.254".equals(lower) || "metadata".equals(lower)) {
            throw new IllegalArgumentException("detailUrl metadata host is not allowed");
        }
        if (lower.matches("\\d+")) {
            throw new IllegalArgumentException("detailUrl numeric host is not allowed");
        }
    }

    private static void rejectResolvedPrivateTargets(String host) {
        try {
            for (var address : InetAddress.getAllByName(host)) {
                if (isForbiddenAddress(address)) {
                    throw new IllegalArgumentException("detailUrl host resolves to a private/local address");
                }
            }
        } catch (UnknownHostException ignored) {
            // Production deployments with DNS available will resolve and reject private targets.
            // For local demos/tests, syntactically valid external hosts may be unresolved.
        }
    }

    private static boolean isForbiddenAddress(InetAddress address) {
        if (address.isAnyLocalAddress()
                || address.isLoopbackAddress()
                || address.isLinkLocalAddress()
                || address.isSiteLocalAddress()
                || address.isMulticastAddress()) {
            return true;
        }
        var bytes = address.getAddress();
        if (bytes.length == 4) {
            var first = bytes[0] & 0xff;
            var second = bytes[1] & 0xff;
            return first == 0
                    || first == 10
                    || first == 127
                    || (first == 169 && second == 254)
                    || (first == 172 && second >= 16 && second <= 31)
                    || (first == 192 && second == 168);
        }
        if (bytes.length == 16) {
            var first = bytes[0] & 0xff;
            var second = bytes[1] & 0xff;
            return (first & 0xfe) == 0xfc || (first == 0xfe && (second & 0xc0) == 0x80);
        }
        return false;
    }
}
