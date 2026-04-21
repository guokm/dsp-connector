"use client";

import { DeleteOutlined, PlusOutlined, SyncOutlined } from "@ant-design/icons";
import { App, Button, Card, Descriptions, Form, Input, Modal, Select, Space, Table, Tabs, Tag } from "antd";
import type { TabsProps } from "antd";
import { useEffect, useState } from "react";
import { useRouter } from "next/navigation";
import { getMeProfile } from "@/lib/api/auth";
import {
  deleteAssetDraftField,
  deleteAssetDraft,
  getAssetDraftList,
  getAssetDraftFieldList,
  republishOrder,
  saveAssetDraftField,
  saveAssetDraft,
  submitAssetPublish,
  syncCatalog,
  updateAssetDraftField,
  updateAssetDraft,
  withdrawPublishOrder
} from "@/lib/api/asset";
import { getPublishOrderList } from "@/lib/api/portal";
import { ConsoleShell } from "@/components/layout/ConsoleShell";
import { clearSession, getAccessToken, getProfile, saveProfile } from "@/lib/session";
import { AssetDraft, AssetDraftField, AssetPublishSummary, CatalogSyncRecord, MeProfile } from "@/lib/types";

type DraftFormValues = {
  draftId?: string;
  tenantId: string;
  assetName: string;
  themeDomain: string;
  description: string;
  deliveryMode: string;
  ownerName: string;
};

type DraftFieldFormValues = {
  fieldId?: string;
  draftId: string;
  fieldName: string;
  fieldType: string;
  classificationLevel: string;
  nullableFlag: boolean;
  description?: string;
  sortOrder?: number;
};

type PublishOrderFormValues = {
  draftId: string;
  policyTemplateCode?: string;
  contractTemplateCode?: string;
};

const policyTemplateOptions = [
  { label: "内部授权标准策略", value: "POLICY_STANDARD_INTERNAL" },
  { label: "严格控制策略", value: "POLICY_STRICT_CONTROL" }
];

const contractTemplateOptions = [
  { label: "一次性交换合同模板", value: "CONTRACT_EXCHANGE_DEFAULT" },
  { label: "周期订阅合同模板", value: "CONTRACT_SUBSCRIPTION_DEFAULT" }
];

/**
 * 资产发布单页面。
 */
export function PublishPage() {
  const { message } = App.useApp();
  const [orderForm] = Form.useForm<PublishOrderFormValues>();
  const [draftForm] = Form.useForm<DraftFormValues>();
  const [fieldForm] = Form.useForm<DraftFieldFormValues>();
  const router = useRouter();
  const [profile, setProfile] = useState<MeProfile | null>(getProfile());
  const [publishOrders, setPublishOrders] = useState<AssetPublishSummary[]>([]);
  const [drafts, setDrafts] = useState<AssetDraft[]>([]);
  const [syncRecord, setSyncRecord] = useState<CatalogSyncRecord | null>(null);
  const [loading, setLoading] = useState(false);
  const [orderOpen, setOrderOpen] = useState(false);
  const [draftOpen, setDraftOpen] = useState(false);
  const [fieldOpen, setFieldOpen] = useState(false);
  const [orderSubmitting, setOrderSubmitting] = useState(false);
  const [draftSubmitting, setDraftSubmitting] = useState(false);
  const [fieldSubmitting, setFieldSubmitting] = useState(false);
  const [fieldLoading, setFieldLoading] = useState(false);
  const [activeTab, setActiveTab] = useState("orders");
  const [fieldRecords, setFieldRecords] = useState<AssetDraftField[]>([]);
  const [selectedDraft, setSelectedDraft] = useState<AssetDraft | null>(null);
  const selectedPublishDraftId = Form.useWatch("draftId", orderForm);
  const publishableDrafts = drafts.filter((draft) => draft.status !== "PUBLISHED");
  const selectedPublishDraft = drafts.find((draft) => draft.draftId === selectedPublishDraftId);

  useEffect(() => {
    if (!getAccessToken()) {
      router.replace("/login");
      return;
    }
    void loadPage();
  }, []);

  async function loadPage() {
    setLoading(true);
    try {
      const [currentProfile, orderPage, draftPage] = await Promise.all([
        getMeProfile(),
        getPublishOrderList(),
        getAssetDraftList()
      ]);
      setProfile(currentProfile);
      saveProfile(currentProfile);
      setPublishOrders(orderPage.records);
      setDrafts(draftPage.records);
    } catch (error) {
      clearSession();
      message.error(error instanceof Error ? error.message : "发布页面加载失败，请重新登录");
      router.replace("/login");
    } finally {
      setLoading(false);
    }
  }

  async function handleCreatePublishOrder() {
    try {
      const values = await orderForm.validateFields();
      setOrderSubmitting(true);
      await submitAssetPublish(values.draftId, {
        policyTemplateCode: values.policyTemplateCode,
        contractTemplateCode: values.contractTemplateCode
      });
      message.success("发布单已创建，并进入审批待办");
      orderForm.resetFields();
      setOrderOpen(false);
      await loadPage();
    } catch (error) {
      if (error instanceof Error) {
        message.error(error.message);
      }
    } finally {
      setOrderSubmitting(false);
    }
  }

  function openPublishSubmitModal(draft?: AssetDraft) {
    orderForm.resetFields();
    orderForm.setFieldsValue({
      draftId: draft?.draftId,
      policyTemplateCode: "POLICY_STANDARD_INTERNAL",
      contractTemplateCode: "CONTRACT_EXCHANGE_DEFAULT"
    });
    setOrderOpen(true);
  }

  async function handleSaveDraft() {
    try {
      const values = await draftForm.validateFields();
      setDraftSubmitting(true);
      const payload = {
        ...values,
        tenantId: profile?.tenantId || values.tenantId,
        ownerName: values.ownerName || profile?.displayName || ""
      };
      if (payload.draftId) {
        await updateAssetDraft({ ...payload, draftId: payload.draftId });
        message.success("资产草稿已更新");
      } else {
        await saveAssetDraft(payload);
        message.success("资产草稿已保存");
      }
      setDraftOpen(false);
      draftForm.resetFields();
      await loadPage();
    } catch (error) {
      if (error instanceof Error) {
        message.error(error.message);
      }
    } finally {
      setDraftSubmitting(false);
    }
  }

  async function handleDeleteDraft(draftId: string) {
    try {
      await deleteAssetDraft(draftId);
      message.success("草稿已删除");
      await loadPage();
    } catch (error) {
      message.error(error instanceof Error ? error.message : "草稿删除失败");
    }
  }

  async function handleOpenFieldModal(draft: AssetDraft) {
    setSelectedDraft(draft);
    setFieldOpen(true);
    fieldForm.setFieldsValue({
      draftId: draft.draftId,
      nullableFlag: true,
      classificationLevel: "L1-普通"
    });
    setFieldLoading(true);
    try {
      const fields = await getAssetDraftFieldList(draft.draftId);
      setFieldRecords(fields);
    } catch (error) {
      message.error(error instanceof Error ? error.message : "草稿字段加载失败");
    } finally {
      setFieldLoading(false);
    }
  }

  async function handleSaveDraftField() {
    if (!selectedDraft) {
      return;
    }
    try {
      const values = await fieldForm.validateFields();
      setFieldSubmitting(true);
      const payload = {
        ...values,
        draftId: selectedDraft.draftId
      };
      if (payload.fieldId) {
        await updateAssetDraftField({ ...payload, fieldId: payload.fieldId });
        message.success("草稿字段已更新");
      } else {
        await saveAssetDraftField(payload);
        message.success("草稿字段已新增");
      }
      fieldForm.setFieldsValue({
        draftId: selectedDraft.draftId,
        fieldId: undefined,
        fieldName: "",
        fieldType: "",
        classificationLevel: "L1-普通",
        nullableFlag: true,
        description: "",
        sortOrder: fieldRecords.length + 1
      });
      const fields = await getAssetDraftFieldList(selectedDraft.draftId);
      setFieldRecords(fields);
      await loadPage();
    } catch (error) {
      if (error instanceof Error) {
        message.error(error.message);
      }
    } finally {
      setFieldSubmitting(false);
    }
  }

  async function handleDeleteDraftField(fieldId: string) {
    try {
      await deleteAssetDraftField(fieldId);
      message.success("草稿字段已删除");
      if (selectedDraft) {
        const fields = await getAssetDraftFieldList(selectedDraft.draftId);
        setFieldRecords(fields);
      }
      await loadPage();
    } catch (error) {
      message.error(error instanceof Error ? error.message : "草稿字段删除失败");
    }
  }

  async function handleSyncCatalog() {
    try {
      const record = await syncCatalog();
      setSyncRecord(record);
      message.success("目录同步任务已发起");
    } catch (error) {
      message.error(error instanceof Error ? error.message : "目录同步失败");
    }
  }

  async function handleWithdraw(orderNo: string) {
    try {
      await withdrawPublishOrder(orderNo);
      message.success("发布单已撤回");
      await loadPage();
    } catch (error) {
      message.error(error instanceof Error ? error.message : "撤回失败");
    }
  }

  async function handleRepublish(orderNo: string) {
    try {
      await republishOrder(orderNo);
      message.success("发布单已重新发起");
      await loadPage();
    } catch (error) {
      message.error(error instanceof Error ? error.message : "重新发起失败");
    }
  }

  const tabItems: TabsProps["items"] = [
    {
      key: "orders",
      label: "发布单",
      children: (
        <Card bordered={false} style={{ borderRadius: 12, boxShadow: "0 8px 24px rgba(29, 33, 41, 0.06)" }}>
          <div style={{ display: "flex", justifyContent: "space-between", alignItems: "center", marginBottom: 16 }}>
            <div>
                <div className="section-title">发布单列表</div>
                <div className="section-caption">发布单从资产草稿提交生成，支持模板绑定、撤回发布和重新发起发布。</div>
              </div>
            <Button
              type="primary"
              icon={<PlusOutlined />}
              onClick={() => {
                openPublishSubmitModal();
              }}
            >
              选择草稿提交发布
            </Button>
          </div>
          <Table
            rowKey="publishOrderNo"
            loading={loading}
            pagination={false}
            dataSource={publishOrders}
            columns={[
              { title: "发布单号", dataIndex: "publishOrderNo", width: 180 },
              { title: "草稿编号", dataIndex: "draftId", width: 150, render: (value: string | null) => value || "-" },
              { title: "底座资产编号", dataIndex: "assetId", width: 170, render: (value: string | null) => value || "-" },
              { title: "资产名称", dataIndex: "assetName" },
              { title: "提交人", dataIndex: "submitter", width: 120 },
              { title: "审批状态", dataIndex: "status", width: 120 },
              {
                title: "发布状态",
                dataIndex: "publishStatus",
                width: 120,
                render: (value: string) => {
                  const color = value === "已发布" ? "green" : value === "未发布" ? "default" : "gold";
                  return <Tag color={color}>{value}</Tag>;
                }
              },
              {
                title: "策略模板",
                dataIndex: "policyTemplateCode",
                width: 210,
                render: (value: string | null) => <Tag color="blue">{value || "自动选择"}</Tag>
              },
              {
                title: "合同模板",
                dataIndex: "contractTemplateCode",
                width: 220,
                render: (value: string | null) => <Tag color="cyan">{value || "自动选择"}</Tag>
              },
              { title: "底座策略", dataIndex: "policyId", width: 170, render: (value: string | null) => value || "-" },
              {
                title: "合同定义",
                dataIndex: "contractDefinitionIds",
                width: 190,
                ellipsis: true,
                render: (value: string | null) => value || "-"
              },
              { title: "更新时间", dataIndex: "updatedAt", width: 160 },
              {
                title: "操作",
                key: "actions",
                width: 180,
                render: (_, record: AssetPublishSummary) => (
                  <Space wrap>
                    <Button size="small" onClick={() => void handleWithdraw(record.publishOrderNo)}>
                      撤回
                    </Button>
                    <Button size="small" type="primary" ghost onClick={() => void handleRepublish(record.publishOrderNo)}>
                      重新发起
                    </Button>
                  </Space>
                )
              }
            ]}
          />
        </Card>
      )
    },
    {
      key: "drafts",
      label: "资产草稿",
      children: (
        <Space direction="vertical" size={16} style={{ width: "100%" }}>
          <Card bordered={false} style={{ borderRadius: 12, boxShadow: "0 8px 24px rgba(29, 33, 41, 0.06)" }}>
            <div style={{ display: "flex", justifyContent: "space-between", alignItems: "center" }}>
              <div>
                <div className="section-title">草稿工作台</div>
                <div className="section-caption">按详细设计维护资产草稿、目录同步和提交流程。</div>
              </div>
              <Space>
                <Button icon={<SyncOutlined />} onClick={() => void handleSyncCatalog()}>
                  同步目录
                </Button>
                <Button type="primary" icon={<PlusOutlined />} onClick={() => {
                  draftForm.setFieldsValue({
                    tenantId: profile?.tenantId || "",
                    ownerName: profile?.displayName || ""
                  });
                  setDraftOpen(true);
                }}>
                  新建草稿
                </Button>
              </Space>
            </div>
            {syncRecord && (
              <div
                style={{
                  marginTop: 16,
                  padding: 12,
                  border: "1px solid #E5E6EB",
                  borderRadius: 12,
                  background: "#F8FAFD"
                }}
              >
                <div style={{ fontWeight: 600, color: "#1D2129" }}>最近一次目录同步</div>
                <div style={{ marginTop: 6, color: "#4E5969" }}>
                  {syncRecord.syncType} / {syncRecord.syncStatus} / {syncRecord.message}
                </div>
                <div className="section-caption" style={{ marginTop: 6 }}>
                  开始时间：{syncRecord.startedAt} {syncRecord.finishedAt ? `，完成时间：${syncRecord.finishedAt}` : ""}
                </div>
              </div>
            )}
          </Card>

          <Card bordered={false} style={{ borderRadius: 12, boxShadow: "0 8px 24px rgba(29, 33, 41, 0.06)" }}>
            <Table
              rowKey="draftId"
              loading={loading}
              pagination={false}
              dataSource={drafts}
              columns={[
                { title: "草稿编号", dataIndex: "draftId", width: 160 },
                { title: "资产名称", dataIndex: "assetName", width: 220 },
                { title: "主题域", dataIndex: "themeDomain", width: 120 },
                { title: "交付方式", dataIndex: "deliveryMode", width: 120 },
                { title: "责任人", dataIndex: "ownerName", width: 120 },
                { title: "字段数", dataIndex: "fieldCount", width: 90 },
                {
                  title: "状态",
                  dataIndex: "status",
                  width: 120,
                  render: (value: string) => <Tag color={value === "已发布" ? "green" : "blue"}>{value}</Tag>
                },
                { title: "更新时间", dataIndex: "updatedAt", width: 160 },
                {
                  title: "操作",
                  key: "actions",
                  width: 260,
                  render: (_, record: AssetDraft) => (
                    <Space wrap>
                      <Button
                        size="small"
                        onClick={() => {
                          draftForm.setFieldsValue({
                            draftId: record.draftId,
                            tenantId: record.tenantId,
                            assetName: record.assetName,
                            themeDomain: record.themeDomain,
                            description: record.description,
                            deliveryMode: record.deliveryMode,
                            ownerName: record.ownerName
                          });
                          setDraftOpen(true);
                        }}
                      >
                        编辑
                      </Button>
                      <Button size="small" onClick={() => void handleOpenFieldModal(record)}>
                        字段管理
                      </Button>
                      <Button
                        size="small"
                        type="primary"
                        disabled={record.status === "PUBLISHED"}
                        onClick={() => openPublishSubmitModal(record)}
                      >
                        {record.status === "PUBLISHED" ? "已提交" : "选择模板提交"}
                      </Button>
                      <Button
                        size="small"
                        danger
                        icon={<DeleteOutlined />}
                        onClick={() => void handleDeleteDraft(record.draftId)}
                      >
                        删除
                      </Button>
                    </Space>
                  )
                }
              ]}
            />
          </Card>
        </Space>
      )
    }
  ];

  return (
    <ConsoleShell
      selectedKey="/publish"
      title="资产发布"
      subtitle="管理资产草稿、发布单状态和目录同步任务。"
      profile={profile}
    >
      <Tabs activeKey={activeTab} onChange={setActiveTab} items={tabItems} />

      <Modal
        title="选择资产草稿并提交发布"
        open={orderOpen}
        confirmLoading={orderSubmitting}
        onOk={() => void handleCreatePublishOrder()}
        onCancel={() => {
          setOrderOpen(false);
          orderForm.resetFields();
        }}
        okText="提交发布"
        cancelText="取消"
        width={680}
      >
        <Form form={orderForm} layout="vertical">
          <Form.Item
            name="draftId"
            label="发布资产草稿"
            rules={[{ required: true, message: "请选择需要发布的资产草稿" }]}
          >
            <Select
              showSearch
              placeholder="选择一个资产草稿提交发布"
              optionFilterProp="label"
              options={publishableDrafts.map((item) => ({
                label: `${item.assetName} / ${item.draftId} / ${item.themeDomain}`,
                value: item.draftId
              }))}
            />
          </Form.Item>
          {selectedPublishDraft ? (
            <div style={{ marginTop: -8, marginBottom: 16, padding: 12, border: "1px solid #E5E6EB", borderRadius: 8, background: "#F8FAFD" }}>
              <Descriptions size="small" column={2}>
                <Descriptions.Item label="资产名称">{selectedPublishDraft.assetName}</Descriptions.Item>
                <Descriptions.Item label="草稿编号">{selectedPublishDraft.draftId}</Descriptions.Item>
                <Descriptions.Item label="主题域">{selectedPublishDraft.themeDomain}</Descriptions.Item>
                <Descriptions.Item label="交付方式">{selectedPublishDraft.deliveryMode}</Descriptions.Item>
                <Descriptions.Item label="责任人">{selectedPublishDraft.ownerName}</Descriptions.Item>
                <Descriptions.Item label="字段数">{selectedPublishDraft.fieldCount}</Descriptions.Item>
              </Descriptions>
            </div>
          ) : null}
          <Form.Item name="policyTemplateCode" label="策略模板">
            <Select options={policyTemplateOptions} placeholder="不选则后端按敏感级别自动匹配" allowClear />
          </Form.Item>
          <Form.Item name="contractTemplateCode" label="合同模板">
            <Select options={contractTemplateOptions} placeholder="不选则使用一次性交换合同模板" allowClear />
          </Form.Item>
        </Form>
      </Modal>

      <Modal
        title={draftForm.getFieldValue("draftId") ? "编辑资产草稿" : "新建资产草稿"}
        open={draftOpen}
        confirmLoading={draftSubmitting}
        onOk={() => void handleSaveDraft()}
        onCancel={() => {
          setDraftOpen(false);
          draftForm.resetFields();
        }}
        okText="保存"
        cancelText="取消"
      >
        <Form
          form={draftForm}
          layout="vertical"
          initialValues={{
            tenantId: profile?.tenantId || "",
            deliveryMode: "API",
            ownerName: profile?.displayName || ""
          }}
        >
          <Form.Item name="draftId" hidden>
            <Input />
          </Form.Item>
          <Form.Item name="tenantId" hidden>
            <Input />
          </Form.Item>
          <Form.Item
            name="assetName"
            label="资产名称"
            rules={[{ required: true, message: "请输入资产名称" }]}
          >
            <Input placeholder="例如：伙伴联合反欺诈标签" />
          </Form.Item>
          <Form.Item
            name="themeDomain"
            label="主题域"
            rules={[{ required: true, message: "请选择主题域" }]}
          >
            <Select
              options={[
                { label: "风险控制", value: "风险控制" },
                { label: "经营分析", value: "经营分析" },
                { label: "供应链协同", value: "供应链协同" }
              ]}
            />
          </Form.Item>
          <Form.Item
            name="deliveryMode"
            label="交付方式"
            rules={[{ required: true, message: "请选择交付方式" }]}
          >
            <Select
              options={[
                { label: "API", value: "API" },
                { label: "文件", value: "FILE" },
                { label: "订阅", value: "SUBSCRIPTION" }
              ]}
            />
          </Form.Item>
          <Form.Item
            name="ownerName"
            label="责任人"
            rules={[{ required: true, message: "请输入责任人" }]}
          >
            <Input placeholder="例如：张三" />
          </Form.Item>
          <Form.Item
            name="description"
            label="资产描述"
            rules={[{ required: true, message: "请输入资产描述" }]}
          >
            <Input.TextArea rows={4} placeholder="补充资产用途、字段范围和共享说明" maxLength={300} />
          </Form.Item>
        </Form>
      </Modal>

      <Modal
        title={selectedDraft ? `${selectedDraft.assetName} 字段管理` : "字段管理"}
        open={fieldOpen}
        width={860}
        confirmLoading={fieldSubmitting}
        onOk={() => void handleSaveDraftField()}
        onCancel={() => {
          setFieldOpen(false);
          setSelectedDraft(null);
          setFieldRecords([]);
          fieldForm.resetFields();
        }}
        okText="保存字段"
        cancelText="关闭"
      >
        <Space direction="vertical" size={16} style={{ width: "100%" }}>
          <Card
            bordered={false}
            style={{ borderRadius: 12, background: "#F8FAFD" }}
            bodyStyle={{ padding: 16 }}
          >
            <div className="section-title">字段分级维护</div>
            <div className="section-caption" style={{ marginTop: 4 }}>
              按详细设计维护字段名称、类型、分级和是否可空，用于后续目录详情与发布元数据快照。
            </div>
            <Form
              form={fieldForm}
              layout="vertical"
              style={{ marginTop: 16 }}
              initialValues={{ nullableFlag: true, classificationLevel: "L1-普通" }}
            >
              <Form.Item name="fieldId" hidden>
                <Input />
              </Form.Item>
              <Form.Item name="draftId" hidden>
                <Input />
              </Form.Item>
              <Space align="start" size={12} wrap style={{ width: "100%" }}>
                <Form.Item
                  name="fieldName"
                  label="字段名称"
                  rules={[{ required: true, message: "请输入字段名称" }]}
                  style={{ width: 180 }}
                >
                  <Input placeholder="例如 risk_score" />
                </Form.Item>
                <Form.Item
                  name="fieldType"
                  label="字段类型"
                  rules={[{ required: true, message: "请输入字段类型" }]}
                  style={{ width: 160 }}
                >
                  <Input placeholder="例如 DECIMAL(10,2)" />
                </Form.Item>
                <Form.Item
                  name="classificationLevel"
                  label="字段分级"
                  rules={[{ required: true, message: "请选择字段分级" }]}
                  style={{ width: 160 }}
                >
                  <Select
                    options={[
                      { label: "L1-普通", value: "L1-普通" },
                      { label: "L2-内部敏感", value: "L2-内部敏感" },
                      { label: "L3-严格控制", value: "L3-严格控制" }
                    ]}
                  />
                </Form.Item>
                <Form.Item name="nullableFlag" label="是否可空" style={{ width: 120 }}>
                  <Select
                    options={[
                      { label: "是", value: true },
                      { label: "否", value: false }
                    ]}
                  />
                </Form.Item>
                <Form.Item name="sortOrder" label="排序号" style={{ width: 100 }}>
                  <Input type="number" />
                </Form.Item>
              </Space>
              <Form.Item name="description" label="字段说明">
                <Input.TextArea rows={3} placeholder="补充字段业务含义、脱敏口径或使用说明" />
              </Form.Item>
            </Form>
          </Card>

          <Table
            rowKey="fieldId"
            loading={fieldLoading}
            pagination={false}
            dataSource={fieldRecords}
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
              { title: "排序", dataIndex: "sortOrder", width: 80 },
              { title: "说明", dataIndex: "description" },
              {
                title: "操作",
                key: "actions",
                width: 140,
                render: (_, record: AssetDraftField) => (
                  <Space>
                    <Button
                      size="small"
                      onClick={() => {
                        fieldForm.setFieldsValue(record);
                      }}
                    >
                      编辑
                    </Button>
                    <Button size="small" danger onClick={() => void handleDeleteDraftField(record.fieldId)}>
                      删除
                    </Button>
                  </Space>
                )
              }
            ]}
          />
        </Space>
      </Modal>
    </ConsoleShell>
  );
}
