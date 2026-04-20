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
    ownerDepartment: "",
    sensitivityLevel: "",
    applyStatus: "",
    governanceStatus: "",
    viewScope: "",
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
          <Form.Item label="责任部门">
            <Select
              allowClear
              style={{ width: 160 }}
              value={query.ownerDepartment || undefined}
              onChange={(value) => setQuery((current) => ({ ...current, ownerDepartment: value || "" }))}
              options={[
                { label: "经营分析中心", value: "经营分析中心" },
                { label: "供应链运营部", value: "供应链运营部" },
                { label: "零售数据中台", value: "零售数据中台" },
                { label: "联合风控实验室", value: "联合风控实验室" }
              ]}
            />
          </Form.Item>
          <Form.Item label="敏感级别">
            <Select
              allowClear
              style={{ width: 150 }}
              value={query.sensitivityLevel || undefined}
              onChange={(value) => setQuery((current) => ({ ...current, sensitivityLevel: value || "" }))}
              options={[
                { label: "L1-普通", value: "L1-普通" },
                { label: "L2-内部敏感", value: "L2-内部敏感" },
                { label: "L3-严格控制", value: "L3-严格控制" }
              ]}
            />
          </Form.Item>
          <Form.Item label="视图">
            <Select
              allowClear
              style={{ width: 140 }}
              value={query.viewScope || undefined}
              onChange={(value) => setQuery((current) => ({ ...current, viewScope: value || "" }))}
              options={[
                { label: "我可申请", value: "APPLY" },
                { label: "我可发布", value: "PUBLISH" },
                { label: "我可审批", value: "APPROVE" }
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
                { label: "审批中", value: "审批中" },
                { label: "已冻结", value: "已冻结" },
                { label: "已下线", value: "已下线" }
              ]}
            />
          </Form.Item>
          <Form.Item label="治理状态">
            <Select
              allowClear
              style={{ width: 140 }}
              value={query.governanceStatus || undefined}
              onChange={(value) => setQuery((current) => ({ ...current, governanceStatus: value || "" }))}
              options={[
                { label: "正常", value: "ACTIVE" },
                { label: "冻结", value: "FROZEN" },
                { label: "下线", value: "OFFLINE" }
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
                  const emptyQuery = {
                    pageNo: 1,
                    pageSize: 10,
                    keyword: "",
                    themeDomain: "",
                    ownerDepartment: "",
                    sensitivityLevel: "",
                    applyStatus: "",
                    governanceStatus: "",
                    viewScope: "",
                    status: ""
                  };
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
            { title: "责任部门", dataIndex: "ownerDepartment", width: 150 },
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
              render: (value: string) => <Tag color={catalogStatusColor(value)}>{value}</Tag>
            },
            {
              title: "治理",
              dataIndex: "governanceStatus",
              width: 100,
              render: (value: string) => <Tag color={governanceStatusColor(value)}>{governanceStatusText(value)}</Tag>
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
                  { key: "ownerDepartment", label: "责任部门", children: detail.ownerDepartment },
                  { key: "themeDomain", label: "主题域", children: detail.themeDomain },
                  { key: "status", label: "状态", children: detail.status },
                  { key: "applyStatus", label: "可申请状态", children: applyStatusText(detail.applyStatus) },
                  { key: "governanceStatus", label: "治理状态", children: governanceStatusText(detail.governanceStatus) },
                  { key: "sensitivityLevel", label: "主敏感级别", children: detail.sensitivityLevel },
                  { key: "updatedAt", label: "更新时间", children: detail.updatedAt },
                  { key: "lastGovernedBy", label: "最近治理人", children: detail.lastGovernedBy },
                  { key: "lastGovernedAt", label: "治理时间", children: detail.lastGovernedAt },
                  { key: "governanceMessage", label: "治理说明", span: 2, children: detail.governanceMessage },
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

function catalogStatusColor(status: string) {
  if (status === "可申请") {
    return "blue";
  }
  if (status === "已冻结") {
    return "orange";
  }
  if (status === "已下线") {
    return "red";
  }
  return "gold";
}

function governanceStatusColor(status: string) {
  if (status === "ACTIVE") {
    return "green";
  }
  if (status === "FROZEN") {
    return "orange";
  }
  if (status === "OFFLINE") {
    return "red";
  }
  return "default";
}

function governanceStatusText(status: string) {
  if (status === "ACTIVE") {
    return "正常";
  }
  if (status === "FROZEN") {
    return "冻结";
  }
  if (status === "OFFLINE") {
    return "下线";
  }
  return status || "-";
}

function applyStatusText(status: string) {
  if (status === "OPEN") {
    return "开放申请";
  }
  if (status === "APPROVAL_REQUIRED") {
    return "需审批";
  }
  if (status === "CLOSED") {
    return "暂停申请";
  }
  return status || "-";
}
