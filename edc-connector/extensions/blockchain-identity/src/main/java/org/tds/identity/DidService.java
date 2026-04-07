package org.tds.identity;

import org.eclipse.edc.spi.result.ServiceResult;
import org.tds.identity.model.DidDocument;

/**
 * TDS DID 身份服务接口
 * <p>
 * 抽象层，屏蔽底层是链上调用还是本地缓存。
 * 生产实现为 {@link FiscoDidService}；测试可注入 Stub。
 */
public interface DidService {

    /**
     * 将本节点 DID 文档注册到链上 DIDRegistry 合约。
     * 如果该 DID 已注册则幂等返回成功。
     *
     * @param doc 本节点的 DID 文档
     * @return ServiceResult 包含写入的 DidDocument 或错误信息
     */
    ServiceResult<DidDocument> register(DidDocument doc);

    /**
     * 从链上（或本地缓存）解析 DID 文档。
     *
     * @param did DID 字符串，如 did:tds:node01
     * @return ServiceResult 包含 DidDocument 或错误信息
     */
    ServiceResult<DidDocument> resolve(String did);

    /**
     * 验证 DID 在链上是否处于激活状态。
     * <p>
     * 用于 EDC 合约谈判时校验对端身份合法性。
     *
     * @param did DID 字符串
     * @return true 表示有效且激活
     */
    boolean verify(String did);

    /**
     * 当前 DID 服务是否具备链上访问能力。
     */
    boolean isReady();

    /**
     * 停用 DID（写入链上）。
     *
     * @param did 要停用的 DID
     * @return ServiceResult 成功或错误
     */
    ServiceResult<Void> deactivate(String did);
}
