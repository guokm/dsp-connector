"use client";

import { DeleteOutlined, PlusOutlined } from "@ant-design/icons";
import { App, Button, Card, Form, Input, Modal, Popconfirm, Select, Space, Table, Tabs, Tag } from "antd";
import type { TabsProps } from "antd";
import type { ReactNode } from "react";
import { useEffect, useState } from "react";
import { useRouter } from "next/navigation";
import { getMeProfile } from "@/lib/api/auth";
import {
  deleteDepartment,
  deleteEmployee,
  deleteRole,
  deleteTenant,
  disableTenant,
  enableTenant,
  getDepartmentList,
  getEmployeeList,
  getIdentitySourceConfigList,
  getRoleList,
  getTenantApplicationBindingList,
  getTenantList,
  saveDepartment,
  saveEmployee,
  saveIdentitySource,
  saveRole,
  saveTenant,
  saveTenantApplicationBinding,
  updateDepartment,
  updateEmployee,
  updateIdentitySource,
  updateRole,
  updateTenant,
  updateTenantApplicationBinding
} from "@/lib/api/tenant";
import { ConsoleShell } from "@/components/layout/ConsoleShell";
import { clearSession, getAccessToken, getProfile, saveProfile } from "@/lib/session";
import {
  DepartmentRecord,
  EmployeeRecord,
  IdentitySource,
  MeProfile,
  RoleRecord,
  TenantApplicationBinding,
  TenantRecord
} from "@/lib/types";

type TenantTabKey = "tenant" | "department" | "employee" | "role" | "identity" | "application";

const ROLE_PERMISSION_OPTIONS = [
  "MENU_HOME",
  "MENU_CATALOG",
  "MENU_APPLICATION",
  "MENU_PUBLISH",
  "MENU_APPROVAL",
  "MENU_TENANT",
  "MENU_PARTNER",
  "MENU_IDENTITY",
  "MENU_WALLET",
  "MENU_SUBSCRIPTION",
  "MENU_GOVERNANCE",
  "MENU_AUDIT",
  "ACTION_TENANT_MANAGE",
  "ACTION_WORKFLOW_APPROVE",
  "ACTION_WORKFLOW_REJECT",
  "ACTION_WORKFLOW_RETURN",
  "ACTION_WORKFLOW_TRANSFER",
  "ACTION_WORKFLOW_ADDSIGN",
  "ACTION_PARTNER_INVITE",
  "ACTION_PARTNER_MANAGE",
  "ACTION_ASSET_PUBLISH",
  "ACTION_CATALOG_APPLY",
  "ACTION_SUBSCRIPTION_EXECUTE",
  "ACTION_GOVERNANCE_MANAGE",
  "ACTION_TRUST_MANAGE",
  "ACTION_IDENTITY_REFRESH",
  "ACTION_CREDENTIAL_RENEW",
  "ACTION_WALLET_SYNC",
  "ACTION_WALLET_RECONCILE",
  "ACTION_WALLET_EXPORT",
  "ACTION_SETTLEMENT_REVIEW",
  "ACTION_AUDIT_VIEW"
].map((value) => ({ label: value, value }));

/**
 * 租户与组织管理页。
 */
export function TenantManagementPage() {
  const { message } = App.useApp();
  const [form] = Form.useForm();
  const router = useRouter();
  const [profile, setProfile] = useState<MeProfile | null>(getProfile());
  const [activeTab, setActiveTab] = useState<TenantTabKey>("tenant");
  const [loading, setLoading] = useState(false);
  const [saving, setSaving] = useState(false);
  const [editorOpen, setEditorOpen] = useState(false);
  const [editorTitle, setEditorTitle] = useState("");
  const [tenants, setTenants] = useState<TenantRecord[]>([]);
  const [departments, setDepartments] = useState<DepartmentRecord[]>([]);
  const [employees, setEmployees] = useState<EmployeeRecord[]>([]);
  const [roles, setRoles] = useState<RoleRecord[]>([]);
  const [identitySources, setIdentitySources] = useState<IdentitySource[]>([]);
  const [applications, setApplications] = useState<TenantApplicationBinding[]>([]);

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
      const [
        currentProfile,
        tenantPage,
        departmentPage,
        employeePage,
        rolePage,
        identityPage,
        applicationPage
      ] = await Promise.all([
        getMeProfile(),
        getTenantList(),
        getDepartmentList(),
        getEmployeeList(),
        getRoleList(),
        getIdentitySourceConfigList(),
        getTenantApplicationBindingList()
      ]);
      setProfile(currentProfile);
      saveProfile(currentProfile);
      setTenants(tenantPage.records);
      setDepartments(departmentPage.records);
      setEmployees(employeePage.records);
      setRoles(rolePage.records);
      setIdentitySources(identityPage.records);
      setApplications(applicationPage.records);
    } catch (error) {
      clearSession();
      message.error(error instanceof Error ? error.message : "租户组织页面加载失败，请重新登录");
      router.replace("/login");
    } finally {
      setLoading(false);
    }
  }

  function openCreate(kind: TenantTabKey) {
    setActiveTab(kind);
    setEditorOpen(true);
    setEditorTitle(getEditorTitle(kind, false));
    form.resetFields();
    const defaultTenantId = profile?.tenantId || "tenant-platform";
    if (kind === "department") {
      form.setFieldsValue({ tenantId: defaultTenantId });
    }
    if (kind === "employee") {
      form.setFieldsValue({ tenantId: defaultTenantId, tenantName: "平台租户", password: "123456", roleCodes: [] });
    }
    if (kind === "role") {
      form.setFieldsValue({ tenantId: defaultTenantId, dataScope: "TENANT", permissionCodes: [] });
    }
    if (kind === "identity") {
      form.setFieldsValue({ tenantId: defaultTenantId, enabledFlag: true, loginMode: "LOCAL" });
    }
    if (kind === "application") {
      form.setFieldsValue({ tenantId: defaultTenantId, enabledFlag: true });
    }
  }

  function openEdit(kind: TenantTabKey, record: Record<string, unknown>) {
    setActiveTab(kind);
    setEditorOpen(true);
    setEditorTitle(getEditorTitle(kind, true));
    form.setFieldsValue(record);
  }

  async function handleSubmit() {
    try {
      const values = await form.validateFields();
      setSaving(true);
      if (activeTab === "tenant") {
        if (values.tenantId) {
          await updateTenant(values);
        } else {
          await saveTenant(values);
        }
      }
      if (activeTab === "department") {
        if (values.departmentId) {
          await updateDepartment(values);
        } else {
          await saveDepartment(values);
        }
      }
      if (activeTab === "employee") {
        if (values.userId) {
          await updateEmployee(values);
        } else {
          await saveEmployee(values);
        }
      }
      if (activeTab === "role") {
        if (values.roleId) {
          await updateRole(values);
        } else {
          await saveRole(values);
        }
      }
      if (activeTab === "identity") {
        if (values.idpCode) {
          await updateIdentitySource(values);
        } else {
          await saveIdentitySource(values);
        }
      }
      if (activeTab === "application") {
        if (values.bindingId) {
          await updateTenantApplicationBinding(values);
        } else {
          await saveTenantApplicationBinding(values);
        }
      }
      message.success("保存成功");
      setEditorOpen(false);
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

  async function handleTenantSwitch(record: TenantRecord) {
    try {
      if (record.status === "ENABLED") {
        await disableTenant(record.tenantId);
        message.success("租户已停用");
      } else {
        await enableTenant(record.tenantId);
        message.success("租户已启用");
      }
      await loadPage();
    } catch (error) {
      message.error(error instanceof Error ? error.message : "租户状态更新失败");
    }
  }

  async function handleDelete(kind: TenantTabKey, id: string) {
    try {
      if (kind === "tenant") {
        await deleteTenant(id);
      }
      if (kind === "department") {
        await deleteDepartment(id);
      }
      if (kind === "employee") {
        await deleteEmployee(id);
      }
      if (kind === "role") {
        await deleteRole(id);
      }
      message.success("删除成功");
      await loadPage();
    } catch (error) {
      message.error(error instanceof Error ? error.message : "删除失败");
    }
  }

  const tabItems: TabsProps["items"] = [
    {
      key: "tenant",
      label: "租户主档",
      children: (
        <EntityCard title="租户管理" caption="管理租户编码、状态、联系人和启停控制。">
          <Button type="primary" icon={<PlusOutlined />} onClick={() => openCreate("tenant")}>
            新增租户
          </Button>
          <Table
            rowKey="tenantId"
            loading={loading}
            pagination={false}
            style={{ marginTop: 16 }}
            dataSource={tenants}
            columns={[
              { title: "租户编号", dataIndex: "tenantId", width: 140 },
              { title: "租户编码", dataIndex: "tenantCode", width: 160 },
              { title: "租户名称", dataIndex: "tenantName", width: 180 },
              {
                title: "状态",
                dataIndex: "status",
                width: 100,
                render: (value: string) => <Tag color={value === "ENABLED" ? "green" : "gold"}>{value}</Tag>
              },
              { title: "联系人", dataIndex: "contactName", width: 120 },
              { title: "联系电话", dataIndex: "contactPhone", width: 140 },
              { title: "说明", dataIndex: "description" },
              {
                title: "操作",
                key: "actions",
                width: 220,
                render: (_, record: TenantRecord) => (
                  <Space wrap>
                    <Button size="small" onClick={() => openEdit("tenant", record)}>
                      编辑
                    </Button>
                    <Button size="small" onClick={() => void handleTenantSwitch(record)}>
                      {record.status === "ENABLED" ? "停用" : "启用"}
                    </Button>
                    <Popconfirm title="确认删除当前租户吗？" onConfirm={() => void handleDelete("tenant", record.tenantId)}>
                      <Button size="small" danger icon={<DeleteOutlined />}>
                        删除
                      </Button>
                    </Popconfirm>
                  </Space>
                )
              }
            ]}
          />
        </EntityCard>
      )
    },
    {
      key: "department",
      label: "部门组织",
      children: (
        <EntityCard title="部门管理" caption="维护租户下的组织、部门负责人和上下级结构。">
          <Button type="primary" icon={<PlusOutlined />} onClick={() => openCreate("department")}>
            新增部门
          </Button>
          <Table
            rowKey="departmentId"
            loading={loading}
            pagination={false}
            style={{ marginTop: 16 }}
            dataSource={departments}
            columns={[
              { title: "部门编号", dataIndex: "departmentId", width: 140 },
              { title: "租户编号", dataIndex: "tenantId", width: 140 },
              { title: "组织编号", dataIndex: "orgId", width: 140 },
              { title: "部门名称", dataIndex: "departmentName", width: 180 },
              { title: "上级部门", dataIndex: "parentId", width: 140 },
              { title: "负责人", dataIndex: "leaderName", width: 120 },
              {
                title: "状态",
                dataIndex: "status",
                width: 100,
                render: (value: string) => <Tag color={value === "ENABLED" ? "green" : "default"}>{value}</Tag>
              },
              {
                title: "操作",
                key: "actions",
                width: 180,
                render: (_, record: DepartmentRecord) => (
                  <Space wrap>
                    <Button size="small" onClick={() => openEdit("department", record)}>
                      编辑
                    </Button>
                    <Popconfirm title="确认删除当前部门吗？" onConfirm={() => void handleDelete("department", record.departmentId)}>
                      <Button size="small" danger icon={<DeleteOutlined />}>
                        删除
                      </Button>
                    </Popconfirm>
                  </Space>
                )
              }
            ]}
          />
        </EntityCard>
      )
    },
    {
      key: "employee",
      label: "员工账号",
      children: (
        <EntityCard title="员工管理" caption="维护企业员工账号、岗位、组织和角色授权。">
          <Button type="primary" icon={<PlusOutlined />} onClick={() => openCreate("employee")}>
            新增员工
          </Button>
          <Table
            rowKey="userId"
            loading={loading}
            pagination={false}
            style={{ marginTop: 16 }}
            dataSource={employees}
            columns={[
              { title: "用户编号", dataIndex: "userId", width: 140 },
              { title: "租户", dataIndex: "tenantName", width: 160 },
              { title: "组织", dataIndex: "orgName", width: 160 },
              { title: "登录账号", dataIndex: "username", width: 140 },
              { title: "展示名称", dataIndex: "displayName", width: 120 },
              { title: "岗位", dataIndex: "title", width: 120 },
              {
                title: "角色",
                dataIndex: "roleCodes",
                render: (value: string[]) => (
                  <Space size={[6, 6]} wrap>
                    {value?.map((item) => (
                      <Tag key={item}>{item}</Tag>
                    ))}
                  </Space>
                )
              },
              {
                title: "状态",
                dataIndex: "status",
                width: 100,
                render: (value: string) => <Tag color={value === "ENABLED" ? "green" : "default"}>{value}</Tag>
              },
              {
                title: "操作",
                key: "actions",
                width: 180,
                render: (_, record: EmployeeRecord) => (
                  <Space wrap>
                    <Button size="small" onClick={() => openEdit("employee", { ...record, password: "123456" })}>
                      编辑
                    </Button>
                    <Popconfirm title="确认删除当前员工吗？" onConfirm={() => void handleDelete("employee", record.userId)}>
                      <Button size="small" danger icon={<DeleteOutlined />}>
                        删除
                      </Button>
                    </Popconfirm>
                  </Space>
                )
              }
            ]}
          />
        </EntityCard>
      )
    },
    {
      key: "role",
      label: "角色权限",
      children: (
        <EntityCard title="角色管理" caption="维护角色编码、数据权限范围和菜单按钮点。">
          <Button type="primary" icon={<PlusOutlined />} onClick={() => openCreate("role")}>
            新增角色
          </Button>
          <Table
            rowKey="roleId"
            loading={loading}
            pagination={false}
            style={{ marginTop: 16 }}
            dataSource={roles}
            columns={[
              { title: "角色编号", dataIndex: "roleId", width: 140 },
              { title: "租户编号", dataIndex: "tenantId", width: 140 },
              { title: "角色编码", dataIndex: "roleCode", width: 160 },
              { title: "角色名称", dataIndex: "roleName", width: 180 },
              { title: "数据范围", dataIndex: "dataScope", width: 120 },
              {
                title: "权限点",
                dataIndex: "permissionCodes",
                render: (value: string[]) => (
                  <Space size={[6, 6]} wrap>
                    {value?.map((item) => (
                      <Tag key={item}>{item}</Tag>
                    ))}
                  </Space>
                )
              },
              {
                title: "状态",
                dataIndex: "status",
                width: 100,
                render: (value: string) => <Tag color={value === "ENABLED" ? "green" : "default"}>{value}</Tag>
              },
              {
                title: "操作",
                key: "actions",
                width: 180,
                render: (_, record: RoleRecord) => (
                  <Space wrap>
                    <Button size="small" onClick={() => openEdit("role", record)}>
                      编辑
                    </Button>
                    <Popconfirm title="确认删除当前角色吗？" onConfirm={() => void handleDelete("role", record.roleId)}>
                      <Button size="small" danger icon={<DeleteOutlined />}>
                        删除
                      </Button>
                    </Popconfirm>
                  </Space>
                )
              }
            ]}
          />
        </EntityCard>
      )
    },
    {
      key: "identity",
      label: "身份源",
      children: (
        <EntityCard title="身份源管理" caption="配置 OIDC、LDAP、本地账号等身份入口和登录模式。">
          <Button type="primary" icon={<PlusOutlined />} onClick={() => openCreate("identity")}>
            新增身份源
          </Button>
          <Table
            rowKey="idpCode"
            loading={loading}
            pagination={false}
            style={{ marginTop: 16 }}
            dataSource={identitySources}
            columns={[
              { title: "身份源编号", dataIndex: "idpCode", width: 160 },
              { title: "租户编号", dataIndex: "tenantId", width: 140 },
              { title: "展示名称", dataIndex: "displayName", width: 180 },
              { title: "类型", dataIndex: "idpType", width: 120 },
              { title: "登录方式", dataIndex: "loginMode", width: 120 },
              {
                title: "启用状态",
                dataIndex: "enabledFlag",
                width: 100,
                render: (value: boolean) => <Tag color={value ? "green" : "default"}>{value ? "启用" : "停用"}</Tag>
              },
              { title: "配置摘要", dataIndex: "configurationSummary" },
              {
                title: "操作",
                key: "actions",
                width: 120,
                render: (_, record: IdentitySource) => (
                  <Button size="small" onClick={() => openEdit("identity", record)}>
                    编辑
                  </Button>
                )
              }
            ]}
          />
        </EntityCard>
      )
    },
    {
      key: "application",
      label: "应用绑定",
      children: (
        <EntityCard title="租户应用授权" caption="维护租户和门户应用、协同应用之间的绑定关系。">
          <Button type="primary" icon={<PlusOutlined />} onClick={() => openCreate("application")}>
            新增绑定
          </Button>
          <Table
            rowKey="bindingId"
            loading={loading}
            pagination={false}
            style={{ marginTop: 16 }}
            dataSource={applications}
            columns={[
              { title: "绑定编号", dataIndex: "bindingId", width: 160 },
              { title: "租户编号", dataIndex: "tenantId", width: 160 },
              { title: "应用编码", dataIndex: "appCode", width: 180 },
              { title: "应用名称", dataIndex: "appName", width: 180 },
              {
                title: "启用状态",
                dataIndex: "enabledFlag",
                width: 100,
                render: (value: boolean) => <Tag color={value ? "green" : "default"}>{value ? "启用" : "停用"}</Tag>
              },
              {
                title: "操作",
                key: "actions",
                width: 120,
                render: (_, record: TenantApplicationBinding) => (
                  <Button size="small" onClick={() => openEdit("application", record)}>
                    编辑
                  </Button>
                )
              }
            ]}
          />
        </EntityCard>
      )
    }
  ];

  return (
    <ConsoleShell
      selectedKey="/tenant"
      title="租户组织"
      subtitle="统一维护租户、部门、员工、角色、身份源与应用授权。"
      profile={profile}
    >
      <Tabs activeKey={activeTab} onChange={(value) => setActiveTab(value as TenantTabKey)} items={tabItems} />

      <Modal
        title={editorTitle}
        open={editorOpen}
        confirmLoading={saving}
        onOk={() => void handleSubmit()}
        onCancel={() => {
          setEditorOpen(false);
          form.resetFields();
        }}
        okText="保存"
        cancelText="取消"
        width={720}
      >
        <Form form={form} layout="vertical">
          {renderEditorForm(activeTab)}
        </Form>
      </Modal>
    </ConsoleShell>
  );
}

function getEditorTitle(kind: TenantTabKey, editing: boolean) {
  const action = editing ? "编辑" : "新增";
  const titleMap: Record<TenantTabKey, string> = {
    tenant: "租户",
    department: "部门",
    employee: "员工",
    role: "角色",
    identity: "身份源",
    application: "应用绑定"
  };
  return `${action}${titleMap[kind]}`;
}

function renderEditorForm(kind: TenantTabKey) {
  if (kind === "tenant") {
    return (
      <>
        <Form.Item name="tenantId" hidden>
          <Input />
        </Form.Item>
        <Form.Item name="tenantCode" label="租户编码" rules={[{ required: true, message: "请输入租户编码" }]}>
          <Input />
        </Form.Item>
        <Form.Item name="tenantName" label="租户名称" rules={[{ required: true, message: "请输入租户名称" }]}>
          <Input />
        </Form.Item>
        <Form.Item name="contactName" label="联系人">
          <Input />
        </Form.Item>
        <Form.Item name="contactPhone" label="联系电话">
          <Input />
        </Form.Item>
        <Form.Item name="description" label="说明">
          <Input.TextArea rows={4} />
        </Form.Item>
      </>
    );
  }

  if (kind === "department") {
    return (
      <>
        <Form.Item name="departmentId" hidden>
          <Input />
        </Form.Item>
        <Form.Item name="tenantId" label="租户编号" rules={[{ required: true, message: "请输入租户编号" }]}>
          <Input />
        </Form.Item>
        <Form.Item name="orgId" label="组织编号" rules={[{ required: true, message: "请输入组织编号" }]}>
          <Input />
        </Form.Item>
        <Form.Item name="departmentName" label="部门名称" rules={[{ required: true, message: "请输入部门名称" }]}>
          <Input />
        </Form.Item>
        <Form.Item name="parentId" label="上级部门">
          <Input />
        </Form.Item>
        <Form.Item name="leaderName" label="负责人">
          <Input />
        </Form.Item>
      </>
    );
  }

  if (kind === "employee") {
    return (
      <>
        <Form.Item name="userId" hidden>
          <Input />
        </Form.Item>
        <Form.Item name="tenantId" label="租户编号" rules={[{ required: true, message: "请输入租户编号" }]}>
          <Input />
        </Form.Item>
        <Form.Item name="tenantName" label="租户名称" rules={[{ required: true, message: "请输入租户名称" }]}>
          <Input />
        </Form.Item>
        <Form.Item name="orgId" label="组织编号" rules={[{ required: true, message: "请输入组织编号" }]}>
          <Input />
        </Form.Item>
        <Form.Item name="orgName" label="组织名称" rules={[{ required: true, message: "请输入组织名称" }]}>
          <Input />
        </Form.Item>
        <Form.Item name="username" label="登录账号" rules={[{ required: true, message: "请输入登录账号" }]}>
          <Input />
        </Form.Item>
        <Form.Item name="password" label="登录密码" rules={[{ required: true, message: "请输入登录密码" }]}>
          <Input.Password />
        </Form.Item>
        <Form.Item name="displayName" label="展示名称" rules={[{ required: true, message: "请输入展示名称" }]}>
          <Input />
        </Form.Item>
        <Form.Item name="title" label="岗位" rules={[{ required: true, message: "请输入岗位" }]}>
          <Input />
        </Form.Item>
        <Form.Item name="roleCodes" label="角色编码">
          <Select mode="tags" tokenSeparators={[","]} />
        </Form.Item>
      </>
    );
  }

  if (kind === "role") {
    return (
      <>
        <Form.Item name="roleId" hidden>
          <Input />
        </Form.Item>
        <Form.Item name="tenantId" label="租户编号" rules={[{ required: true, message: "请输入租户编号" }]}>
          <Input />
        </Form.Item>
        <Form.Item name="roleCode" label="角色编码" rules={[{ required: true, message: "请输入角色编码" }]}>
          <Input />
        </Form.Item>
        <Form.Item name="roleName" label="角色名称" rules={[{ required: true, message: "请输入角色名称" }]}>
          <Input />
        </Form.Item>
        <Form.Item name="dataScope" label="数据权限范围" rules={[{ required: true, message: "请选择数据权限范围" }]}>
          <Select
            options={[
              { label: "本岗位", value: "SELF" },
              { label: "本部门", value: "DEPARTMENT" },
              { label: "本租户", value: "TENANT" }
            ]}
          />
        </Form.Item>
        <Form.Item name="permissionCodes" label="权限点">
          <Select mode="multiple" options={ROLE_PERMISSION_OPTIONS} />
        </Form.Item>
      </>
    );
  }

  if (kind === "identity") {
    return (
      <>
        <Form.Item name="idpCode" hidden>
          <Input />
        </Form.Item>
        <Form.Item name="tenantId" label="租户编号" rules={[{ required: true, message: "请输入租户编号" }]}>
          <Input />
        </Form.Item>
        <Form.Item name="displayName" label="展示名称" rules={[{ required: true, message: "请输入展示名称" }]}>
          <Input />
        </Form.Item>
        <Form.Item name="idpType" label="身份源类型" rules={[{ required: true, message: "请选择身份源类型" }]}>
          <Select
            options={[
              { label: "LOCAL", value: "LOCAL" },
              { label: "OIDC", value: "OIDC" },
              { label: "LDAP", value: "LDAP" }
            ]}
          />
        </Form.Item>
        <Form.Item name="loginMode" label="登录方式" rules={[{ required: true, message: "请选择登录方式" }]}>
          <Select
            options={[
              { label: "LOCAL", value: "LOCAL" },
              { label: "SSO", value: "SSO" }
            ]}
          />
        </Form.Item>
        <Form.Item name="enabledFlag" label="是否启用" rules={[{ required: true, message: "请选择启用状态" }]}>
          <Select
            options={[
              { label: "启用", value: true },
              { label: "停用", value: false }
            ]}
          />
        </Form.Item>
        <Form.Item name="configurationSummary" label="配置摘要">
          <Input.TextArea rows={4} />
        </Form.Item>
      </>
    );
  }

  return (
    <>
      <Form.Item name="bindingId" hidden>
        <Input />
      </Form.Item>
      <Form.Item name="tenantId" label="租户编号" rules={[{ required: true, message: "请输入租户编号" }]}>
        <Input />
      </Form.Item>
      <Form.Item name="appCode" label="应用编码" rules={[{ required: true, message: "请输入应用编码" }]}>
        <Input />
      </Form.Item>
      <Form.Item name="appName" label="应用名称" rules={[{ required: true, message: "请输入应用名称" }]}>
        <Input />
      </Form.Item>
      <Form.Item name="enabledFlag" label="是否启用" rules={[{ required: true, message: "请选择启用状态" }]}>
        <Select
          options={[
            { label: "启用", value: true },
            { label: "停用", value: false }
          ]}
        />
      </Form.Item>
    </>
  );
}

function EntityCard({
  title,
  caption,
  children
}: {
  title: string;
  caption: string;
  children: ReactNode;
}) {
  const parts = Array.isArray(children) ? children : [children];

  return (
    <Card bordered={false} style={{ borderRadius: 12, boxShadow: "0 8px 24px rgba(29, 33, 41, 0.06)" }}>
      <div style={{ display: "flex", justifyContent: "space-between", alignItems: "center" }}>
        <div>
          <div className="section-title">{title}</div>
          <div className="section-caption">{caption}</div>
        </div>
        <div>{parts[0] || null}</div>
      </div>
      <div>{parts.slice(1)}</div>
    </Card>
  );
}
