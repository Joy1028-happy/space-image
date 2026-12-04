package com.spaceimage.backend;

import com.qcloud.cos.COSClient;
import com.qcloud.cos.model.PutObjectRequest;
import com.qcloud.cos.model.ciModel.persistence.PicOperations;
import com.spaceimage.backend.config.CosClientConfig;
import com.spaceimage.backend.manager.CosManager;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.mockito.ArgumentCaptor;
import org.springframework.test.util.ReflectionTestUtils;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.List;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.*;

class CosPictureRulesTest {
    @Test
    void webpSkipsConversionButKeepsSizeBasedThumbnail(@TempDir Path directory) throws Exception {
        COSClient client = mock(COSClient.class);
        CosManager manager = new CosManager();
        CosClientConfig config = new CosClientConfig();
        config.setBucket("test");
        ReflectionTestUtils.setField(manager, "cosClient", client);
        ReflectionTestUtils.setField(manager, "cosClientConfig", config);
        Path file = directory.resolve("upload.tmp");
        for (boolean webp : new boolean[]{true, false}) {
            for (int size : new int[]{2048, 2049}) {
                byte[] bytes = Arrays.copyOf((webp ? "RIFF0000WEBP" : "RIFF0000WAVE")
                        .getBytes(java.nio.charset.StandardCharsets.US_ASCII), size);
                Files.write(file, bytes);
                manager.putPictureObject(webp ? "/space/photo.webp" : "/space/photo.jpg", file.toFile());
                ArgumentCaptor<PutObjectRequest> request = ArgumentCaptor.forClass(PutObjectRequest.class);
                verify(client).putObject(request.capture());
                List<String> rules = request.getValue().getPicOperations().getRules().stream()
                        .map(PicOperations.Rule::getRule).collect(Collectors.toList());
                // webp 原图跳过 webp 转换；jpg 等格式需要生成 webp 预览图
                assertEquals(webp, !rules.contains("imageMogr2/format/webp"));
                assertEquals(size > 2048, rules.stream().anyMatch(rule -> rule.contains("/thumbnail/")));
                clearInvocations(client);
            }
        }
    }
}
