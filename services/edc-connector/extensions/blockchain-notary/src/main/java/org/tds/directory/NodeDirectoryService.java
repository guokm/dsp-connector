package org.tds.directory;

import org.eclipse.edc.spi.monitor.Monitor;
import org.tds.identity.model.DidDocument;
import org.tds.notary.audit.MyBatisAuditService;

import java.util.List;

public class NodeDirectoryService {
    private final Monitor monitor;
    private final MyBatisAuditService auditService;
    private final boolean enabled;

    public NodeDirectoryService(Monitor monitor, MyBatisAuditService auditService, boolean enabled) {
        this.monitor = monitor;
        this.auditService = auditService;
        this.enabled = enabled;
    }

    public boolean isEnabled() {
        return enabled && auditService != null && auditService.isInitialized();
    }

    public void remember(DidDocument document) {
        if (!isEnabled() || document == null || isBlank(document.getDid())) {
            return;
        }

        var record = new NodeDirectoryRecord();
        record.setDid(document.getDid());
        record.setPublicKeyBase64(defaultBlank(document.getPublicKeyBase64()));
        record.setServiceEndpoint(defaultBlank(document.getServiceEndpoint()));
        record.setController(defaultBlank(document.getController()));
        record.setIndustry(defaultBlank(document.getIndustry()));
        record.setCreated(defaultBlank(document.getCreated()));
        record.setUpdated(defaultBlank(document.getUpdated()));
        record.setActive(document.isActive());
        auditService.upsertNodeDirectory(record);
        monitor.debug("[Directory] Remembered DID in node directory: " + document.getDid());
    }

    public NodeDirectoryRecord findByDid(String did) {
        if (!isEnabled() || isBlank(did)) {
            return null;
        }
        return auditService.findNodeDirectory(did);
    }

    public int countNodes(String keyword, boolean includeInactive) {
        if (!isEnabled()) {
            return 0;
        }
        return auditService.countNodeDirectories(keyword, includeInactive);
    }

    public List<NodeDirectoryRecord> findNodes(String keyword, boolean includeInactive, int offset, int limit) {
        if (!isEnabled()) {
            return List.of();
        }
        return auditService.findNodeDirectories(keyword, includeInactive, Math.max(0, offset), Math.max(1, limit));
    }

    private boolean isBlank(String value) {
        return value == null || value.isBlank();
    }

    private String defaultBlank(String value) {
        return value == null ? "" : value;
    }
}
