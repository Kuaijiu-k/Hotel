package com.hotel.management.controller;

import com.hotel.management.common.Result;
import com.hotel.management.utils.OssUtil;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 文件上传控制器
 */
@RestController
@RequestMapping("/api/upload")
public class UploadController {

    @Autowired
    private OssUtil ossUtil;

    /**
     * 上传单个图片
     */
    @PostMapping("/image")
    public Result<Map<String, String>> uploadImage(@RequestParam("file") MultipartFile file) {
        try {
            // 验证文件类型
            String contentType = file.getContentType();
            if (contentType == null || !contentType.startsWith("image/")) {
                return Result.error("只能上传图片文件");
            }

            // 验证文件大小（限制5MB）
            if (file.getSize() > 5 * 1024 * 1024) {
                return Result.error("图片大小不能超过5MB");
            }

            // 上传到OSS
            String fileUrl = ossUtil.uploadFile(file);

            Map<String, String> data = new HashMap<>();
            data.put("url", fileUrl);
            data.put("name", file.getOriginalFilename());

            return Result.success(data, "上传成功");
        } catch (Exception e) {
            e.printStackTrace();
            return Result.error("上传失败: " + e.getMessage());
        }
    }

    /**
     * 批量上传图片
     */
    @PostMapping("/images")
    public Result<List<Map<String, String>>> uploadImages(@RequestParam("files") MultipartFile[] files) {
        try {
            List<Map<String, String>> resultList = new ArrayList<>();

            for (MultipartFile file : files) {
                // 验证文件类型
                String contentType = file.getContentType();
                if (contentType == null || !contentType.startsWith("image/")) {
                    continue; // 跳过非图片文件
                }

                // 验证文件大小
                if (file.getSize() > 5 * 1024 * 1024) {
                    continue; // 跳过超大文件
                }

                // 上传到OSS
                String fileUrl = ossUtil.uploadFile(file);

                Map<String, String> fileInfo = new HashMap<>();
                fileInfo.put("url", fileUrl);
                fileInfo.put("name", file.getOriginalFilename());
                resultList.add(fileInfo);
            }

            if (resultList.isEmpty()) {
                return Result.error("没有有效的图片文件");
            }

            return Result.success(resultList, "上传成功");
        } catch (Exception e) {
            e.printStackTrace();
            return Result.error("上传失败: " + e.getMessage());
        }
    }

    /**
     * 删除图片
     */
    @DeleteMapping("/image")
    public Result<Void> deleteImage(@RequestParam("url") String fileUrl) {
        try {
            ossUtil.deleteFile(fileUrl);
            return Result.success("删除成功");
        } catch (Exception e) {
            e.printStackTrace();
            return Result.error("删除失败: " + e.getMessage());
        }
    }
}
