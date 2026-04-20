"use client";

import {
  Button,
  Card,
  Descriptions,
  Drawer,
  Form,
  Input,
  Select,
  Space,
  Table,
  Tag,
  message
} from "antd";
import { useEffect, useState } from "react";
import { useRouter } from "next/navigation";
import { ConsoleShell } from "@/components/layout/ConsoleShell";
import { getMeProfile } from "@/lib/api/auth";
import { getCatalogDetail, getCatalogList } from "@/lib/api/catalog";
import { clearSession, getAccessToken, getProfile, saveProfile } from "@/lib/session";
import { CatalogAsset, CatalogDetail, MeProfile } from "@/lib/types";

/**
 * 目录页组件。
 */
export function CatalogPage() {
  const router = useRouter();
  const [profile, setProfile] = useState<MeProfile | null>(getProfile());
  const [loading, setLoading] = useState(false);
  const [detailLoading, setDetailLoading] = useState(false);
  const [records, setRecords] = useState<CatalogAsset[]>([]);
  const [detail, setDetail] = useState<CatalogDetail | null>(null);
  const [detailOpen, setDetailOpen] = useState(false);
  const [query, setQuery] = useState({
    pageNo: 1,
    pageSize: 10,
    keyword: "",
    themeDomain: "",
    status: ""
  });

  useEffect(() => {
    if (!getAccessToken()) {
      router.replace("/login");
      return;
    }

    void Promise.all([loadProfile(), loadCatalog()]);
  }, []);

  async function loadProfile() {
    try {
      const currentProfile = await getMeProfile();
      setProfile(currentProfile);
      saveProfile(currentProfile);
    } catch (error) {
      clearSession();
      message.error(error instanceof Error ? error.message : "会话已失效，请重新登录");
      router.replace("/login");
    }
  }

  async function loadCatalog(nextQuery = query) {
    setLoading(true);
    try {
      const pageResult = await getCatalogList(nextQuery);
      setRecords(pageResult.records);
    } catch (error) {
      message.error(error instanceof Error ? error.message : "目录加载失败");
    } finally {
      setLoading(false);
    }
  }

  async function handleViewDetail(assetId: string) {
    setDetailOpen(true);
    setDetailLoading(true);
    try {
      const currentDetail = await getCatalogDetail(assetId);
      setDetail(currentDetail);
    } catch (error) {
      message.error(error instanceof Error ? error.message : "目录详情加载失败");
    } finally {
      setDetailLoading(false);
    }
  }

  return (
    <ConsoleShell
      selectedKey="/catalog"
      title="数据目录"
      subtitle="按业务语言浏览可申请资产，支持关键词、主题域、状态筛选和目录详情聚合展示。"
      profile={profile}
    >
      <Card
        bordered={false}
        style={{
          borderRadius: 12,
          boxShadow: "0 8px 24px rgba(29, 33, 41, 0.06)"
        }}
      >
        <Form
          layout="inline"
          onFinish={() => {
            void loadCatalog(query);
          }}
        >
          <Form.Item label="关键词">
            <Input
              placeholder="资产名称 / 描述"
              value={query.keyword}
              onChange={(event) => setQuery((current) => ({ ...current, keyword: event.target.value }))}
            />
          </Form.Item>
          <Form.Item label="主题域">
            <Select
              allowClear
              style={{ width: 160 }}
              value={query.themeDomain || undefined}
              onChange={(value) => setQuery((current) => ({ ...current, themeDomain: value || "" }))}
              options={[
                { label: "经营分析", value: "经营分析" },
                { label: "供应链协同", value: "供应链协同" },
                { label: "风险控制", value: "风险控制" }
              ]}
            />
          </Form.Item>
          <Form.Item label="状态">
            <Select
              allowClear
              style={{ width: 140 }}
              value={query.status || undefined}
              onChange={(value) => setQuery((current) => ({ ...current, status: value || "" }))}
              options={[
                { label: "可申请", value: "可申请" },
                { label: "审批中", value: "审批中" }
              ]}
            />
          </Form.Item>
          <Form.Item>
            <Space>
              <Button type="primary" htmlType="submit">
                查询
              </Button>
              <Button
                onClick={() => {
                  const emptyQuery = { pageNo: 1, pageSize: 10, keyword: "", themeDomain: "", status: "" };
                  setQuery(emptyQuery);
                  void loadCatalog(emptyQuery);
                }}
              >
                重置
              </Button>
            </Space>
          </Form.Item>
        </Form>

        <Table
          rowKey="assetId"
          loading={loading}
          pagination={false}
          style={{ marginTop: 20 }}
          dataSource={records}
          columns={[
            { title: "资产名称", dataIndex: "assetName", width: 220 },
            { title: "主题域", dataIndex: "themeDomain", width: 120 },
            { title: "提供方", dataIndex: "providerName", width: 160 },
            {
              title: "敏感级别",
              dataIndex: "sensitivityLevel",
              width: 130,
              render: (value: string) => <Tag color={value.includes("L3") ? "red" : "blue"}>{value}</Tag>
            },
            {
              title: "状态",
              dataIndex: "status",
              width: 100,
              render: (value: string) => <Tag color={value === "可申请" ? "blue" : "gold"}>{value}</Tag>
            },
            { title: "更新时间", dataIndex: "updatedAt", width: 160 },
            { title: "说明", dataIndex: "description" },
            {
              title: "操作",
              key: "action",
              width: 100,
              render: (_, record: CatalogAsset) => (
                <Button type="link" onClick={() => void handleViewDetail(record.assetId)}>
                  详情
                </Button>
              )
            }
          ]}
        />
      </Card>

      <Drawer
        title={detail ? `${detail.assetName} 目录详情` : "目录详情"}
        open={detailOpen}
        width={820}
        onClose={() => setDetailOpen(false)}
      >
        <Space direction="vertical" size={16} style={{ width: "100%" }}>
          <Card bordered={false} loading={detailLoading} style={{ borderRadius: 12, background: "#F8FAFD" }}>
            {detail && (
              <Descriptions
                column={2}
                size="small"
                items={[
                  { key: "assetId", label: "资产编号", children: detail.assetId },
                  { key: "providerName", label: "提供方", children: detail.providerName },
                  { key: "themeDomain", label: "主题域", children: detail.themeDomain },
                  { key: "status", label: "状态", children: detail.status },
                  { key: "sensitivityLevel", label: "主敏感级别", children: detail.sensitivityLevel },
                  { key: "updatedAt", label: "更新时间", children: detail.updatedAt },
                  { key: "description", label: "资产说明", span: 2, children: detail.description }
                ]}
              />
            )}
          </Card>

          <Card
            bordered={false}
            loading={detailLoading}
            title={<span className="section-title">字段分级视图</span>}
            style={{ borderRadius: 12 }}
          >
            <Table
              rowKey="fieldId"
              pagination={false}
              size="small"
              dataSource={detail?.fields ?? []}
              columns={[
                { title: "字段名称", dataIndex: "fieldName", width: 180 },
                { title: "字段类型", dataIndex: "fieldType", width: 160 },
                {
                  title: "字段分级",
                  dataIndex: "classificationLevel",
                  width: 160,
                  render: (value: string) => <Tag color={value.includes("L3") ? "red" : "blue"}>{value}</Tag>
                },
                {
                  title: "可空",
                  dataIndex: "nullableFlag",
                  width: 80,
                  render: (value: boolean) => (value ? "是" : "否")
                },
                { title: "说明", dataIndex: "description" }
              ]}
            />
          </Card>

          <Card
            bordered={false}
            loading={detailLoading}
            title={<span className="section-title">策略摘要</span>}
            style={{ borderRadius: 12 }}
          >
            <Table
              rowKey="policyName"
              pagination={false}
              size="small"
              dataSource={detail?.policyViews ?? []}
              columns={[
                { title: "策略项", dataIndex: "policyName", width: 180 },
                {
                  title: "当前值",
                  dataIndex: "policyValue",
                  width: 220,
                  render: (value: string) => <Tag color="processing">{value}</Tag>
                },
                { title: "说明", dataIndex: "policyDescription" }
              ]}
            />
          </Card>
        </Space>
      </Drawer>
    </ConsoleShell>
  );
}
