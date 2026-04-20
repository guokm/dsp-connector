package org.tds.exchange;

import java.util.List;

/**
 * 交换事件日志服务。
 * 负责把谈判、传输、奖励、分账等关键节点统一沉淀成可查询时间线。
 */
public interface ExchangeEventService {
    boolean isEnabled();

    void record(ExchangeEventRecord record);

    ExchangeEventRecord findByEventId(String eventId);

    int countEvents(String localParticipantId, String negotiationId, String transferId,
            String contractId, String assetId);

    List<ExchangeEventRecord> findEvents(String localParticipantId, String negotiationId, String transferId,
            String contractId, String assetId, int offset, int limit);
}
