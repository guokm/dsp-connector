"use client";

import { App, Button, Card, Drawer, Form, Input, Modal, Space, Table, Tabs, Tag, Timeline } from "antd";
import { useEffect, useMemo, useState } from "react";
import { useRouter } from "next/navigation";
import { getMePermissions, getMeProfile } from "@/lib/api/auth";
import { getApprovalTodoList } from "@/lib/api/portal";
import {
  executeWorkflowAction,
  getWorkflowCompletedList,
  getWorkflowInitiatedList,
  getWorkflowInstanceDetail,
  getWorkflowInstanceList
} from "@/lib/api/workflow";
import { ConsoleShell } from "@/components/layout/ConsoleShell";
import { clearSession, getAccessToken, getProfile, saveProfile } from "@/lib/session";
import { MeProfile, PermissionPoint, WorkflowActionRecord, WorkflowInstance, WorkflowTaskSummary } from "@/lib/types";

type WorkflowActionType = "approve" | "reject" | "returnForSupplement" | "transfer" | "addSign";

type ActionModalState = {
  open: boolean;
  action: WorkflowActionType;
  task: WorkflowTaskSummary | null;
};

const ACTION_CONFIG: Record<
  WorkflowActionType,
  { label: string; permissionCode: string; tone?: "primary" | "default"; requireTarget?: boolean }
> = {
  approve: { label: "审批通过", permissionCode: "ACTION_WORKFLOW_APPROVE", tone: "primary" },
  reject: { label: "驳回", permissionCode: "ACTION_WORKFLOW_REJECT" },
  returnForSupplement: { label: "补充材料", permissionCode: "ACTION_WORKFLOW_RETURN" },
  transfer: { label: "转办", permissionCode: "ACTION_WORKFLOW_TRANSFER", requireTarget: true },
  addSign: { label: "加签", permissionCode: "ACTION_WORKFLOW_ADDSIGN", requireTarget: true }
};

/**
 * 审批待办页面。
 */
export function ApprovalPage() {
  const { message } = App.useApp();
  const [form] = Form.useForm<{ comment?: string; targetAssignee?: string }>();
  const router = useRouter();
  const [profile, setProfile] = useState<MeProfile | null>(getProfile());
  const [records, setRecords] = useState<WorkflowTaskSummary[]>([]);
  const [allInstances, setAllInstances] = useState<WorkflowInstance[]>([]);
  const [initiatedInstances, setInitiatedInstances] = useState<WorkflowInstance[]>([]);
  const [completedInstances, setCompletedInstances] = useState<WorkflowInstance[]>([]);
  const [permissions, setPermissions] = useState<PermissionPoint[]>([]);
  const [loading, setLoading] = useState(false);
  const [actionLoading, setActionLoading] = useState(false);
  const [detailLoading, setDetailLoading] = useState(false);
  const [actionModal, setActionModal] = useState<ActionModalState>({
    open: false,
    action: "approve",
    task: null
  });
  const [detailOpen, setDetailOpen] = useState(false);
  const [detailTitle, setDetailTitle] = useState("");
  const [detailRecords, setDetailRecords] = useState<WorkflowActionRecord[]>([]);

  useEffect(() => {
    if (!getAccessToken()) {
      router.replace("/login");
      return;
    }
    void loadPage();
  }, []);

  const permissionCodes = useMemo(() => new Set(permissions.map((item) => item.permissionCode)), [permissions]);

  async function loadPage() {
    setLoading(true);
    try {
      const [currentProfile, todoPage, instancePage, initiatedPage, completedPage, currentPermissions] = await Promise.all([
        getMeProfile(),
        getApprovalTodoList(),
        getWorkflowInstanceList(),
        getWorkflowInitiatedList(),
        getWorkflowCompletedList(),
        getMePermissions()
      ]);
      setProfile(currentProfile);
      saveProfile(currentProfile);
      setRecords(todoPage.records);
      setAllInstances(instancePage.records);
      setInitiatedInstances(initiatedPage.records);
      setCompletedInstances(completedPage.records);
      setPermissions(currentPermissions);
    } catch (error) {
      clearSession();
      message.error(error instanceof Error ? error.message : "审批页面加载失败，请重新登录");
      router.replace("/login");
    } finally {
      setLoading(false);
    }
  }

  async function handleOpenAction(action: WorkflowActionType, task: WorkflowTaskSummary) {
    setActionModal({ open: true, action, task });
    form.setFieldsValue({
      comment: "",
      targetAssignee: action === "transfer" ? "平台管理员" : ""
    });
  }

  async function handleSubmitAction() {
    const { task, action } = actionModal;
    if (!task) {
      return;
    }
    try {
      const values = await form.validateFields();
      setActionLoading(true);
      await executeWorkflowAction(action, {
        taskId: task.taskId,
        comment: values.comment,
        targetAssignee: values.targetAssignee
      });
      message.success(`${ACTION_CONFIG[action].label}已完成`);
      setActionModal({ open: false, action: "approve", task: null });
      form.resetFields();
      await loadPage();
    } catch (error) {
      if (error instanceof Error) {
        message.error(error.message);
      }
    } finally {
      setActionLoading(false);
    }
  }

  async function handleViewDetail(instance: WorkflowInstance) {
    setDetailTitle(`${instance.businessId} 审批轨迹`);
    setDetailOpen(true);
    setDetailLoading(true);
    try {
      const records = await getWorkflowInstanceDetail(instance.instanceId);
      setDetailRecords(records);
    } catch (error) {
      message.error(error instanceof Error ? error.message : "审批轨迹加载失败");
    } finally {
      setDetailLoading(false);
    }
  }

  function renderInstanceTable(dataSource: WorkflowInstance[]) {
    return (
      <Table
        rowKey="instanceId"
        loading={loading}
        pagination={false}
        dataSource={dataSource}
        columns={[
          { title: "实例编号", dataIndex: "instanceId", width: 180 },
          { title: "业务类型", dataIndex: "businessType", width: 140 },
          { title: "业务单号", dataIndex: "businessId", width: 180 },
          { title: "模板编码", dataIndex: "templateCode", width: 160 },
          { title: "当前阶段", dataIndex: "currentStage", width: 120 },
          {
            title: "状态",
            dataIndex: "status",
            width: 120,
            render: (value: string) => {
              const color = value === "APPROVED" ? "green" : value === "REJECTED" ? "red" : "blue";
              return <Tag color={color}>{value}</Tag>;
            }
          },
          { title: "发起人", dataIndex: "initiator", width: 120 },
          { title: "开始时间", dataIndex: "startedAt", width: 160 },
          {
            title: "查看",
            key: "view",
            width: 100,
            render: (_, record: WorkflowInstance) => (
              <Button type="link" onClick={() => void handleViewDetail(record)}>
                轨迹
              </Button>
            )
          }
        ]}
      />
    );
  }

  return (
    <ConsoleShell
      selectedKey="/approvals"
      title="待我审批"
      subtitle="聚焦需要优先处理的申请单、补件、转办和加签任务。"
      profile={profile}
    >
      <Space direction="vertical" size={16} style={{ width: "100%" }}>
        <Card bordered={false} style={{ borderRadius: 12, boxShadow: "0 8px 24px rgba(29, 33, 41, 0.06)" }}>
          <div style={{ marginBottom: 16 }}>
            <div className="section-title">审批待办</div>
            <div className="section-caption">当前登录账号可直接处理的任务会在这里集中展示。</div>
          </div>
          <Table
            rowKey="taskId"
            loading={loading}
            pagination={false}
            dataSource={records}
            columns={[
              { title: "任务编号", dataIndex: "taskId", width: 140 },
              { title: "申请单号", dataIndex: "orderNo", width: 180 },
              { title: "资产名称", dataIndex: "assetName" },
              { title: "审批阶段", dataIndex: "stage", width: 150 },
              { title: "处理人", dataIndex: "assignee", width: 120 },
              {
                title: "优先级",
                dataIndex: "priority",
                width: 100,
                render: (value: string) => {
                  const color = value === "高" ? "red" : value === "中" ? "gold" : "default";
                  return <Tag color={color}>{value}</Tag>;
                }
              },
              { title: "创建时间", dataIndex: "createdAt", width: 160 },
              {
                title: "处理动作",
                key: "actions",
                width: 320,
                render: (_, record: WorkflowTaskSummary) => (
                  <Space wrap>
                    {(Object.keys(ACTION_CONFIG) as WorkflowActionType[]).map((actionKey) => {
                      const config = ACTION_CONFIG[actionKey];
                      if (!permissionCodes.has(config.permissionCode)) {
                        return null;
                      }
                      return (
                        <Button
                          key={actionKey}
                          size="small"
                          type={config.tone === "primary" ? "primary" : "default"}
                          onClick={() => void handleOpenAction(actionKey, record)}
                        >
                          {config.label}
                        </Button>
                      );
                    })}
                  </Space>
                )
              }
            ]}
          />
        </Card>

        <Card bordered={false} style={{ borderRadius: 12, boxShadow: "0 8px 24px rgba(29, 33, 41, 0.06)" }}>
          <div style={{ marginBottom: 16 }}>
            <div className="section-title">审批实例视图</div>
            <div className="section-caption">支持全量、我发起、已办记录三个视角查看审批实例和处理轨迹。</div>
          </div>
          <Tabs
            items={[
              { key: "all", label: `全部实例 (${allInstances.length})`, children: renderInstanceTable(allInstances) },
              {
                key: "initiated",
                label: `我发起 (${initiatedInstances.length})`,
                children: renderInstanceTable(initiatedInstances)
              },
              {
                key: "completed",
                label: `已办记录 (${completedInstances.length})`,
                children: renderInstanceTable(completedInstances)
              }
            ]}
          />
        </Card>
      </Space>

      <Modal
        title={actionModal.task ? `${ACTION_CONFIG[actionModal.action].label} - ${actionModal.task.orderNo}` : "审批处理"}
        open={actionModal.open}
        confirmLoading={actionLoading}
        onOk={() => void handleSubmitAction()}
        onCancel={() => {
          setActionModal({ open: false, action: "approve", task: null });
          form.resetFields();
        }}
        okText="确认提交"
        cancelText="取消"
      >
        <Form form={form} layout="vertical">
          <Form.Item name="comment" label="处理意见">
            <Input.TextArea rows={4} placeholder="请输入审批意见、补充说明或驳回原因" maxLength={200} />
          </Form.Item>
          {(ACTION_CONFIG[actionModal.action].requireTarget || actionModal.action === "approve") && (
            <Form.Item
              name="targetAssignee"
              label={actionModal.action === "approve" ? "下一处理人" : "目标处理人"}
              rules={
                ACTION_CONFIG[actionModal.action].requireTarget
                  ? [{ required: true, message: "请输入目标处理人" }]
                  : undefined
              }
            >
              <Input placeholder="例如：平台管理员 / 数据运营专员" />
            </Form.Item>
          )}
        </Form>
      </Modal>

      <Drawer
        title={detailTitle}
        open={detailOpen}
        width={520}
        onClose={() => setDetailOpen(false)}
      >
        <Timeline
          pending={detailLoading ? "正在加载审批轨迹..." : undefined}
          items={detailRecords.map((item) => ({
            color:
              item.actionType === "APPROVE"
                ? "green"
                : item.actionType === "REJECT"
                  ? "red"
                  : item.actionType === "TRANSFER"
                    ? "blue"
                    : "gray",
            children: (
              <Space direction="vertical" size={4}>
                <div style={{ fontWeight: 600, color: "#1D2129" }}>
                  {item.actionType} / {item.operatorName}
                </div>
                <div style={{ color: "#4E5969" }}>{item.actionComment || "无处理意见"}</div>
                {item.targetAssignee && <div className="section-caption">目标处理人：{item.targetAssignee}</div>}
                <div className="section-caption">{item.createdAt}</div>
              </Space>
            )
          }))}
        />
      </Drawer>
    </ConsoleShell>
  );
}
