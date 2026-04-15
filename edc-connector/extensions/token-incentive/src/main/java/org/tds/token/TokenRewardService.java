package org.tds.token;

import com.baomidou.mybatisplus.core.MybatisSqlSessionFactoryBuilder;
import com.zaxxer.hikari.HikariDataSource;
import org.apache.ibatis.mapping.Environment;
import org.apache.ibatis.session.Configuration;
import org.apache.ibatis.session.SqlSession;
import org.apache.ibatis.session.SqlSessionFactory;
import org.apache.ibatis.transaction.jdbc.JdbcTransactionFactory;
import org.eclipse.edc.spi.monitor.Monitor;
import org.eclipse.edc.spi.result.ServiceResult;
import org.fisco.bcos.sdk.v3.client.Client;
import org.fisco.bcos.sdk.v3.transaction.manager.AssembleTransactionProcessor;
import org.fisco.bcos.sdk.v3.transaction.manager.TransactionProcessorFactory;
import org.fisco.bcos.sdk.v3.transaction.model.dto.CallResponse;
import org.fisco.bcos.sdk.v3.transaction.model.dto.TransactionResponse;
import org.tds.core.bcos.BcosClientService;
import org.tds.notary.audit.AuditDatabaseSchemaSupport;

import java.math.BigInteger;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

/**
 * Token 激励服务 —— 双轨写入
 * <p>
 * 轨道一（链上）：调用 IncentiveToken.sol 合约的 {@code rewardNode()} 铸造 TDST 奖励。<br>
 * 轨道二（本地）：将激励记录写入 MySQL {@code token_ledger} 表，供前端快速查询。
 * <p>
 * 计费规则（按流量计费）：
 * <pre>
 *   rewardAmount = ceil(dataSizeBytes / bytesPerToken)
 * </pre>
 * {@code bytesPerToken} 通过配置 {@code tds.token.reward.bytes.per.token} 设置，
 * 默认值 1 MB = 1 TDST。
 */
public class TokenRewardService {
    private static final int MAX_LEDGER_TX_HASH_LENGTH = 1024;
    private static final String STATUS_PENDING = "PENDING";
    private static final String STATUS_CONFIRMED = "CONFIRMED";
    private static final String STATUS_FAILED = "FAILED";
    private static final String STATUS_LOCAL_RECORDED = "LOCAL_RECORDED";
    private static final String LOCAL_ONLY_TX_HASH = "LOCAL_ONLY:CHAIN_DISABLED";

    /** IncentiveToken.sol 最小 ABI */
    private static final String TOKEN_ABI = """
            [
              {"name":"rewardNode","type":"function","stateMutability":"nonpayable",
               "inputs":[
                 {"name":"_node","type":"address"},
                 {"name":"_amount","type":"uint256"}
               ],"outputs":[]},
              {"name":"rewardTransfer","type":"function","stateMutability":"nonpayable",
               "inputs":[
                 {"name":"_rewardId","type":"string"},
                 {"name":"_contractId","type":"string"},
                 {"name":"_node","type":"address"},
                 {"name":"_amount","type":"uint256"}
               ],"outputs":[]},
              {"name":"balanceOf","type":"function","stateMutability":"view",
               "inputs":[{"name":"","type":"address"}],
               "outputs":[{"name":"","type":"uint256"}]}
            ]""";

    private final Monitor monitor;
    private final BcosClientService bcosClientService;
    private final String tokenContractAddress;
    private final long bytesPerToken;       // 每 token 对应的字节数，默认 1 MB
    private SqlSessionFactory sqlSessionFactory;

    public TokenRewardService(Monitor monitor,
                               BcosClientService bcosClientService,
                               String tokenContractAddress,
                               long bytesPerToken) {
        this.monitor = monitor;
        this.bcosClientService = bcosClientService;
        this.tokenContractAddress = tokenContractAddress;
        this.bytesPerToken = bytesPerToken > 0 ? bytesPerToken : 1024 * 1024L;
    }

    /**
     * 初始化 MySQL 台账（连接池 + MyBatis）
     */
    public void initLedger(String jdbcUrl, String user, String pass) {
        HikariDataSource ds = new HikariDataSource();
        ds.setJdbcUrl(jdbcUrl);
        ds.setUsername(user);
        ds.setPassword(pass);
        ds.setMinimumIdle(2);
        ds.setMaximumPoolSize(10);
        AuditDatabaseSchemaSupport.ensureSchema(ds);

        Environment env = new Environment("TDS-Token-Env", new JdbcTransactionFactory(), ds);
        Configuration config = new Configuration(env);
        config.setMapUnderscoreToCamelCase(true);
        config.addMapper(TokenLedgerMapper.class);
        sqlSessionFactory = new MybatisSqlSessionFactoryBuilder().build(config);
        monitor.info("[Token] Token ledger (MySQL) initialized.");
    }

    /**
     * 根据传输字节数计算并发放 Token 奖励
     *
     * @param contractId    EDC Contract Agreement ID
     * @param nodeAddress   获奖节点的链上地址 (0x...)
     * @param nodeDid       获奖节点 DID
     * @param dataSizeBytes 传输的数据总字节数
     * @return ServiceResult 包含本地激励记录 ID 或错误信息
     */
    public ServiceResult<TokenRewardOutcome> reward(String contractId, String nodeAddress,
                                       String nodeDid, long dataSizeBytes) {
        String resolvedContractId = contractId == null || contractId.isBlank() ? "unknown-transfer" : contractId;
        String rewardId = buildRewardId(resolvedContractId, nodeAddress, nodeDid);
        String ledgerNodeAddress = resolveLedgerNodeAddress(nodeAddress, nodeDid);
        String resolvedNodeDid = nodeDid == null ? "" : nodeDid.strip();
        var existing = findByRewardId(rewardId);
        if (existing != null) {
            monitor.info("[Token] Reward already exists. rewardId=" + rewardId + " status=" + existing.getStatus());
            return ServiceResult.success(new TokenRewardOutcome(existing.getId(), rewardId, resolvedContractId,
                    existing.getRewardAmount() == null ? 0L : existing.getRewardAmount(),
                    existing.getTxHash(), existing.getStatus()));
        }

        long amount = Math.max(1L, (dataSizeBytes + bytesPerToken - 1) / bytesPerToken);

        monitor.info("[Token] Reward calculation: contractId=" + resolvedContractId
                + " rewardId=" + rewardId
                + " dataSizeBytes=" + dataSizeBytes
                + " rewardAmount=" + amount + " TDST"
                + " nodeAddress=" + nodeAddress);

        // --- 1. 先写本地台账（PENDING）---
        var record = new TokenLedgerRecord();
        record.setRewardId(rewardId);
        record.setContractId(resolvedContractId);
        record.setNodeAddress(ledgerNodeAddress);
        record.setNodeDid(resolvedNodeDid);
        record.setRewardAmount(amount);
        record.setDataSizeBytes(dataSizeBytes);
        record.setTxHash("PENDING");
        record.setCreateTime(Instant.now().toString());
        record.setStatus(STATUS_PENDING);

        Long recordId = insertLedger(record);

        // --- 2. 异步/同步调用链上铸币 ---
        if (isChainReady() && nodeAddress != null && !nodeAddress.isBlank()) {
            var chainResult = callRewardTransfer(rewardId, resolvedContractId, nodeAddress, amount);
            if (chainResult.succeeded()) {
                record.setTxHash(fitLedgerTxHash(chainResult.getContent()));
                record.setStatus(STATUS_CONFIRMED);
            } else {
                record.setTxHash(fitLedgerTxHash("CHAIN_ERROR:" + chainResult.getFailureDetail()));
                record.setStatus(STATUS_FAILED);
                monitor.warning("[Token] Chain reward failed for contractId=" + resolvedContractId
                        + " reason=" + chainResult.getFailureDetail());
            }
            updateLedger(record);
        } else {
            if (isChainReady()) {
                monitor.warning("[Token] Chain is ready but reward node address is empty. "
                        + "Falling back to local token ledger only for contractId=" + resolvedContractId);
                record.setTxHash("LOCAL_ONLY:MISSING_NODE_ADDRESS");
            } else {
                record.setTxHash(LOCAL_ONLY_TX_HASH);
                monitor.warning("[Token] Chain not ready; TDST reward queued locally for contractId=" + resolvedContractId);
            }
            record.setStatus(STATUS_LOCAL_RECORDED);
            updateLedger(record);
        }

        return recordId != null
                ? ServiceResult.success(new TokenRewardOutcome(recordId, rewardId, resolvedContractId, amount, record.getTxHash(), record.getStatus()))
                : ServiceResult.unexpected("Failed to write token ledger record");
    }

    /**
     * 查询链上节点余额（单位：TDST，已除以 10^18 decimals）
     *
     * @param nodeAddress 节点地址
     * @return TDST 余额
     */
    public long queryBalance(String nodeAddress) {
        if (!isChainReady()) return -1L;
        try {
            Client client = bcosClientService.getClient();
            var processor = TransactionProcessorFactory.createAssembleTransactionProcessor(
                    client, client.getCryptoSuite().getCryptoKeyPair());
            CallResponse resp = processor.sendCall(
                    client.getCryptoSuite().getCryptoKeyPair().getAddress(),
                    tokenContractAddress, TOKEN_ABI, "balanceOf", List.of(nodeAddress));
            if (resp.getReturnObject() == null || resp.getReturnObject().isEmpty()) return 0L;
            Object raw = resp.getReturnObject().get(0);
            BigInteger wei = new BigInteger(raw.toString());
            // 除以 10^18 得到整数 TDST
            return wei.divide(BigInteger.TEN.pow(18)).longValue();
        } catch (Exception e) {
            monitor.warning("[Token] queryBalance exception: " + e.getMessage());
            return -1L;
        }
    }

    public boolean isChainReady() {
        return bcosClientService != null
                && bcosClientService.isReady()
                && tokenContractAddress != null
                && !tokenContractAddress.isBlank();
    }

    // ---------- private helpers ----------

    private ServiceResult<String> callRewardTransfer(String rewardId, String contractId, String nodeAddress, long amount) {
        try {
            Client client = bcosClientService.getClient();
            AssembleTransactionProcessor processor =
                    TransactionProcessorFactory.createAssembleTransactionProcessor(
                            client, client.getCryptoSuite().getCryptoKeyPair());

            TransactionResponse response = processor.sendTransactionAndGetResponse(
                    tokenContractAddress, TOKEN_ABI, "rewardTransfer",
                    List.of(rewardId, contractId, nodeAddress, BigInteger.valueOf(amount)));

            var receipt = response.getTransactionReceipt();
            if (receipt != null && isSuccessStatus(receipt.getStatus())) {
                return ServiceResult.success(receipt.getTransactionHash());
            }
            String msg = response.getReturnMessage() != null ? response.getReturnMessage() : "unknown";
            return ServiceResult.unexpected(msg);
        } catch (Exception e) {
            return ServiceResult.unexpected(e.getMessage());
        }
    }

    private Long insertLedger(TokenLedgerRecord record) {
        if (sqlSessionFactory == null) return null;
        try (SqlSession session = sqlSessionFactory.openSession(true)) {
            session.getMapper(TokenLedgerMapper.class).insert(record);
            return record.getId();
        } catch (Exception e) {
            monitor.warning("[Token] insertLedger exception: " + e.getMessage());
            return null;
        }
    }

    private void updateLedger(TokenLedgerRecord record) {
        if (sqlSessionFactory == null || record.getId() == null) return;
        try (SqlSession session = sqlSessionFactory.openSession(true)) {
            session.getMapper(TokenLedgerMapper.class).updateById(record);
        } catch (Exception e) {
            monitor.warning("[Token] updateLedger exception: " + e.getMessage());
        }
    }

    private TokenLedgerRecord findByRewardId(String rewardId) {
        if (sqlSessionFactory == null || rewardId == null || rewardId.isBlank()) {
            return null;
        }
        try (SqlSession session = sqlSessionFactory.openSession(true)) {
            return session.getMapper(TokenLedgerMapper.class).findByRewardId(rewardId);
        } catch (Exception e) {
            monitor.warning("[Token] findByRewardId exception: " + e.getMessage());
            return null;
        }
    }

    private String buildRewardId(String contractId, String nodeAddress, String nodeDid) {
        if (nodeAddress != null && !nodeAddress.isBlank()) {
            return contractId + ":" + nodeAddress;
        }
        if (nodeDid != null && !nodeDid.isBlank()) {
            return contractId + ":" + nodeDid;
        }
        return contractId + ":local-reward";
    }

    public List<TokenLedgerRecord> findRecentRewards(String nodeAddress, int limit) {
        return findRecentRewards(nodeAddress, 0, limit);
    }

    public int countRecentRewards(String nodeAddress) {
        if (sqlSessionFactory == null) {
            return 0;
        }
        try (SqlSession session = sqlSessionFactory.openSession(true)) {
            return session.getMapper(TokenLedgerMapper.class).countRecentRewards(nodeAddress);
        } catch (Exception e) {
            monitor.warning("[Token] countRecentRewards exception: " + e.getMessage());
            return 0;
        }
    }

    public List<TokenLedgerRecord> findRecentRewards(String nodeAddress, int offset, int limit) {
        if (sqlSessionFactory == null) {
            return List.of();
        }
        try (SqlSession session = sqlSessionFactory.openSession(true)) {
            return new ArrayList<>(session.getMapper(TokenLedgerMapper.class)
                    .findRecentRewards(nodeAddress, Math.max(0, offset), Math.max(1, limit)));
        } catch (Exception e) {
            monitor.warning("[Token] findRecentRewards exception: " + e.getMessage());
            return List.of();
        }
    }

    private boolean isSuccessStatus(Object status) {
        if (status == null) {
            return false;
        }
        if (status instanceof Number number) {
            return number.longValue() == 0L;
        }
        var raw = String.valueOf(status);
        return "0".equals(raw) || "0x0".equalsIgnoreCase(raw);
    }

    private String fitLedgerTxHash(String value) {
        if (value == null || value.isBlank()) {
            return "";
        }
        var normalized = value.strip();
        if (normalized.length() <= MAX_LEDGER_TX_HASH_LENGTH) {
            return normalized;
        }
        return normalized.substring(0, MAX_LEDGER_TX_HASH_LENGTH - 3) + "...";
    }

    private String resolveLedgerNodeAddress(String nodeAddress, String nodeDid) {
        if (nodeAddress != null && !nodeAddress.isBlank()) {
            return nodeAddress.strip();
        }
        if (nodeDid != null && !nodeDid.isBlank()) {
            return "DID:" + nodeDid.strip();
        }
        return "LOCAL_ONLY:UNRESOLVED_NODE";
    }
}
