# 包号粘贴导入 — 培训手册（需求 → 复现 → 定位 → 修复 → 回归）

## 功能入口

**Web：** 彩票中心 → **包号投注** Tab → **打开包号粘贴导入**

**代码位置：**

| 模块 | 路径 |
|------|------|
| 解析器（正确/错误两版） | `sportbet-web/src/utils/lottery/packageImportParser.js` |
| 粘贴弹窗 | `sportbet-web/src/components/lottery/PackageImportDialog.vue` |
| 页面集成 | `sportbet-web/src/views/lottery/LotteryCenter.vue` |
| 批量提交 | `sportbet-web/src/api/lottery.js` → `placeBatchBet()` |

---

## 一、功能说明

1. 粘贴多注双色球号码（换行 / 空格分隔，格式 `6红\|1蓝`）
2. 实时解析预览：总数 / 有效 / 重复 / 可导入
3. 重复项**标记但不删除预览行**（正确模式）
4. 提交时仅导入**首次出现的有效唯一注**
5. 后端复用 `POST /api/lottery/bet`，每注独立 `idempotentKey`

---

## 二、Bug 复现路径（培训专用）

弹窗内切换 **「错误解析（复现 Bug）」**：

- 使用 `parsePackageImportBuggy()`：`for` 循环 + `splice(i,1)` 且 **未 `i--`**
- 界面会显示 **「Bug 丢失 N 注」** 红色标签
- **禁止提交**（仅正确模式可投注）

### 错误实现（简化）

```javascript
for (let i = 0; i < working.length; i++) {
  if (seen.has(working[i].normalized)) {
    working.splice(i, 1)  // ❌ 删除后下一项前移，但 i++ 会跳过
  } else {
    seen.add(working[i].normalized)
  }
}
```

### 正确实现（简化）

```javascript
for (const raw of tokens) {
  const parsed = normalizeSsqBetLine(raw)
  const duplicate = seen.has(parsed.value)
  if (!duplicate) seen.add(parsed.value)
  items.push({ ..., duplicate })  // ✅ 不修改原数组
}
const uniqueLines = items.filter(i => i.valid && !i.duplicate)
```

---

## 三、复现测试用例（6 组）

**号码代号：**

| 代号 | 号码 |
|------|------|
| A | `01,05,12,18,25,33\|08` |
| B | `02,06,13,19,26,30\|09` |
| C | `03,07,14,20,27,31\|10` |
| D | `04,08,15,21,28,32\|11` |

### IMP-01 重复在开头

**输入：**
```
01,05,12,18,25,33|08
01,05,12,18,25,33|08
02,06,13,19,26,30|09
03,07,14,20,27,31|10
```

| | |
|--|--|
| **预期（正确）** | 3 注：A, B, C |
| **错误版可能结果** | 2 注：A, C — **丢失 B** |

---

### IMP-02 重复在中间（连续）

**输入：** A → B → B → C

| | |
|--|--|
| **预期（正确）** | 3 注：A, B, C |
| **错误版** | 通常仍为 3 注（连续重复在中间时 splice 不一定 skip） |

---

### IMP-03 重复在末尾

**输入：** A → B → C → C

| | |
|--|--|
| **预期（正确）** | 3 注：A, B, C |
| **错误版** | 通常仍为 3 注（删末尾不影响前面） |

---

### IMP-04 连续重复 AAA

**输入：** A → A → A → B

| | |
|--|--|
| **预期（正确）** | 2 注：A, B |
| **错误版** | 可能 2 注 A,B 或去重不完整（取决于 splice 次数） |

---

### IMP-05 间隔重复 A B A C（重点）

**输入：**
```
01,05,12,18,25,33|08
02,06,13,19,26,30|09
01,05,12,18,25,33|08
03,07,14,20,27,31|10
```

| | |
|--|--|
| **预期（正确）** | 3 注：A, B, C |
| **错误版可能结果** | 2 注：A, B — **丢失 C** |

---

### IMP-06 全唯一对照组

**输入：** A → B → C → D

| | |
|--|--|
| **预期（正确）** | 4 注 |
| **错误版** | 4 注（无重复时不触发 splice skip） |

---

## 四、问题定位过程（测试工程师视角）

### Step 1：F12 确认「粘贴数 ≠ 可导入数」

1. 打开彩票中心 → 包号投注 → 粘贴 IMP-05
2. 切换 **错误解析**，看统计：**可导入 2** vs 预览中有效唯一应为 **3**
3. Console 手动验证：

```javascript
import { parsePackageImportCorrect, parsePackageImportBuggy } from '@/utils/lottery/packageImportParser'

const text = `01,05,12,18,25,33|08
02,06,13,19,26,30|09
01,05,12,18,25,33|08
03,07,14,20,27,31|10`

console.log('correct', parsePackageImportCorrect(text).uniqueCount) // 3
console.log('buggy', parsePackageImportBuggy(text).uniqueCount)     // 2
console.log('dropped', parsePackageImportBuggy(text)._buggyDropped) // 1
```

### Step 2：Network 对比提交笔数

1. 切回 **正确解析**，提交 IMP-05
2. Network 过滤 `lottery/bet`，应出现 **3 次** POST
3. 若仅 2 次 → 问题在**前端解析**；若 3 次但 DB 少单 → 查**后端/异步冻结**

### Step 3：区分前端 vs 后端

| 现象 | 结论 |
|------|------|
| 预览「可导入」已少 | **前端解析/去重** |
| 预览正确，Network 请求少 | **提交循环逻辑** |
| 请求数对，注单少 | **后端幂等/风控/余额** |

本 Bug 属于 **前端 parsePackageImportBuggy 的 splice 逻辑**。

---

## 五、修复方案

### 根因

`for (i++)` 与 `splice(i,1)` 组合：删除 index `i` 后，原 `i+1` 元素前移到 `i`，下一轮 `i++` 直接检查原 `i+2`，**跳过紧邻下一项**。

### 修复原则

1. **只读遍历**原 token 列表，不边遍历边删
2. 用 `Set` 记录已见号码，重复只打标 `duplicate: true`
3. `uniqueLines = items.filter(valid && !duplicate)` 保留**首次出现顺序**
4. 提交与预览使用同一 `parsePackageImportCorrect` 结果

### 回归清单

- [ ] IMP-01 ~ IMP-06 正确模式 uniqueCount 符合预期
- [ ] IMP-05 错误模式可复现丢失，正确模式 3 注
- [ ] 错误模式无法提交
- [ ] 重复行 UI 显示「重复」标签
- [ ] 批量提交 Network 请求数 = uniqueCount
- [ ] 重复提交同一 batch 幂等键不重复扣款

---

## 六、本地跑解析器自测

```bash
cd sportbet-web
node scripts/test-package-import.mjs
```

---

## 七、训练流程建议

```
需求评审 → 实现双解析器 → 错误模式复现 IMP-05
    → F12/console 对比 correct vs buggy
    → 读 packageImportParser.js 定位 splice
    → 切换正确模式 → 回归 IMP-01~06
    → Network 验证 bet 次数
```
