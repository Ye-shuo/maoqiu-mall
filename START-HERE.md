# ⚠️ 先读我：这不是一个能直接打开的工程

这个目录是 **增量文件包**，只有源码片段：

- ❌ 没有 `pom.xml` / `package.json` / `tsconfig.json` / `node_modules`
- ❌ 用 IDEA / WebStorm / VS Code **直接打开本文件夹**，所有 Java 和 Vue 文件都会满屏飘红（找不到 Spring、Lombok、Vue 的类型）
- ✅ 正确做法：把文件 **合并** 进你真正的两个工程，再用原来的方式打开工程

| 真正的工程 | 路径 |
|---|---|
| 后端（Spring Boot） | `C:\work\tianhaimall69` |
| 前端（Vue + Vite） | `C:\Users\刘恒硕\Desktop\summer\tianhai-mall\tianhai-mall` |

---

## 合并命令（PowerShell，直接复制执行）

```powershell
$src = "C:\Users\刘恒硕\Documents\deepseek-harness\default-workspace\maoqiu-diary"

# 1) 后端：第一阶段 + 第二阶段，后执行的会覆盖同名文件（这是预期行为）
robocopy "$src\backend\src"        "C:\work\tianhaimall69\src" /E /NFL /NDL /NJH /NJS
robocopy "$src\phase2\backend\src" "C:\work\tianhaimall69\src" /E /NFL /NDL /NJH /NJS

# 2) 前端
robocopy "$src\frontend\src"        "C:\Users\刘恒硕\Desktop\summer\tianhai-mall\tianhai-mall\src" /E /NFL /NDL /NJH /NJS
robocopy "$src\phase2\frontend\src" "C:\Users\刘恒硕\Desktop\summer\tianhai-mall\tianhai-mall\src" /E /NFL /NDL /NJH /NJS
```

合并成功的标志：

```powershell
Test-Path "C:\work\tianhaimall69\src\main\java\com\haina\mall\model\Pet.java"   # True
Test-Path "C:\Users\刘恒硕\Desktop\summer\tianhai-mall\tianhai-mall\src\api\pet.ts"  # True
```

## 合并后还要做三件事

1. **执行 SQL**（只跑一次）：`sql/pet-schema.sql`，否则商品接口会报 `Unknown column 'pet_type'`
2. **前端加路由 + 菜单**：见 `README.md` 第三节（3 条路由 + Header 一行）
3. **IDEA：Build → Rebuild Project**；前端：`npm run dev`

> 后端不需要加任何 Maven 依赖，`pom.xml` 一行都不用改。
