package org.tds.launcher.api;

import org.eclipse.edc.connector.controlplane.catalog.spi.policy.CatalogPolicyContext;
import org.eclipse.edc.connector.controlplane.contract.spi.policy.ContractNegotiationPolicyContext;
import org.eclipse.edc.connector.controlplane.contract.spi.policy.TransferProcessPolicyContext;
import org.eclipse.edc.participant.spi.ParticipantAgentPolicyContext;
import org.eclipse.edc.policy.engine.spi.PolicyEngine;
import org.eclipse.edc.policy.engine.spi.RuleBindingRegistry;
import org.eclipse.edc.policy.model.Duty;
import org.eclipse.edc.policy.model.Operator;
import org.eclipse.edc.policy.model.Permission;
import org.eclipse.edc.policy.model.Prohibition;
import org.eclipse.edc.policy.model.Rule;
import org.eclipse.edc.runtime.metamodel.annotation.Extension;
import org.eclipse.edc.runtime.metamodel.annotation.Inject;
import org.eclipse.edc.spi.monitor.Monitor;
import org.eclipse.edc.spi.system.ServiceExtension;
import org.eclipse.edc.spi.system.ServiceExtensionContext;
import org.tds.identity.DidService;
import org.tds.identity.ParticipantIdentityResolver;
import org.tds.identity.client.IdentityServiceClient;

import java.time.Instant;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.function.Function;

import static org.eclipse.edc.connector.controlplane.catalog.spi.policy.CatalogPolicyContext.CATALOG_SCOPE;
import static org.eclipse.edc.connector.controlplane.contract.spi.policy.ContractNegotiationPolicyContext.NEGOTIATION_SCOPE;
import static org.eclipse.edc.connector.controlplane.contract.spi.policy.TransferProcessPolicyContext.TRANSFER_SCOPE;

/**
 * 将 TDS 常用治理条件真正绑定到 EDC policy engine。
 * <p>
 * 当前项目前端和模板里已经在生成 consumerDid / region / purpose / validFrom / validUntil
 * 这些 leftOperand，如果不在 policy engine 中注册函数，策略对象只能“长得像”，却不会真正执行。
 */
@Extension("TDS Policy Constraint Extension")
public class TdsPolicyConstraintExtension implements ServiceExtension {
    private static final String EDC_CONTEXT = "https://w3id.org/edc/v0.0.1/ns/";

    private static final String PARTICIPANT_ALIASES = "tds.identity.participant.aliases";
    private static final String CHAIN_MASTER_ENABLED = "tds.chain.master.enabled";
    private static final String IDENTITY_ANCHOR_ON_CHAIN = "tds.identity.issuer.anchor-on-chain";

    @Inject(required = false)
    private PolicyEngine policyEngine;

    @Inject(required = false)
    private RuleBindingRegistry ruleBindingRegistry;

    @Inject(required = false)
    private Monitor monitor;

    @Override
    public String name() {
        return "TDS Policy Constraint Extension";
    }

    @Override
    public void initialize(ServiceExtensionContext context) {
        if (policyEngine == null || ruleBindingRegistry == null) {
            if (monitor != null) {
                monitor.warning("[Policy] PolicyEngine or RuleBindingRegistry unavailable, custom constraints not registered.");
            }
            return;
        }

        var didService = context.hasService(DidService.class) ? context.getService(DidService.class) : null;
        var identityServiceClient = context.hasService(IdentityServiceClient.class) ? context.getService(IdentityServiceClient.class) : null;
        var identityResolver = new ParticipantIdentityResolver(
                didService,
                identityServiceClient,
                ParticipantIdentityResolver.parseAliases(context.getSetting(PARTICIPANT_ALIASES, "")),
                context.getSetting(CHAIN_MASTER_ENABLED, false) && context.getSetting(IDENTITY_ANCHOR_ON_CHAIN, false),
                !(context.getSetting(CHAIN_MASTER_ENABLED, false) && context.getSetting(IDENTITY_ANCHOR_ON_CHAIN, false)));

        bindScopes("use");
        bindEdcScopes("consumerDid", "consumerIndustry", "industry", "identityField", "organizationId", "identityType",
                "region", "purpose", "securityLevel", "duration", "validFrom", "validUntil");

        registerEdcStringConstraint("consumerDid",
                ctx -> identityResolver.resolveDid(ctx.participantAgent().getIdentity(), ctx.participantAgent().getClaims()));
        registerEdcStringConstraint("consumerIndustry", ctx -> resolveIndustry(identityResolver, ctx));
        registerEdcStringConstraint("industry", ctx -> resolveIndustry(identityResolver, ctx));
        registerEdcStringConstraint("organizationId", ctx -> identityResolver.resolveIdentityField("organizationId",
                ctx.participantAgent().getIdentity(), ctx.participantAgent().getClaims()));
        registerEdcStringConstraint("identityType", ctx -> identityResolver.resolveIdentityField("identityType",
                ctx.participantAgent().getIdentity(), ctx.participantAgent().getClaims()));
        registerIdentityFieldConstraint(identityResolver);
        registerEdcStringConstraint("region", ctx -> readAgentValue(ctx, "region"));
        registerEdcStringConstraint("purpose", ctx -> firstNonBlank(readAgentValue(ctx, "purpose"), readAgentValue(ctx, "usagePurpose")));
        registerEdcStringConstraint("securityLevel", ctx -> readAgentValue(ctx, "securityLevel"));
        registerEdcStringConstraint("duration", ctx -> readAgentValue(ctx, "duration"));
        registerEdcTimeConstraint("validFrom");
        registerEdcTimeConstraint("validUntil");

        if (monitor != null) {
            monitor.info("[Policy] Registered executable constraint functions for consumerDid / identityField / industry / region / purpose / validFrom / validUntil.");
        }
    }

    private void bindScopes(String... keys) {
        for (var key : keys) {
            ruleBindingRegistry.bind(key, CATALOG_SCOPE);
            ruleBindingRegistry.bind(key, NEGOTIATION_SCOPE);
            ruleBindingRegistry.bind(key, TRANSFER_SCOPE);
        }
    }

    private void bindEdcScopes(String... keys) {
        for (var key : keys) {
            bindScopes(key, EDC_CONTEXT + key);
        }
    }

    private void registerEdcStringConstraint(String key, Function<ParticipantAgentPolicyContext, String> valueExtractor) {
        registerStringConstraint(key, valueExtractor);
        registerStringConstraint(EDC_CONTEXT + key, valueExtractor);
    }

    private void registerStringConstraint(String key, Function<ParticipantAgentPolicyContext, String> valueExtractor) {
        registerConstraint(CatalogPolicyContext.class, key, context -> valueExtractor.apply(context));
        registerConstraint(ContractNegotiationPolicyContext.class, key, context -> valueExtractor.apply(context));
        registerConstraint(TransferProcessPolicyContext.class, key, context -> valueExtractor.apply(context));
    }

    private void registerIdentityFieldConstraint(ParticipantIdentityResolver identityResolver) {
        registerIdentityFieldRule(CatalogPolicyContext.class, Permission.class, identityResolver);
        registerIdentityFieldRule(CatalogPolicyContext.class, Prohibition.class, identityResolver);
        registerIdentityFieldRule(CatalogPolicyContext.class, Duty.class, identityResolver);

        registerIdentityFieldRule(ContractNegotiationPolicyContext.class, Permission.class, identityResolver);
        registerIdentityFieldRule(ContractNegotiationPolicyContext.class, Prohibition.class, identityResolver);
        registerIdentityFieldRule(ContractNegotiationPolicyContext.class, Duty.class, identityResolver);

        registerIdentityFieldRule(TransferProcessPolicyContext.class, Permission.class, identityResolver);
        registerIdentityFieldRule(TransferProcessPolicyContext.class, Prohibition.class, identityResolver);
        registerIdentityFieldRule(TransferProcessPolicyContext.class, Duty.class, identityResolver);
    }

    private void registerEdcTimeConstraint(String key) {
        registerTimeConstraint(key);
        registerTimeConstraint(EDC_CONTEXT + key);
    }

    private void registerTimeConstraint(String key) {
        registerConstraint(CatalogPolicyContext.class, key, context -> Instant.now().toString());
        registerConstraint(ContractNegotiationPolicyContext.class, key, context -> Instant.now().toString());
        registerConstraint(TransferProcessPolicyContext.class, key, context -> Instant.now().toString());
    }

    private <C extends ParticipantAgentPolicyContext> void registerConstraint(Class<C> contextClass, String key, Function<C, String> valueExtractor) {
        registerRule(contextClass, Permission.class, key, valueExtractor);
        registerRule(contextClass, Prohibition.class, key, valueExtractor);
        registerRule(contextClass, Duty.class, key, valueExtractor);
    }

    private <R extends Rule, C extends ParticipantAgentPolicyContext> void registerRule(
            Class<C> contextClass, Class<R> ruleClass, String key, Function<C, String> valueExtractor) {
        policyEngine.registerFunction(contextClass, ruleClass, key,
                (operator, rightValue, rule, context) -> evaluateConstraint(key, operator, valueExtractor.apply(context), rightValue));
    }

    private <R extends Rule, C extends ParticipantAgentPolicyContext> void registerIdentityFieldRule(
            Class<C> contextClass, Class<R> ruleClass, ParticipantIdentityResolver identityResolver) {
        policyEngine.registerFunction(contextClass, ruleClass, "identityField",
                (operator, rightValue, rule, context) -> evaluateIdentityFieldConstraint(identityResolver, operator, rightValue, context));
    }

    private boolean evaluateConstraint(String key, Operator operator, String actualValue, Object rightValue) {
        if ("validFrom".equals(key) || "validUntil".equals(key)) {
            return evaluateInstant(operator, actualValue, rightValue);
        }
        return evaluateString(operator, actualValue, rightValue);
    }

    private boolean evaluateIdentityFieldConstraint(ParticipantIdentityResolver identityResolver, Operator operator,
            Object rightValue, ParticipantAgentPolicyContext context) {
        var expression = stringValue(rightValue);
        if (expression == null || expression.isBlank()) {
            return false;
        }

        var separator = expression.indexOf('=');
        if (separator <= 0 || separator == expression.length() - 1) {
            return false;
        }

        var fieldName = expression.substring(0, separator).trim();
        var expectedValue = expression.substring(separator + 1).trim();
        var actualValue = identityResolver.resolveIdentityField(fieldName,
                context.participantAgent().getIdentity(),
                context.participantAgent().getClaims());
        return evaluateString(operator, actualValue, expectedValue);
    }

    private boolean evaluateString(Operator operator, String actualValue, Object rightValue) {
        var actual = normalize(actualValue);
        var expected = normalizedValues(rightValue);
        if (expected.isEmpty()) {
            return false;
        }

        return switch (operator) {
            case EQ, IN, IS_A, IS_ANY_OF, HAS_PART, IS_ALL_OF -> expected.contains(actual);
            case NEQ, IS_NONE_OF -> !expected.contains(actual);
            default -> false;
        };
    }

    private boolean evaluateInstant(Operator operator, String actualValue, Object rightValue) {
        var actual = parseInstant(actualValue);
        var expected = parseInstant(firstNonBlank(stringValue(rightValue), actualValue));
        if (actual == null || expected == null) {
            return false;
        }

        return switch (operator) {
            case GEQ -> !actual.isBefore(expected);
            case LEQ -> !actual.isAfter(expected);
            case GT -> actual.isAfter(expected);
            case LT -> actual.isBefore(expected);
            case EQ -> actual.equals(expected);
            case NEQ -> !actual.equals(expected);
            default -> false;
        };
    }

    private String resolveIndustry(ParticipantIdentityResolver identityResolver, ParticipantAgentPolicyContext context) {
        var identityField = identityResolver.resolveIdentityField("industry",
                context.participantAgent().getIdentity(),
                context.participantAgent().getClaims());
        if (identityField != null && !identityField.isBlank()) {
            return identityField;
        }
        var document = identityResolver.resolveDocument(context.participantAgent().getIdentity(), context.participantAgent().getClaims());
        if (document != null && document.getIndustry() != null && !document.getIndustry().isBlank()) {
            return document.getIndustry();
        }
        return readAgentValue(context, "industry");
    }

    private String readAgentValue(ParticipantAgentPolicyContext context, String key) {
        if (context == null || context.participantAgent() == null || key == null || key.isBlank()) {
            return "";
        }

        var attributes = context.participantAgent().getAttributes();
        if (attributes != null) {
            var value = attributes.get(key);
            if (value != null && !value.isBlank()) {
                return value;
            }
        }

        var claims = context.participantAgent().getClaims();
        var claimValue = claims == null ? null : claims.get(key);
        return claimValue == null ? "" : String.valueOf(claimValue);
    }

    private List<String> normalizedValues(Object value) {
        var values = new ArrayList<String>();
        flattenValues(value, values);
        return values.stream().map(this::normalize).filter(entry -> !entry.isBlank()).toList();
    }

    @SuppressWarnings("unchecked")
    private void flattenValues(Object value, List<String> target) {
        if (value == null) {
            return;
        }
        if (value instanceof Map<?, ?> map) {
            if (map.containsKey("@value")) {
                flattenValues(map.get("@value"), target);
            } else {
                map.values().forEach(entry -> flattenValues(entry, target));
            }
            return;
        }
        if (value instanceof Collection<?> collection) {
            collection.forEach(entry -> flattenValues(entry, target));
            return;
        }
        if (value.getClass().isArray()) {
            for (var entry : (Object[]) value) {
                flattenValues(entry, target);
            }
            return;
        }
        target.add(String.valueOf(value));
    }

    private String stringValue(Object value) {
        if (value == null) {
            return "";
        }
        if (value instanceof Map<?, ?> map && map.containsKey("@value")) {
            return String.valueOf(map.get("@value"));
        }
        return String.valueOf(value);
    }

    private Instant parseInstant(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        try {
            return Instant.parse(value.trim());
        } catch (DateTimeParseException exception) {
            return null;
        }
    }

    private String normalize(String value) {
        return value == null ? "" : value.trim().toLowerCase(Locale.ROOT);
    }

    private String firstNonBlank(String... values) {
        if (values == null) {
            return "";
        }
        for (var value : values) {
            if (value != null && !value.isBlank()) {
                return value;
            }
        }
        return "";
    }
}
