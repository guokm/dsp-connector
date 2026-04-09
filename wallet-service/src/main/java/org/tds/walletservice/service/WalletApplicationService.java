package org.tds.walletservice.service;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.tds.walletservice.api.WalletAccountRequest;
import org.tds.walletservice.api.WalletServiceStatusResponse;
import org.tds.walletservice.api.WalletSettlementOutcome;
import org.tds.walletservice.api.WalletSettlementRequest;
import org.tds.walletservice.chain.BcosWalletChainService;
import org.tds.walletservice.config.WalletProperties;
import org.tds.walletservice.domain.UserWalletAccount;
import org.tds.walletservice.domain.WalletSettlementRecord;
import org.tds.walletservice.persistence.UserWalletAccountMapper;
import org.tds.walletservice.persistence.WalletSettlementMapper;

import java.time.Instant;
import java.util.List;

@Service
public class WalletApplicationService {
    private static final String STATUS_ACTIVE = "ACTIVE";
    private static final String SETTLEMENT_PENDING = "PENDING";
    private static final String SETTLEMENT_ANCHORED = "ANCHORED";
    private static final String SETTLEMENT_ANCHOR_FAILED = "ANCHOR_FAILED";
    private static final String SETTLEMENT_SKIPPED_NO_WALLET = "SKIPPED_NO_WALLET";
    private static final String SETTLEMENT_SKIPPED_NO_PUBLISHER = "SKIPPED_NO_PUBLISHER";
    private static final String SETTLEMENT_SKIPPED_NO_CONNECTOR = "SKIPPED_NO_CONNECTOR";
    private static final String SETTLEMENT_SKIPPED_ZERO_REWARD = "SKIPPED_ZERO_REWARD";

    private final WalletProperties walletProperties;
    private final UserWalletAccountMapper walletAccountMapper;
    private final WalletSettlementMapper walletSettlementMapper;
    private final BcosWalletChainService chainService;

    public WalletApplicationService(WalletProperties walletProperties,
            UserWalletAccountMapper walletAccountMapper,
            WalletSettlementMapper walletSettlementMapper,
            BcosWalletChainService chainService) {
        this.walletProperties = walletProperties;
        this.walletAccountMapper = walletAccountMapper;
        this.walletSettlementMapper = walletSettlementMapper;
        this.chainService = chainService;
    }

    public boolean isEnabled() {
        return walletProperties.isEnabled();
    }

    public WalletServiceStatusResponse status() {
        var response = new WalletServiceStatusResponse();
        response.setService("AllianceChainPersonalWallet");
        response.setEnabled(isEnabled());
        response.setReady(isEnabled());
        response.setChainEnabled(chainService.isChainEnabled());
        response.setChainReady(chainService.isReady());
        response.setPeer(chainService.getPeer());
        response.setGroup(chainService.getGroup());
        response.setCertPath(chainService.getCertPath());
        response.setKeyStoreDir(chainService.getKeyStoreDir());
        response.setSmCrypto(chainService.isSmCrypto());
        response.setSettlementContractAddress(chainService.getSettlementContractAddress());
        response.setLastError(chainService.getLastError());
        return response;
    }

    @Transactional
    public UserWalletAccount upsertWallet(WalletAccountRequest request) {
        requireEnabled();
        if (request == null || isBlank(request.getWalletUserId())) {
            throw new IllegalArgumentException("walletUserId is required");
        }
        if (isBlank(request.getConnectorId())) {
            throw new IllegalArgumentException("connectorId is required");
        }

        var now = Instant.now().toString();
        var existing = walletAccountMapper.findByWalletUserAndConnector(request.getWalletUserId(), request.getConnectorId());
        var target = existing != null ? existing : new UserWalletAccount();
        if (existing == null) {
            target.setCreateTime(now);
            target.setBalance(0L);
        }

        target.setWalletUserId(request.getWalletUserId());
        target.setWalletName(firstNonBlank(request.getWalletName(), target.getWalletName(), request.getWalletUserId()));
        target.setPublisherUserId(firstNonBlank(request.getPublisherUserId(), target.getPublisherUserId(), request.getWalletUserId()));
        target.setPublisherOrgId(firstNonBlank(request.getPublisherOrgId(), target.getPublisherOrgId()));
        target.setOwnerDeptId(firstNonBlank(request.getOwnerDeptId(), target.getOwnerDeptId()));
        target.setConnectorId(request.getConnectorId());
        target.setConnectorName(firstNonBlank(request.getConnectorName(), target.getConnectorName(), request.getConnectorId()));
        target.setWalletAddress(firstNonBlank(request.getWalletAddress(), target.getWalletAddress()));
        target.setWalletDid(firstNonBlank(request.getWalletDid(), target.getWalletDid()));
        target.setSettlementRatioBps(normalizeRatio(firstPositive(request.getSettlementRatioBps(), target.getSettlementRatioBps(), 10000)));
        target.setStatus(firstNonBlank(request.getStatus(), target.getStatus(), STATUS_ACTIVE));
        target.setUpdateTime(now);

        if (existing == null) {
            walletAccountMapper.insert(target);
        } else {
            walletAccountMapper.updateById(target);
        }
        return target;
    }

    public UserWalletAccount findWallet(String walletUserId, String connectorId) {
        requireEnabled();
        if (isBlank(walletUserId) || isBlank(connectorId)) {
            return null;
        }
        return walletAccountMapper.findByWalletUserAndConnector(walletUserId, connectorId);
    }

    public List<UserWalletAccount> findWallets(String walletUserId, String connectorId, int limit) {
        requireEnabled();
        return walletAccountMapper.findRecent(walletUserId, connectorId, Math.max(1, limit));
    }

    public WalletSettlementRecord findSettlement(String settlementId) {
        requireEnabled();
        if (isBlank(settlementId)) {
            return null;
        }
        return walletSettlementMapper.findBySettlementId(settlementId);
    }

    public List<WalletSettlementRecord> findSettlements(String walletUserId, String connectorId, int limit) {
        requireEnabled();
        return walletSettlementMapper.findRecent(walletUserId, connectorId, Math.max(1, limit));
    }

    @Transactional
    public WalletSettlementOutcome recordSettlement(WalletSettlementRequest request) {
        requireEnabled();
        if (request == null) {
            throw new IllegalArgumentException("wallet settlement request is required");
        }

        var publisherUserId = firstNonBlank(request.getPublisherUserId());
        var connectorId = firstNonBlank(request.getConnectorId());
        if (isBlank(publisherUserId)) {
            return skippedOutcome(request, SETTLEMENT_SKIPPED_NO_PUBLISHER, "publisherUserId is required for wallet settlement");
        }
        if (isBlank(connectorId)) {
            return skippedOutcome(request, SETTLEMENT_SKIPPED_NO_CONNECTOR, "connectorId is required for wallet settlement");
        }
        if (request.getRewardAmount() == null || request.getRewardAmount() <= 0
                || !"CONFIRMED".equalsIgnoreCase(firstNonBlank(request.getRewardStatus()))) {
            return skippedOutcome(request, SETTLEMENT_SKIPPED_ZERO_REWARD, "confirmed reward outcome is required for wallet settlement");
        }

        var wallet = walletAccountMapper.findByWalletUserAndConnector(publisherUserId, connectorId);
        if (wallet == null || !STATUS_ACTIVE.equalsIgnoreCase(firstNonBlank(wallet.getStatus(), STATUS_ACTIVE))) {
            return skippedOutcome(request, SETTLEMENT_SKIPPED_NO_WALLET,
                    "no active wallet found for walletUserId=" + publisherUserId + " connectorId=" + connectorId);
        }

        var settlementId = buildSettlementId(request, wallet);
        var existing = walletSettlementMapper.findBySettlementId(settlementId);
        if (existing != null) {
            // Connector 可能因为补偿或重试重复触发，这里用固定 settlementId 保证幂等。
            return toOutcome(existing, true, "wallet settlement already exists");
        }

        var now = Instant.now().toString();
        var ratioBps = normalizeRatio(firstPositive(wallet.getSettlementRatioBps(), 10000));
        // 分账金额向上取整且最小为 1，避免小额奖励在用户侧被吞掉。
        var settlementAmount = ratioBps <= 0
                ? 0L
                : Math.max(1L, (request.getRewardAmount() * ratioBps + 9999L) / 10000L);
        if (settlementAmount <= 0) {
            return skippedOutcome(request, SETTLEMENT_SKIPPED_ZERO_REWARD, "computed settlement amount is zero");
        }

        var record = new WalletSettlementRecord();
        record.setSettlementId(settlementId);
        record.setTransferId(firstNonBlank(request.getTransferId(), settlementId));
        record.setContractId(firstNonBlank(request.getContractId()));
        record.setAssetId(firstNonBlank(request.getAssetId()));
        record.setConnectorId(connectorId);
        record.setConnectorName(firstNonBlank(request.getConnectorName(), wallet.getConnectorName(), connectorId));
        record.setProviderNodeDid(firstNonBlank(request.getProviderNodeDid()));
        record.setPublisherUserId(publisherUserId);
        record.setPublisherOrgId(firstNonBlank(request.getPublisherOrgId(), wallet.getPublisherOrgId()));
        record.setOwnerDeptId(firstNonBlank(request.getOwnerDeptId(), wallet.getOwnerDeptId()));
        record.setRequesterUserId(firstNonBlank(request.getRequesterUserId()));
        record.setRequesterOrgId(firstNonBlank(request.getRequesterOrgId()));
        record.setWalletUserId(wallet.getWalletUserId());
        record.setWalletName(firstNonBlank(wallet.getWalletName(), wallet.getWalletUserId()));
        record.setWalletAddress(firstNonBlank(wallet.getWalletAddress()));
        record.setWalletDid(firstNonBlank(wallet.getWalletDid()));
        record.setSourceRewardId(firstNonBlank(request.getRewardId()));
        record.setSourceRewardAmount(request.getRewardAmount());
        record.setSettlementRatioBps(ratioBps);
        record.setSettlementAmount(settlementAmount);
        record.setStatus(SETTLEMENT_PENDING);
        record.setTxHash("PENDING");
        record.setCreateTime(now);
        record.setUpdateTime(now);

        walletSettlementMapper.insert(record);

        if (chainService.isReady() && !isBlank(record.getWalletAddress())) {
            // 钱包项目自己负责把“平台给个人钱包分账”这件事锚定上链。
            var chainResult = chainService.recordSettlement(record);
            if (chainResult.succeeded()) {
                record.setStatus(SETTLEMENT_ANCHORED);
                record.setTxHash(chainResult.txHash());
            } else {
                record.setStatus(SETTLEMENT_ANCHOR_FAILED);
                record.setTxHash("CHAIN_ERROR:" + chainResult.errorDetail());
            }
            record.setUpdateTime(Instant.now().toString());
            walletSettlementMapper.updateById(record);
        }

        walletAccountMapper.addBalance(wallet.getWalletUserId(), wallet.getConnectorId(), settlementAmount, Instant.now().toString());
        return toOutcome(record, true, "wallet settlement recorded");
    }

    private WalletSettlementOutcome skippedOutcome(WalletSettlementRequest request, String status, String message) {
        // 跳过类结果也返回结构化响应，方便 Connector 继续回写业务台账。
        var outcome = new WalletSettlementOutcome();
        outcome.setRecorded(false);
        outcome.setMessage(message);
        outcome.setSettlementId(firstNonBlank(request == null ? null : request.getTransferId(),
                request == null ? null : request.getContractId(),
                request == null ? null : request.getAssetId()));
        if (request != null) {
            outcome.setTransferId(firstNonBlank(request.getTransferId()));
            outcome.setContractId(firstNonBlank(request.getContractId()));
            outcome.setAssetId(firstNonBlank(request.getAssetId()));
            outcome.setConnectorId(firstNonBlank(request.getConnectorId()));
            outcome.setConnectorName(firstNonBlank(request.getConnectorName()));
            outcome.setProviderNodeDid(firstNonBlank(request.getProviderNodeDid()));
            outcome.setPublisherUserId(firstNonBlank(request.getPublisherUserId()));
            outcome.setPublisherOrgId(firstNonBlank(request.getPublisherOrgId()));
            outcome.setOwnerDeptId(firstNonBlank(request.getOwnerDeptId()));
            outcome.setRequesterUserId(firstNonBlank(request.getRequesterUserId()));
            outcome.setRequesterOrgId(firstNonBlank(request.getRequesterOrgId()));
            outcome.setSourceRewardId(firstNonBlank(request.getRewardId()));
            outcome.setSourceRewardAmount(firstPositive(request.getRewardAmount(), 0L));
        }
        outcome.setSettlementRatioBps(0);
        outcome.setSettlementAmount(0L);
        outcome.setStatus(status);
        outcome.setTxHash("");
        return outcome;
    }

    private WalletSettlementOutcome toOutcome(WalletSettlementRecord record, boolean recorded, String message) {
        var outcome = new WalletSettlementOutcome();
        outcome.setRecorded(recorded);
        outcome.setMessage(message);
        outcome.setId(record.getId());
        outcome.setSettlementId(record.getSettlementId());
        outcome.setTransferId(record.getTransferId());
        outcome.setContractId(record.getContractId());
        outcome.setAssetId(record.getAssetId());
        outcome.setConnectorId(record.getConnectorId());
        outcome.setConnectorName(record.getConnectorName());
        outcome.setProviderNodeDid(record.getProviderNodeDid());
        outcome.setPublisherUserId(record.getPublisherUserId());
        outcome.setPublisherOrgId(record.getPublisherOrgId());
        outcome.setOwnerDeptId(record.getOwnerDeptId());
        outcome.setRequesterUserId(record.getRequesterUserId());
        outcome.setRequesterOrgId(record.getRequesterOrgId());
        outcome.setWalletUserId(record.getWalletUserId());
        outcome.setWalletName(record.getWalletName());
        outcome.setWalletAddress(record.getWalletAddress());
        outcome.setWalletDid(record.getWalletDid());
        outcome.setSourceRewardId(record.getSourceRewardId());
        outcome.setSourceRewardAmount(record.getSourceRewardAmount());
        outcome.setSettlementRatioBps(record.getSettlementRatioBps());
        outcome.setSettlementAmount(record.getSettlementAmount());
        outcome.setStatus(record.getStatus());
        outcome.setTxHash(record.getTxHash());
        outcome.setCreateTime(record.getCreateTime());
        outcome.setUpdateTime(record.getUpdateTime());
        return outcome;
    }

    private String buildSettlementId(WalletSettlementRequest request, UserWalletAccount wallet) {
        return firstNonBlank(request.getTransferId(), request.getContractId(), request.getAssetId())
                + ":" + wallet.getWalletUserId() + ":" + wallet.getConnectorId();
    }

    private int normalizeRatio(Integer ratioBps) {
        var value = firstPositive(ratioBps, 10000);
        if (value < 0) {
            return 0;
        }
        return Math.min(value, 10000);
    }

    private String firstNonBlank(String... values) {
        for (var value : values) {
            if (value != null && !value.isBlank()) {
                return value;
            }
        }
        return "";
    }

    private Integer firstPositive(Integer... values) {
        for (var value : values) {
            if (value != null && value >= 0) {
                return value;
            }
        }
        return 0;
    }

    private Long firstPositive(Long... values) {
        for (var value : values) {
            if (value != null && value >= 0) {
                return value;
            }
        }
        return 0L;
    }

    private boolean isBlank(String value) {
        return value == null || value.isBlank();
    }

    private void requireEnabled() {
        if (!isEnabled()) {
            throw new IllegalStateException("Wallet service is disabled");
        }
    }
}
