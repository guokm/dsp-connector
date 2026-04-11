package org.tds.identity;

import org.eclipse.edc.spi.monitor.Monitor;
import org.eclipse.edc.spi.result.ServiceResult;
import org.tds.identity.model.DidDocument;

import java.util.List;

/**
 * 当 DID 能力被显式关闭时使用的安全兜底实现。
 */
public class NoopDidService implements DidService {
    private final Monitor monitor;

    public NoopDidService(Monitor monitor) {
        this.monitor = monitor;
    }

    @Override
    public ServiceResult<DidDocument> register(DidDocument doc) {
        monitor.debug("[Identity][noop] register called for " + (doc == null ? "<null>" : doc.getDid()));
        return ServiceResult.success(doc);
    }

    @Override
    public ServiceResult<DidDocument> resolve(String did) {
        return ServiceResult.unexpected("DID service is disabled");
    }

    @Override
    public ServiceResult<List<DidDocument>> listDocuments(int offset, int limit, boolean includeInactive) {
        return ServiceResult.unexpected("DID service is disabled");
    }

    @Override
    public boolean verify(String did) {
        return false;
    }

    @Override
    public boolean isReady() {
        return false;
    }

    @Override
    public ServiceResult<Void> deactivate(String did) {
        return ServiceResult.unexpected("DID service is disabled");
    }
}
