package com.hotel.management.utils;

import com.aliyun.oss.OSS;
import com.aliyun.oss.model.PutObjectRequest;
import com.aliyun.oss.model.PutObjectResult;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.io.InputStream;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.UUID;

/**
 * 阿里云OSS工具类
 */
@Component
public class OssUtil {

    @Autowired
    private OSS ossClient;

    @Value("${aliyun.oss.bucket-name}")
    private String bucketName;

    @Value("${aliyun.oss.endpoint:https://oss-cn-hangzhou.aliyuncs.com}")
    private String endpoint;

    @Value("${aliyun.oss.folder:hotel/properties}")
    private String folder;

    /**
     * 上传文件到OSS
     * @param file 文件
     * @return 文件访问URL
     */
    public String uploadFile(MultipartFile file) throws IOException {
        // 获取原始文件名
        String originalFilename = file.getOriginalFilename();
        if (originalFilename == null) {
            throw new IllegalArgumentException("文件名不能为空");
        }

        // 获取文件扩展名
        String extension = "";
        int dotIndex = originalFilename.lastIndexOf(".");
        if (dotIndex > 0) {
            extension = originalFilename.substring(dotIndex);
        }

        // 生成唯一文件名：日期文件夹/UUID.扩展名
        SimpleDateFormat sdf = new SimpleDateFormat("yyyy/MM/dd");
        String datePath = sdf.format(new Date());
        String fileName = UUID.randomUUID().toString().replace("-", "") + extension;
        String objectName = folder + "/" + datePath + "/" + fileName;

        // 上传文件到OSS
        try (InputStream inputStream = file.getInputStream()) {
            PutObjectRequest putObjectRequest = new PutObjectRequest(bucketName, objectName, inputStream);
            PutObjectResult result = ossClient.putObject(putObjectRequest);
            
            // 返回文件访问URL
            // 格式：https://{bucketName}.{endpoint}/{objectName}
            String domain = endpoint.replace("https://", "");
            return "https://" + bucketName + "." + domain + "/" + objectName;
        }
    }

    /**
     * 删除OSS文件
     * @param fileUrl 文件URL
     */
    public void deleteFile(String fileUrl) {
        if (fileUrl == null || fileUrl.isEmpty()) {
            return;
        }

        try {
            // 从URL中提取objectName
            // URL格式：https://{bucketName}.{endpoint}/{objectName}
            String domain = bucketName + "." + endpoint.replace("https://", "");
            String prefix = "https://" + domain + "/";
            
            if (fileUrl.startsWith(prefix)) {
                String objectName = fileUrl.substring(prefix.length());
                ossClient.deleteObject(bucketName, objectName);
            }
        } catch (Exception e) {
            // 删除失败不影响业务流程，记录日志即可
            System.err.println("删除OSS文件失败: " + fileUrl + ", 错误: " + e.getMessage());
        }
    }
}
