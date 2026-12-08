# 第二阶段：商品管理接入「适用宠物 / 生命阶段」

在第一阶段（宠物档案）基础上，把 `product.pet_type / product.life_stage` 打通到后台商品管理、列表查询与 AI 推荐。

---

## 改动文件（共 6 个，路径与工程一致，可直接覆盖）

| 文件 | 类型 | 改了什么 |
|---|---|---|
| `backend/.../vo/ProductSearchVo.java` | 覆盖 | 新增 `petType`、`lifeStage` 两个查询参数 |
| `backend/.../vo/ProductVo.java` | 覆盖 | 详情接口返回这两个字段（商品详情页可展示） |
| `backend/.../service/ProductService.java` | 覆盖 | 列表加两个筛选条件；**缓存 key 补全 8 个维度**；增删改后清理 `product_*` 缓存 |
| `frontend/src/api/types.ts` | 覆盖 | `ProductQuery` 加 `petType?` / `lifeStage?` |
| `frontend/src/api/product.ts` | 覆盖 | `Product` 接口加两个**可选**字段（避免 `ProductGrid.vue` 里 8 处 `as Product` 断言报 TS2352） |
| `frontend/src/admin/views/ProductManageView.vue` | 覆盖 | 筛选栏 +「适用宠物 / 生命阶段」两个下拉；表格新增「适用」列；编辑弹窗新增一行两个下拉 |

> 前端三个文件是在原文件上做的**增量修改**（不是重写），其余逻辑、样式、Tab 结构一行未动。

---

## 为什么改缓存 key

原实现：

```java
String template = "product_%s_%s_%s_%s_%s_%s";  // keyword/category/brand/status/page/size
```

如果不把新维度拼进 key，筛选「猫」和筛选「犬」会命中同一条缓存，出现**串数据**。现在扩成 8 个占位符，并把 `null` 也纳入（不同筛选组合天然隔离）。

同时补了 `clearCache()`：商品新增/修改/删除后按 `product_*` 前缀清理，解决原项目「改完价前台还是旧价，最长脏读 1 分钟」的问题。

---

## 接入步骤

1. 先执行第一阶段的 `sql/pet-schema.sql`（`pet_type`、`life_stage` 两列就在里面）。
2. 覆盖上表 6 个文件。
3. 重启后端；前端热更新即可。

> 只覆盖文件、不执行 SQL 的话，MyBatis-Plus 会因列不存在报 `Unknown column 'pet_type'`。

---

## 验收

1. 后台「商品管理」筛选栏出现「适用宠物 / 生命阶段」，选「猫 + 幼年」查询 → 只剩幼猫商品。
2. 新增/编辑商品，基本信息 Tab 多出两个下拉，默认「通用 / 全阶段」。
3. 表格「适用」列显示两个标签，旧数据自动回落为「通用 / 全阶段」。
4. 改一个商品的价格，刷新前台列表 → **立刻**看到新价格（缓存已清）。
5. AI 客服问「推荐一款幼猫粮」→ `PetTool.recommend` 能按 `pet_type/life_stage` 命中数据。

---

## 验证记录

- 后端：合并回原工程后 `javac` 全量编译，**88 个 class，0 错误**（仅有 unchecked 提示）。
- 前端：`ProductManageView.vue` 的 `<script setup>` 块 TypeScript 转译通过；`el-form-item` 20/20、`el-row` 4/4、`el-table-column` 10 开 8 闭（两列为自闭合），标签配对正常。

---

## 下一步可选项

- 前台分类页/搜索结果页加同样的两个筛选（`ProductQuery` 已就绪，只差 UI）；
- 商品详情页展示「适用：猫 · 幼年」标签；
- 首页按当前用户宠物自动带出推荐位（`/products?petType=猫&lifeStage=幼年`）。
