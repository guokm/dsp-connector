"use client";

import { DeleteOutlined, PlusOutlined } from "@ant-design/icons";
import { App, Button, Card, Descriptions, Drawer, Form, Input, Modal, Popconfirm, Select, Space, Table, Tabs, Tag } from "antd";
import type { TabsProps } from "antd";
import { useEffect, useState } from "react";
import { useRouter } from "next/navigation";
import { getMeProfile } from "@/lib/api/auth";
import {
  deleteApplicationAttachment,
  deleteApplicationItem,
  getApplicationDetail,
  saveApplicationAttachment,
  saveApplicationItem,
  updateApplicationAttachment,
  updateApplicationItem
} from "@/lib/api/application-form";
import { getCatalogList } from "@/lib/api/catalog";
import { createApplicationOrder, getApplicationOrderList } from "@/lib/api/portal";
import { getSubscriptionEndpointList } from "@/lib/api/subscription";
import { ConsoleShell } from "@/components/layout/ConsoleShell";
import { clearSession, getAccessToken, getProfile, saveProfile } from "@/lib/session";
import {
  ApplicationAttachment,
  ApplicationDetail,
  ApplicationItem,
  ApplicationOrderSummary,
  CatalogAsset,
  MeProfile,
  SubscriptionEndpoint
} from "@/lib/types";

type ApplicationOrderFormValues = {
  assetId: string;
  assetName?: string;
  executionType: "EXCHANGE" | "SUBSCRIPTION";
  subscriptionEndpointId?: string;
  subscriptionScheduleExpression?: string;
};

/**
 * 数据申请单页面。
 */
export function ApplicationPage() {
  const { message } = App.useApp();
  const [orderForm] = Form.useForm<ApplicationOrderFormValues>();
  const [itemForm] = Form.useForm();
  const [attachmentForm] = Form.useForm();
  const router = useRouter();
  const [profile, setProfile] = useState<MeProfile | null>(getProfile());
  const [records, setRecords] = useState<ApplicationOrderSummary[]>([]);
  const [catalogAssets, setCatalogAssets] = useState<CatalogAsset[]>([]);
  const [subscriptionEndpoints, setSubscriptionEndpoints] = useState<SubscriptionEndpoint[]>([]);
  const [detail, setDetail] = useState<ApplicationDetail | null>(null);
  const [loading, setLoading] = useState(false);
  const [catalogLoading, setCatalogLoading] = useState(false);
  const [creating, setCreating] = useState(false);
  const [detailLoading, setDetailLoading] = useState(false);
  const [open, setOpen] = useState(false);
  const [detailOpen, setDetailOpen] = useState(false);
  const [itemModalOpen, setItemModalOpen] = useState(false);
  const [attachmentModalOpen, setAttachmentModalOpen] = useState(false);
  const [editingItem, setEditingItem] = useState<ApplicationItem | null>(null);
  const [editingAttachment, setEditingAttachment] = useState<ApplicationAttachment | null>(null);
  const executionType = Form.useWatch("executionType", orderForm);
  const selectedAssetId = Form.useWatch("assetId", orderForm);
  const selectedCatalogAsset = catalogAssets.find((item) => item.assetId === selectedAssetId);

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
      const [currentProfile, page] = await Promise.all([getMeProfile(), getApplicationOrderList()]);
      setProfile(currentProfile);
      saveProfile(currentProfile);
      setRecords(page.records);
    } catch (error) {
      clearSession();
      message.error(error instanceof Error ? error.message : "申请页面加载失败，请重新登录");
      router.replace("/login");
    } finally {
      setLoading(false);
    }
  }

  async function loadDetail(applicationOrderNo: string) {
    setDetailLoading(true);
    try {
      const detail = await getApplicationDetail(applicationOrderNo);
      setDetail(detail);
      setDetailOpen(true);
    } catch (error) {
      message.error(error instanceof Error ? error.message : "申请详情加载失败");
    } finally {
      setDetailLoading(false);
    }
  }

  async function loadSubscriptionEndpoints() {
    try {
      const page = await getSubscriptionEndpointList();
      setSubscriptionEndpoints(page.records);
      if (!orderForm.getFieldValue("subscriptionEndpointId") && page.records[0]?.endpointId) {
        orderForm.setFieldValue("subscriptionEndpointId", page.records[0].endpointId);
      }
    } catch {
      setSubscriptionEndpoints([]);
    }
  }

  async function loadCatalogAssets() {
    setCatalogLoading(true);
    try {
      const page = await getCatalogList({
        pageNo: 1,
        pageSize: 100,
        governanceStatus: "ACTIVE"
      });
      setCatalogAssets(page.records);
      const currentAssetId = orderForm.getFieldValue("assetId");
      if (!currentAssetId && page.records[0]) {
        orderForm.setFieldsValue({
          assetId: page.records[0].assetId,
          assetName: page.records[0].assetName
        });
      }
    } catch (error) {
      setCatalogAssets([]);
      message.error(error instanceof Error ? error.message : "目录资产加载失败");
    } finally {
      setCatalogLoading(false);
    }
  }

  async function handleCreate() {
    try {
      const values = await orderForm.validateFields();
      setCreating(true);
      const selectedAsset = catalogAssets.find((item) => item.assetId === values.assetId);
      const order = await createApplicationOrder({
        ...values,
        assetName: selectedAsset?.assetName || values.assetName || values.assetId
      });
      message.success("申请单已创建，并进入数据运营审批");
      orderForm.resetFields();
      setOpen(false);
      await loadPage();
      await loadDetail(order.applicationOrderNo);
    } catch (error) {
      if (error instanceof Error) {
        message.error(error.message);
      }
    } finally {
      setCreating(false);
    }
  }

  async function handleSaveItem() {
    if (!detail) {
      return;
    }
    try {
      const values = await itemForm.validateFields();
      if (editingItem?.itemId) {
        await updateApplicationItem({ ...values, itemId: editingItem.itemId, applicationOrderNo: detail.applicationOrderNo });
        message.success("申请项已更新");
      } else {
        await saveApplicationItem({ ...values, applicationOrderNo: detail.applicationOrderNo });
        message.success("申请项已新增");
      }
      setItemModalOpen(false);
      setEditingItem(null);
      itemForm.resetFields();
      await loadDetail(detail.applicationOrderNo);
    } catch (error) {
      if (error instanceof Error) {
        message.error(error.message);
      }
    }
  }

  async function handleSaveAttachment() {
    if (!detail) {
      return;
    }
    try {
      const values = await attachmentForm.validateFields();
      if (editingAttachment?.attachmentId) {
        await updateApplicationAttachment({
          ...values,
          attachmentId: editingAttachment.attachmentId,
          applicationOrderNo: detail.applicationOrderNo
        });
        message.success("申请附件已更新");
      } else {
        await saveApplicationAttachment({ ...values, applicationOrderNo: detail.applicationOrderNo });
        message.success("申请附件已新增");
      }
      setAttachmentModalOpen(false);
      setEditingAttachment(null);
      attachmentForm.resetFields();
      await loadDetail(detail.applicationOrderNo);
    } catch (error) {
      if (error instanceof Error) {
        message.error(error.message);
      }
    }
  }

  async function handleDeleteItem(itemId: string) {
    if (!detail) {
      return;
    }
    try {
      await deleteApplicationItem(itemId);
      message.success("申请项已删除");
      await loadDetail(detail.applicationOrderNo);
    } catch (error) {
      message.error(error instanceof Error ? error.message : "申请项删除失败");
    }
  }

  async function handleDeleteAttachment(attachmentId: string) {
    if (!detail) {
      return;
    }
    try {
      await deleteApplicationAttachment(attachmentId);
      message.success("申请附件已删除");
      await loadDetail(detail.applicationOrderNo);
    } catch (error) {
      message.error(error instanceof Error ? error.message : "申请附件删除失败");
    }
  }

  const detailTabs: TabsProps["items"] = [
    {
      key: "item",
      label: "申请项",
      children: (
        <Card size="small" style={{ borderRadius: 12, boxShadow: "none", background: "#F8FAFD" }}>
          <div style={{ display: "flex", justifyContent: "space-between", alignItems: "center", marginBottom: 16 }}>
            <div className="section-title">申请项列表</div>
            <Button
              type="primary"
              icon={<PlusOutlined />}
              onClick={() => {
                setEditingItem(null);
                itemForm.setFieldsValue({ assetName: detail?.assetName || "" });
                setItemModalOpen(true);
              }}
            >
              新增申请项
            </Button>
          </div>
          <Table
            rowKey="itemId"
            pagination={false}
            dataSource={detail?.items || []}
            columns={[
              { title: "申请项编号", dataIndex: "itemId", width: 160 },
              { title: "资产名称", dataIndex: "assetName", width: 180 },
              { title: "使用用途", dataIndex: "purpose", width: 200 },
              { title: "使用时效", dataIndex: "useDuration", width: 120 },
              { title: "审批单号", dataIndex: "approvalTicket", width: 160 },
              { title: "申请范围", dataIndex: "dataScope", width: 180 },
              {
                title: "时间范围",
                key: "dateRange",
                width: 200,
                render: (_, record: ApplicationItem) => `${record.useStartDate || "-"} 至 ${record.useEndDate || "-"}`
              },
              { title: "目标系统", dataIndex: "targetSystem", width: 160 },
              {
                title: "操作",
                key: "actions",
                width: 180,
                render: (_, record: ApplicationItem) => (
                  <Space>
                    <Button
                      size="small"
                      onClick={() => {
                        setEditingItem(record);
                        itemForm.setFieldsValue(record);
                        setItemModalOpen(true);
                      }}
                    >
                      编辑
                    </Button>
                    <Popconfirm title="确认删除当前申请项吗？" onConfirm={() => void handleDeleteItem(record.itemId)}>
                      <Button size="small" danger icon={<DeleteOutlined />}>
                        删除
                      </Button>
                    </Popconfirm>
                  </Space>
                )
              }
            ]}
          />
        </Card>
      )
    },
    {
      key: "attachment",
      label: "附件",
      children: (
        <Card size="small" style={{ borderRadius: 12, boxShadow: "none", background: "#F8FAFD" }}>
          <div style={{ display: "flex", justifyContent: "space-between", alignItems: "center", marginBottom: 16 }}>
            <div className="section-title">附件列表</div>
            <Button
              type="primary"
              icon={<PlusOutlined />}
              onClick={() => {
                setEditingAttachment(null);
                attachmentForm.resetFields();
                setAttachmentModalOpen(true);
              }}
            >
              新增附件
            </Button>
          </div>
          <Table
            rowKey="attachmentId"
            pagination={false}
            dataSource={detail?.attachments || []}
            columns={[
              { title: "附件编号", dataIndex: "attachmentId", width: 160 },
              { title: "附件名称", dataIndex: "fileName", width: 180 },
              { title: "附件地址", dataIndex: "fileUrl" },
              { title: "上传人", dataIndex: "uploadedBy", width: 120 },
              { title: "上传时间", dataIndex: "createdAt", width: 180 },
              {
                title: "操作",
                key: "actions",
                width: 180,
                render: (_, record: ApplicationAttachment) => (
                  <Space>
                    <Button
                      size="small"
                      onClick={() => {
                        setEditingAttachment(record);
                        attachmentForm.setFieldsValue(record);
                        setAttachmentModalOpen(true);
                      }}
                    >
                      编辑
                    </Button>
                    <Popconfirm title="确认删除当前附件吗？" onConfirm={() => void handleDeleteAttachment(record.attachmentId)}>
                      <Button size="small" danger icon={<DeleteOutlined />}>
                        删除
                      </Button>
                    </Popconfirm>
                  </Space>
                )
              }
            ]}
          />
        </Card>
      )
    },
    {
      key: "execution",
      label: "执行记录",
      children: (
        <Card size="small" style={{ borderRadius: 12, boxShadow: "none", background: "#F8FAFD" }}>
          <Table
            rowKey="executionId"
            pagination={false}
            dataSource={detail?.executions || []}
            columns={[
              { title: "执行编号", dataIndex: "executionId", width: 160 },
              { title: "执行类型", dataIndex: "executionType", width: 140 },
              {
                title: "执行状态",
                dataIndex: "status",
                width: 120,
                render: (value: string) => <Tag color={value === "SUCCESS" ? "green" : "gold"}>{value}</Tag>
              },
              { title: "回执摘要", dataIndex: "receiptSummary" },
              { title: "错误信息", dataIndex: "errorMessage", width: 180 },
              { title: "最近同步", dataIndex: "lastSyncAt", width: 180 },
              { title: "更新时间", dataIndex: "updatedAt", width: 180 }
            ]}
          />
        </Card>
      )
    }
  ];

  return (
    <ConsoleShell
      selectedKey="/applications"
      title="数据申请"
      subtitle="提交内部数据申请、维护申请明细并跟踪审批和执行全过程。"
      profile={profile}
    >
      <Card bordered={false} style={{ borderRadius: 12, boxShadow: "0 8px 24px rgba(29, 33, 41, 0.06)" }}>
        <div style={{ display: "flex", justifyContent: "space-between", alignItems: "center", marginBottom: 16 }}>
          <div>
            <div className="section-title">申请单列表</div>
            <div className="section-caption">申请单支持补充用途、时效、目标系统、附件和执行回执查看。</div>
          </div>
          <Button
            type="primary"
            icon={<PlusOutlined />}
            onClick={() => {
              orderForm.resetFields();
              orderForm.setFieldsValue({
                executionType: "EXCHANGE",
                subscriptionScheduleExpression: "0 0 * * *"
              });
              void loadSubscriptionEndpoints();
              void loadCatalogAssets();
              setOpen(true);
            }}
          >
            选择资产建单
          </Button>
        </div>
        <Table
          rowKey="applicationOrderNo"
          loading={loading}
          pagination={false}
          dataSource={records}
          columns={[
            { title: "申请单号", dataIndex: "applicationOrderNo", width: 200 },
            { title: "资产编号", dataIndex: "assetId", width: 160, render: (value: string | null) => value || "-" },
            { title: "资产名称", dataIndex: "assetName" },
            { title: "申请人", dataIndex: "applicant", width: 120 },
            {
              title: "审批状态",
              dataIndex: "approvalStatus",
              width: 120,
              render: (value: string) => {
                const color = value === "已通过" ? "green" : value === "审批中" ? "gold" : "default";
                return <Tag color={color}>{value}</Tag>;
              }
            },
            {
              title: "执行状态",
              dataIndex: "executionStatus",
              width: 120,
              render: (value: string) => {
                const color = value === "交换成功" ? "green" : value === "未执行" ? "default" : "blue";
                return <Tag color={color}>{value}</Tag>;
              }
            },
            { title: "更新时间", dataIndex: "updatedAt", width: 160 },
            {
              title: "查看",
              key: "detail",
              width: 100,
              render: (_, record: ApplicationOrderSummary) => (
                <Button type="link" onClick={() => void loadDetail(record.applicationOrderNo)}>
                  详情
                </Button>
              )
            }
          ]}
        />
      </Card>

      <Modal
        title="选择申请资产并建单"
        open={open}
        confirmLoading={creating}
        onOk={() => void handleCreate()}
        onCancel={() => {
          setOpen(false);
          orderForm.resetFields();
        }}
        okText="提交申请"
        cancelText="取消"
        width={680}
      >
        <Form form={orderForm} layout="vertical">
          <Form.Item
            name="assetId"
            label="申请资产"
            rules={[{ required: true, message: "请选择需要申请的目录资产" }]}
          >
            <Select
              showSearch
              loading={catalogLoading}
              placeholder="选择要申请的数据目录资产"
              optionFilterProp="label"
              options={catalogAssets.map((item) => ({
                label: `${item.assetName} / ${item.assetId} / ${item.providerName}`,
                value: item.assetId
              }))}
              onChange={(value) => {
                const asset = catalogAssets.find((item) => item.assetId === value);
                orderForm.setFieldsValue({ assetName: asset?.assetName || "" });
              }}
            />
          </Form.Item>
          <Form.Item name="assetName" hidden>
            <Input />
          </Form.Item>
          {selectedCatalogAsset ? (
            <div style={{ marginTop: -8, marginBottom: 16, padding: 12, border: "1px solid #E5E6EB", borderRadius: 8, background: "#F8FAFD" }}>
              <Descriptions size="small" column={2}>
                <Descriptions.Item label="资产名称">{selectedCatalogAsset.assetName}</Descriptions.Item>
                <Descriptions.Item label="资产编号">{selectedCatalogAsset.assetId}</Descriptions.Item>
                <Descriptions.Item label="提供方">{selectedCatalogAsset.providerName}</Descriptions.Item>
                <Descriptions.Item label="主题域">{selectedCatalogAsset.themeDomain}</Descriptions.Item>
                <Descriptions.Item label="敏感级别">{selectedCatalogAsset.sensitivityLevel}</Descriptions.Item>
                <Descriptions.Item label="申请状态">{selectedCatalogAsset.applyStatus}</Descriptions.Item>
                <Descriptions.Item label="治理状态">{selectedCatalogAsset.governanceStatus}</Descriptions.Item>
              </Descriptions>
            </div>
          ) : null}
          <Form.Item name="executionType" label="审批通过后执行方式" initialValue="EXCHANGE">
            <Select
              options={[
                { label: "立即交换", value: "EXCHANGE" },
                { label: "创建订阅任务", value: "SUBSCRIPTION" }
              ]}
              onChange={(value) => {
                if (value === "SUBSCRIPTION") {
                  orderForm.setFieldsValue({
                    subscriptionEndpointId: orderForm.getFieldValue("subscriptionEndpointId") || subscriptionEndpoints[0]?.endpointId,
                    subscriptionScheduleExpression: orderForm.getFieldValue("subscriptionScheduleExpression") || "0 0 * * *"
                  });
                }
              }}
            />
          </Form.Item>
          {executionType === "SUBSCRIPTION" ? (
            <>
              <Form.Item
                name="subscriptionEndpointId"
                label="订阅回调端点"
                rules={[{ required: true, message: "请选择订阅回调端点" }]}
              >
                <Select
                  placeholder="请选择订阅任务投递的回调端点"
                  options={subscriptionEndpoints.map((item) => ({
                    label: `${item.endpointName} / ${item.callbackUrl}`,
                    value: item.endpointId
                  }))}
                />
              </Form.Item>
              <Form.Item
                name="subscriptionScheduleExpression"
                label="订阅调度表达式"
                rules={[{ required: true, message: "请输入订阅调度表达式" }]}
              >
                <Input placeholder="例如：0 0 * * * / 30m / 6h / PT1H" />
              </Form.Item>
            </>
          ) : null}
        </Form>
      </Modal>

      <Drawer
        title={detail ? `申请详情 ${detail.applicationOrderNo}` : "申请详情"}
        open={detailOpen}
        width={960}
        loading={detailLoading}
        onClose={() => setDetailOpen(false)}
      >
        {detail && (
          <Space direction="vertical" size={16} style={{ width: "100%" }}>
            <Card size="small" style={{ borderRadius: 12, boxShadow: "none", background: "#F8FAFD" }}>
              <Descriptions column={2} size="small">
                <Descriptions.Item label="申请单号">{detail.applicationOrderNo}</Descriptions.Item>
                <Descriptions.Item label="资产名称">{detail.assetName}</Descriptions.Item>
                <Descriptions.Item label="底座资产编号">{detail.assetId || "-"}</Descriptions.Item>
                <Descriptions.Item label="申请人">{detail.applicant}</Descriptions.Item>
                <Descriptions.Item label="更新时间">{detail.updatedAt}</Descriptions.Item>
                <Descriptions.Item label="执行类型">{detail.executionType || "-"}</Descriptions.Item>
                <Descriptions.Item label="审批单号">{detail.approvalTicket || "-"}</Descriptions.Item>
                <Descriptions.Item label="申请范围">{detail.dataScope || "-"}</Descriptions.Item>
                <Descriptions.Item label="时间范围">{`${detail.useStartDate || "-"} 至 ${detail.useEndDate || "-"}`}</Descriptions.Item>
                <Descriptions.Item label="审批状态">
                  <Tag color={detail.approvalStatus === "已通过" ? "green" : "gold"}>{detail.approvalStatus}</Tag>
                </Descriptions.Item>
                <Descriptions.Item label="执行状态">
                  <Tag color={detail.executionStatus === "交换成功" ? "green" : "blue"}>{detail.executionStatus}</Tag>
                </Descriptions.Item>
                <Descriptions.Item label="协商编号">{detail.negotiationId || "-"}</Descriptions.Item>
                <Descriptions.Item label="合同编号">{detail.contractId || "-"}</Descriptions.Item>
                <Descriptions.Item label="传输编号">{detail.transferId || "-"}</Descriptions.Item>
                <Descriptions.Item label="订阅任务">{detail.subscriptionTaskId || "-"}</Descriptions.Item>
                <Descriptions.Item label="订阅端点">{detail.subscriptionEndpointId || "-"}</Descriptions.Item>
                <Descriptions.Item label="订阅调度">{detail.subscriptionScheduleExpression || "-"}</Descriptions.Item>
                <Descriptions.Item label="可信凭证">{detail.trustedCredentialId || "-"}</Descriptions.Item>
                <Descriptions.Item label="STS 授权">{detail.stsGrantId || "-"}</Descriptions.Item>
                <Descriptions.Item label="可信状态">
                  <Tag color={detail.trustStatus === "TRUSTED" || detail.trustStatus === "IAM_TRUSTED" ? "green" : "gold"}>
                    {detail.trustStatus || "未校验"}
                  </Tag>
                </Descriptions.Item>
                <Descriptions.Item label="执行说明" span={2}>
                  {detail.executionMessage || "-"}
                </Descriptions.Item>
              </Descriptions>
            </Card>
            <Tabs items={detailTabs} />
          </Space>
        )}
      </Drawer>

      <Modal
        title={editingItem ? "编辑申请项" : "新增申请项"}
        open={itemModalOpen}
        onOk={() => void handleSaveItem()}
        onCancel={() => {
          setItemModalOpen(false);
          setEditingItem(null);
          itemForm.resetFields();
        }}
      >
        <Form form={itemForm} layout="vertical">
          <Form.Item name="assetName" label="资产名称" rules={[{ required: true, message: "请输入资产名称" }]}>
            <Input />
          </Form.Item>
          <Form.Item name="purpose" label="使用用途" rules={[{ required: true, message: "请输入使用用途" }]}>
            <Input.TextArea rows={3} />
          </Form.Item>
          <Form.Item name="useDuration" label="使用时效" rules={[{ required: true, message: "请输入使用时效" }]}>
            <Input placeholder="例如：30天 / 90天 / 长期" />
          </Form.Item>
          <Form.Item name="targetSystem" label="目标系统" rules={[{ required: true, message: "请输入目标系统" }]}>
            <Input />
          </Form.Item>
          <Form.Item name="approvalTicket" label="审批单号">
            <Input placeholder="例如：TICKET-20260419-001" />
          </Form.Item>
          <Form.Item name="dataScope" label="申请范围">
            <Input placeholder="例如：经营标签核心字段" />
          </Form.Item>
          <Form.Item name="useStartDate" label="使用开始日期">
            <Input placeholder="例如：2026-04-01" />
          </Form.Item>
          <Form.Item name="useEndDate" label="使用结束日期">
            <Input placeholder="例如：2026-04-30" />
          </Form.Item>
        </Form>
      </Modal>

      <Modal
        title={editingAttachment ? "编辑申请附件" : "新增申请附件"}
        open={attachmentModalOpen}
        onOk={() => void handleSaveAttachment()}
        onCancel={() => {
          setAttachmentModalOpen(false);
          setEditingAttachment(null);
          attachmentForm.resetFields();
        }}
      >
        <Form form={attachmentForm} layout="vertical">
          <Form.Item name="fileName" label="附件名称" rules={[{ required: true, message: "请输入附件名称" }]}>
            <Input />
          </Form.Item>
          <Form.Item name="fileUrl" label="附件地址" rules={[{ required: true, message: "请输入附件地址" }]}>
            <Input placeholder="例如：https://example.com/attachment.pdf" />
          </Form.Item>
        </Form>
      </Modal>
    </ConsoleShell>
  );
}
