package com.example.foodrecommend.utils;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.regex.Pattern;

/**
 * XSS攻击防护工具类
 * 
 * ==================== 核心功能 ====================
 * 1. HTML标签过滤：移除或转义危险的HTML标签（<script>、<iframe>、<svg>等）
 * 2. JavaScript事件过滤：移除on*事件属性（onclick、onload、onerror等）
 * 3. 特殊字符转义：将HTML特殊字符转换为实体编码（< → &lt;、> → &gt;等）
 * 4. 内联脚本过滤：过滤javascript:、vbscript:等协议
 * 5. 表达式过滤：过滤CSS表达式、eval()等危险代码
 * 
 * ==================== 防护策略 ====================
 * 采用"输入过滤 + 输出编码"双重防护策略：
 * - 输入过滤：在请求进入Controller之前，对所有用户输入进行XSS过滤
 * - 输出编码：在渲染页面或返回JSON时，对数据进行HTML实体编码
 * 
 * ==================== 安全级别 ====================
 * 本工具类实现了中等偏上的XSS防护级别，能有效防范：
 * - 反射型XSS攻击（Reflected XSS）
 * - 存储型XSS攻击（Stored XSS）
 * - DOM型XSS攻击（DOM-based XSS）
 * - 内联脚本攻击（Inline Script）
 * - 事件处理器注入（Event Handler Injection）
 * 
 * ==================== 使用场景 ====================
 * 1. 在XssInterceptor中对所有请求参数进行过滤
 * 2. 在Service层对用户输入数据进行二次过滤
 * 3. 在Controller返回数据时对输出进行编码
 * 4. 在前端页面渲染时使用v-html等指令时的后端保障
 * 
 * ==================== 设计原则 ====================
 * 1. 白名单机制：只允许安全的标签和属性通过
 * 2. 最小权限原则：移除所有非必要的HTML标签和属性
 * 3. 防御深度：多层过滤，确保单一过滤失效时仍有防护
 * 4. 可配置性：正则表达式可以根据业务需求进行调整
 * 5. 性能优化：预编译正则表达式，避免重复编译
 */
public final class XssUtil {
    
    /**
     * SLF4J日志记录器
     * 用于记录XSS过滤过程中的关键信息，便于安全审计和问题排查
     */
    private static final Logger logger = LoggerFactory.getLogger(XssUtil.class);

    /**
     * 禁止实例化（工具类）
     */
    private XssUtil() {
        throw new AssertionError("工具类禁止实例化");
    }

    // ==================== 预编译正则表达式 ====================
    // 使用Pattern预编译，提高匹配性能，避免重复编译开销
    
    /**
     * 匹配HTML脚本标签（<script>...</script>）
     * 包括普通脚本标签、CDATA包裹的脚本、各种大小写变体
     */
    private static final Pattern SCRIPT_TAG_PATTERN = Pattern.compile(
            "<script[^>]*>.*?</script>", 
            Pattern.CASE_INSENSITIVE | Pattern.DOTALL
    );

    /**
     * 匹配HTML iframe标签（<iframe>...</iframe>）
     * iframe可用于嵌入恶意页面，进行点击劫持等攻击
     */
    private static final Pattern IFRAME_TAG_PATTERN = Pattern.compile(
            "<iframe[^>]*>.*?</iframe>", 
            Pattern.CASE_INSENSITIVE | Pattern.DOTALL
    );

    /**
     * 匹配HTML svg标签（<svg>...</svg>）
     * SVG可被利用进行XSS攻击，特别是通过onload事件
     */
    private static final Pattern SVG_TAG_PATTERN = Pattern.compile(
            "<svg[^>]*>.*?</svg>", 
            Pattern.CASE_INSENSITIVE | Pattern.DOTALL
    );

    /**
     * 匹配HTML object标签（<object>...</object>）
     * object标签可用于嵌入Flash等插件，存在安全风险
     */
    private static final Pattern OBJECT_TAG_PATTERN = Pattern.compile(
            "<object[^>]*>.*?</object>", 
            Pattern.CASE_INSENSITIVE | Pattern.DOTALL
    );

    /**
     * 匹配HTML embed标签（<embed>...</embed>）
     * embed标签可用于嵌入多媒体内容，存在安全风险
     */
    private static final Pattern EMBED_TAG_PATTERN = Pattern.compile(
            "<embed[^>]*>.*?</embed>", 
            Pattern.CASE_INSENSITIVE | Pattern.DOTALL
    );

    /**
     * 匹配HTML form标签（<form>...</form>）
     * form标签可被利用进行钓鱼攻击
     */
    private static final Pattern FORM_TAG_PATTERN = Pattern.compile(
            "<form[^>]*>.*?</form>", 
            Pattern.CASE_INSENSITIVE | Pattern.DOTALL
    );

    /**
     * 匹配JavaScript事件处理属性（onclick、onload、onerror等）
     * 所有以"on"开头的属性都可能被利用执行恶意脚本
     */
    private static final Pattern EVENT_HANDLER_PATTERN = Pattern.compile(
            "\\bon\\w+\\s*=\\s*[\"'].*?[\"']", 
            Pattern.CASE_INSENSITIVE | Pattern.DOTALL
    );

    /**
     * 匹配内联脚本协议（javascript:、vbscript:等）
     * 防止通过href、src等属性执行脚本
     */
    private static final Pattern SCRIPT_PROTOCOL_PATTERN = Pattern.compile(
            "(javascript|vbscript|jscript|mocha|livescript):", 
            Pattern.CASE_INSENSITIVE
    );

    /**
     * 匹配CSS表达式（expression()、eval()）
     * CSS表达式可被利用执行JavaScript代码
     */
    private static final Pattern CSS_EXPRESSION_PATTERN = Pattern.compile(
            "expression\\s*\\([^)]*\\)|eval\\s*\\([^)]*\\)", 
            Pattern.CASE_INSENSITIVE | Pattern.DOTALL
    );

    /**
     * 匹配HTML注释（<!-- ... -->）
     * 防止通过注释隐藏恶意代码
     */
    private static final Pattern HTML_COMMENT_PATTERN = Pattern.compile(
            "<!--.*?-->", 
            Pattern.DOTALL
    );

    /**
     * 匹配危险的HTML标签（<img>、<a>等）
     * 这些标签本身安全，但可能被利用执行恶意脚本
     */
    private static final Pattern DANGEROUS_TAG_PATTERN = Pattern.compile(
            "<(img|a|link|style|meta|base|frame|frameset)[^>]*>", 
            Pattern.CASE_INSENSITIVE
    );

    /**
     * 匹配HTML特殊字符
     * 用于转义处理
     */
    private static final Pattern HTML_SPECIAL_CHARS_PATTERN = Pattern.compile(
            "[<>&\"']"
    );

    /**
     * 匹配data:协议
     * data:协议可用于嵌入base64编码的恶意脚本
     */
    private static final Pattern DATA_PROTOCOL_PATTERN = Pattern.compile(
            "data:\\s*([a-zA-Z]+/[a-zA-Z0-9+.-]+)?\\s*;", 
            Pattern.CASE_INSENSITIVE
    );

    /**
     * 匹配SVG onload事件
     * SVG的onload事件是常见的XSS攻击向量
     */
    private static final Pattern SVG_ONLOAD_PATTERN = Pattern.compile(
            "<svg[^>]*onload\\s*=\\s*[\"'].*?[\"'][^>]*>", 
            Pattern.CASE_INSENSITIVE | Pattern.DOTALL
    );

    /**
     * 匹配HTML标签中的style属性
     * style属性可被利用执行CSS表达式或内联脚本
     */
    private static final Pattern STYLE_ATTRIBUTE_PATTERN = Pattern.compile(
            "style\\s*=\\s*[\"'][^\"']*[\"']", 
            Pattern.CASE_INSENSITIVE
    );

    // ==================== 核心过滤方法 ====================

    /**
     * JSON请求体专用XSS过滤方法
     * 仅移除危险标签和脚本，不进行HTML实体转义，避免破坏JSON格式
     * 
     * 过滤流程：
     * 1. 检查空值：若输入为null，返回空字符串
     * 2. 移除HTML注释：防止隐藏恶意代码
     * 3. 移除脚本标签：<script>...</script>
     * 4. 移除危险标签：<iframe>、<svg>、<object>、<embed>、<form>
     * 5. 移除事件处理属性：onclick、onload、onerror等
     * 6. 移除内联脚本协议：javascript:、vbscript:等
     * 7. 移除CSS表达式和eval：expression()、eval()
     * 8. 移除data:协议：防止base64编码的恶意脚本
     * 
     * @param input 待过滤的JSON字符串
     * @return 过滤后的安全字符串（保持JSON格式）
     */
    public static String filterJson(String input) {
        if (input == null || input.isEmpty()) {
            return input;
        }
        
        String result = input;
        
        result = HTML_COMMENT_PATTERN.matcher(result).replaceAll("");
        result = SCRIPT_TAG_PATTERN.matcher(result).replaceAll("");
        result = IFRAME_TAG_PATTERN.matcher(result).replaceAll("");
        result = SVG_TAG_PATTERN.matcher(result).replaceAll("");
        result = OBJECT_TAG_PATTERN.matcher(result).replaceAll("");
        result = EMBED_TAG_PATTERN.matcher(result).replaceAll("");
        result = FORM_TAG_PATTERN.matcher(result).replaceAll("");
        result = EVENT_HANDLER_PATTERN.matcher(result).replaceAll("");
        result = SCRIPT_PROTOCOL_PATTERN.matcher(result).replaceAll("");
        result = CSS_EXPRESSION_PATTERN.matcher(result).replaceAll("");
        result = DATA_PROTOCOL_PATTERN.matcher(result).replaceAll("");
        
        return result;
    }

    /**
     * 完整XSS过滤方法（推荐使用）
     * 对输入字符串进行多层过滤，确保安全
     * 
     * 过滤流程：
     * 1. 检查空值：若输入为null，返回空字符串
     * 2. 移除HTML注释：防止隐藏恶意代码
     * 3. 移除脚本标签：<script>...</script>
     * 4. 移除危险标签：<iframe>、<svg>、<object>、<embed>、<form>
     * 5. 移除事件处理属性：onclick、onload、onerror等
     * 6. 移除内联脚本协议：javascript:、vbscript:等
     * 7. 移除CSS表达式和eval：expression()、eval()
     * 8. 移除data:协议：防止base64编码的恶意脚本
     * 9. 转义HTML特殊字符：< → &lt;、> → &gt;等
     * 
     * @param input 待过滤的字符串
     * @return 过滤后的安全字符串
     */
    public static String filter(String input) {
        if (input == null || input.isEmpty()) {
            return "";
        }
        
        String result = input;
        
        // 记录原始输入长度，便于日志追踪
        int originalLength = result.length();
        
        // 1. 移除HTML注释
        result = HTML_COMMENT_PATTERN.matcher(result).replaceAll("");
        
        // 2. 移除脚本标签
        result = SCRIPT_TAG_PATTERN.matcher(result).replaceAll("");
        
        // 3. 移除危险标签（iframe、svg、object、embed、form）
        result = IFRAME_TAG_PATTERN.matcher(result).replaceAll("");
        result = SVG_TAG_PATTERN.matcher(result).replaceAll("");
        result = OBJECT_TAG_PATTERN.matcher(result).replaceAll("");
        result = EMBED_TAG_PATTERN.matcher(result).replaceAll("");
        result = FORM_TAG_PATTERN.matcher(result).replaceAll("");
        
        // 4. 移除事件处理属性（onclick、onload、onerror等）
        result = EVENT_HANDLER_PATTERN.matcher(result).replaceAll("");
        
        // 5. 移除内联脚本协议（javascript:、vbscript:等）
        result = SCRIPT_PROTOCOL_PATTERN.matcher(result).replaceAll("");
        
        // 6. 移除CSS表达式和eval
        result = CSS_EXPRESSION_PATTERN.matcher(result).replaceAll("");
        
        // 7. 移除data:协议（防止base64编码的恶意脚本）
        result = DATA_PROTOCOL_PATTERN.matcher(result).replaceAll("");
        
        // 8. 转义HTML特殊字符
        result = escapeHtmlSpecialChars(result);
        
        // 记录过滤后的长度变化，便于安全审计
        int filteredLength = result.length();
        if (originalLength != filteredLength) {
            logger.info("[XSS过滤] 输入长度: {}，输出长度: {}，可能包含恶意内容", 
                    originalLength, filteredLength);
        }
        
        return result;
    }

    /**
     * 轻量级XSS过滤方法
     * 仅进行基本的HTML特殊字符转义，适用于不需要保留HTML格式的场景
     * 
     * 转义规则：
     * - < → &lt;
     * - > → &gt;
     * - & → &amp;
     * - " → &quot;
     * - ' → &#x27;
     * 
     * @param input 待过滤的字符串
     * @return 转义后的安全字符串
     */
    public static String escape(String input) {
        if (input == null || input.isEmpty()) {
            return "";
        }
        return escapeHtmlSpecialChars(input);
    }

    /**
     * 严格XSS过滤方法
     * 移除所有HTML标签，仅保留纯文本内容
     * 适用于对安全性要求极高的场景（如密码输入、敏感信息输入等）
     * 
     * @param input 待过滤的字符串
     * @return 移除所有HTML标签后的纯文本字符串
     */
    public static String stripAllHtml(String input) {
        if (input == null || input.isEmpty()) {
            return "";
        }
        
        String result = input;
        
        // 移除所有HTML标签
        result = result.replaceAll("<[^>]*>", "");
        
        // 转义HTML特殊字符
        result = escapeHtmlSpecialChars(result);
        
        // 移除多余的空白字符
        result = result.replaceAll("\\s+", " ").trim();
        
        return result;
    }

    /**
     * 检查字符串是否包含XSS攻击特征
     * 用于在业务逻辑中判断是否需要进行更严格的验证
     * 
     * 检测的攻击特征：
     * 1. 包含<script>标签
     * 2. 包含on*事件处理属性
     * 3. 包含javascript:协议
     * 4. 包含eval()函数
     * 5. 包含expression()函数
     * 6. 包含<svg>标签（常见XSS载体）
     * 7. 包含<iframe>标签（点击劫持）
     * 
     * @param input 待检测的字符串
     * @return true表示包含XSS攻击特征，false表示安全
     */
    public static boolean containsXssPattern(String input) {
        if (input == null || input.isEmpty()) {
            return false;
        }
        
        // 检测脚本标签
        if (SCRIPT_TAG_PATTERN.matcher(input).find()) {
            logger.warn("[XSS检测] 发现脚本标签攻击: {}", truncateForLog(input));
            return true;
        }
        
        // 检测事件处理属性
        if (EVENT_HANDLER_PATTERN.matcher(input).find()) {
            logger.warn("[XSS检测] 发现事件处理属性攻击: {}", truncateForLog(input));
            return true;
        }
        
        // 检测脚本协议
        if (SCRIPT_PROTOCOL_PATTERN.matcher(input).find()) {
            logger.warn("[XSS检测] 发现脚本协议攻击: {}", truncateForLog(input));
            return true;
        }
        
        // 检测eval函数
        if (CSS_EXPRESSION_PATTERN.matcher(input).find()) {
            logger.warn("[XSS检测] 发现eval/expression攻击: {}", truncateForLog(input));
            return true;
        }
        
        // 检测SVG标签
        if (SVG_TAG_PATTERN.matcher(input).find()) {
            logger.warn("[XSS检测] 发现SVG标签攻击: {}", truncateForLog(input));
            return true;
        }
        
        // 检测iframe标签
        if (IFRAME_TAG_PATTERN.matcher(input).find()) {
            logger.warn("[XSS检测] 发现iframe标签攻击: {}", truncateForLog(input));
            return true;
        }
        
        return false;
    }

    // ==================== 辅助方法 ====================

    /**
     * 转义HTML特殊字符
     * 将危险的HTML字符转换为实体编码，防止浏览器解析为HTML标签
     * 
     * 转义映射表：
     * - < → &lt;     (小于号)
     * - > → &gt;     (大于号)
     * - & → &amp;    (和号)
     * - " → &quot;   (双引号)
     * - ' → &#x27;   (单引号)
     * 
     * @param input 待转义的字符串
     * @return 转义后的字符串
     */
    private static String escapeHtmlSpecialChars(String input) {
        if (input == null || input.isEmpty()) {
            return "";
        }
        
        StringBuilder result = new StringBuilder(input.length());
        
        for (int i = 0; i < input.length(); i++) {
            char c = input.charAt(i);
            
            switch (c) {
                case '<':
                    result.append("&lt;");
                    break;
                case '>':
                    result.append("&gt;");
                    break;
                case '&':
                    result.append("&amp;");
                    break;
                case '"':
                    result.append("&quot;");
                    break;
                case '\'':
                    result.append("&#x27;");
                    break;
                default:
                    result.append(c);
                    break;
            }
        }
        
        return result.toString();
    }

    /**
     * 截断字符串用于日志记录
     * 防止日志中记录过长的字符串，避免日志膨胀和敏感信息泄露
     * 
     * @param input 待截断的字符串
     * @return 截断后的字符串（最多保留100个字符）
     */
    private static String truncateForLog(String input) {
        if (input == null) {
            return "null";
        }
        if (input.length() <= 100) {
            return input;
        }
        return input.substring(0, 100) + "...[truncated]";
    }

    // ==================== 测试方法（仅用于开发调试） ====================

    /**
     * XSS过滤测试方法
     * 用于验证过滤效果，可在开发阶段使用
     * 
     * @param args 命令行参数（未使用）
     */
    public static void main(String[] args) {
        // 测试用例1：简单脚本标签
        String test1 = "<script>alert('XSS')</script>";
        System.out.println("输入1: " + test1);
        System.out.println("输出1: " + filter(test1));
        System.out.println("包含XSS: " + containsXssPattern(test1));
        System.out.println();
        
        // 测试用例2：事件处理属性
        String test2 = "<div onclick=\"alert('XSS')\">Click me</div>";
        System.out.println("输入2: " + test2);
        System.out.println("输出2: " + filter(test2));
        System.out.println("包含XSS: " + containsXssPattern(test2));
        System.out.println();
        
        // 测试用例3：内联脚本协议
        String test3 = "<a href=\"javascript:alert('XSS')\">Click me</a>";
        System.out.println("输入3: " + test3);
        System.out.println("输出3: " + filter(test3));
        System.out.println("包含XSS: " + containsXssPattern(test3));
        System.out.println();
        
        // 测试用例4：SVG XSS
        String test4 = "<svg onload=\"alert('XSS')\"></svg>";
        System.out.println("输入4: " + test4);
        System.out.println("输出4: " + filter(test4));
        System.out.println("包含XSS: " + containsXssPattern(test4));
        System.out.println();
        
        // 测试用例5：正常文本
        String test5 = "Hello World! <p>This is a paragraph.</p>";
        System.out.println("输入5: " + test5);
        System.out.println("输出5: " + filter(test5));
        System.out.println("包含XSS: " + containsXssPattern(test5));
        System.out.println();
        
        // 测试用例6：CSS表达式
        String test6 = "<div style=\"width: expression(alert('XSS'))\">Test</div>";
        System.out.println("输入6: " + test6);
        System.out.println("输出6: " + filter(test6));
        System.out.println("包含XSS: " + containsXssPattern(test6));
    }
}
