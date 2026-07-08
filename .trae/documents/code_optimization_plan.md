# 代码优化实施计划

## 一、优化目标

基于 QA 性能优化诊断报告，按照优先级逐步修复代码质量和性能问题，提升系统整体稳定性和响应速度。

## 二、优化项分类与优先级

### P0 - 立即修复（影响用户体验和系统稳定性）

| 序号 | 优化项 | 文件路径 | 预计改动量 |
|-----|-------|---------|-----------|
| 1 | 路由懒加载改造 | `frontend/src/router/index.js` | 中 |
| 2 | Element Plus 按需加载 | `frontend/vite.config.js`、`frontend/src/main.js` | 中 |
| 3 | 数据库索引添加 | SQL 脚本 | 小 |
| 4 | 首页并行请求优化 | `frontend/src/views/Home.vue` | 小 |

### P1 - 短期优化（提升性能和代码质量）

| 序号 | 优化项 | 文件路径 | 预计改动量 |
|-----|-------|---------|-----------|
| 5 | 事务注解滥用修复 | `service/impl/ReviewServiceImpl.java` | 小 |
| 6 | recommendByProfile 添加缓存 | `service/impl/RecommendServiceImpl.java` | 中 |
| 7 | 城市/菜系列表缓存 | `controller/RestaurantController.java` | 中 |
| 8 | 用户服务添加日志 | `service/impl/UserServiceImpl.java` | 中 |
| 9 | v-for key 优化 | `frontend/src/components/ChatBox.vue` | 小 |
| 10 | resize 事件防抖 | `frontend/src/views/Home.vue` | 小 |

### P2 - 持续改进（代码质量提升）

| 序号 | 优化项 | 文件路径 | 预计改动量 |
|-----|-------|---------|-----------|
| 11 | HikariCP 连接池配置 | `application.yml` | 小 |
| 12 | MyBatis-Plus 日志环境区分 | `application.yml` | 小 |
| 13 | 定时器清理 | `frontend/src/views/Profile.vue` | 小 |

## 三、详细实施步骤

### 步骤 1：路由懒加载改造

**目标**：将所有路由组件改为动态导入，减少首屏加载时间

**修改文件**：`frontend/src/router/index.js`

**改动说明**：
- 将 `import Home from "../views/Home.vue"` 改为 `const Home = () => import("../views/Home.vue")`
- 对所有页面组件应用相同改造

### 步骤 2：Element Plus 按需加载配置

**目标**：减少打包体积，只加载使用的组件

**修改文件**：
- `frontend/vite.config.js`：添加 unplugin-vue-components 和 unplugin-auto-import 插件
- `frontend/src/main.js`：移除全量导入代码

**改动说明**：
- 安装必要依赖：`unplugin-vue-components`、`unplugin-auto-import`
- 配置 Vite 插件自动按需导入
- 删除 `import ElementPlus from 'element-plus'` 和 `import 'element-plus/dist/index.css'`

### 步骤 3：数据库索引添加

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
CREATE INDEX idx_order_user_id ON `order`(user_id);
CREATE INDEX idx_order_restaurant_id ON `order`(restaurant_id);
```

### 步骤 4：首页并行请求优化

**目标**：减少页面初始化时间

**修改文件**：`frontend/src/views/Home.vue`

**改动说明**：
- 将 `onMounted` 中的串行 `await` 改为 `Promise.all()` 并行执行
- 图表初始化需要等待数据加载完成，单独处理

### 步骤 5：事务注解滥用修复

**目标**：移除不必要的事务注解，减少事务开销

**修改文件**：`service/impl/ReviewServiceImpl.java`

**改动说明**：
- 移除 `addReview` 和 `deleteReview` 方法上的 `@Transactional` 注解
- 单表操作不需要事务管理

### 步骤 6：recommendByProfile 添加缓存

**目标**：提升用户画像推荐性能

**修改文件**：`service/impl/RecommendServiceImpl.java`

**改动说明**：
- 在 `recommendByProfile` 方法开头添加缓存查询逻辑
- 在方法返回前添加缓存写入逻辑
- 添加缓存键常量

### 步骤 7：城市/菜系列表缓存

**目标**：减少数据库全表扫描

**修改文件**：`controller/RestaurantController.java`

**改动说明**：
- 注入 `CacheService`
- 在 `getCities`、`getCuisines`、`getFilterOptions` 方法中添加缓存逻辑

### 步骤 8：用户服务添加日志

**目标**：增强系统可观测性

**修改文件**：`service/impl/UserServiceImpl.java`

**改动说明**：
- 添加 `@Slf4j` 注解
- 在登录、注册、角色变更、删除等关键操作添加日志输出

### 步骤 9：v-for key 优化

**目标**：避免动态列表渲染错误

**修改文件**：`frontend/src/components/ChatBox.vue`

**改动说明**：
- 将消息列表的 `:key="idx"` 改为 `:key="msg.id"`

### 步骤 10：resize 事件防抖

**目标**：减少窗口缩放时的不必要重绘

**修改文件**：`frontend/src/views/Home.vue`

**改动说明**：
- 创建防抖工具函数
- 将 `window.addEventListener('resize', handleResize)` 改为 `window.addEventListener('resize', debounce(handleResize, 200))`

### 步骤 11：HikariCP 连接池配置

**目标**：优化数据库连接管理

**修改文件**：`application.yml`

**改动说明**：
- 添加 HikariCP 连接池参数配置

### 步骤 12：MyBatis-Plus 日志环境区分

**目标**：生产环境关闭 SQL 日志输出

**修改文件**：`application.yml`

**改动说明**：
- 添加环境配置，生产环境使用 NoLoggingImpl

### 步骤 13：定时器清理

**目标**：避免内存泄漏

**修改文件**：`frontend/src/views/Profile.vue`

**改动说明**：
- 在 `onBeforeUnmount` 中清理 setTimeout

## 四、依赖与风险

### 依赖项

| 依赖 | 版本 | 用途 |
|-----|------|-----|
| unplugin-vue-components | ^0.26.0 | Element Plus 按需组件导入 |
| unplugin-auto-import | ^0.17.0 | Element Plus 按需自动导入 |

### 风险点

1. **路由懒加载**：可能导致首次访问页面时短暂白屏，建议添加加载状态
2. **Element Plus 按需加载**：可能遗漏某些组件，需要测试验证
3. **缓存策略**：数据更新后缓存失效问题，需要后续添加主动失效机制

## 五、验证方案

1. **前端构建验证**：执行 `npm run build` 检查打包体积变化
2. **后端编译验证**：执行 `mvn clean compile` 检查代码编译是否通过
3. **功能测试**：验证各页面功能是否正常
4. **性能测试**：对比优化前后的加载时间

## 六、实施顺序

按照优先级顺序执行：
1. P0 级优化（步骤 1-4）
2. P1 级优化（步骤 5-10）
3. P2 级优化（步骤 11-13）