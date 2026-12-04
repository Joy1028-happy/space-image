package com.spaceimage.backend.manager.upload;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.date.DateUtil;
import cn.hutool.core.io.FileUtil;
import cn.hutool.core.util.NumberUtil;
import cn.hutool.core.util.RandomUtil;
import com.qcloud.cos.model.PutObjectResult;
import com.qcloud.cos.model.ciModel.persistence.*;
import com.spaceimage.backend.config.CosClientConfig;
import com.spaceimage.backend.exception.BusinessException;
import com.spaceimage.backend.exception.ErrorCode;
import com.spaceimage.backend.manager.CosManager;
import com.spaceimage.backend.model.dto.file.UploadPictureResult;
import lombok.extern.slf4j.Slf4j;

import javax.annotation.Resource;
import java.io.File;
import java.util.Date;
import java.util.List;

/**
 * 图片上传模板
 */
@Slf4j
public abstract class PictureUploadTemplate<T> {

    @Resource
    private CosClientConfig cosClientConfig;

    @Resource
    private CosManager cosManager;

    /**
     * 上传图片
     *
     * @param inputSource      文件
     * @param uploadPathPrefix 上传路径前缀
     * @return
     */
    public UploadPictureResult uploadPicture(T inputSource, String uploadPathPrefix) {
        // 1. 校验图片
        validPicture(inputSource);
        // 2. 图片上传地址
        String uuid = RandomUtil.randomString(16);
        String originalFilename = getOriginFilename(inputSource);
        // 自己拼接文件上传路径，而不是使用原始文件名称，可以增强安全性
        String uploadFilename = String.format("%s_%s.%s", DateUtil.formatDate(new Date()), uuid,
                FileUtil.getSuffix(originalFilename));
        String uploadPath = String.format("/%s/%s", uploadPathPrefix, uploadFilename);
        File file = null;
        try {
            // 3. 创建临时文件，获取文件到服务器
            file = File.createTempFile(uploadPath, null);
            // 处理文件来源
            processFile(inputSource, file);
            // 4. 上传图片到对象存储
            PutObjectResult putObjectResult = cosManager.putPictureObject(uploadPath, file);
            return buildResult(putObjectResult, originalFilename, uploadPath, file);
        } catch (Exception e) {
            log.error("图片上传到对象存储失败", e);
            throw new BusinessException(ErrorCode.SYSTEM_ERROR, "上传失败");
        } finally {
            // 6. 临时文件清理
            this.deleteTempFile(file);
        }

    }

    /**
     * 校验输入源（本地文件或 URL）
     */
    protected abstract void validPicture(T inputSource);

    /**
     * 获取输入源的原始文件名
     */
    protected abstract String getOriginFilename(T inputSource);

    /**
     * 处理输入源并生成本地临时文件
     */
    protected abstract void processFile(T inputSource, File file) throws Exception;

    private UploadPictureResult buildResult(PutObjectResult response, String filename, String uploadPath, File file) {
        CIUploadResult ciUploadResult = response.getCiUploadResult();
        OriginalInfo originalInfo = ciUploadResult.getOriginalInfo();
        ImageInfo original = originalInfo.getImageInfo();
        ProcessResults processed = ciUploadResult.getProcessResults();
        List<CIObject> images = processed == null ? null : processed.getObjectList();
        String host = cosClientConfig.getHost();
        UploadPictureResult result = new UploadPictureResult();
        result.setUrl(host.replaceFirst("/+$", "") + uploadPath);
        result.setPreviewUrl(result.getUrl());
        result.setThumbnailUrl(result.getUrl());
        result.setPicWidth(original.getWidth());
        result.setPicHeight(original.getHeight());
        result.setPicFormat(original.getFormat());
        result.setPicSize(file.length());
        if (CollUtil.isNotEmpty(images)) {
            for (CIObject image : images) {
                if (image == null || image.getKey() == null || image.getKey().trim().isEmpty()) {
                    continue;
                }
                String key = image.getKey();
                String url = host + (key.startsWith("/") ? key : "/" + key);
                if (key.endsWith("_preview.webp")) {
                    result.setPreviewUrl(url);
                } else if (FileUtil.mainName(key).endsWith("_thumbnail")) {
                    result.setThumbnailUrl(url);
                }
            }
        }
        result.setPicName(FileUtil.mainName(filename));
        result.setPicColor(original.getAve());
        result.setPicScale(NumberUtil.round((double) result.getPicWidth() / result.getPicHeight(), 2).doubleValue());
        return result;
    }

    /**
     * 清理临时文件
     *
     * @param file
     */
    public void deleteTempFile(File file) {
        if (file == null) {
            return;
        }
        // 删除临时文件
        boolean deleteResult = file.delete();
        if (!deleteResult) {
            log.error("file delete error, filepath = {}", file.getAbsolutePath());
        }
    }
}













