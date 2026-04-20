package org.tds.enterprise.foundation.integration.wallet.application;

import org.springframework.stereotype.Service;
import org.tds.enterprise.foundation.contract.dto.PageQueryDTO;
import org.tds.enterprise.foundation.exception.UnauthorizedException;
import org.tds.enterprise.foundation.integration.wallet.persistence.repository.WalletSettlementRepository;
import org.tds.enterprise.foundation.tenant.TenantContextHolder;

/**
 * 钱包结算台账管理服务。
 */
@Service
public class WalletSettlementManagementService {
    private final WalletSettlementRepository walletSettlementRepository;

    public WalletSettlementManagementService(WalletSettlementRepository walletSettlementRepository) {
        this.walletSettlementRepository = walletSettlementRepository;
    }

    public Object list(PageQueryDTO queryDTO) {
        requireAuthenticated();
        return walletSettlementRepository.page(queryDTO);
    }

    public Object summary() {
        requireAuthenticated();
        return walletSettlementRepository.summary();
    }

    public Object reconcileAll() {
        requireAuthenticated();
        return walletSettlementRepository.reconcileAll();
    }

    private void requireAuthenticated() {
        if (!TenantContextHolder.getOrDefault().authenticated()) {
            throw new UnauthorizedException("当前会话已失效，请重新登录");
        }
    }
}
