# 代码优化实施计划

## 一、优化目标

基于对项目的全面审查，按照优先级逐步修复代码质量、安全漏洞和性能问题，提升系统整体稳定性、安全性和响应速度。

## 二、优化项分类与优先级

### P0 - 立即修复（安全漏洞和系统稳定性）

| 序号 | 优化项 | 文件路径 | 风险等级 | 预计改动量 |
|-----|-------|---------|---------|-----------|
| 1 | Entity-DB Schema 一致性审计 | 所有 entity/*.java | **严重** | 中 |
| 2 | Spring Security 权限控制增强 | `config/SecurityConfig.java` | **严重** | 小 |
| 3 | JWT Token 验证增强 | `config/JwtAuthenticationFilter.java` | **高** | 小 |
| 4 | ChatBox.vue SSE 消息格式化修复 | `frontend/src/components/ChatBox.vue` | **高** | 中 |

### P1 - 短期优化（性能和代码质量）

| 序号 | 优化项 | 文件路径 | 风险等级 | 预计改动量 |
|-----|-------|---------|---------|-----------|
| 5 | 数据库索引添加 | SQL 脚本 | 中 | 小 |
| 6 | 首页并行请求优化 | `frontend/src/views/Home.vue` | 低 | 小 |
| 7 | 事务注解滥用修复 | `service/impl/ReviewServiceImpl.java` | 低 | 小 |
| 8 | recommendByProfile 添加缓存 | `service/impl/RecommendServiceImpl.java` | 低 | 中 |
| 9 | 城市/菜系列表缓存 | `controller/RestaurantController.java` | 低 | 中 |
| 10 | 用户服务添加日志 | `service/impl/UserServiceImpl.java` | 低 | 中 |
| 11 | v-for key 优化 | `frontend/src/components/ChatBox.vue` | 低 | 小 |
| 12 | resize 事件防抖 | `frontend/src/views/Home.vue` | 低 | 小 |
| 13 | ToolController 数据来源优化 | `controller/ToolController.java` | 中 | 中 |

### P2 - 持续改进（代码质量提升）

| 序号 | 优化项 | 文件路径 | 风险等级 | 预计改动量 |
|-----|-------|---------|---------|-----------|
| 14 | 定时器清理 | `frontend/src/views/Profile.vue` | 低 | 小 |
| 15 | 全局异常处理增强 | `config/GlobalExceptionHandler.java` | 低 | 小 |
| 16 | 接口响应标准化检查 | 所有 Controller | 低 | 中 |
| 17 | RecommendServiceImpl 热度算法优化 | `service/impl/RecommendServiceImpl.java` | 低 | 中 |

### 已完成的优化项 ✅

| 序号 | 优化项 | 文件路径 | 完成时间 |
|-----|-------|---------|---------|
| 18 | 后端 XSS 过滤器修复 | `filter/XssFilter.java` | 已完成 |
| 19 | 前端请求拦截器密码保护 | `frontend/src/utils/request.js` | 已完成 |
| 20 | 路由懒加载改造 | `frontend/src/router/index.js` | 已完成 |
| 21 | Element Plus 按需加载 | `frontend/vite.config.js` | 已完成 |
| 22 | HikariCP 连接池配置 | `application-prod.yml` | 已完成 |
| 23 | MyBatis-Plus 日志环境区分 | `application-prod.yml` | 已完成 |
| 24 | CacheService 精简 | `service/CacheService.java` | 已完成 |
| 25 | 控制器合并（AvoidPit/Budget/Route → ToolController） | `controller/ToolController.java` | 已完成 |
| 26 | xss.js 合并到 request.js | `frontend/src/utils/request.js` | 已完成 |
| 27 | 季节推荐去重 | `controller/SeasonController.java`、`config/TableInitRunner.java` | 已完成 |

## 三、详细实施步骤

### 步骤 1：Entity-DB Schema 一致性审计

**目标**：确保所有实体类字段与数据库表结构一致

**问题描述**：
- `Restaurant.java`: `isDeleted` 字段缺少 `@TableLogic` 注解
- `Order.java`, `Reservation.java`, `Favorite.java`, `Suggestion.java`, `Notice.java`: 都标注了 `@TableLogic`，但需确认数据库表是否有 `is_deleted` 列
- 之前已发现 `User.java` 的 `failCount/lockTime`、`Feedback.java` 的 `isDeleted` 与数据库不匹配

**建议**：
1. 编写数据库表结构文档，记录每个表的所有字段
2. 对每个实体类进行字段比对，标记不一致的字段
3. 统一处理方式：要么在数据库添加缺失列，要么从实体类移除缺失字段
4. 建议移除所有 `@TableLogic` 注解，改用手动软删除逻辑（更可控）

### 步骤 2：Spring Security 权限控制增强

**目标**：增强后端安全防护

**当前状态**：`SecurityConfig.java` 中配置了 `anyRequest().permitAll()`，所有请求都允许匿名访问

**建议**：
1. 将 `/api/admin/**`、`/api/owner/**` 配置为需要认证
2. 配置 401 响应处理器，统一返回格式
3. 保留 `/api/auth/**`、`/api/restaurants/**` 等公开接口的匿名访问

### 步骤 3：JWT Token 验证增强

**目标**：确保受保护接口的 Token 有效性

**当前状态**：`JwtAuthenticationFilter.java` 只提取 userId，不验证 Token 是否过期或签名是否有效

**建议**：
1. 在过滤器中添加 Token 有效性验证（过期时间、签名）
2. 验证失败时返回 401 错误，不允许继续访问
3. 对公开接口跳过验证，对受保护接口强制验证

### 步骤 4：ChatBox.vue SSE 消息格式化修复

**目标**：修复 AI 助手响应的格式问题

**问题描述**：
- SSE 响应数据存在字符碎片化问题（如 'data:请', 'data:你'）
- 餐厅信息格式不正确，缺少必要的标签（地址、人均价格、推荐理由）
- 消息内容缺少换行符，导致格式化函数无法正确解析

**建议**：
1. 在 `callCozeAgent` 和 `sendMessage` 函数中，拼接内容时添加 `+ '\n'`
2. 确保 `cleanReply` 函数正确处理各种 Agent 返回的标签格式
3. 修复 `formatContent` 函数，确保餐厅卡片正确渲染

### 步骤 5：数据库索引添加

**目标**：提升查询性能

**执行 SQL**：
```sql
-- restaurant 表索引
CREATE INDEX idx_restaurant_city ON restaurant(city);
CREATE INDEX idx_restaurant_category ON restaurant(category);
CREATE INDEX idx_restaurant_rating ON restaurant(rating);
CREATE INDEX idx_restaurant_user_id ON restaurant(user_id);

-- review 表索引
CREATE INDEX idx_review_restaurant_id ON review(restaurant_id);
CREATE INDEX idx_review_user_id ON review(user_id);

-- favorite 表索引
CREATE INDEX idx_favorite_user_id ON favorite(user_id);
CREATE INDEX idx_favorite_restaurant_id ON favorite(restaurant_id);

-- order 表索引
CREATE INDEX idx_order_user_id ON orders(user_id);
CREATE INDEX idx_order_restaurant_id ON orders(restaurant_id);

-- reservation 表索引
CREATE INDEX idx_reservation_user_id ON reservation(user_id);
CREATE INDEX idx_reservation_restaurant_id ON reservation(restaurant_id);
CREATE INDEX idx_reservation_status ON reservation(status);

-- suggestion 表索引
CREATE INDEX idx_suggestion_user_id ON suggestion(user_id);
CREATE INDEX idx_suggestion_status ON suggestion(status);
```

### 步骤 6：首页并行请求优化

**目标**：减少页面初始化时间

**修改文件**：`frontend/src/views/Home.vue`

**改动说明**：
- 将 `onMounted` 中的串行 `await` 改为 `Promise.all()` 并行执行

### 步骤 7：事务注解滥用修复

**目标**：移除不必要的事务注解

**修改文件**：`service/impl/ReviewServiceImpl.java`

**改动说明**：
- 移除 `addReview` 和 `deleteReview` 方法上的 `@Transactional` 注解
- 单表操作不需要事务管理

### 步骤 8：recommendByProfile 添加缓存

**目标**：提升用户画像推荐性能

**修改文件**：`service/impl/RecommendServiceImpl.java`

**改动说明**：
- 注入 `CacheService`
- 在方法开头添加缓存查询逻辑
- 在方法返回前添加缓存写入逻辑
- 设置合理的缓存过期时间（如 10 分钟）

### 步骤 9：城市/菜系列表缓存

**目标**：减少数据库全表扫描

**修改文件**：`controller/RestaurantController.java`

**改动说明**：
- 注入 `CacheService`
- 在 `getCities`、`getCuisines`、`getFilterOptions` 方法中添加缓存逻辑

### 步骤 10：用户服务添加日志

**目标**：增强系统可观测性

**修改文件**：`service/impl/UserServiceImpl.java`

**改动说明**：
- 添加 `@Slf4j` 注解
- 在登录、注册、角色变更、删除等关键操作添加日志输出

### 步骤 11：v-for key 优化

**目标**：避免动态列表渲染错误

**修改文件**：`frontend/src/components/ChatBox.vue`

**改动说明**：
- 将消息列表的 `:key="idx"` 改为 `:key="msg.id"`

### 步骤 12：resize 事件防抖

**目标**：减少窗口缩放时的不必要重绘

**修改文件**：`frontend/src/views/Home.vue`

**改动说明**：
- 创建防抖工具函数
- 将 `window.addEventListener('resize', handleResize)` 改为 `window.addEventListener('resize', debounce(handleResize, 200))`

### 步骤 13：ToolController 数据来源优化

**目标**：使用真实数据替代随机算法

**修改文件**：`controller/ToolController.java`

**问题描述**：
- `getAvoidPitList`: 使用 `random.nextDouble()` 随机选择餐厅和生成理由
- `planRoute`: 使用硬编码的城市坐标和随机生成路线步骤
- `calculateBudget`: 使用硬编码的价格估算规则

**建议**：
1. 创建数据库表存储避坑信息、路线数据等
2. 或使用真实的地图 API 获取路线信息
3. 至少使用评论数据中的负面评价来生成避坑信息

### 步骤 14：定时器清理

**目标**：避免内存泄漏

**修改文件**：`frontend/src/views/Profile.vue`

**改动说明**：
- 在 `onBeforeUnmount` 中清理 setTimeout/setInterval

### 步骤 15：全局异常处理增强

**目标**：统一错误响应格式

**修改文件**：`config/GlobalExceptionHandler.java`

**改动说明**：
- 添加 `HttpMessageNotReadableException` 处理（请求体解析失败）
- 添加 `MaxUploadSizeExceededException` 处理（文件上传超限）
- 添加 `DataIntegrityViolationException` 处理（数据库约束违反）

### 步骤 16：接口响应标准化检查

**目标**：确保所有接口返回统一格式

**检查范围**：所有 Controller

**改动说明**：
- 检查是否所有接口都返回 `ApiResult` 包装
- 修复直接返回原始数据的接口

### 步骤 17：RecommendServiceImpl 热度算法优化

**目标**：使用真实数据计算餐厅热度

**修改文件**：`service/impl/RecommendServiceImpl.java`

**问题描述**：
- `calculateHotScore` 方法使用伪随机算法估算销量和收藏量
- 应该从 `orders` 和 `favorite` 表中统计真实数据

**建议**：
1. 添加方法从数据库统计每个餐厅的订单数和收藏数
2. 使用真实数据计算热度得分
3. 添加缓存机制，避免每次都重新计算

## 四、依赖与风险

### 依赖项

| 依赖 | 版本 | 用途 |
|-----|------|-----|
| unplugin-vue-components | ^0.26.0 | Element Plus 按需组件导入（已完成） |
| unplugin-auto-import | ^0.17.0 | Element Plus 按需自动导入（已完成） |

### 风险点

| 风险 | 影响 | 缓解措施 |
|-----|------|---------|
| Entity-DB 不匹配 | 运行时 SQL 错误 | 先审计再修改，备份数据库 |
| Spring Security 配置错误 | 接口无法访问 | 逐步配置，测试每个接口 |
| 缓存策略失效 | 数据不一致 | 添加缓存失效机制 |
| SSE 消息格式化错误 | AI 响应显示异常 | 全面测试所有 Agent 类型 |
| ToolController 数据变更 | 接口返回数据变化 | 测试前端兼容性 |

## 五、验证方案

1. **前端构建验证**：执行 `npm run build` 检查打包体积变化
2. **后端编译验证**：执行 `mvn clean compile` 检查代码编译是否通过
3. **功能测试**：验证各页面功能是否正常（登录、下单、预约、评论等）
4. **安全测试**：验证未登录用户无法访问受保护接口
5. **性能测试**：对比优化前后的页面加载时间和接口响应时间
6. **AI 响应测试**：验证 AI 助手响应格式正确，餐厅卡片正常显示

## 六、实施顺序

按照优先级顺序执行：
1. P0 级优化（步骤 1-4）- 安全和稳定性
2. P1 级优化（步骤 5-13）- 性能和代码质量
3. P2 级优化（步骤 14-17）- 持续改进

## 七、当前已知问题清单

| 问题 | 状态 | 优先级 |
|-----|------|-------|
| Entity-DB Schema 不匹配 | ❌ 待审计 | P0 |
| Spring Security 无权限控制 | ❌ 待修复 | P0 |
| JWT 过滤器不验证 Token | ❌ 待修复 | P0 |
| ChatBox SSE 消息格式化错误 | ❌ 待修复 | P0 |
| 数据库缺少索引 | ❌ 待添加 | P1 |
| ToolController 使用随机数据 | ❌ 待优化 | P1 |
| 热度算法使用伪随机 | ❌ 待优化 | P2 |