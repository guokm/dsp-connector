package org.tds.contract;

import org.eclipse.edc.connector.controlplane.contract.spi.negotiation.observe.ContractNegotiationListener;
import org.eclipse.edc.connector.controlplane.contract.spi.types.negotiation.ContractNegotiation;
import org.eclipse.edc.spi.monitor.Monitor;
import org.tds.identity.DidService;
import org.tds.identity.ParticipantIdentityResolver;

/**
 * EDC 合约谈判状态监听器 —— 链上存证锚点
 * <p>
 * 实现 {@link ContractNegotiationListener} 接口，在谈判状态机变更时被 EDC 回调。
 * <p>
 * 关键钩子（Provider 侧）：
 * <ul>
 *   <li>{@link #finalized} — 谈判最终达成，调用 DataContractNotary.initiateTransfer()，在链上记录
 *       contractId、提供方 DID、消费方 DID，建立不可篡改的数据合约凭据。</li>
 *   <li>{@link #terminated} — 谈判中止，目前仅记录日志；后续可在链上标记合约作废。</li>
 * </ul>
 *
 * Consumer 侧谈判最终也会进入 FINALIZED，但 initiateTransfer 只需写一次（幂等检查在合约层）。
 */
public class NegotiationAnchorListener implements ContractNegotiationListener {

    private final Monitor monitor;
    private final DataContractOnChainService onChainService;
    private final DidService didService;
    private final ParticipantIdentityResolver identityResolver;
    private final String localNodeDid;
    private final boolean strictDidValidation;
    private final boolean strictIdentityValidation;

    public NegotiationAnchorListener(Monitor monitor,
                                      DataContractOnChainService onChainService,
                                      DidService didService,
                                      ParticipantIdentityResolver identityResolver,
                                      String localNodeDid,
                                      boolean strictDidValidation,
                                      boolean strictIdentityValidation) {
        this.monitor = monitor;
        this.onChainService = onChainService;
        this.didService = didService;
        this.identityResolver = identityResolver;
        this.localNodeDid = localNodeDid;
        this.strictDidValidation = strictDidValidation;
        this.strictIdentityValidation = strictIdentityValidation;
    }

    /**
     * 谈判达成：Provider 侧将数据合约记录上链。
     * <p>
     * EDC 谈判双方最终都会触发 finalized，通过 {@link ContractNegotiation#getType()} 判断仅在
     * Provider 侧调用 initiateTransfer，避免重复写入。
     */
    @Override
    public void finalized(ContractNegotiation negotiation) {
        // 仅在 Provider 侧写链（避免 Consumer 端重复调用）
        if (negotiation.getType() != ContractNegotiation.Type.PROVIDER) {
            return;
        }

        String contractId = negotiation.getContractAgreement() != null
                ? negotiation.getContractAgreement().getId()
                : negotiation.getId();
        String consumerDid = resolveCounterPartyDid(negotiation.getCounterPartyId());
        if (consumerDid == null || consumerDid.isBlank()) {
            consumerDid = negotiation.getCounterPartyId();
        }

        monitor.info("[Contract] Negotiation FINALIZED. contractId=" + contractId
                + " consumer=" + consumerDid + " provider=" + localNodeDid);

        if (!onChainService.isReady()) {
            monitor.warning("[Contract] On-chain service not ready; skipping chain anchor for " + contractId);
            return;
        }

        // 验证 consumer DID 合法性
        if (didService != null && !didService.verify(consumerDid)) {
            var message = "[Contract] Consumer DID not active on chain: " + consumerDid;
            if (strictDidValidation) {
                throw new IllegalStateException(message + " — strict DID validation enabled, negotiation rejected.");
            }
            monitor.warning(message + " — proceeding with anchor but DID verification FAILED");
        }

        var result = onChainService.initiateTransfer(contractId, localNodeDid, consumerDid);
        if (result.succeeded()) {
            monitor.info("[Contract] On-chain anchor OK. txHash=" + result.getContent());
        } else {
            monitor.warning("[Contract] On-chain anchor FAILED: " + result.getFailureDetail()
                    + " — transfer will proceed but lacks on-chain notarization");
        }
    }

    /**
     * 谈判终止：记录日志，未来可添加链上作废标记。
     */
    @Override
    public void terminated(ContractNegotiation negotiation) {
        monitor.info("[Contract] Negotiation TERMINATED. id=" + negotiation.getId()
                + " reason=" + negotiation.getErrorDetail());
    }

    /**
     * 谈判被请求（初始化）：可在此验证对端 DID。
     */
    @Override
    public void requested(ContractNegotiation negotiation) {
        String counterPartyId = negotiation.getCounterPartyId();
        String resolvedDid = resolveCounterPartyDid(counterPartyId);
        if (strictDidValidation && (didService == null || !didService.isReady())) {
            throw new IllegalStateException("[Contract] DidService is not ready — strict DID validation enabled, request rejected.");
        }
        if (didService != null && resolvedDid != null && !resolvedDid.isBlank()) {
            boolean valid = didService.verify(resolvedDid);
            if (!valid) {
                var message = "[Contract] Negotiation requested from unverified DID: " + resolvedDid
                        + " (counterPartyId=" + counterPartyId + ")";
                if (strictDidValidation) {
                    throw new IllegalStateException(message + " — strict DID validation enabled, request rejected.");
                }
                monitor.warning(message + " — consider rejecting if strict DID enforcement is enabled");
            } else {
                monitor.debug("[Contract] Negotiation request from verified DID: " + resolvedDid);
            }
        } else if (strictDidValidation) {
            throw new IllegalStateException("[Contract] Failed to resolve counter-party DID for "
                    + counterPartyId + " — strict DID validation enabled, request rejected.");
        }

        if (!strictIdentityValidation) {
            return;
        }

        var claims = java.util.Map.<String, Object>of();
        var profile = identityResolver == null ? null : identityResolver.resolveProfile(counterPartyId, claims);
        if (profile == null || !profile.isActive()) {
            throw new IllegalStateException("[Contract] Counter-party identity profile is missing or inactive for "
                    + counterPartyId + " (resolvedDid=" + resolvedDid + ") — strict identity validation enabled, request rejected.");
        }

        var credential = identityResolver.resolveActiveCredential(counterPartyId, claims);
        if (credential == null || !credential.isActive()) {
            throw new IllegalStateException("[Contract] Counter-party has no active identity credential for "
                    + counterPartyId + " (resolvedDid=" + resolvedDid + ") — strict identity validation enabled, request rejected.");
        }
    }

    private String resolveCounterPartyDid(String counterPartyId) {
        if (identityResolver == null) {
            return counterPartyId;
        }
        var resolved = identityResolver.resolveDid(counterPartyId);
        return resolved == null || resolved.isBlank() ? counterPartyId : resolved;
    }
}
