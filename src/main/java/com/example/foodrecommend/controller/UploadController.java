package com.example.foodrecommend.controller;

import com.example.foodrecommend.annotation.RequireRole;
import com.example.foodrecommend.model.ApiResult;
import io.swagger.v3.oas.annotations.Parameter;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.io.File;
import java.io.IOException;
import java.util.UUID;
/**
 * 文件上传控制器
 * 提供统一的图片/文件上传接口，用于餐厅图片、用户头像等资源的存储。
 * 当前实现仅支持单文件上传，并将文件保存在服务器的本地目录中。
 * 
 * ==================== 权限要求 ====================
 * - 上传文件：需要 manager 或 boss 角色（商家/管理员上传餐厅图片）
 */
@RestController
@RequestMapping("/api/upload")
@RequireRole({"manager", "boss"})
public class UploadController {
    // ======================== 常量定义 ========================

    /**
     * 文件上传存储的根目录路径
     * 使用 System.getProperty("user.dir") 获取当前工作目录
     * 并在其下创建 uploads/restaurants/ 子目录。
     */
    private static final String UPLOAD_DIR = System.getProperty("user.dir") + "/uploads/restaurants/";
    // ======================== API 接口 ========================
    //接口1：上传图片
    /**
     *
     * @param file 上传的文件对象（由前端以 multipart/form-data 格式提交，参数名为 "file"）
     * @return ApiResult<String> 包含文件访问路径的成功响应，或错误信息
     */
    @PostMapping
    public ApiResult<String> uploadImage(
            @Parameter(description = "上传的图片文件", required = true) @RequestParam("file") MultipartFile file) {
        //1.检查文件是否为空
        if (file.isEmpty()) {
            return ApiResult.error("文件不能为空");
        }
        try {
            //2.创建目录
            File dir = new File(UPLOAD_DIR);
            if (!dir.exists()) {
                dir.mkdirs();
            }
            // 3：生成唯一文件名，保留原始文件名后缀
            // 使用 UUID 避免文件名冲突，同时保留原文件名便于识别
            String fileName = UUID.randomUUID() + "_" + file.getOriginalFilename();
            //构建目标文件对象
            File dest = new File(UPLOAD_DIR + fileName);
            // 4：将上传的文件转存到目标位置
            // transferTo 方法将 MultipartFile 写入磁盘，会处理流关闭等细节
            file.transferTo(dest);
            // 5：返回相对路径（前端需拼接服务器地址）
            return ApiResult.success("/uploads/restaurants/" + fileName);
        } catch (IOException e) {
            return ApiResult.error("上传失败：" + e.getMessage());
        }
    }
}