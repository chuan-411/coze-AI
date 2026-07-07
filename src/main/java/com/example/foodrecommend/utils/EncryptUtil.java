package com.example.foodrecommend.utils;

import org.springframework.util.DigestUtils;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;

/**
 * 加密工具类
 * 
 * <p>提供常用的加密算法实现，包括：
 * <ul>
 *   <li>MD5 加密（带盐值和不带盐值两种方式）</li>
 *   <li>MD5 双重加密（提高安全性）</li>
 *   <li>通用的哈希加密方法</li>
 * </ul>
 * 
 * <p>设计原则：
 * <ul>
 *   <li>所有方法均为静态方法，便于调用，无需实例化</li>
 *   <li>使用 UTF-8 字符编码，确保跨平台一致性</li>
 *   <li>默认提供固定盐值，也支持自定义盐值</li>
 *   <li>异常处理采用静默方式，返回 null 而非抛出异常</li>
 * </ul>
 * 
 * <p>安全性说明：
 * <ul>
 *   <li>MD5 算法已被证明存在碰撞漏洞，不建议用于高安全性场景</li>
 *   <li>本工具类中的 MD5 方法均使用盐值（Salt），可有效抵御彩虹表攻击</li>
 *   <li>建议在实际生产环境中使用 BCrypt、Argon2 等更安全的哈希算法</li>
 * </ul>
 */
public class EncryptUtil {

    /**
     * 默认盐值
     * 
     * <p>用于 MD5 加密时增加安全性，防止彩虹表攻击。
     * 盐值应保持固定且保密，不应存储在客户端或通过网络传输。
     * 当前盐值为 "food_recommend_salt"，可根据实际需求修改。
     */
    private static final String DEFAULT_SALT = "food_recommend_salt";

    /**
     * 空私有构造函数
     * 
     * <p>防止工具类被实例化，确保所有方法只能通过静态方式调用。
     * 工具类的设计模式要求：所有方法为静态，无实例状态，不可继承。
     */
    private EncryptUtil() {
        // 私有构造函数，防止实例化
    }

    /**
     * MD5 加密（不带盐值）
     * 
     * <p>对输入字符串进行标准 MD5 哈希计算，返回 32 位十六进制字符串。
     * 该方法不使用盐值，安全性较低，仅适用于非敏感数据的校验。
     * 
     * @param input 待加密的字符串
     * @return MD5 加密后的 32 位十六进制字符串，若输入为 null 则返回 null
     * 
     * @see #md5WithSalt(String)
     * @see #md5WithSalt(String, String)
     */
    public static String md5(String input) {
        // 参数校验：若输入为 null 或空字符串，直接返回 null
        if (input == null || input.isEmpty()) {
            return null;
        }
        try {
            // 使用 Spring Framework 提供的 DigestUtils 工具类进行 MD5 加密
            // 将字符串转换为 UTF-8 字节数组后进行哈希计算
            return DigestUtils.md5DigestAsHex(input.getBytes(StandardCharsets.UTF_8));
        } catch (Exception e) {
            // 异常处理：静默处理所有异常，返回 null
            // 实际生产环境中可考虑记录日志
            return null;
        }
    }

    /**
     * MD5 加密（使用默认盐值）
     * 
     * <p>对输入字符串进行带盐值的 MD5 哈希计算，返回 32 位十六进制字符串。
     * 盐值使用默认值 {@link #DEFAULT_SALT}，计算方式为：MD5(input + DEFAULT_SALT)。
     * 带盐值的 MD5 可有效抵御彩虹表攻击，安全性高于标准 MD5。
     * 
     * @param input 待加密的字符串（通常为用户密码）
     * @return MD5 加密后的 32 位十六进制字符串，若输入为 null 则返回 null
     * 
     * @see #DEFAULT_SALT
     * @see #md5WithSalt(String, String)
     */
    public static String md5WithSalt(String input) {
        // 调用带自定义盐值的方法，传入默认盐值
        return md5WithSalt(input, DEFAULT_SALT);
    }

    /**
     * MD5 加密（使用自定义盐值）
     * 
     * <p>对输入字符串进行带自定义盐值的 MD5 哈希计算，返回 32 位十六进制字符串。
     * 计算方式为：MD5(input + salt)。
     * 
     * <p>盐值（Salt）的作用：
     * <ul>
     *   <li>相同密码使用不同盐值会产生不同的哈希结果</li>
     *   <li>即使攻击者获取了哈希值，也无法通过彩虹表快速破解</li>
     *   <li>盐值应足够长且随机，建议至少 8 位字符</li>
     * </ul>
     * 
     * @param input 待加密的字符串（通常为用户密码）
     * @param salt  自定义盐值，若为 null 或空则使用默认盐值
     * @return MD5 加密后的 32 位十六进制字符串，若输入为 null 则返回 null
     */
    public static String md5WithSalt(String input, String salt) {
        // 参数校验：若输入为 null 或空字符串，直接返回 null
        if (input == null || input.isEmpty()) {
            return null;
        }
        // 盐值处理：若盐值为 null 或空，则使用默认盐值
        String effectiveSalt = (salt == null || salt.isEmpty()) ? DEFAULT_SALT : salt;
        try {
            // 拼接输入字符串和盐值，然后进行 MD5 加密
            // 使用 UTF-8 编码确保字符转换的一致性
            String combined = input + effectiveSalt;
            return DigestUtils.md5DigestAsHex(combined.getBytes(StandardCharsets.UTF_8));
        } catch (Exception e) {
            // 异常处理：静默处理所有异常，返回 null
            return null;
        }
    }

    /**
     * MD5 双重加密（使用默认盐值）
     * 
     * <p>对输入字符串进行两次 MD5 哈希计算，提高安全性。
     * 计算方式为：MD5(MD5(input + DEFAULT_SALT))。
     * 
     * <p>双重加密的作用：
     * <ul>
     *   <li>增加哈希值的复杂性，提高暴力破解的难度</li>
     *   <li>即使单次 MD5 被破解，双重加密仍能提供额外保护</li>
     *   <li>注意：双重加密并不能解决 MD5 的碰撞问题</li>
     * </ul>
     * 
     * @param input 待加密的字符串（通常为用户密码）
     * @return 双重 MD5 加密后的 32 位十六进制字符串，若输入为 null 则返回 null
     * 
     * @see #md5WithSalt(String)
     */
    public static String md5Double(String input) {
        // 第一次加密：使用默认盐值
        String firstHash = md5WithSalt(input);
        // 参数校验：若第一次加密失败，直接返回 null
        if (firstHash == null) {
            return null;
        }
        // 第二次加密：对第一次的结果再次进行 MD5 加密（不带盐值）
        return md5(firstHash);
    }

    /**
     * MD5 双重加密（使用自定义盐值）
     * 
     * <p>对输入字符串进行两次 MD5 哈希计算，使用自定义盐值。
     * 计算方式为：MD5(MD5(input + salt))。
     * 
     * @param input 待加密的字符串（通常为用户密码）
     * @param salt  自定义盐值，若为 null 或空则使用默认盐值
     * @return 双重 MD5 加密后的 32 位十六进制字符串，若输入为 null 则返回 null
     * 
     * @see #md5WithSalt(String, String)
     */
    public static String md5Double(String input, String salt) {
        // 第一次加密：使用自定义盐值
        String firstHash = md5WithSalt(input, salt);
        // 参数校验：若第一次加密失败，直接返回 null
        if (firstHash == null) {
            return null;
        }
        // 第二次加密：对第一次的结果再次进行 MD5 加密（不带盐值）
        return md5(firstHash);
    }

    /**
     * 通用哈希加密方法
     * 
     * <p>根据指定的算法对输入字符串进行哈希计算，返回十六进制字符串。
     * 支持的算法包括：MD5、SHA-1、SHA-256、SHA-512 等。
     * 
     * <p>使用示例：
     * <pre>
     * String md5Hash = EncryptUtil.hash("password", "MD5");
     * String sha256Hash = EncryptUtil.hash("password", "SHA-256");
     * </pre>
     * 
     * @param input    待加密的字符串
     * @param algorithm 哈希算法名称（如 "MD5"、"SHA-256"）
     * @return 哈希加密后的十六进制字符串，若输入为 null、算法不支持或发生异常则返回 null
     * 
     * @throws NoSuchAlgorithmException 若指定的算法不存在（本方法已捕获此异常，返回 null）
     */
    public static String hash(String input, String algorithm) {
        // 参数校验：若输入或算法为 null/空，直接返回 null
        if (input == null || input.isEmpty() || algorithm == null || algorithm.isEmpty()) {
            return null;
        }
        try {
            // 获取指定算法的 MessageDigest 实例
            MessageDigest digest = MessageDigest.getInstance(algorithm);
            // 将字符串转换为 UTF-8 字节数组
            byte[] inputBytes = input.getBytes(StandardCharsets.UTF_8);
            // 进行哈希计算
            byte[] hashBytes = digest.digest(inputBytes);
            // 将字节数组转换为十六进制字符串
            return bytesToHex(hashBytes);
        } catch (NoSuchAlgorithmException e) {
            // 算法不支持时，返回 null
            return null;
        } catch (Exception e) {
            // 其他异常，返回 null
            return null;
        }
    }

    /**
     * 将字节数组转换为十六进制字符串
     * 
     * <p>辅助方法，用于将哈希计算后的字节数组转换为人类可读的十六进制字符串。
     * 每个字节转换为两个十六进制字符，结果字符串长度为字节数组长度的两倍。
     * 
     * @param bytes 待转换的字节数组
     * @return 十六进制字符串，若输入为 null 或空数组则返回 null
     */
    private static String bytesToHex(byte[] bytes) {
        // 参数校验：若输入为 null 或空数组，直接返回 null
        if (bytes == null || bytes.length == 0) {
            return null;
        }
        // 创建 StringBuilder，预分配容量以提高性能
        StringBuilder hexString = new StringBuilder(bytes.length * 2);
        // 遍历字节数组，将每个字节转换为十六进制字符
        for (byte b : bytes) {
            // 将字节转换为无符号整数（0-255）
            int unsignedByte = b & 0xFF;
            // 若值小于 16，需在前面补零
            if (unsignedByte < 16) {
                hexString.append('0');
            }
            // 转换为十六进制字符串并追加到结果中
            hexString.append(Integer.toHexString(unsignedByte));
        }
        // 返回十六进制字符串
        return hexString.toString();
    }

    /**
     * 获取默认盐值
     * 
     * <p>提供对默认盐值的访问接口，主要用于调试和测试目的。
     * 在实际业务代码中，应使用 {@link #md5WithSalt(String)} 方法而非直接获取盐值。
     * 
     * @return 默认盐值字符串
     * 
     * @see #DEFAULT_SALT
     */
    public static String getDefaultSalt() {
        return DEFAULT_SALT;
    }
}
