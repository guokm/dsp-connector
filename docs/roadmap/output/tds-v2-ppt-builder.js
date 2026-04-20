import fs from "node:fs/promises";
import path from "node:path";
import { Presentation, PresentationFile } from "@oai/artifact-tool";

const W = 1280;
const H = 720;

const DECK_ID = "tds-v2-production-blueprint";
const OUT_DIR = "/Users/guokemeng/own/code/dsp-connector/docs/roadmap/output/tds-v2-production-blueprint";
const REF_DIR = "/Users/guokemeng/own/code/dsp-connector/docs/roadmap/tmp/slides/tds-v2-ppt/reference-images";
const SCRATCH_DIR = "/Users/guokemeng/own/code/dsp-connector/docs/roadmap/tmp/slides/tds-v2-ppt";
const PREVIEW_DIR = path.join(SCRATCH_DIR, "preview");
const VERIFICATION_DIR = path.join(SCRATCH_DIR, "verification");
const INSPECT_PATH = path.join(SCRATCH_DIR, "inspect.ndjson");
const MAX_RENDER_VERIFY_LOOPS = 3;

const INK = "#0F1720";
const GRAPHITE = "#31414B";
const MUTED = "#6B7A83";
const PAPER = "#F6F1E8";
const PAPER_96 = "#F6F1E8F2";
const WHITE = "#FFFFFF";
const ACCENT = "#0E9F6E";
const ACCENT_DARK = "#0B6A4B";
const GOLD = "#C9922E";
const CORAL = "#E46D59";
const BLUE = "#2F7DD1";
const TRANSPARENT = "#00000000";

const TITLE_FACE = "Poppins";
const BODY_FACE = "Lato";
const MONO_FACE = "Aptos Mono";

const FALLBACK_PLATE_DATA_URL =
  "data:image/png;base64,iVBORw0KGgoAAAANSUhEUgAAAAEAAAABCAQAAAC1HAwCAAAAC0lEQVR42mP8/x8AAwMCAO+/p9sAAAAASUVORK5CYII=";

const SOURCES = {
  v2: "docs/roadmap/生产级建设蓝图-PPT逐页提纲版.md",
  arch: "docs/roadmap/生产级架构蓝图与模块拆分.md",
  plan: "docs/roadmap/生产级实施计划与人天估算.md",
  v1gap: "docs/current/生产级差距分析.md",
};

const SLIDES = [
  {
    kicker: "TDS V2.0 BLUEPRINT",
    title: "可信数据空间底座 V2.0\n生产级建设蓝图",
    subtitle: "面向多上游数仓、多下游应用、多伙伴接入的生产级平台演进方案",
    moment: "从试点可用底座升级为平台级能力",
    notes: "封面页强调当前平台升级方向，不谈细节，先建立生产级平台的统一认知。",
    sources: ["v2", "arch"],
  },
  {
    kicker: "EXECUTIVE SUMMARY",
    title: "一句话结论：\n闭环已成，平台未成",
    subtitle: "当前 TDS 已经具备可信交换闭环，但还不具备多组织、多应用、多数仓长期稳定运营的平台能力。",
    cards: [
      ["当前状态", "已经具备 EDC 交换主链路、DID、链上存证、审计、钱包分账、管理台和 SDK，试点闭环已经形成。"],
      ["核心判断", "现在的问题已不再是能不能传，而是能不能稳定、安全、可治理、可审计、可运营地长期传。"],
      ["V2.0 任务", "V2.0 的重点不是继续堆接口，而是补齐身份、治理、安全、运行、运营六大体系能力。"],
    ],
    notes: "这是管理层判断页，结论要明确、收敛，不展开所有技术细节。",
    sources: ["v2", "v1gap"],
  },
  {
    kicker: "CURRENT BASELINE",
    title: "当前基础能力：\n可信交换底座已经具备",
    subtitle: "当前仓库已经具备试点和小范围试运行的基础能力，平台升级应建立在现有底座之上。",
    metrics: [
      ["4", "已启用的核心 HTTP context", "default / management / protocol / control"],
      ["2", "双节点 Connector 形态", "Provider / Consumer 演示闭环已打通"],
      ["5+", "可信增强能力域", "DID、合同锚定、审计、Token、钱包分账"],
    ],
    notes: "强调不是从零建设，而是在现有底座上平台化升级。",
    sources: ["v1gap", "arch"],
  },
  {
    kicker: "WHY NOW",
    title: "为什么现在必须升级到 V2.0",
    subtitle: "随着上游数仓、下游应用和外部伙伴持续增加，接入复杂度和运行复杂度会快速放大。",
    cards: [
      ["多上游", "多个数仓意味着接入协议、网络边界、权限模型、查询治理和成本治理会同步复杂化。"],
      ["多下游", "多个业务应用不能都直接理解 EDC 接口和交换细节，必须有统一接入层和编排层。"],
      ["多伙伴", "伙伴和节点越多，身份、目录、审计、审批、合规、对账和运维复杂度越高。"],
    ],
    notes: "此页要把建设 V2.0 的必要性讲清楚，形成“不做不行”的认知。",
    sources: ["v2", "v1gap"],
  },
  {
    kicker: "GAP MAP",
    title: "核心缺口：\n距离生产级平台还差六大体系",
    subtitle: "当前差距已经不再是单点接口缺失，而是缺少成体系的平台能力。",
    cards: [
      ["身份与权限", "统一认证、租户隔离、角色矩阵、trusted issuer、正式 DCP / STS 仍需补齐。"],
      ["治理与审批", "资产、模板、伙伴、DID、合同还缺草稿、审批、版本、下线和回滚能力。"],
      ["运行与运营", "还缺 dedicated data plane、联邦目录、监控告警、补偿、账单、对账和容灾体系。"],
    ],
    notes: "六大体系可在口播中展开，页面上保持三组聚合表达，更适合 PPT 阅读。",
    sources: ["v1gap", "v2"],
  },
  {
    kicker: "TARGET ARCHITECTURE",
    title: "目标平台架构：\n从 Connector 升级为可信数据空间平台",
    subtitle: "V2.0 建议按应用接入、数据接入、交换控制、数据传输、身份信任、目录治理、运营结算、运维安全八大平台域分层建设。",
    cards: [
      ["平台分层", "上层承接应用和伙伴，下层承接数据源和基础设施，中间由治理层、控制层和数据传输层完成统一收口。"],
      ["边界清晰", "EDC 负责协议和状态机，治理层负责业务规则，接入层负责应用友好接口，身份层负责可信主体。"],
      ["可扩缩容", "Control Plane 与 Data Plane 分离后，数据吞吐、资源治理和安全边界都更容易进入生产级口径。"],
    ],
    notes: "这一页是架构总览页，重点是边界、分层和平台化，而不是具体模块名。",
    sources: ["arch", "v2"],
  },
  {
    kicker: "UPSTREAM INTEGRATION",
    title: "上游数仓接入蓝图：\n从模板可查升级为统一纳管",
    subtitle: "多上游接入的关键不是连通，而是统一注册、统一治理、统一审计和统一成本控制。",
    cards: [
      ["统一接入", "将 JDBC、HTTP、对象存储、消息和 CDC 统一纳入数据源注册中心，不再分散在各类定制配置中。"],
      ["统一治理", "建立字段分级、脱敏、水印、用途绑定、SLA、质量规则和责任人机制。"],
      ["统一执行", "通过数据接入层和 data plane 统一执行查询、限流、审计、异常处理和输出控制。"],
    ],
    notes: "这页针对上游数仓和数据平台团队，突出统一纳管和治理闭环。",
    sources: ["arch", "v2"],
  },
  {
    kicker: "DOWNSTREAM INTEGRATION",
    title: "下游应用接入蓝图：\n从直连接口升级为统一接入层",
    subtitle: "下游应用接入不能继续点对点对接 EDC，而应通过统一应用接入 API、SDK 和回调机制完成平台化接入。",
    cards: [
      ["统一入口", "建立应用接入 API / BFF，对资产申请、审批、订阅、状态查询、账单查询进行统一封装。"],
      ["统一模型", "建立 app、tenant、organization、environment 四类核心模型，避免应用接入口径混乱。"],
      ["统一能力", "提供 OpenAPI、多语言 SDK、回调、异步任务、补偿和申请单机制，降低每个应用的接入成本。"],
    ],
    notes: "这页面向下游应用团队和业务系统负责人，重点讲统一接入层的价值。",
    sources: ["arch", "v2"],
  },
  {
    kicker: "ROADMAP",
    title: "三阶段建设路线：\n先过生产门槛，再做平台化，再做规模化",
    subtitle: "V2.0 不建议一次性大爆炸改造，而应分阶段逐步补齐生产级能力。",
    metrics: [
      ["P1", "生产门槛补齐", "统一认证、租户权限、审批流、监控告警、补偿中心"],
      ["P2", "平台化能力补齐", "数据源注册中心、元数据治理、应用接入 API、联邦目录、账单对账"],
      ["P3", "规模化能力补齐", "dedicated data plane、多交付模式、正式 DCP / STS、容灾与压测"],
    ],
    notes: "这页要回答怎么做，不建议一次性全量铺开，而是三阶段稳步推进。",
    sources: ["plan", "v2"],
  },
  {
    kicker: "IDENTITY & TRUST",
    title: "身份与信任体系：\n生产级可信前置条件",
    subtitle: "可信数据空间的生产门槛，不只是目录和传输能力，更是企业级身份、信任和凭证体系。",
    cards: [
      ["统一认证", "Management 侧接企业 IAM / OIDC / OAuth2，不再以静态 API Key 作为正式生产主认证方式。"],
      ["正式信任链", "DSP 身份从 iam-mock 切到 dcp，identity-service 升级为正式 STS / OAuth2 issuer 前置能力。"],
      ["凭证治理", "建立 trusted issuer、VC 生命周期、轮换、吊销和审计机制，形成可追溯的主体信任链。"],
    ],
    notes: "这页强调身份与信任是生产级前置条件，而不是可选增强项。",
    sources: ["arch", "v1gap"],
  },
  {
    kicker: "OPERATIONS",
    title: "运维与生产保障：\n平台长期运行的底盘",
    subtitle: "从试点可用走向正式生产，关键在于可观测性、高可用、容灾和密钥治理的体系化建设。",
    cards: [
      ["独立数据面", "建设 dedicated data plane，明确 public / provision 边界，让 Control Plane 与 Data Plane 独立扩缩容。"],
      ["可观测体系", "建立 Prometheus、Grafana、日志聚合、全链路追踪、告警和巡检机制，支撑问题快速定位。"],
      ["恢复与治理", "补齐备份恢复、容灾演练、发布流水线和 KMS / Vault 密钥托管能力，形成生产标准底座。"],
    ],
    notes: "这页面向管理和运维协同，强调长期运行能力的重要性。",
    sources: ["arch", "plan", "v1gap"],
  },
  {
    kicker: "COMMERCIAL OPERATIONS",
    title: "商业化运营闭环：\n从交换闭环走向经营闭环",
    subtitle: "当前已经有钱包、Token 和分账基础，但距离真正的平台经营闭环，还差计价、账单、对账和异常补账体系。",
    cards: [
      ["计价模型", "支持按次、按量、按时段、按订阅的计价模型，让数据交换能力真正可计量、可经营。"],
      ["账务闭环", "形成账单、结算、对账、异常补账和财务留痕，避免只完成技术分账而没有经营口径。"],
      ["运营能力", "建设伙伴自服务、运营看板和异常处理中心，让平台从技术底座升级为可运营平台。"],
    ],
    notes: "这页要把‘技术闭环’和‘经营闭环’区分开。",
    sources: ["arch", "plan", "v1gap"],
  },
  {
    kicker: "ACCEPTANCE & RISK",
    title: "验收口径与项目风险：\n先锁边界，再控风险",
    subtitle: "V2.0 需要同时明确‘什么叫做完成’和‘什么因素会拖慢平台建设’。",
    cards: [
      ["验收口径", "统一认证、审批生命周期、联邦目录、独立数据面、账单对账和监控容灾均具备可交付形态。"],
      ["关键依赖", "IAM / STS、元数据平台、网关、KMS / Vault、数仓接口方和伙伴接入资源都是关键前置依赖。"],
      ["主要风险", "审批口径发散、多数仓差异、伙伴接入复杂、运营规则变化快，建议先锁定身份路线和平台边界。"],
    ],
    notes: "此页既是验收页，也是项目管理页，用来兜住实施边界和风险预期。",
    sources: ["plan", "v1gap"],
  },
  {
    kicker: "INVESTMENT & VALUE",
    title: "投入与收益：\n建议按平台专项立项推进",
    subtitle: "V2.0 更适合作为平台专项建设，而不是分散在多个零碎需求中推进。",
    cards: [
      ["投入建议", "建议按平台专项投入架构、后端、数据接入、前端、安全、运维、测试和项目管理资源。"],
      ["收益回报", "完成后可显著降低多应用、多数仓、多伙伴接入成本，提升治理、审计和合规能力。"],
      ["会议决策", "建议本次明确平台定位、三阶段路线、IAM / STS 协同边界，以及 dedicated data plane 目标。"],
    ],
    notes: "收尾页要把投入、收益和决策建议收拢到一起，形成明确的管理动作。",
    sources: ["plan", "v2", "arch"],
  },
];

const inspectRecords = [];

async function pathExists(filePath) {
  try {
    await fs.access(filePath);
    return true;
  } catch {
    return false;
  }
}

async function readImageBlob(imagePath) {
  const bytes = await fs.readFile(imagePath);
  return bytes.buffer.slice(bytes.byteOffset, bytes.byteOffset + bytes.byteLength);
}

async function normalizeImageConfig(config) {
  if (!config.path) return config;
  const { path: imagePath, ...rest } = config;
  return { ...rest, blob: await readImageBlob(imagePath) };
}

async function ensureDirs() {
  await fs.mkdir(OUT_DIR, { recursive: true });
  await fs.mkdir(SCRATCH_DIR, { recursive: true });
  await fs.mkdir(PREVIEW_DIR, { recursive: true });
  await fs.mkdir(VERIFICATION_DIR, { recursive: true });
}

function lineConfig(fill = TRANSPARENT, width = 0) {
  return { style: "solid", fill, width };
}

function recordShape(slideNo, shape, role, shapeType, x, y, w, h) {
  inspectRecords.push({
    kind: "shape",
    slide: slideNo,
    id: shape?.id || `slide-${slideNo}-${role}-${inspectRecords.length + 1}`,
    role,
    shapeType,
    bbox: [x, y, w, h],
  });
}

function addShape(slide, geometry, x, y, w, h, fill = TRANSPARENT, line = TRANSPARENT, lineWidth = 0, meta = {}) {
  const shape = slide.shapes.add({
    geometry,
    position: { left: x, top: y, width: w, height: h },
    fill,
    line: lineConfig(line, lineWidth),
  });
  recordShape(meta.slideNo, shape, meta.role || geometry, geometry, x, y, w, h);
  return shape;
}

function normalizeText(text) {
  if (Array.isArray(text)) return text.map((item) => String(item ?? "")).join("\n");
  return String(text ?? "");
}

function textLineCount(text) {
  const value = normalizeText(text);
  if (!value.trim()) return 0;
  return Math.max(1, value.split(/\n/).length);
}

function requiredTextHeight(text, fontSize, lineHeight = 1.18, minHeight = 8) {
  const lines = textLineCount(text);
  if (lines === 0) return minHeight;
  return Math.max(minHeight, lines * fontSize * lineHeight);
}

function assertTextFits(text, boxHeight, fontSize, role = "text") {
  const required = requiredTextHeight(text, fontSize);
  const tolerance = Math.max(2, fontSize * 0.08);
  if (normalizeText(text).trim() && boxHeight + tolerance < required) {
    throw new Error(`${role} text box is too short`);
  }
}

function wrapText(text, widthChars) {
  const words = normalizeText(text).split(/\s+/).filter(Boolean);
  const lines = [];
  let current = "";
  for (const word of words) {
    const next = current ? `${current} ${word}` : word;
    if (next.length > widthChars && current) {
      lines.push(current);
      current = word;
    } else {
      current = next;
    }
  }
  if (current) lines.push(current);
  return lines.join("\n");
}

function recordText(slideNo, shape, role, text, x, y, w, h) {
  const value = normalizeText(text);
  inspectRecords.push({
    kind: "textbox",
    slide: slideNo,
    id: shape?.id || `slide-${slideNo}-${role}-${inspectRecords.length + 1}`,
    role,
    text: value,
    textPreview: value.replace(/\n/g, " | ").slice(0, 180),
    textChars: value.length,
    textLines: textLineCount(value),
    bbox: [x, y, w, h],
  });
}

function recordImage(slideNo, image, role, imagePath, x, y, w, h) {
  inspectRecords.push({
    kind: "image",
    slide: slideNo,
    id: image?.id || `slide-${slideNo}-${role}-${inspectRecords.length + 1}`,
    role,
    path: imagePath,
    bbox: [x, y, w, h],
  });
}

function applyTextStyle(box, text, size, color, bold, face, align, valign) {
  box.text = text;
  box.text.fontSize = size;
  box.text.color = color;
  box.text.bold = Boolean(bold);
  box.text.alignment = align;
  box.text.verticalAlignment = valign;
  box.text.typeface = face;
  box.text.insets = { left: 0, right: 0, top: 0, bottom: 0 };
}

function addText(slide, slideNo, text, x, y, w, h, opts = {}) {
  const {
    size = 22,
    color = INK,
    bold = false,
    face = BODY_FACE,
    align = "left",
    valign = "top",
    fill = TRANSPARENT,
    line = TRANSPARENT,
    lineWidth = 0,
    checkFit = true,
    role = "text",
  } = opts;
  if (checkFit) assertTextFits(text, h, size, role);
  const box = addShape(slide, "rect", x, y, w, h, fill, line, lineWidth, { slideNo, role });
  applyTextStyle(box, text, size, color, bold, face, align, valign);
  recordText(slideNo, box, role, text, x, y, w, h);
  return box;
}

async function addImage(slide, slideNo, config, position, role, sourcePath = null) {
  const image = slide.images.add(await normalizeImageConfig(config));
  image.position = position;
  recordImage(slideNo, image, role, sourcePath || config.path || config.uri || "inline-data-url", position.left, position.top, position.width, position.height);
  return image;
}

async function addPlate(slide, slideNo, overlay = "#FFFFFFBF") {
  slide.background.fill = PAPER;
  const platePath = path.join(REF_DIR, `slide-${String(slideNo).padStart(2, "0")}.png`);
  if (await pathExists(platePath)) {
    await addImage(slide, slideNo, { path: platePath, fit: "cover", alt: `Art plate ${slideNo}` }, { left: 0, top: 0, width: W, height: H }, "art plate", platePath);
  } else {
    await addImage(slide, slideNo, { dataUrl: FALLBACK_PLATE_DATA_URL, fit: "cover", alt: `Fallback plate ${slideNo}` }, { left: 0, top: 0, width: W, height: H }, "fallback plate", "fallback-data-url");
  }
  addShape(slide, "rect", 0, 0, W, H, overlay, TRANSPARENT, 0, { slideNo, role: "contrast overlay" });
}

function addHeader(slide, slideNo, kicker, idx, total) {
  addText(slide, slideNo, String(kicker || "").toUpperCase(), 66, 32, 560, 24, {
    size: 13,
    color: ACCENT_DARK,
    bold: true,
    face: MONO_FACE,
    checkFit: false,
    role: "header",
  });
  addText(slide, slideNo, `${String(idx).padStart(2, "0")} / ${String(total).padStart(2, "0")}`, 1090, 32, 128, 24, {
    size: 13,
    color: ACCENT_DARK,
    bold: true,
    face: MONO_FACE,
    align: "right",
    checkFit: false,
    role: "header",
  });
  addShape(slide, "rect", 64, 62, 1152, 2, INK, TRANSPARENT, 0, { slideNo, role: "header rule" });
  addShape(slide, "ellipse", 56, 54, 16, 16, ACCENT, INK, 2, { slideNo, role: "header marker" });
}

function addTitleBlock(slide, slideNo, title, subtitle, x = 64, y = 90, w = 790) {
  addText(slide, slideNo, title, x, y, w, 130, {
    size: 38,
    color: INK,
    bold: true,
    face: TITLE_FACE,
    role: "title",
  });
  if (subtitle) {
    addText(slide, slideNo, subtitle, x + 2, y + 138, Math.min(w, 760), 76, {
      size: 18,
      color: GRAPHITE,
      face: BODY_FACE,
      role: "subtitle",
    });
  }
}

function addIconBadge(slide, slideNo, x, y, accent = ACCENT, kind = "signal") {
  addShape(slide, "ellipse", x, y, 52, 52, WHITE, INK, 1.2, { slideNo, role: "icon badge" });
  if (kind === "flow") {
    addShape(slide, "ellipse", x + 12, y + 18, 9, 9, accent, INK, 1, { slideNo, role: "icon glyph" });
    addShape(slide, "ellipse", x + 31, y + 26, 9, 9, accent, INK, 1, { slideNo, role: "icon glyph" });
    addShape(slide, "rect", x + 20, y + 24, 17, 3, INK, TRANSPARENT, 0, { slideNo, role: "icon glyph" });
  } else if (kind === "layers") {
    addShape(slide, "roundRect", x + 11, y + 14, 24, 12, accent, INK, 1, { slideNo, role: "icon glyph" });
    addShape(slide, "roundRect", x + 16, y + 23, 24, 12, GOLD, INK, 1, { slideNo, role: "icon glyph" });
    addShape(slide, "roundRect", x + 20, y + 32, 18, 9, CORAL, INK, 1, { slideNo, role: "icon glyph" });
  } else {
    addShape(slide, "rect", x + 14, y + 28, 6, 12, accent, TRANSPARENT, 0, { slideNo, role: "icon glyph" });
    addShape(slide, "rect", x + 23, y + 20, 6, 20, accent, TRANSPARENT, 0, { slideNo, role: "icon glyph" });
    addShape(slide, "rect", x + 32, y + 13, 6, 27, accent, TRANSPARENT, 0, { slideNo, role: "icon glyph" });
  }
}

function addCard(slide, slideNo, x, y, w, h, label, body, opts = {}) {
  const { accent = ACCENT, fill = WHITE, line = INK, iconKind = "signal" } = opts;
  addShape(slide, "roundRect", x, y, w, h, fill, line, 1.2, { slideNo, role: `card panel: ${label}` });
  addShape(slide, "rect", x, y, 8, h, accent, TRANSPARENT, 0, { slideNo, role: `card accent: ${label}` });
  addIconBadge(slide, slideNo, x + 22, y + 24, accent, iconKind);
  addText(slide, slideNo, label, x + 86, y + 22, w - 108, 28, {
    size: 14,
    color: ACCENT_DARK,
    bold: true,
    face: MONO_FACE,
    role: "card label",
    checkFit: false,
  });
  const wrapped = wrapText(body, Math.max(28, Math.floor(w / 12.5)));
  addText(slide, slideNo, wrapped, x + 24, y + 84, w - 48, h - 104, {
    size: 16,
    color: INK,
    face: BODY_FACE,
    role: "card body",
  });
}

function addMetricCard(slide, slideNo, x, y, w, h, metric, label, note = null, accent = ACCENT) {
  addShape(slide, "roundRect", x, y, w, h, WHITE, INK, 1.2, { slideNo, role: `metric panel: ${label}` });
  addShape(slide, "rect", x, y, w, 7, accent, TRANSPARENT, 0, { slideNo, role: `metric accent: ${label}` });
  addText(slide, slideNo, metric, x + 22, y + 24, w - 44, 50, {
    size: 32,
    color: INK,
    bold: true,
    face: TITLE_FACE,
    role: "metric value",
  });
  addText(slide, slideNo, label, x + 24, y + 82, w - 48, 38, {
    size: 15,
    color: GRAPHITE,
    face: BODY_FACE,
    role: "metric label",
  });
  if (note) {
    addText(slide, slideNo, note, x + 24, y + h - 44, w - 48, 28, {
      size: 10,
      color: MUTED,
      face: BODY_FACE,
      role: "metric note",
    });
  }
}

function addReferenceCaption(slide, slideNo) {
  addText(slide, slideNo, "背景图为无文字视觉底图，所有核心内容均以可编辑 PowerPoint 对象构建。", 64, 678, 920, 20, {
    size: 10,
    color: MUTED,
    face: BODY_FACE,
    role: "caption",
    checkFit: false,
  });
}

function addNotes(slide, body, sourceKeys) {
  const sourceLines = (sourceKeys || []).map((key) => `- ${SOURCES[key] || key}`).join("\n");
  slide.speakerNotes.setText(`${body || ""}\n\n[Sources]\n${sourceLines}`);
}

async function slideCover(presentation) {
  const slideNo = 1;
  const data = SLIDES[0];
  const slide = presentation.slides.add();
  await addPlate(slide, slideNo, "#FFF8F1CC");
  addShape(slide, "rect", 64, 88, 8, 450, ACCENT, TRANSPARENT, 0, { slideNo, role: "cover accent rule" });
  addText(slide, slideNo, data.kicker, 88, 88, 520, 24, {
    size: 13,
    color: ACCENT_DARK,
    bold: true,
    face: MONO_FACE,
    checkFit: false,
    role: "kicker",
  });
  addText(slide, slideNo, data.title, 84, 128, 780, 178, {
    size: 46,
    color: INK,
    bold: true,
    face: TITLE_FACE,
    role: "cover title",
  });
  addText(slide, slideNo, data.subtitle, 88, 318, 620, 84, {
    size: 20,
    color: GRAPHITE,
    face: BODY_FACE,
    role: "cover subtitle",
  });
  addShape(slide, "roundRect", 88, 452, 410, 92, WHITE, INK, 1.2, { slideNo, role: "cover moment panel" });
  addText(slide, slideNo, data.moment, 114, 476, 356, 42, {
    size: 23,
    color: INK,
    bold: true,
    face: TITLE_FACE,
    role: "cover moment",
  });
  addText(slide, slideNo, "TDS TRUSTED DATASPACE PLATFORM", 88, 620, 440, 18, {
    size: 10,
    color: MUTED,
    face: MONO_FACE,
    checkFit: false,
    role: "cover footer",
  });
  addNotes(slide, data.notes, data.sources);
}

async function slideCards(presentation, idx) {
  const data = SLIDES[idx - 1];
  const slide = presentation.slides.add();
  await addPlate(slide, idx, "#FFFFFFBF");
  addHeader(slide, idx, data.kicker, idx, SLIDES.length);
  addTitleBlock(slide, idx, data.title, data.subtitle);
  const cards = data.cards;
  const iconKinds = ["signal", "flow", "layers"];
  const cols = 3;
  const cardW = 352;
  const gap = 24;
  const startX = 84;
  for (let i = 0; i < cols; i += 1) {
    const [label, body] = cards[i];
    const x = startX + i * (cardW + gap);
    const accent = [ACCENT, BLUE, CORAL][i % 3];
    addCard(slide, idx, x, 410, cardW, 198, label, body, { accent, iconKind: iconKinds[i % 3] });
  }
  addReferenceCaption(slide, idx);
  addNotes(slide, data.notes, data.sources);
}

async function slideMetrics(presentation, idx) {
  const data = SLIDES[idx - 1];
  const slide = presentation.slides.add();
  await addPlate(slide, idx, "#FFFFFFC7");
  addHeader(slide, idx, data.kicker, idx, SLIDES.length);
  addTitleBlock(slide, idx, data.title, data.subtitle, 64, 90, 760);
  const accents = [ACCENT, GOLD, BLUE];
  for (let i = 0; i < 3; i += 1) {
    const [metric, label, note] = data.metrics[i];
    addMetricCard(slide, idx, 92 + i * 370, 404, 330, 176, metric, label, note, accents[i]);
  }
  addReferenceCaption(slide, idx);
  addNotes(slide, data.notes, data.sources);
}

async function createDeck() {
  await ensureDirs();
  const presentation = Presentation.create({ slideSize: { width: W, height: H } });
  await slideCover(presentation);
  for (let idx = 2; idx <= SLIDES.length; idx += 1) {
    const data = SLIDES[idx - 1];
    if (data.metrics) {
      await slideMetrics(presentation, idx);
    } else {
      await slideCards(presentation, idx);
    }
  }
  return presentation;
}

async function saveBlobToFile(blob, filePath) {
  const bytes = new Uint8Array(await blob.arrayBuffer());
  await fs.writeFile(filePath, bytes);
}

async function writeInspectArtifact(presentation) {
  inspectRecords.unshift({
    kind: "deck",
    id: DECK_ID,
    slideCount: presentation.slides.count,
    slideSize: { width: W, height: H },
  });
  presentation.slides.items.forEach((slide, index) => {
    inspectRecords.splice(index + 1, 0, {
      kind: "slide",
      slide: index + 1,
      id: slide?.id || `slide-${index + 1}`,
    });
  });
  await fs.writeFile(INSPECT_PATH, inspectRecords.map((r) => JSON.stringify(r)).join("\n") + "\n", "utf8");
}

async function currentRenderLoopCount() {
  const logPath = path.join(VERIFICATION_DIR, "render_verify_loops.ndjson");
  if (!(await pathExists(logPath))) return 0;
  const previous = await fs.readFile(logPath, "utf8");
  return previous.split(/\r?\n/).filter((line) => line.trim()).length;
}

async function appendRenderVerifyLoop(presentation, previewPaths, pptxPath) {
  const logPath = path.join(VERIFICATION_DIR, "render_verify_loops.ndjson");
  const priorCount = await currentRenderLoopCount();
  const record = {
    kind: "render_verify_loop",
    deckId: DECK_ID,
    loop: priorCount + 1,
    maxLoops: MAX_RENDER_VERIFY_LOOPS,
    timestamp: new Date().toISOString(),
    slideCount: presentation.slides.count,
    previewCount: previewPaths.length,
    previewDir: PREVIEW_DIR,
    inspectPath: INSPECT_PATH,
    pptxPath,
  };
  await fs.appendFile(logPath, JSON.stringify(record) + "\n", "utf8");
}

async function verifyAndExport(presentation) {
  await ensureDirs();
  const previewPaths = [];
  for (let idx = 0; idx < presentation.slides.items.length; idx += 1) {
    const slide = presentation.slides.items[idx];
    const preview = await presentation.export({ slide, format: "png", scale: 1 });
    const previewPath = path.join(PREVIEW_DIR, `slide-${String(idx + 1).padStart(2, "0")}.png`);
    await saveBlobToFile(preview, previewPath);
    previewPaths.push(previewPath);
  }
  await writeInspectArtifact(presentation);
  const pptxBlob = await PresentationFile.exportPptx(presentation);
  const pptxPath = path.join(OUT_DIR, "tds-v2-production-blueprint.pptx");
  await pptxBlob.save(pptxPath);
  await appendRenderVerifyLoop(presentation, previewPaths, pptxPath);
  return { pptxPath, previewPaths };
}

const presentation = await createDeck();
const result = await verifyAndExport(presentation);
console.log(result.pptxPath);
