package com.example.foodrecommend.controller;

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

@RestController
@RequestMapping("/api/upload")
public class UploadController {

    private static final String UPLOAD_DIR = System.getProperty("user.dir") + "/uploads/restaurants/";

    @PostMapping
    public ApiResult<String> uploadImage(
            @Parameter(description = "上传的图片文件", required = true) @RequestParam("file") MultipartFile file) {
        if (file.isEmpty()) {
            return ApiResult.error("文件不能为空");
        }
        try {
            File dir = new File(UPLOAD_DIR);
            if (!dir.exists()) {
                dir.mkdirs();
            }
            String fileName = UUID.randomUUID() + "_" + file.getOriginalFilename();
            File dest = new File(UPLOAD_DIR + fileName);
            file.transferTo(dest);
            return ApiResult.success("/uploads/restaurants/" + fileName);
        } catch (IOException e) {
            return ApiResult.error("上传失败：" + e.getMessage());
        }
    }
}