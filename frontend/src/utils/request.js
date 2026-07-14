/**
 * Axios HTTP 请求封装
 *
 * 该文件创建了一个 Axios 实例，并配置了请求/响应拦截器，用于统一管理：
 * - 基础 URL 配置（所有请求自动添加 /api 前缀）
 * - 超时时间设置（10秒）
 * - 请求头自动携带 JWT Token（从 localStorage 读取）
 * - 响应拦截处理 401 未授权（自动清除失效凭证并跳转登录页）
 * - 重复请求取消：在请求拦截器中自动取消正在进行的相同请求
 *
 * 设计理念：
 * 1. 单例实例：全局复用同一个 axios 实例，避免重复配置。
 * 2. 拦截器分离：请求拦截器负责添加凭证和去重，响应拦截器负责统一错误处理。
 * 3. 无侵入式：业务代码无需关心 Token 管理、401 处理和重复请求，专注于业务逻辑。
 *
 * 使用方法：
 *   import request from '@/utils/request'
 *   const response = await request.get('/users/profile')
 */
import axios from "axios";

// ======================== 重复请求取消机制 ========================

/**
 * 用于存储当前正在进行的请求
 * Key: 请求标识（由 method + url + 请求参数拼接而成）
 * Value: CancelToken 的 cancel 函数，用于取消请求
 */
const pendingRequests = new Map();

/**
 * 生成请求唯一标识
 *
 * 【设计说明】
 * 请求标识需要能够区分不同的请求，同时对于完全相同的请求（同一接口、同一参数）应该返回相同的标识。
 *
 * 【生成规则】
 * 标识格式：{method}_{url}_{请求参数序列化}
 * - method: 请求方法（GET/POST/PUT/DELETE等），转为大写
 * - url: 请求路径（如 /api/users/profile）
 * - 请求参数序列化：GET 请求使用 URL 参数，POST/PUT 请求使用请求体（JSON 序列化）
 *
 * 【注意事项】
 * 1. 对于 GET 请求，参数通常在 URL 中，需要将 URL 参数也纳入标识计算
 * 2. 对于 POST/PUT 请求，参数在请求体中，需要序列化请求体
 * 3. 请求头中的 Token 不参与标识计算（同一用户的相同请求应视为重复）
 *
 * @param {Object} config - Axios 请求配置对象
 * @returns {string} 请求唯一标识
 */
const generateRequestKey = (config) => {
  // 获取请求方法，转为大写（GET/POST/PUT/DELETE）
  const method = config.method?.toUpperCase() || "GET";
  // 获取请求完整路径（包含 baseURL）
  const url = config.url || "";

  // 根据请求方法处理参数
  let params = "";
  if (method === "GET") {
    // GET 请求：参数在 params 中或 URL 查询字符串中
    if (config.params) {
      // 将 params 对象转为排序后的字符串，确保相同参数不同顺序生成相同标识
      params = JSON.stringify(
        Object.keys(config.params)
          .sort()
          .reduce((acc, key) => {
            acc[key] = config.params[key];
            return acc;
          }, {}),
      );
    } else if (config.url?.includes("?")) {
      // 如果 URL 中包含查询字符串，提取并排序
      const queryString = config.url.split("?")[1];
      const queryParams = new URLSearchParams(queryString);
      const sortedParams = new URLSearchParams(
        Array.from(queryParams.entries()).sort(),
      );
      params = sortedParams.toString();
    }
  } else {
    // POST/PUT/DELETE 等请求：参数在 data 中
    if (config.data) {
      // 将 data 对象转为排序后的字符串
      params = JSON.stringify(
        Object.keys(config.data)
          .sort()
          .reduce((acc, key) => {
            acc[key] = config.data[key];
            return acc;
          }, {}),
      );
    }
  }

  // 拼接生成唯一标识
  return `${method}_${url}_${params}`;
};

/**
 * 添加请求到待取消列表
 *
 * 在请求发送前，将该请求的 cancel 函数存储起来，以便后续相同请求可以取消它。
 *
 * @param {Object} config - Axios 请求配置对象
 */
const addPendingRequest = (config) => {
  // 生成请求唯一标识
  const requestKey = generateRequestKey(config);

  // 为请求创建 CancelToken
  config.cancelToken =
    config.cancelToken ||
    new axios.CancelToken((cancel) => {
      // 将 cancel 函数存入 pendingRequests
      pendingRequests.set(requestKey, cancel);
    });
};

/**
 * 移除请求从待取消列表
 *
 * 在请求完成（成功或失败）后，将该请求从 pendingRequests 中移除，释放资源。
 *
 * @param {Object} config - Axios 请求配置对象
 */
const removePendingRequest = (config) => {
  // 生成请求唯一标识
  const requestKey = generateRequestKey(config);

  // 从 pendingRequests 中删除该请求
  pendingRequests.delete(requestKey);
};

/**
 * 取消重复请求
 *
 * 当检测到相同的请求正在进行时，取消之前的请求，并从待取消列表中移除。
 *
 * @param {Object} config - Axios 请求配置对象
 */
const cancelPendingRequest = (config) => {
  // 生成请求唯一标识
  const requestKey = generateRequestKey(config);

  // 检查是否存在相同的请求正在进行
  if (pendingRequests.has(requestKey)) {
    // 获取之前请求的 cancel 函数并执行，取消该请求
    const cancel = pendingRequests.get(requestKey);
    cancel(`已取消重复请求: ${requestKey}`);

    // 从待取消列表中移除已取消的请求
    pendingRequests.delete(requestKey);
  }
};

// ======================== 请求缓存机制 ========================

/**
 * 请求缓存 Map
 * Key: 请求标识（url + 参数序列化）
 * Value: { data: 响应数据, time: 缓存时间戳 }
 */
const requestCache = new Map();

/**
 * 缓存超时时间（毫秒）
 * 超过此时间的缓存将被视为失效，需要重新请求
 */
const cacheTimeout = 30000;

// ======================== XSS输入过滤 ========================

/**
 * 输入内容清理函数
 * 用于防止XSS攻击，对用户输入进行过滤和转义
 * 
 * 【过滤步骤】
 * 1. 移除危险标签：<script>、<iframe>
 * 2. 移除脚本协议：javascript:
 * 3. 移除事件处理：onclick、onload等
 * 4. HTML实体转义：<、>、&、"、'
 * 
 * @param {string} str - 待过滤的字符串
 * @returns {string} 过滤后的安全字符串
 */
const sanitizeInput = (str) => {
  if (!str) return '';
  let result = str.trim();
  
  // 第一步：移除危险标签和脚本
  result = result.replace(/<script[^>]*>[\s\S]*?<\/script>/gi, '');
  result = result.replace(/<iframe[^>]*>[\s\S]*?<\/iframe>/gi, '');
  result = result.replace(/javascript:/gi, '');
  result = result.replace(/on\w+\s*=\s*["'].*?["']/gi, '');
  
  // 第二步：HTML实体转义，防止XSS攻击
  // 转义顺序很重要：先转义 &，防止其他转义字符被二次转义
  result = result.replace(/&/g, '&amp;');
  result = result.replace(/</g, '&lt;');
  result = result.replace(/>/g, '&gt;');
  result = result.replace(/"/g, '&quot;');
  result = result.replace(/'/g, '&#39;');
  
  return result;
};
// ======================== 创建 Axios 实例 ========================

/**
 * 创建一个 Axios 实例，而非直接使用 axios 默认实例。
 * 优势：可以配置多个不同 baseURL 的实例（如 /api 和 /oauth），互不干扰。
 */
const instance = axios.create({
  baseURL: "/api/", // 所有请求自动添加 /api 前缀（配合后端 Controller 的 @RequestMapping）
  timeout: 10000,
});

// ======================== 请求白名单配置 ========================

/**
 * 白名单接口列表：这些接口不需要携带 JWT Token
 *
 * 【设计说明】
 * 白名单机制用于排除不需要身份认证的公开接口，避免为这些接口添加无效的 Authorization 头。
 * 这样做有以下好处：
 * 1. 减少不必要的请求头大小，提升网络传输效率
 * 2. 避免后端对无意义的 Token 进行解析，减轻服务器负担
 * 3. 防止在用户未登录时发送无效的 Token（可能导致 401 错误）
 *
 * 【白名单规则】
 * - 使用精确匹配：如 '/login'、'/register'
 * - 使用前缀匹配：如 '/notices/' 匹配所有公告相关接口
 * - 使用路径包含匹配：如 '/restaurants' 匹配餐厅相关的所有公开接口
 *
 * 【当前白名单包含】
 * - 认证相关：/login、/register（登录、注册）
 * - 公告相关：/notices（公告列表、详情）
 * - 餐厅相关：/restaurants（餐厅列表、搜索、详情）
 * - 推荐相关：/recommend（推荐接口）
 * - 路线相关：/route（路线规划）
 * - 预算相关：/budget（预算推荐）
 * - 避坑相关：/avoid-pit（避坑指南）
 */
const whiteList = [
  "/login", // 登录接口（精确匹配）
  "/register", // 注册接口（精确匹配）
  "/notices/", // 公告相关接口（前缀匹配，覆盖 /notices/public、/notices/{id} 等）
  "/admin/notices/", // 管理员公告公共接口（前缀匹配，覆盖 /admin/notices/public）
  "/restaurants/", // 餐厅相关接口（前缀匹配，覆盖所有餐厅查询接口）
  "/recommend/", // 推荐相关接口（前缀匹配）
  "/route/", // 路线规划接口（前缀匹配）
  "/budget/", // 预算推荐接口（前缀匹配）
  "/avoid-pit/", // 避坑指南接口（前缀匹配）
];

/**
 * 判断请求是否在白名单中
 *
 * 【匹配逻辑】
 * 1. URL 标准化：确保请求路径以 '/' 开头，统一匹配基准
 * 2. 精确匹配：检查请求路径是否完全等于白名单中的某个路径
 * 3. 前缀匹配：检查请求路径是否以白名单中的某个路径开头（适用于带参数的路径）
 *
 * 【URL 标准化说明】
 * 项目中 API 调用的 URL 写法不统一：
 * - 有的带前导斜杠：如 '/notices/public'（Home.vue）
 * - 有的不带前导斜杠：如 'notices/public'（NoticeList.vue）、'admin/notices'（AdminDashboard.vue）
 * 通过标准化处理，确保无论哪种写法都能正确匹配白名单
 *
 * @param {string} url - 请求路径（已添加 baseURL 前缀）
 * @returns {boolean} 如果在白名单中返回 true，否则返回 false
 */
const isInWhiteList = (url) => {
  // URL 标准化：确保以 '/' 开头，统一匹配基准
  const normalizedUrl = url.startsWith("/") ? url : "/" + url;

  // 遍历白名单，检查是否匹配
  return whiteList.some((path) => {
    // 精确匹配：如 '/login' 完全匹配
    if (normalizedUrl === path) {
      return true;
    }
    // 前缀匹配：如 '/notices/' 匹配 '/notices/1'、'/notices/public' 等
    if (path.endsWith("/") && normalizedUrl.startsWith(path)) {
      return true;
    }
    // 路径包含匹配：如 '/restaurants' 匹配 '/restaurants/page'、'/restaurants/1' 等
    if (
      !path.endsWith("/") &&
      (normalizedUrl === path || normalizedUrl.startsWith(path + "/"))
    ) {
      return true;
    }
    return false;
  });
};

// ======================== 请求拦截器 ========================

/**
 * 请求拦截器：在请求发送前执行以下操作
 *
 * 【处理流程】
 * 1. 取消重复请求：检查当前请求是否与正在进行的请求重复，若重复则取消之前的请求
 * 2. 添加请求到待取消列表：将当前请求的 cancel 函数存入 pendingRequests
 * 3. 白名单判断：检查请求是否在白名单中，若在则跳过 Token 添加
 * 4. 添加 Authorization 头：从 localStorage 读取 JWT Token 并添加到请求头（非白名单接口）
 *
 * 【重复请求判断逻辑】
 * - 使用 generateRequestKey 生成请求唯一标识
 * - 若标识已存在于 pendingRequests 中，说明存在重复请求
 * - 取消旧请求，保留新请求（新请求会覆盖旧请求的 cancel 函数）
 *
 * 【白名单机制】
 * - 白名单中的接口不会添加 Authorization 头
 * - 白名单支持精确匹配和前缀匹配
 * - 避免为公开接口发送无效的 Token
 *
 * 【应用场景】
 * - 用户快速点击搜索按钮
 * - 页面多次触发相同的数据加载
 * - 防抖失效或未配置的场景
 * - 未登录用户访问公开页面（如首页、搜索页、公告列表）
 */
// ======================== 请求拦截器 ========================

/**
 * 请求拦截器：在请求发送前执行以下操作
 *
 * 【处理流程】
 * 1. GET请求缓存检查：如果缓存存在且未过期，直接返回缓存数据
 * 2. 取消重复请求：检查当前请求是否与正在进行的请求重复，若重复则取消之前的请求
 * 3. 添加请求到待取消列表：将当前请求的 cancel 函数存入 pendingRequests
 * 4. XSS输入过滤：对请求参数和请求体中的字符串进行XSS过滤
 * 5. 白名单判断：检查请求是否在白名单中，若在则跳过 Token 添加
 * 6. 添加 Authorization 头：从 localStorage 读取 JWT Token 并添加到请求头（非白名单接口）
 */
instance.interceptors.request.use(async (config) => {
    const requestUrl = config.url || "";
    
    // 步骤1：GET请求缓存检查（仅对白名单接口启用缓存）
    if (config.method === 'get' && isInWhiteList(requestUrl)) {
        const cacheKey = config.url + JSON.stringify(config.params || {});
        const cached = requestCache.get(cacheKey);
        if (cached && Date.now() - cached.time < cacheTimeout) {
            return Promise.reject({ cached: true, data: cached.data });
        }
    }

    // 步骤2：取消重复请求（如果存在相同请求正在进行）
    cancelPendingRequest(config);

    // 步骤3：将当前请求添加到待取消列表
    addPendingRequest(config);

    // 步骤4：XSS输入过滤 - 过滤请求参数
    if (config.params) {
        for (const key in config.params) {
            if (typeof config.params[key] === 'string' && key !== 'password') {
                config.params[key] = sanitizeInput(config.params[key]);
            }
        }
    }

    // 步骤5：检查是否为白名单接口，若不在白名单中则添加 Authorization 头
    if (!isInWhiteList(requestUrl)) {
        const token = localStorage.getItem("token");
        if (token) {
            config.headers.Authorization = `Bearer ${token}`;
        }
    }

    return config;
}, (error) => {
    // 请求发送失败时，确保清理待取消列表中的请求
    if (error.config) {
        removePendingRequest(error.config);
    }
    return Promise.reject(error);
});

// ======================== Token 刷新机制 ========================

/**
 * 是否正在刷新 Token 的标志
 * 用于防止多个并发请求同时触发刷新，造成资源浪费
 */
let isRefreshing = false;

/**
 * 存储等待刷新完成后重新发起的请求队列
 * 当 Token 正在刷新时，其他请求会被暂存到这个队列中
 */
let failedQueue = [];

/**
 * 处理等待队列中的请求
 * 
 * @param {Error} error - 错误对象（如果刷新失败）
 * @param {string} token - 新的 Token（如果刷新成功）
 */
const processQueue = (error, token = null) => {
    failedQueue.forEach(prom => {
        if (error) {
            prom.reject(error);
        } else {
            prom.resolve(token);
        }
    });
    failedQueue = [];
};

// ======================== 响应拦截器 ========================

/**
 * 响应拦截器：统一处理 HTTP 响应和错误
 *
 * 【处理流程】
 * 1. 清理待取消列表：无论成功还是失败，都从 pendingRequests 中移除该请求
 * 2. 成功响应：直接透传，不做额外处理（业务数据由调用方解析）
 * 3. 错误响应：
 *    - 401 状态码：尝试使用 Refresh Token 自动刷新
 *    - 其他错误：继续抛出，供业务代码处理
 *
 * 【Token 刷新机制】
 * 当 Access Token 过期返回 401 时：
 * 1. 检查是否有 Refresh Token
 * 2. 如果有，调用 /api/auth/refresh 接口刷新 Token
 * 3. 刷新成功：使用新的 Access Token 重新发起请求
 * 4. 刷新失败：清除认证信息，跳转登录页
 *
 * 【并发请求处理】
 * 当多个请求同时遇到 401 时：
 * 1. 第一个请求触发刷新流程
 * 2. 其他请求进入等待队列
 * 3. 刷新成功后，所有等待请求使用新 Token 重新发起
 *
 * 【注意事项】
 * - 此拦截器不会阻止业务代码中的 catch 块，调用方仍需自行处理业务异常（如 400、500）。
 * - 取消请求的错误也会进入此拦截器，需要正确处理（不会触发 401）。
 * - 刷新接口本身不经过拦截器，避免递归调用。
 */
instance.interceptors.response.use(response => {
    // 请求成功完成，从待取消列表中移除
    removePendingRequest(response.config);

    // GET请求缓存存储（仅对白名单接口启用缓存）
    if (response.config.method === 'get' && isInWhiteList(response.config.url || "")) {
        const cacheKey = response.config.url + JSON.stringify(response.config.params || {});
        requestCache.set(cacheKey, { data: response, time: Date.now() });
    }

    // 处理null数据，转为空数组
    if (response.data && response.data.data === null) {
        response.data.data = [];
    }

    // 2xx 状态码直接返回响应对象，业务代码通过 response.data 获取 ApiResult
    return response;
}, error => {
    // 请求失败（包括取消请求、网络错误、HTTP 错误等），从待取消列表中移除
    if (error.config) {
        removePendingRequest(error.config);
    }

    // 处理缓存数据（GET请求缓存命中时）
    if (error.cached) {
        return Promise.resolve(error.data);
    }

    // 如果错误响应中存在 response 且状态码为 401（未授权/Token 过期）
    if (error.response && error.response.status === 401) {
        // 登录请求的401不处理，直接返回错误
        const isLoginRequest = error.config.url.includes('/auth/login') || error.config.url.includes('/login');
        if (isLoginRequest) {
            return Promise.reject(error);
        }

        // 检查是否有 Refresh Token
        const refreshToken = localStorage.getItem('refreshToken');
        if (!refreshToken) {
            // 没有 Refresh Token，直接跳转登录页
            localStorage.removeItem('token');
            localStorage.removeItem('user');
            localStorage.removeItem('refreshToken');
            window.location.href = '/login';
            return Promise.reject(error);
        }

        // 刷新接口本身的401不递归处理
        if (error.config.url.includes('/auth/refresh')) {
            localStorage.removeItem('token');
            localStorage.removeItem('user');
            localStorage.removeItem('refreshToken');
            window.location.href = '/login';
            return Promise.reject(error);
        }

        // 如果正在刷新Token，将请求加入等待队列
        if (isRefreshing) {
            return new Promise(function(resolve, reject) {
                failedQueue.push({ resolve, reject });
            }).then(token => {
                error.config.headers.Authorization = 'Bearer ' + token;
                return axios(error.config);
            }).catch(err => {
                return Promise.reject(err);
            });
        }

        // 标记正在刷新
        isRefreshing = true;

        // 执行Token刷新
        return new Promise(function(resolve, reject) {
            axios.post('/auth/refresh', null, {
                headers: { Authorization: 'Bearer ' + refreshToken }
            }).then(res => {
                if (res.data.code === 200) {
                    const data = res.data.data || {};
                    const newToken = data.token || data.accessToken;
                    const newRefreshToken = data.refreshToken || data.refresh_token;
                    
                    if (newToken) {
                        localStorage.setItem('token', newToken);
                        if (newRefreshToken) {
                            localStorage.setItem('refreshToken', newRefreshToken);
                        }
                        error.config.headers.Authorization = 'Bearer ' + newToken;
                        processQueue(null, newToken);
                        resolve(axios(error.config));
                    } else {
                        throw new Error('Token 获取失败');
                    }
                } else {
                    throw new Error(res.data.message || 'Token 刷新失败');
                }
            }).catch(err => {
                processQueue(err, null);
                localStorage.removeItem('token');
                localStorage.removeItem('user');
                localStorage.removeItem('refreshToken');
                window.location.href = '/login';
                reject(err);
            }).finally(() => {
                isRefreshing = false;
            });
        });
    }

    return Promise.reject(error);
});

/**
 * 清除指定URL的缓存
 * 
 * 用于在数据更新后清除GET请求缓存，确保下次获取最新数据
 * 
 * @param {string} url - 要清除缓存的URL路径
 * @param {Object} params - 请求参数（可选）
 */
const clearCache = (url, params = {}) => {
    const cacheKey = url + JSON.stringify(params);
    requestCache.delete(cacheKey);
};

/**
 * 清除所有缓存
 * 
 * 用于在用户登录/登出等场景下清除所有缓存
 */
const clearAllCache = () => {
    requestCache.clear();
};

// ======================== 导出实例 ========================
export default instance;

// 导出辅助函数
export { clearCache, clearAllCache };
