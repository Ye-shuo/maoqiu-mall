# 毛球日记 · 宠物模块增量包

这是「毛球日记」宠物商城第一阶段的落地代码：**建表脚本 + 后端宠物模块 + 前端宠物页面**。
按原项目 `com.haina.mall` 包名与目录约定生成，可直接复制进 `C:\work\tianhaimall69` 和前端 zip 工程。

---

## 目录结构

```
maoqiu-diary/
├── sql/pet-schema.sql                                   建表 + product 扩展 + 演示数据
├── backend/src/main/java/com/haina/mall/
│   ├── model/Pet.java · PetVaccine.java · Reminder.java
│   ├── model/Product.java                               ★ 覆盖原文件（加 petType/lifeStage）
│   ├── mapper/PetMapper.java · PetVaccineMapper.java · ReminderMapper.java
│   ├── vo/PetVo.java
│   ├── service/PetService.java                          档案/疫苗/提醒 + 提醒生成
│   ├── service/PetTool.java                             AI 工具集（按 userId 构造）
│   ├── controller/PetController.java                     /pets/**
│   ├── controller/ReminderController.java                /reminders/**
│   ├── controller/AiController.java                     ★ 覆盖原文件（挂两个工具 + 新 prompt）
│   ├── task/ReminderTask.java                           每日 09:00 扫描
│   └── config/ScheduleConfig.java                       @EnableScheduling
└── frontend/src/
    ├── api/pet.ts                                       接口封装与类型
    ├── stores/pet.ts                                    Pinia store
    ├── components/PetFormDialog.vue                     新增/编辑弹窗（含头像上传）
    ├── views/PetListView.vue                            /pets
    ├── views/PetDetailView.vue                          /pets/:id
    └── views/ReminderListView.vue                       /reminders
```

---

## 一、数据库

```bash
mysql -uroot -p tianhai_mall < sql/pet-schema.sql
```

包含：`ALTER TABLE product`（pet_type / life_stage）、`pet`、`pet_vaccine`、`reminder` 三张表，以及注释掉的演示数据。

> `ALTER TABLE` 不可重复执行，第二次跑会报 Duplicate column；重装时先删列或用 `IF NOT EXISTS` 语法（MySQL 8.0 不支持 ADD COLUMN IF NOT EXISTS，建议只在初始化时执行一次）。

---

## 二、后端接入

1. 把 `backend/src` 下的目录整体合并进工程（`task` 目录是新增的）。
2. **覆盖** `model/Product.java` 和 `controller/AiController.java` 两个原文件。
3. 确认启动类扫描到新包：`@SpringBootApplication` 在 `com.haina.mall`，`@MapperScan("com.haina.mall.mapper")` 已覆盖新 Mapper，无需改动。
4. 重启即可，`ScheduleConfig` 负责开启定时任务。

依赖全部已在 `pom.xml` 中（MyBatis-Plus、Sa-Token、JavaMail、Spring AI、Lombok），**不需要加新依赖**。

### 接口清单

| 方法 | 路径 | 说明 |
|---|---|---|
| GET | /api/pets | 我的宠物列表（含月龄、生命阶段、最近待办） |
| GET | /api/pets/{id} | 详情 + 疫苗记录 |
| POST | /api/pets | 新增 |
| PUT | /api/pets/{id} | 修改 |
| DELETE | /api/pets/{id} | 删除（级联记录与提醒） |
| GET | /api/pets/{id}/vaccines | 记录列表 |
| POST | /api/pets/{id}/vaccines | 新增记录 |
| DELETE | /api/pets/vaccines/{id} | 删除记录 |
| GET | /api/reminders | 提醒列表 |
| GET | /api/reminders/unread-count | 未读数 |
| PUT | /api/reminders/{id}/read | 单条已读 |
| PUT | /api/reminders/read-all | 全部已读 |

全部接口都受 Sa-Token 登录拦截（不在 `SaTokenConfigure` 的 notMatch 白名单里），并统一用 `UserUtil.getCurrentUserId()` 做数据隔离。

---

## 三、前端接入

1. 复制 `frontend/src` 下四个目录的产物到工程对应位置。
2. `src/router/index.ts` 在 `/user/address` 之后追加：

```ts
{ path: '/pets', name: 'pet-list', component: () => import('../views/PetListView.vue') },
{ path: '/pets/:id', name: 'pet-detail', component: () => import('../views/PetDetailView.vue') },
{ path: '/reminders', name: 'reminders', component: () => import('../views/ReminderListView.vue') },
```

3. `src/components/Header.vue` 第 126 行「收货地址」下面加一行：

```html
<a href="javascript:void(0)" @click="$router.push('/pets')">我的宠物</a>
```

4. 无需改 `main.ts`：Element Plus 已全局注册，三个页面直接使用 `el-*` 组件。

> 这三条路由不在 `publicPages` 白名单里，未登录会被现有守卫自动跳到 `/login?redirect=...`，行为与订单页一致。

---

## 四、验收步骤

1. 登录前台账号 → 个人菜单出现「我的宠物」。
2. 添加一只宠物（可上传头像，走现有 `/upload/image` → MinIO）。
3. 进详情页添加一条疫苗记录，下次到期填「今天 + 3 天」。
4. 手动触发一次提醒（二选一）：
   - 临时把 `ReminderTask` 的 cron 改成 `0 */1 * * * ?`；
   - 或在任意 Controller 里调 `petService.generateReminders()`。
5. `/reminders` 应出现一条未读提醒，详情页提醒面板同步显示。
6. 打开右下角 AI 客服问：「我家猫三个月大，吃什么粮？」——后端日志应看到 `myPets` / `recommend` 工具调用。

---

## 五、几个设计决定（答辩可讲）

1. **PetTool 不是 Spring Bean**：AI 流式响应在 Reactor 线程上执行工具，Sa-Token 的请求上下文可能丢失，`StpUtil` 会抛 `NotLoginException`。所以 `AiController` 在请求线程取 `userId`，再 `new PetTool(..., userId)`。原项目 `ProductTool.cancel()` 有同样的隐患，建议照此改造。
2. **提醒去重**：按「宠物 + 类型 + 到期日 + 标题」查重，任务重跑不会刷屏。
3. **邮件失败不阻断**：`sendMail` 内部 catch，站内提醒仍会落库。
4. **生命周期**：月龄 <12 幼年、≤96 成年、其余老年，用于商品推荐与卡片标签。
5. **越权防护**：所有读写都先 `owned(id)` 校验 `user_id`，比原项目 `/orders/{id}`、`/user/addresses/{id}` 的做法更严格。

---

## 六、下一步（第二阶段建议）

- 商品管理页加「适用宠物 / 生命阶段」两个下拉，`ProductSearchVo` 同步加字段；
- 首页按当前用户宠物推荐（`/products?petType=猫&lifeStage=幼年`）；
- 提醒中心接 Header 小红点（`getUnreadCount` 已就绪）；
- 看板加「犬猫占比 / 年龄段分布」两张 ECharts 图；
- 秒杀改造为「幼猫粮限时尝鲜装」，与宠物档案联动。
