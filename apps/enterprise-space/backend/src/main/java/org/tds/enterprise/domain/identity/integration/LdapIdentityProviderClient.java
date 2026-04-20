package org.tds.enterprise.domain.identity.integration;

import java.util.Hashtable;
import javax.naming.Context;
import javax.naming.NamingException;
import javax.naming.directory.Attribute;
import javax.naming.directory.DirContext;
import javax.naming.directory.InitialDirContext;
import javax.naming.directory.SearchControls;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;
import org.tds.enterprise.domain.tenant.contract.vo.IdentitySourceVO;
import org.tds.enterprise.foundation.exception.BusinessException;

/**
 * LDAP 身份源客户端。
 */
@Component
public class LdapIdentityProviderClient {

    public boolean supports(IdentitySourceVO identitySource) {
        return identitySource != null && "LDAP".equalsIgnoreCase(identitySource.idpType());
    }

    public ExternalIdentityProfile authenticate(IdentitySourceVO identitySource, String username, String password) {
        if (!StringUtils.hasText(username) || !StringUtils.hasText(password)) {
            throw new BusinessException("LDAP 登录账号和密码不能为空");
        }
        var config = IdentitySourceConfig.parse(identitySource.configurationSummary());
        var userDnPattern = config.get("userDnPattern");
        if (StringUtils.hasText(userDnPattern)) {
            var userDn = resolveUserDn(userDnPattern, username);
            bind(config.require("url", "url"), userDn, password);
            return new ExternalIdentityProfile(username, username, null, "LDAP_DIRECT_BIND");
        }
        return searchAndBind(config, username, password);
    }

    private ExternalIdentityProfile searchAndBind(IdentitySourceConfig config, String username, String password) {
        var url = config.require("url", "url");
        var baseDn = config.require("baseDn", "baseDn");
        var managerDn = config.require("managerDn", "managerDn");
        var managerPassword = config.require("managerPassword", "managerPassword");
        var searchFilter = config.getOrDefault("searchFilter", "(uid={username})").replace("{username}", escapeFilter(username));
        DirContext managerContext = null;
        try {
            managerContext = openContext(url, managerDn, managerPassword);
            var controls = new SearchControls();
            controls.setSearchScope(SearchControls.SUBTREE_SCOPE);
            controls.setCountLimit(1);
            var results = managerContext.search(baseDn, searchFilter, controls);
            if (!results.hasMore()) {
                throw new BusinessException("LDAP 未找到匹配用户");
            }
            var result = results.next();
            var userDn = result.getNameInNamespace();
            bind(url, userDn, password);
            var attrs = result.getAttributes();
            var externalUserCode = firstAttribute(attrs.get("uid"), attrs.get("sAMAccountName"), attrs.get("mail"));
            var displayName = firstAttribute(attrs.get("displayName"), attrs.get("cn"), attrs.get("mail"));
            var email = firstAttribute(attrs.get("mail"));
            return new ExternalIdentityProfile(
                    StringUtils.hasText(externalUserCode) ? externalUserCode : username,
                    StringUtils.hasText(displayName) ? displayName : username,
                    email,
                    "LDAP_SEARCH_BIND");
        } catch (BusinessException exception) {
            throw exception;
        } catch (NamingException exception) {
            throw new BusinessException("LDAP 认证失败：" + cleanLdapMessage(exception.getMessage()));
        } finally {
            closeQuietly(managerContext);
        }
    }

    private void bind(String url, String userDn, String password) {
        DirContext context = null;
        try {
            context = openContext(url, userDn, password);
        } catch (NamingException exception) {
            throw new BusinessException("LDAP 认证失败：用户名或密码不正确");
        } finally {
            closeQuietly(context);
        }
    }

    private DirContext openContext(String url, String principal, String credential) throws NamingException {
        var env = new Hashtable<String, String>();
        env.put(Context.INITIAL_CONTEXT_FACTORY, "com.sun.jndi.ldap.LdapCtxFactory");
        env.put(Context.PROVIDER_URL, url);
        env.put(Context.SECURITY_AUTHENTICATION, "simple");
        env.put(Context.SECURITY_PRINCIPAL, principal);
        env.put(Context.SECURITY_CREDENTIALS, credential);
        // 连接超时避免 LDAP 下游异常时拖住登录线程。
        env.put("com.sun.jndi.ldap.connect.timeout", "5000");
        env.put("com.sun.jndi.ldap.read.timeout", "5000");
        return new InitialDirContext(env);
    }

    private String resolveUserDn(String userDnPattern, String username) {
        if (userDnPattern.contains("{username}")) {
            return userDnPattern.replace("{username}", username);
        }
        if (userDnPattern.contains("%s")) {
            return userDnPattern.formatted(username);
        }
        throw new BusinessException("LDAP userDnPattern 需包含 {username} 或 %s 占位符");
    }

    private String firstAttribute(Attribute... attributes) {
        for (var attribute : attributes) {
            try {
                if (attribute != null && attribute.get() != null && StringUtils.hasText(attribute.get().toString())) {
                    return attribute.get().toString();
                }
            } catch (NamingException ignored) {
                // 单个属性读取失败不影响已通过 bind 的认证结果。
            }
        }
        return null;
    }

    private String escapeFilter(String value) {
        return value.replace("\\", "\\5c")
                .replace("*", "\\2a")
                .replace("(", "\\28")
                .replace(")", "\\29")
                .replace("\u0000", "\\00");
    }

    private String cleanLdapMessage(String message) {
        if (!StringUtils.hasText(message)) {
            return "目录服务不可用";
        }
        return message.length() > 160 ? message.substring(0, 160) : message;
    }

    private void closeQuietly(DirContext context) {
        if (context == null) {
            return;
        }
        try {
            context.close();
        } catch (NamingException ignored) {
            // 关闭连接失败不影响主登录结果。
        }
    }
}
