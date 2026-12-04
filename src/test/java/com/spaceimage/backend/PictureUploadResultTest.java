package com.spaceimage.backend;

import com.qcloud.cos.model.PutObjectResult;
import com.qcloud.cos.model.ciModel.persistence.CIObject;
import com.qcloud.cos.model.ciModel.persistence.ImageInfo;
import com.spaceimage.backend.config.CosClientConfig;
import com.spaceimage.backend.manager.upload.FilePictureUpload;
import com.spaceimage.backend.model.dto.file.UploadPictureResult;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

import java.io.File;
import java.util.Arrays;
import java.util.Collections;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class PictureUploadResultTest {
    @Test
    void metadataAlwaysComesFromOriginalAndDerivativeUrlsAreOptional() {
        FilePictureUpload uploader = new FilePictureUpload();
        CosClientConfig config = new CosClientConfig();
        config.setHost("https://images.example");
        ReflectionTestUtils.setField(uploader, "cosClientConfig", config);
        File file = mock(File.class);
        when(file.length()).thenReturn(4096L);
        PutObjectResult response = mock(PutObjectResult.class, RETURNS_DEEP_STUBS);
        ImageInfo original = response.getCiUploadResult().getOriginalInfo().getImageInfo();
        when(original.getWidth()).thenReturn(800);
        when(original.getHeight()).thenReturn(400);
        when(original.getFormat()).thenReturn("JPEG");
        CIObject preview = mock(CIObject.class);
        CIObject thumbnail = mock(CIObject.class);
        when(preview.getKey()).thenReturn("space/a_preview.webp");
        when(thumbnail.getKey()).thenReturn("space/a_thumbnail.jpg");
        when(response.getCiUploadResult().getProcessResults().getObjectList())
                .thenReturn(Arrays.asList(thumbnail, preview), Collections.singletonList(preview),
                        Collections.singletonList(thumbnail), Collections.emptyList());
        for (int i = 0; i < 4; i++) {
            UploadPictureResult result = ReflectionTestUtils.invokeMethod(uploader, "buildResult",
                    response, "a.jpg", "/space/a.jpg", file);
            assertEquals("https://images.example/space/a.jpg", result.getUrl());
            assertEquals(4096L, result.getPicSize().longValue());
            assertEquals(800, result.getPicWidth());
            assertEquals(400, result.getPicHeight());
            assertEquals(2.0, result.getPicScale().doubleValue());
            assertEquals("JPEG", result.getPicFormat());
            assertEquals(i < 2 ? "https://images.example/space/a_preview.webp" : result.getUrl(), result.getPreviewUrl());
            assertEquals(i == 0 || i == 2 ? "https://images.example/space/a_thumbnail.jpg" : result.getUrl(), result.getThumbnailUrl());
        }
    }
}
