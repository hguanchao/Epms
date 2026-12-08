# 试用期员工管理平台（EPMS）

面向门店员工试用期转正全过程的管理平台。以「指标 → 模板 → 方案」三层配置钉住版本并生成员工执行态，自动完成事项生成、考核数据汇算、转正标准判定、AI 总结与流程发起，全链路状态可回溯。

## 核心功能

- **配置驱动**：指标库、评分规则、评估模板、试用期方案统一配置管理，版本变更可追溯。
- **过程管控**：自动生成试用期事项与环节，跟踪执行状态，支持数据调整、人员调整、延期转正与超期自动确认。
- **智能判定**：定时汇算考核数据，按方案标准自动判定达成情况，并生成 AI 总结。
- **流程协同**：自动发起转正流程，支持批量匹配方案、批量催办与通知投递。
- **统计分析**：驾驶舱指标看板、部门统计、考核数据明细，支持异步导出。
- **双端体验**：管理端提供完整的配置与员工管理功能；员工端 H5 提供我的试用期、评估确认与流程记录查看。
- **权限与审计**：基于角色的菜单权限与数据范围控制，关键操作留痕可追溯。

## 技术选型

| 层 | 选型 |
| --- | --- |
| 后端 | Java 21 + Spring Boot 4.0.9 + Spring Cloud 2025.1.4 / Alibaba 2025.1.0.0（Nacos） |
| 持久层 | MyBatis-Plus 3.5.18 + MySQL 8.0（utf8mb4） |
| 缓存 / 锁 | Redis + Redisson 3.52 |
| 调度 | XXL-Job 2.4.2 |
| AI | Spring AI 2.0.0（ChatClient，OpenAI 兼容网关） |
| 迁移 / 存储 | Flyway 11.14.1 + MinIO 8.5.17 |
| 前端 | Vue 3.5 + Vite 6 + TypeScript + Pinia + Element Plus + lucide-vue-next |

## 项目结构

```
server/
├─ pom.xml              # 版本统一管理，业务模块不写版本号
├─ common/              # 公共能力：core / cache / jdbc / web / security
├─ gateway/             # 网关，9100
├─ auth/                # 认证，9101
├─ system/              # 系统域，9102（用户 / 角色 / 菜单 / 部门 / 字典）
└─ probation/           # 试用期转正业务域，9103
   ├─ probation-api/    # 数据结构与契约：entity / dto / enums / constant / feign
   └─ probation-biz/    # 实现：controller / service / mapper / scheduler / config
web/                    # 前端管理端 + 员工端 H5
docs/                   # 需求文档、设计文档、Nacos 配置模板、UI 概念稿
```

## 运行部署

**环境要求**：JDK 21（Boot 4 不支持低版本）、Maven 3.8+、MySQL 8.0+、Redis 7+、Nacos 2.x、XXL-Job 2.4.2。

**准备数据库**：建空库 `epm`（迁移脚本使用裸 `CREATE TABLE`，必须是空库）。

```sql
CREATE DATABASE epm DEFAULT CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci;
```

**导入配置**：在 Nacos 按 `DEFAULT_GROUP` 创建 5 个 DataId，内容取自 `docs/nacos/`：`application.yaml`、`epms-gateway.yaml`、`epms-auth.yaml`、`epms-system.yaml`、`epms-probation.yaml`。

**构建**（JDK 非默认 21 时需显式指定）：

```bash
JAVA_HOME=/path/to/jdk-21 mvn -DskipTests package
```

**启动顺序**：MySQL → Nacos → epms-system（执行 Flyway 建表）→ epms-auth / epms-probation / epms-gateway。默认账号 `admin / 123456`，首次登录请改密。

**前端**：

```bash
cd web
npm install
npm run dev     # http://localhost:5173
npm run build   # 类型检查 + 产物构建
```

**配置说明**：生产密钥通过环境变量注入，不写入仓库。主要包括 Nacos 地址、数据源、Redis、令牌密钥（`EPM_SECRET_KEY`，长度 16/24/32 字节）、AI 网关（`AI_GATEWAY_URL` / `AI_API_KEY`）、XXL-Job、MinIO 等，变量名详见 `docs/nacos/`。

**网关路由**：路径首段必须是服务名（`/epms-system/**`、`/epms-probation/**`、`/epms-auth/**`），网关 `StripPrefix=1`。前端以 `/api` 开头由 Vite proxy 改写：
- `/api/auth/**` → `/epms-auth/**`
- `/api/system/**` → `/epms-system/**`
- 其余 `/api/**` → `/epms-probation/**`

生产 Nginx 需保持同样的改写规则，顺序不能反。
