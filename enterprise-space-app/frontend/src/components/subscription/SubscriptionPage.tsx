"use client";

import { PlusOutlined, ReloadOutlined } from "@ant-design/icons";
import { App, Button, Card, Form, Input, Modal, Space, Table, Tabs, Tag } from "antd";
import type { TabsProps } from "antd";
import { useEffect, useState } from "react";
import { useRouter } from "next/navigation";
import { getMeProfile } from "@/lib/api/auth";
import {
  executeSubscriptionNow,
  getCallbackLogList,
  getSubscriptionTaskList,
  getUsageRecordList,
  pauseSubscription,
  resumeSubscription,
  retryCallbackLog,
  saveSubscriptionTask
} from "@/lib/api/subscription";
import { ConsoleShell } from "@/components/layout/ConsoleShell";
import { clearSession, getAccessToken, getProfile, saveProfile } from "@/lib/session";
import { MeProfile, SubscriptionCallbackLog, SubscriptionTask, UsageRecord } from "@/lib/types";

/**
 * 订阅管理页。
 */
export function SubscriptionPage() {
  const { message } = App.useApp();
  const [form] = Form.useForm();
  const router = useRouter();
  const [profile, setProfile] = useState<MeProfile | null>(getProfile());
  const [loading, setLoading] = useState(false);
  const [saving, setSaving] = useState(false);
  const [taskModalOpen, setTaskModalOpen] = useState(false);
  const [tasks, setTasks] = useState<SubscriptionTask[]>([]);
  const [callbackLogs, setCallbackLogs] = useState<SubscriptionCallbackLog[]>([]);
  const [usageRecords, setUsageRecords] = useState<UsageRecord[]>([]);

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
      const [currentProfile, taskPage, callbackPage, usageList] = await Promise.all([
        getMeProfile(),
        getSubscriptionTaskList(),
        getCallbackLogList(),
        getUsageRecordList()
      ]);
      setProfile(currentProfile);
      saveProfile(currentProfile);
      setTasks(taskPage.records);
      setCallbackLogs(callbackPage.records);
      setUsageRecords(usageList);
    } catch (error) {
      clearSession();
      message.error(error instanceof Error ? error.message : "订阅管理页面加载失败，请重新登录");
      router.replace("/login");
    } finally {
      setLoading(false);
    }
  }

  async function handleSaveTask() {
    try {
      const values = await form.validateFields();
      setSaving(true);
      await saveSubscriptionTask(values);
      message.success("订阅任务已创建");
      setTaskModalOpen(false);
      form.resetFields();
      await loadPage();
    } catch (error) {
      if (error instanceof Error) {
        message.error(error.message);
      }
    } finally {
      setSaving(false);
    }
  }

  async function handleExecute(taskId: string) {
    try {
      await executeSubscriptionNow(taskId);
      message.success("订阅任务已立即执行");
      await loadPage();
    } catch (error) {
      message.error(error instanceof Error ? error.message : "订阅执行失败");
    }
  }

  async function handleSwitch(taskId: string, action: "pause" | "resume") {
    try {
      if (action === "pause") {
        await pauseSubscription(taskId);
        message.success("订阅任务已暂停");
      } else {
        await resumeSubscription(taskId);
        message.success("订阅任务已恢复");
      }
      await loadPage();
    } catch (error) {
      message.error(error instanceof Error ? error.message : "订阅状态更新失败");
    }
  }

  async function handleRetry(callbackLogId: string) {
    try {
      await retryCallbackLog(callbackLogId);
      message.success("回调已重试");
      await loadPage();
    } catch (error) {
      message.error(error instanceof Error ? error.message : "回调重试失败");
    }
  }

  const tabItems: TabsProps["items"] = [
    {
      key: "task",
      label: "订阅任务",
      children: (
        <Card bordered={false} style={{ borderRadius: 12, boxShadow: "0 8px 24px rgba(29, 33, 41, 0.06)" }}>
          <div style={{ display: "flex", justifyContent: "space-between", alignItems: "center" }}>
            <div>
              <div className="section-title">订阅任务列表</div>
              <div className="section-caption">支持一次性创建任务、立即执行、暂停和恢复。</div>
            </div>
            <Button type="primary" icon={<PlusOutlined />} onClick={() => setTaskModalOpen(true)}>
              新增订阅任务
            </Button>
          </div>
          <Table
            rowKey="subscriptionTaskId"
            loading={loading}
            pagination={false}
            style={{ marginTop: 16 }}
            dataSource={tasks}
            columns={[
              { title: "任务编号", dataIndex: "subscriptionTaskId", width: 180 },
              { title: "申请单号", dataIndex: "applicationOrderNo", width: 180 },
              { title: "资产名称", dataIndex: "assetName", width: 220 },
              { title: "回调端点", dataIndex: "endpointId", width: 160 },
              { title: "调度表达式", dataIndex: "scheduleExpression", width: 200 },
              {
                title: "状态",
                dataIndex: "status",
                width: 120,
                render: (value: string) => <Tag color={value === "RUNNING" ? "green" : "gold"}>{value}</Tag>
              },
              { title: "创建人", dataIndex: "creator", width: 120 },
              { title: "最近执行", dataIndex: "lastExecutionAt", width: 180 },
              {
                title: "操作",
                key: "actions",
                width: 220,
                render: (_, record: SubscriptionTask) => (
                  <Space wrap>
                    <Button size="small" type="primary" onClick={() => void handleExecute(record.subscriptionTaskId)}>
                      立即执行
                    </Button>
                    {record.status === "RUNNING" ? (
                      <Button size="small" onClick={() => void handleSwitch(record.subscriptionTaskId, "pause")}>
                        暂停
                      </Button>
                    ) : (
                      <Button size="small" onClick={() => void handleSwitch(record.subscriptionTaskId, "resume")}>
                        恢复
                      </Button>
                    )}
                  </Space>
                )
              }
            ]}
          />
        </Card>
      )
    },
    {
      key: "callback",
      label: "回调日志",
      children: (
        <Card bordered={false} style={{ borderRadius: 12, boxShadow: "0 8px 24px rgba(29, 33, 41, 0.06)" }}>
          <div style={{ marginBottom: 16 }}>
            <div className="section-title">回调日志</div>
            <div className="section-caption">查看交付回执、失败原因和手工重试结果。</div>
          </div>
          <Table
            rowKey="callbackLogId"
            loading={loading}
            pagination={false}
            dataSource={callbackLogs}
            columns={[
              { title: "回调日志编号", dataIndex: "callbackLogId", width: 180 },
              { title: "订阅任务编号", dataIndex: "subscriptionTaskId", width: 180 },
              { title: "端点编号", dataIndex: "endpointId", width: 160 },
              {
                title: "回调状态",
                dataIndex: "callbackStatus",
                width: 120,
                render: (value: string) => <Tag color={value === "SUCCESS" ? "green" : "gold"}>{value}</Tag>
              },
              { title: "重试次数", dataIndex: "retryCount", width: 100 },
              { title: "响应摘要", dataIndex: "responseSummary" },
              { title: "创建时间", dataIndex: "createdAt", width: 180 },
              {
                title: "操作",
                key: "actions",
                width: 100,
                render: (_, record: SubscriptionCallbackLog) => (
                  <Button size="small" icon={<ReloadOutlined />} onClick={() => void handleRetry(record.callbackLogId)}>
                    重试
                  </Button>
                )
              }
            ]}
          />
        </Card>
      )
    },
    {
      key: "usage",
      label: "使用记录",
      children: (
        <Card bordered={false} style={{ borderRadius: 12, boxShadow: "0 8px 24px rgba(29, 33, 41, 0.06)" }}>
          <div style={{ marginBottom: 16 }}>
            <div className="section-title">使用记录</div>
            <div className="section-caption">汇总申请交换与订阅交付的使用留痕。</div>
          </div>
          <Table
            rowKey="recordId"
            loading={loading}
            pagination={false}
            dataSource={usageRecords}
            columns={[
              { title: "记录编号", dataIndex: "recordId", width: 160 },
              { title: "业务类型", dataIndex: "businessType", width: 160 },
              { title: "业务编号", dataIndex: "businessId", width: 180 },
              { title: "资产名称", dataIndex: "assetName", width: 220 },
              {
                title: "状态",
                dataIndex: "status",
                width: 120,
                render: (value: string) => <Tag color={value === "SUCCESS" ? "green" : "gold"}>{value}</Tag>
              },
              { title: "摘要", dataIndex: "summary" },
              { title: "更新时间", dataIndex: "updatedAt", width: 180 }
            ]}
          />
        </Card>
      )
    }
  ];

  return (
    <ConsoleShell
      selectedKey="/subscriptions"
      title="订阅管理"
      subtitle="管理订阅任务、回调日志和申请后的使用留痕。"
      profile={profile}
    >
      <Tabs items={tabItems} />

      <Modal
        title="新增订阅任务"
        open={taskModalOpen}
        confirmLoading={saving}
        onOk={() => void handleSaveTask()}
        onCancel={() => {
          setTaskModalOpen(false);
          form.resetFields();
        }}
      >
        <Form form={form} layout="vertical">
          <Form.Item name="applicationOrderNo" label="申请单号" rules={[{ required: true, message: "请输入申请单号" }]}>
            <Input placeholder="例如：APP-20260419-0001" />
          </Form.Item>
          <Form.Item name="assetName" label="资产名称" rules={[{ required: true, message: "请输入资产名称" }]}>
            <Input />
          </Form.Item>
          <Form.Item name="endpointId" label="回调端点编号" rules={[{ required: true, message: "请输入回调端点编号" }]}>
            <Input placeholder="例如：endpoint-http-001" />
          </Form.Item>
          <Form.Item name="scheduleExpression" label="调度表达式" rules={[{ required: true, message: "请输入调度表达式" }]}>
            <Input placeholder="例如：0 */6 * * *" />
          </Form.Item>
        </Form>
      </Modal>
    </ConsoleShell>
  );
}
