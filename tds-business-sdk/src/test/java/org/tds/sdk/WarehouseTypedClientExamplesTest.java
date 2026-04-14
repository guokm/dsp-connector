package org.tds.sdk;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * 数仓模板治理相关的强类型 SDK 示例测试。
 */
class WarehouseTypedClientExamplesTest extends AbstractTypedClientHttpTest {

    /** 验证模板列表接口支持关键字和禁用模板过滤。 */
    @Test
    void listWarehouseTemplates_example() {
        // Arrange
        server.stubJson("GET", "/tds/warehouse-templates", """
                {"editable":true,"sourceOfTruth":"DATABASE","items":[{"id":1,"templateId":"mockCustomerRisk","mode":"HTTP","enabled":true}]}
                """);

        // Act
        var result = client.listWarehouseTemplates(new TdsTypedSpaceClient.WarehouseTemplateListRequest("risk", false, 20));

        // Assert
        assertEquals("keyword=risk&includeDisabled=false&limit=20", server.lastRequest().query());
        assertEquals("mockCustomerRisk", result.items().getFirst().templateId());
    }

    /** 验证单模板详情接口会返回强类型模板对象。 */
    @Test
    void getWarehouseTemplate_example() {
        // Arrange
        server.stubJson("GET", "/tds/warehouse-templates/mockCustomerRisk", """
                {"id":1,"templateId":"mockCustomerRisk","mode":"HTTP","enabled":true}
                """);

        // Act
        var result = client.getWarehouseTemplate("mockCustomerRisk");

        // Assert
        assertEquals("HTTP", result.mode());
    }

    /** 验证模板维护接口会把模板对象正确序列化。 */
    @Test
    void upsertWarehouseTemplate_example() {
        // Arrange
        server.stubJson("POST", "/tds/warehouse-templates", """
                {"id":1,"templateId":"mockCustomerRisk","mode":"HTTP","enabled":true}
                """);

        // Act
        var result = client.upsertWarehouseTemplate(new TdsTypedSpaceClient.WarehouseTemplateRequest(
                "mockCustomerRisk", "客户风险查询", "风险明细模板", "HTTP",
                "http://mock-warehouse:8090/query/customer_risk?bizDate=${0}&region=${1}",
                null, null, "GET", null, null, "risk.csv", "text/csv",
                15, null, "did:tds:warehouse-node", "OUT", "2026-04-07|ALL", "bizDate|region", true));

        // Assert
        assertTrue(server.lastRequest().body().contains("\"templateId\":\"mockCustomerRisk\""));
        assertEquals("mockCustomerRisk", result.templateId());
    }

    /** 验证默认模板导入接口会返回插入与更新条数。 */
    @Test
    void bootstrapWarehouseTemplates_example() {
        // Arrange
        server.stubJson("POST", "/tds/warehouse-templates/bootstrap", """
                {"bootstrapped":true,"insertedCount":5,"updatedCount":0}
                """);

        // Act
        var result = client.bootstrapWarehouseTemplates();

        // Assert
        assertTrue(result.bootstrapped());
        assertEquals(5, result.insertedCount());
    }

    /** 验证删除模板接口会返回删除确认。 */
    @Test
    void deleteWarehouseTemplate_example() {
        // Arrange
        server.stubJson("DELETE", "/tds/warehouse-templates/mockCustomerRisk", """
                {"deleted":true,"templateId":"mockCustomerRisk"}
                """);

        // Act
        var result = client.deleteWarehouseTemplate("mockCustomerRisk");

        // Assert
        assertTrue(result.deleted());
        assertEquals("mockCustomerRisk", result.templateId());
    }
}
