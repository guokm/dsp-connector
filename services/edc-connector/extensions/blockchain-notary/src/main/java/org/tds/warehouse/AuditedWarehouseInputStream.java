package org.tds.warehouse;

import org.tds.notary.TransferAuditService;
import org.tds.notary.audit.AuditLog;

import java.io.FilterInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.Instant;
import java.util.HexFormat;

public class AuditedWarehouseInputStream extends FilterInputStream {
    private final TransferAuditService transferAuditService;
    private final String requestId;
    private final WarehouseQueryResult queryResult;
    private final Runnable closeAction;
    private final MessageDigest messageDigest;

    private boolean closed;
    private long totalBytes;

    public AuditedWarehouseInputStream(InputStream delegate, TransferAuditService transferAuditService, String requestId,
            WarehouseQueryResult queryResult, Runnable closeAction) {
        super(delegate);
        this.transferAuditService = transferAuditService;
        this.requestId = requestId;
        this.queryResult = queryResult;
        this.closeAction = closeAction;
        this.messageDigest = createDigest();
    }

    @Override
    public int read() throws IOException {
        int value = super.read();
        if (value >= 0) {
            messageDigest.update((byte) value);
            totalBytes++;
        }
        return value;
    }

    @Override
    public int read(byte[] buffer, int offset, int length) throws IOException {
        int read = super.read(buffer, offset, length);
        if (read > 0) {
            messageDigest.update(buffer, offset, read);
            totalBytes += read;
        }
        return read;
    }

    @Override
    public void close() throws IOException {
        if (closed) {
            return;
        }
        closed = true;

        IOException closeException = null;
        try {
            super.close();
        } catch (IOException e) {
            closeException = e;
        } finally {
            try {
                closeAction.run();
            } finally {
                recordAudit();
            }
        }

        if (closeException != null) {
            throw closeException;
        }
    }

    private void recordAudit() {
        if (transferAuditService == null) {
            return;
        }

        var auditLog = new AuditLog();
        auditLog.setTransferId(requestId);
        auditLog.setContractId("");
        auditLog.setAssetId(queryResult.assetId());
        auditLog.setNodeDid(queryResult.nodeDid());
        auditLog.setTransferType(queryResult.transferType());
        auditLog.setConnectorId(queryResult.connectorId());
        auditLog.setConnectorName(queryResult.connectorName());
        auditLog.setPublisherUserId(queryResult.publisherUserId());
        auditLog.setPublisherOrgId(queryResult.publisherOrgId());
        auditLog.setOwnerDeptId(queryResult.ownerDeptId());
        auditLog.setBlockHash("");
        auditLog.setCreateTime(Instant.now().toString());
        var dataHash = HexFormat.of().formatHex(messageDigest.digest());
        auditLog.setDataHash(dataHash);
        auditLog.setDataSizeBytes(totalBytes);
        auditLog.setStatus(TransferAuditService.STATUS_LOCAL_RECORDED);
        auditLog.setErrorDetail("");
        auditLog.setRewardNodeAddress(queryResult.rewardNodeAddress());
        auditLog.setRewardNodeDid(queryResult.rewardNodeDid());
        auditLog.setRawQuery(queryResult.rawQuery() + " | sha256=" + dataHash);
        transferAuditService.recordDataPlaneCompletion(auditLog);
    }

    private MessageDigest createDigest() {
        try {
            return MessageDigest.getInstance("SHA-256");
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("SHA-256 is not available", e);
        }
    }
}
