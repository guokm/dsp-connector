package org.tds.walletservice.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.dao.DataAccessException;
import org.springframework.transaction.annotation.Transactional;
import org.tds.walletservice.api.WalletAccountRequest;
import org.tds.walletservice.api.WalletRechargeOutcome;
import org.tds.walletservice.api.WalletRechargeRequest;
import org.tds.walletservice.api.WalletServiceStatusResponse;
import org.tds.walletservice.api.WalletSettlementOutcome;
import org.tds.walletservice.api.WalletSettlementRequest;
import org.tds.walletservice.chain.BcosWalletChainService;
import org.tds.walletservice.config.WalletProperties;
import org.tds.walletservice.domain.UserWalletAccount;
import org.tds.walletservice.domain.WalletConnectorBinding;
import org.tds.walletservice.domain.WalletRechargeRecord;
import org.tds.walletservice.domain.WalletSettlementRecord;
import org.tds.walletservice.persistence.WalletConnectorBindingMapper;
import org.tds.walletservice.persistence.WalletRechargeMapper;
import org.tds.walletservice.persistence.UserWalletAccountMapper;
import org.tds.walletservice.persistence.WalletSettlementMapper;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.Instant;
import java.util.ArrayList;
import java.util.HexFormat;
import java.util.LinkedHashMap;
import java.util.List;

@Service
public class WalletApplicationService {
    private static final Logger LOGGER = LoggerFactory.getLogger(WalletApplicationService.class);
    private static final int MAX_LEDGER_TX_HASH_LENGTH = 1024;
    private static final String STATUS_ACTIVE = "ACTIVE";
    private static final String SETTLEMENT_PENDING = "PENDING";
    private static final String SETTLEMENT_ANCHORED = "ANCHORED";
    private static final String SETTLEMENT_ANCHOR_FAILED = "ANCHOR_FAILED";
    private static final String SETTLEMENT_LOCAL_RECORDED = "LOCAL_RECORDED";
    private static final String SETTLEMENT_SKIPPED_NO_WALLET = "SKIPPED_NO_WALLET";
    private static final String SETTLEMENT_SKIPPED_NO_PUBLISHER = "SKIPPED_NO_PUBLISHER";
    private static final String SETTLEMENT_SKIPPED_NO_CONNECTOR = "SKIPPED_NO_CONNECTOR";
    private static final String SETTLEMENT_SKIPPED_ZERO_REWARD = "SKIPPED_ZERO_REWARD";
    private static final String RECHARGE_PENDING = "PENDING";
    private static final String RECHARGE_CONFIRMED = "CONFIRMED";
    private static final String RECHARGE_FAILED = "FAILED";
    private static final String RECHARGE_LOCAL_RECORDED = "LOCAL_RECORDED";
    private static final String SOURCE_MANUAL_TOPUP = "MANUAL_TOPUP";
    private static final String TX_HASH_LOCAL_ONLY = "LOCAL_ONLY:CHAIN_DISABLED";

    private final WalletProperties walletProperties;
    private final UserWalletAccountMapper walletAccountMapper;
    private final WalletConnectorBindingMapper walletConnectorBindingMapper;
    private final WalletSettlementMapper walletSettlementMapper;
    private final WalletRechargeMapper walletRechargeMapper;
    private final BcosWalletChainService chainService;
    private final JdbcTemplate jdbcTemplate;

    public WalletApplicationService(WalletProperties walletProperties,
            UserWalletAccountMapper walletAccountMapper,
            WalletConnectorBindingMapper walletConnectorBindingMapper,
            WalletSettlementMapper walletSettlementMapper,
            WalletRechargeMapper walletRechargeMapper,
            BcosWalletChainService chainService,
            JdbcTemplate jdbcTemplate) {
        this.walletProperties = walletProperties;
        this.walletAccountMapper = walletAccountMapper;
        this.walletConnectorBindingMapper = walletConnectorBindingMapper;
        this.walletSettlementMapper = walletSettlementMapper;
        this.walletRechargeMapper = walletRechargeMapper;
        this.chainService = chainService;
        this.jdbcTemplate = jdbcTemplate;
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
        response.setTokenReady(chainService.isTokenReady());
        response.setPeer(chainService.getPeer());
        response.setGroup(chainService.getGroup());
        response.setCertPath(chainService.getCertPath());
        response.setKeyStoreDir(chainService.getKeyStoreDir());
        response.setSmCrypto(chainService.isSmCrypto());
        response.setSettlementContractAddress(chainService.getSettlementContractAddress());
        response.setTokenContractAddress(chainService.getTokenContractAddress());
        response.setLastError(chainService.getLastError());
        return response;
    }

    @Transactional
    public UserWalletAccount upsertWallet(WalletAccountRequest request) {
        requireEnabled();
        if (request == null || isBlank(request.getWalletUserId())) {
            throw new IllegalArgumentException("walletUserId is required");
        }
        if (isBlank(request.getConnectorDid()) && isBlank(request.getConnectorId())) {
            throw new IllegalArgumentException("connectorDid or connectorId is required");
        }

        var now = Instant.now().toString();
        var existing = walletAccountMapper.findByWalletUserId(request.getWalletUserId());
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
        target.setWalletAddress(firstNonBlank(request.getWalletAddress(), target.getWalletAddress(), generateWalletAddress(request)));
        target.setWalletDid(emptyToNull(firstNonBlank(request.getWalletDid(), target.getWalletDid())));
        target.setStatus(firstNonBlank(request.getStatus(), target.getStatus(), STATUS_ACTIVE));
        target.setUpdateTime(now);

        if (existing == null) {
            walletAccountMapper.insert(target);
        } else {
            walletAccountMapper.updateById(target);
        }

        upsertConnectorBinding(target, request, now);
        return hydrateWallet(target, request.getConnectorDid(), request.getConnectorId());
    }

    public UserWalletAccount findWallet(String walletUserId, String connectorId, String connectorDid) {
        requireEnabled();
        if (isBlank(walletUserId)) {
            return null;
        }

        var wallet = walletAccountMapper.findByWalletUserId(walletUserId);
        if (wallet == null) {
            return null;
        }

        var hydrated = hydrateWallet(wallet, connectorDid, connectorId);
        if (hasConnectorFilter(connectorDid, connectorId) && hydrated.getConnectorBindings().isEmpty()) {
            return null;
        }
        return hydrated;
    }

    public List<UserWalletAccount> findWallets(String walletUserId, String connectorId, String connectorDid, int limit) {
        return findWallets(walletUserId, connectorId, connectorDid, 0, limit);
    }

    public int countWallets(String walletUserId, String connectorId, String connectorDid) {
        requireEnabled();
        if (hasConnectorFilter(connectorDid, connectorId)) {
            return walletConnectorBindingMapper.countDistinctWalletAccounts(walletUserId, connectorId, connectorDid);
        }
        return walletAccountMapper.countRecent(walletUserId);
    }

    public List<UserWalletAccount> findWallets(String walletUserId, String connectorId, String connectorDid, int offset, int limit) {
        requireEnabled();
        var normalizedOffset = Math.max(0, offset);
        var normalizedLimit = Math.max(1, limit);

        if (hasConnectorFilter(connectorDid, connectorId)) {
            var accountIds = walletConnectorBindingMapper.findWalletAccountIds(walletUserId, connectorId, connectorDid,
                    normalizedOffset, normalizedLimit);
            if (accountIds == null || accountIds.isEmpty()) {
                return List.of();
            }

            var accounts = walletAccountMapper.findByIds(accountIds);
            return accountIds.stream()
                    .map(id -> accounts.stream().filter(item -> id.equals(item.getId())).findFirst().orElse(null))
                    .filter(java.util.Objects::nonNull)
                    .map(account -> hydrateWallet(account, connectorDid, connectorId))
                    .toList();
        }

        return walletAccountMapper.findRecent(walletUserId, normalizedOffset, normalizedLimit).stream()
                .map(account -> hydrateWallet(account, connectorDid, connectorId))
                .toList();
    }

    public WalletSettlementRecord findSettlement(String settlementId) {
        requireEnabled();
        if (isBlank(settlementId)) {
            return null;
        }
        return walletSettlementMapper.findBySettlementId(settlementId);
    }

    public List<WalletSettlementRecord> findSettlements(String walletUserId, String connectorId, String connectorDid, int limit) {
        return findSettlements(walletUserId, connectorId, connectorDid, 0, limit);
    }

    public int countSettlements(String walletUserId, String connectorId, String connectorDid) {
        requireEnabled();
        return walletSettlementMapper.countRecent(walletUserId, connectorId, connectorDid);
    }

    public List<WalletSettlementRecord> findSettlements(String walletUserId, String connectorId, String connectorDid, int offset, int limit) {
        requireEnabled();
        return walletSettlementMapper.findRecent(walletUserId, connectorId, connectorDid, Math.max(0, offset), Math.max(1, limit));
    }

    public WalletRechargeRecord findRecharge(String rechargeId) {
        requireEnabled();
        if (isBlank(rechargeId)) {
            return null;
        }
        return walletRechargeMapper.findByRechargeId(rechargeId);
    }

    public List<WalletRechargeRecord> findRecharges(String walletUserId, String walletDid,
            String connectorId, String connectorDid, String status, int limit) {
        return findRecharges(walletUserId, walletDid, connectorId, connectorDid, status, 0, limit);
    }

    public int countRecharges(String walletUserId, String walletDid,
            String connectorId, String connectorDid, String status) {
        requireEnabled();
        return walletRechargeMapper.countRecent(walletUserId, walletDid, connectorId, connectorDid, status);
    }

    public List<WalletRechargeRecord> findRecharges(String walletUserId, String walletDid,
            String connectorId, String connectorDid, String status, int offset, int limit) {
        requireEnabled();
        return walletRechargeMapper.findRecent(walletUserId, walletDid, connectorId, connectorDid, status,
                Math.max(0, offset), Math.max(1, limit));
    }

    @Transactional
    public WalletRechargeOutcome recordRecharge(WalletRechargeRequest request) {
        requireEnabled();
        if (request == null) {
            throw new IllegalArgumentException("wallet recharge request is required");
        }
        if (request.getAmount() == null || request.getAmount() <= 0L) {
            throw new IllegalArgumentException("amount must be greater than 0");
        }

        var wallet = resolveRechargeWallet(request);
        if (wallet == null) {
            throw new IllegalArgumentException("no wallet found for walletUserId/walletDid and connector filter");
        }
        if (!STATUS_ACTIVE.equalsIgnoreCase(firstNonBlank(wallet.getStatus(), STATUS_ACTIVE))) {
            throw new IllegalArgumentException("wallet is not active: " + wallet.getWalletUserId());
        }
        var chainRechargeEnabled = chainService.isTokenReady();
        if (chainRechargeEnabled && isBlank(wallet.getWalletAddress())) {
            throw new IllegalArgumentException("walletAddress is required for wallet recharge");
        }
        if (!isBlank(request.getWalletAddress())
                && !isBlank(wallet.getWalletAddress())
                && !request.getWalletAddress().equalsIgnoreCase(firstNonBlank(wallet.getWalletAddress()))) {
            throw new IllegalArgumentException("walletAddress does not match the registered wallet address");
        }

        var binding = resolveConnectorBinding(wallet, request.getConnectorDid(), request.getConnectorId());
        var rechargeId = firstNonBlank(request.getRechargeId(), buildRechargeId(wallet));
        var existing = walletRechargeMapper.findByRechargeId(rechargeId);
        if (existing != null) {
            return toRechargeOutcome(existing, true, "wallet recharge already exists");
        }

        var now = Instant.now().toString();
        var record = new WalletRechargeRecord();
        record.setRechargeId(rechargeId);
        record.setWalletUserId(firstNonBlank(wallet.getWalletUserId()));
        record.setWalletName(firstNonBlank(wallet.getWalletName(), wallet.getWalletUserId()));
        record.setWalletAddress(firstNonBlank(wallet.getWalletAddress()));
        record.setWalletDid(firstNonBlank(wallet.getWalletDid()));
        record.setConnectorId(firstNonBlank(request.getConnectorId(), binding == null ? null : binding.getConnectorId()));
        record.setConnectorDid(firstNonBlank(request.getConnectorDid(), binding == null ? null : binding.getConnectorDid()));
        record.setAmount(request.getAmount());
        record.setOperatorId(firstNonBlank(request.getOperatorId()));
        record.setOperatorName(firstNonBlank(request.getOperatorName(), request.getOperatorId(), "system"));
        record.setReason(firstNonBlank(request.getReason()));
        record.setSourceType(firstNonBlank(request.getSourceType(), SOURCE_MANUAL_TOPUP));
        record.setStatus(RECHARGE_PENDING);
        record.setTxHash("PENDING");
        record.setCreateTime(now);
        record.setUpdateTime(now);
        walletRechargeMapper.insert(record);

        if (!chainRechargeEnabled) {
            record.setStatus(RECHARGE_LOCAL_RECORDED);
            record.setTxHash(fitLedgerTxHash(TX_HASH_LOCAL_ONLY));
            walletAccountMapper.addBalance(record.getWalletUserId(), request.getAmount(), Instant.now().toString());
        } else {
            var chainResult = chainService.rechargeDid(
                    rechargeId,
                    buildRechargeReference(wallet),
                    record.getWalletAddress(),
                    request.getAmount());
            if (chainResult.succeeded()) {
                record.setStatus(RECHARGE_CONFIRMED);
                record.setTxHash(fitLedgerTxHash(chainResult.txHash()));
                walletAccountMapper.addBalance(record.getWalletUserId(), request.getAmount(), Instant.now().toString());
            } else {
                record.setStatus(RECHARGE_FAILED);
                record.setTxHash(fitLedgerTxHash("CHAIN_ERROR:" + chainResult.errorDetail()));
            }
        }
        record.setUpdateTime(Instant.now().toString());
        walletRechargeMapper.updateById(record);
        return toRechargeOutcome(record, true,
                RECHARGE_LOCAL_RECORDED.equals(record.getStatus())
                        ? "wallet recharge recorded locally"
                        : RECHARGE_CONFIRMED.equals(record.getStatus())
                        ? "wallet recharge recorded"
                        : "wallet recharge failed");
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
        var rewardStatus = firstNonBlank(request.getRewardStatus());
        if (request.getRewardAmount() == null || request.getRewardAmount() <= 0
                || !(RECHARGE_CONFIRMED.equalsIgnoreCase(rewardStatus)
                || SETTLEMENT_LOCAL_RECORDED.equalsIgnoreCase(rewardStatus))) {
            return skippedOutcome(request, SETTLEMENT_SKIPPED_ZERO_REWARD, "confirmed reward outcome is required for wallet settlement");
        }

        var wallet = walletAccountMapper.findByWalletUserId(publisherUserId);
        if (wallet == null || !STATUS_ACTIVE.equalsIgnoreCase(firstNonBlank(wallet.getStatus(), STATUS_ACTIVE))) {
            return skippedOutcome(request, SETTLEMENT_SKIPPED_NO_WALLET,
                    "no active wallet found for walletUserId=" + publisherUserId);
        }

        wallet = hydrateWallet(wallet, null, null);
        var binding = resolveConnectorBinding(wallet, request.getProviderNodeDid(), connectorId);
        if (binding == null || !STATUS_ACTIVE.equalsIgnoreCase(firstNonBlank(binding.getStatus(), STATUS_ACTIVE))) {
            return skippedOutcome(request, SETTLEMENT_SKIPPED_NO_WALLET,
                    "no active wallet binding found for walletUserId=" + publisherUserId
                            + " connectorDid=" + firstNonBlank(request.getProviderNodeDid())
                            + " connectorId=" + connectorId);
        }

        var settlementId = buildSettlementId(request, wallet, binding);
        var existing = walletSettlementMapper.findBySettlementId(settlementId);
        if (existing != null) {
            // Connector 可能因为补偿或重试重复触发，这里用固定 settlementId 保证幂等。
            return toOutcome(existing, true, "wallet settlement already exists");
        }

        var now = Instant.now().toString();
        var ratioBps = normalizeRatio(firstPositive(binding.getSettlementRatioBps(), 10000));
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
        record.setConnectorId(firstNonBlank(request.getConnectorId(), binding.getConnectorId(), connectorId));
        record.setConnectorName(firstNonBlank(request.getConnectorName(), binding.getConnectorName(), record.getConnectorId(), binding.getConnectorDid()));
        record.setProviderNodeDid(firstNonBlank(request.getProviderNodeDid(), binding.getConnectorDid()));
        record.setPublisherUserId(publisherUserId);
        record.setPublisherOrgId(firstNonBlank(request.getPublisherOrgId(), wallet.getPublisherOrgId()));
        record.setOwnerDeptId(firstNonBlank(request.getOwnerDeptId(), wallet.getOwnerDeptId()));
        record.setRequesterUserId(firstNonBlank(request.getRequesterUserId()));
        record.setRequesterOrgId(firstNonBlank(request.getRequesterOrgId()));
        record.setWalletUserId(wallet.getWalletUserId());
        record.setWalletName(firstNonBlank(wallet.getWalletName(), wallet.getWalletUserId()));
        record.setWalletAddress(firstNonBlank(wallet.getWalletAddress()));
        record.setWalletDid(firstNonBlank(wallet.getWalletDid(), binding.getWalletDid()));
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
                record.setTxHash(fitLedgerTxHash(chainResult.txHash()));
            } else {
                record.setStatus(SETTLEMENT_ANCHOR_FAILED);
                record.setTxHash(fitLedgerTxHash("CHAIN_ERROR:" + chainResult.errorDetail()));
            }
        } else {
            record.setStatus(SETTLEMENT_LOCAL_RECORDED);
            record.setTxHash(fitLedgerTxHash(TX_HASH_LOCAL_ONLY));
        }
        record.setUpdateTime(Instant.now().toString());
        walletSettlementMapper.updateById(record);

        walletAccountMapper.addBalance(wallet.getWalletUserId(), settlementAmount, Instant.now().toString());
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

    private WalletRechargeOutcome toRechargeOutcome(WalletRechargeRecord record, boolean recorded, String message) {
        var outcome = new WalletRechargeOutcome();
        outcome.setRecorded(recorded);
        outcome.setMessage(message);
        outcome.setId(record.getId());
        outcome.setRechargeId(record.getRechargeId());
        outcome.setWalletUserId(record.getWalletUserId());
        outcome.setWalletName(record.getWalletName());
        outcome.setWalletAddress(record.getWalletAddress());
        outcome.setWalletDid(record.getWalletDid());
        outcome.setConnectorId(record.getConnectorId());
        outcome.setConnectorDid(record.getConnectorDid());
        outcome.setAmount(record.getAmount());
        outcome.setOperatorId(record.getOperatorId());
        outcome.setOperatorName(record.getOperatorName());
        outcome.setReason(record.getReason());
        outcome.setSourceType(record.getSourceType());
        outcome.setStatus(record.getStatus());
        outcome.setTxHash(record.getTxHash());
        outcome.setCreateTime(record.getCreateTime());
        outcome.setUpdateTime(record.getUpdateTime());

        var wallet = !isBlank(record.getWalletUserId()) ? walletAccountMapper.findByWalletUserId(record.getWalletUserId())
                : !isBlank(record.getWalletDid()) ? walletAccountMapper.findByWalletDid(record.getWalletDid()) : null;
        outcome.setWalletBalance(wallet == null ? null : wallet.getBalance());
        var chainBalance = chainService.queryTokenBalance(record.getWalletAddress());
        outcome.setChainBalance(chainBalance < 0L ? null : chainBalance);
        return outcome;
    }

    private String buildSettlementId(WalletSettlementRequest request, UserWalletAccount wallet, WalletConnectorBinding binding) {
        return firstNonBlank(request.getTransferId(), request.getContractId(), request.getAssetId())
                + ":" + wallet.getWalletUserId() + ":" + firstNonBlank(binding.getConnectorDid(), binding.getConnectorId());
    }

    private int normalizeRatio(Integer ratioBps) {
        var value = firstPositive(ratioBps, 10000);
        if (value < 0) {
            return 0;
        }
        return Math.min(value, 10000);
    }

    private String fitLedgerTxHash(String value) {
        if (isBlank(value)) {
            return "";
        }
        if (value.length() <= MAX_LEDGER_TX_HASH_LENGTH) {
            return value;
        }
        return value.substring(0, MAX_LEDGER_TX_HASH_LENGTH - 3) + "...";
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

    private UserWalletAccount hydrateWallet(UserWalletAccount wallet, String connectorDid, String connectorId) {
        if (wallet == null) {
            return null;
        }

        var bindings = loadConnectorBindings(wallet);
        if (hasConnectorFilter(connectorDid, connectorId)) {
            var filtered = new ArrayList<WalletConnectorBinding>();
            for (var binding : bindings) {
                if (matchesConnector(binding, connectorDid, connectorId)) {
                    filtered.add(binding);
                }
            }
            wallet.setConnectorBindings(filtered);
        } else {
            wallet.setConnectorBindings(bindings);
        }
        return wallet;
    }

    private UserWalletAccount resolveRechargeWallet(WalletRechargeRequest request) {
        UserWalletAccount wallet = null;
        if (!isBlank(request.getWalletUserId())) {
            wallet = walletAccountMapper.findByWalletUserId(request.getWalletUserId());
        }
        if (wallet == null && !isBlank(request.getWalletDid())) {
            wallet = walletAccountMapper.findByWalletDid(request.getWalletDid());
        }
        if (wallet == null) {
            return null;
        }
        var hydrated = hydrateWallet(wallet, request.getConnectorDid(), request.getConnectorId());
        if (hasConnectorFilter(request.getConnectorDid(), request.getConnectorId())
                && resolveConnectorBinding(hydrated, request.getConnectorDid(), request.getConnectorId()) == null) {
            return null;
        }
        return hydrated;
    }

    private String buildRechargeId(UserWalletAccount wallet) {
        return "recharge:" + firstNonBlank(wallet == null ? null : wallet.getWalletUserId(),
                wallet == null ? null : wallet.getWalletDid(),
                wallet == null ? null : wallet.getWalletAddress(),
                "unknown") + ":" + Instant.now().toEpochMilli();
    }

    private String buildRechargeReference(UserWalletAccount wallet) {
        return "wallet-topup:" + firstNonBlank(wallet == null ? null : wallet.getWalletDid(),
                wallet == null ? null : wallet.getWalletUserId(),
                wallet == null ? null : wallet.getWalletAddress(),
                "unknown");
    }

    private List<WalletConnectorBinding> loadConnectorBindings(UserWalletAccount wallet) {
        if (wallet == null || wallet.getId() == null) {
            return List.of();
        }

        var bindings = walletConnectorBindingMapper.findByWalletAccountId(wallet.getId());
        if (!bindings.isEmpty()) {
            return bindings;
        }

        bootstrapLegacyBindingsIfNeeded(wallet);
        return walletConnectorBindingMapper.findByWalletAccountId(wallet.getId());
    }

    private void bootstrapLegacyBindingsIfNeeded(UserWalletAccount wallet) {
        try {
            var rows = jdbcTemplate.queryForList("""
                    SELECT connector_id, connector_name, settlement_ratio_bps, status, create_time, update_time
                    FROM user_wallet_account
                    WHERE wallet_user_id = ?
                      AND connector_id IS NOT NULL
                      AND connector_id <> ''
                    ORDER BY update_time DESC, id DESC
                    """, wallet.getWalletUserId());

            for (var row : rows) {
                var connectorId = trimToNull(asString(row.get("connector_id")));
                if (connectorId == null) {
                    continue;
                }
                if (walletConnectorBindingMapper.findByWalletAccountAndConnectorId(wallet.getId(), connectorId) != null) {
                    continue;
                }

                var binding = new WalletConnectorBinding();
                binding.setWalletAccountId(wallet.getId());
                binding.setWalletUserId(wallet.getWalletUserId());
                binding.setWalletDid(emptyToNull(wallet.getWalletDid()));
                binding.setConnectorId(connectorId);
                binding.setConnectorName(firstNonBlank(asString(row.get("connector_name")), connectorId));
                binding.setSettlementRatioBps(normalizeRatio(asInteger(row.get("settlement_ratio_bps"), 10000)));
                binding.setStatus(firstNonBlank(asString(row.get("status")), STATUS_ACTIVE));
                binding.setCreateTime(firstNonBlank(asString(row.get("create_time")), Instant.now().toString()));
                binding.setUpdateTime(firstNonBlank(asString(row.get("update_time")), binding.getCreateTime()));
                walletConnectorBindingMapper.insert(binding);
            }
        } catch (DataAccessException exception) {
            LOGGER.debug("Legacy wallet connector bootstrap skipped: {}", exception.getMessage());
        }
    }

    private void upsertConnectorBinding(UserWalletAccount wallet, WalletAccountRequest request, String now) {
        if (wallet == null || wallet.getId() == null) {
            return;
        }
        if (isBlank(request.getConnectorDid()) && isBlank(request.getConnectorId())) {
            return;
        }

        var existing = findBindingByConnector(wallet.getId(), request.getConnectorDid(), request.getConnectorId());
        var target = existing != null ? existing : new WalletConnectorBinding();
        if (existing == null) {
            target.setCreateTime(now);
        }

        target.setWalletAccountId(wallet.getId());
        target.setWalletUserId(wallet.getWalletUserId());
        target.setWalletDid(emptyToNull(firstNonBlank(wallet.getWalletDid(), request.getWalletDid(), target.getWalletDid())));
        target.setConnectorDid(emptyToNull(firstNonBlank(request.getConnectorDid(), target.getConnectorDid())));
        target.setConnectorId(emptyToNull(firstNonBlank(request.getConnectorId(), target.getConnectorId())));
        target.setConnectorName(firstNonBlank(request.getConnectorName(), target.getConnectorName(), request.getConnectorId(), request.getConnectorDid()));
        target.setSettlementRatioBps(normalizeRatio(firstPositive(request.getSettlementRatioBps(), target.getSettlementRatioBps(), 10000)));
        target.setStatus(firstNonBlank(request.getStatus(), target.getStatus(), STATUS_ACTIVE));
        target.setUpdateTime(now);

        if (existing == null) {
            walletConnectorBindingMapper.insert(target);
        } else {
            walletConnectorBindingMapper.updateById(target);
        }
    }

    private WalletConnectorBinding resolveConnectorBinding(UserWalletAccount wallet, String connectorDid, String connectorId) {
        var bindings = loadConnectorBindings(wallet);
        for (var binding : bindings) {
            if (matchesConnector(binding, connectorDid, connectorId)) {
                return binding;
            }
        }
        return null;
    }

    private WalletConnectorBinding findBindingByConnector(Long walletAccountId, String connectorDid, String connectorId) {
        if (walletAccountId == null) {
            return null;
        }

        if (!isBlank(connectorDid)) {
            var byDid = walletConnectorBindingMapper.findByWalletAccountAndConnectorDid(walletAccountId, connectorDid);
            if (byDid != null) {
                return byDid;
            }
        }
        if (!isBlank(connectorId)) {
            return walletConnectorBindingMapper.findByWalletAccountAndConnectorId(walletAccountId, connectorId);
        }
        return null;
    }

    private boolean matchesConnector(WalletConnectorBinding binding, String connectorDid, String connectorId) {
        if (binding == null) {
            return false;
        }
        if (!isBlank(connectorDid) && connectorDid.equalsIgnoreCase(firstNonBlank(binding.getConnectorDid()))) {
            return true;
        }
        return !isBlank(connectorId) && connectorId.equalsIgnoreCase(firstNonBlank(binding.getConnectorId()));
    }

    private boolean hasConnectorFilter(String connectorDid, String connectorId) {
        return !isBlank(connectorDid) || !isBlank(connectorId);
    }

    private String generateWalletAddress(WalletAccountRequest request) {
        try {
            var seed = firstNonBlank(
                    request == null ? null : request.getWalletUserId(),
                    request == null ? null : request.getWalletDid(),
                    request == null ? null : request.getPublisherOrgId(),
                    "wallet");
            var digest = MessageDigest.getInstance("SHA-256").digest(seed.getBytes(StandardCharsets.UTF_8));
            return "0x" + HexFormat.of().formatHex(digest, 0, 20);
        } catch (Exception exception) {
            throw new IllegalStateException("Failed to generate wallet address", exception);
        }
    }

    private String trimToNull(String value) {
        if (value == null) {
            return null;
        }
        var trimmed = value.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }

    private String emptyToNull(String value) {
        return trimToNull(value);
    }

    private String asString(Object value) {
        return value == null ? "" : String.valueOf(value);
    }

    private int asInteger(Object value, int defaultValue) {
        if (value instanceof Number number) {
            return number.intValue();
        }
        if (value == null) {
            return defaultValue;
        }
        try {
            return Integer.parseInt(String.valueOf(value));
        } catch (NumberFormatException ignored) {
            return defaultValue;
        }
    }

    private void requireEnabled() {
        if (!isEnabled()) {
            throw new IllegalStateException("Wallet service is disabled");
        }
    }
}
