package org.tds.enterprise.foundation.security;

public final class PortalSessionContextHolder {

    private static final ThreadLocal<SessionPrincipal> CURRENT = new ThreadLocal<>();

    private PortalSessionContextHolder() {
    }

    public static void set(SessionPrincipal principal) {
        CURRENT.set(principal);
    }

    public static SessionPrincipal getRequired() {
        var principal = CURRENT.get();
        if (principal == null) {
            throw new SecurityException("missing authenticated session");
        }
        return principal;
    }

    public static void clear() {
        CURRENT.remove();
    }
}
