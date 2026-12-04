package com.spaceimage.backend.service;

import com.spaceimage.backend.service.PictureService;
import com.spaceimage.backend.model.vo.PictureTagCategory;
import com.spaceimage.backend.api.imagesearch.model.ImageSearchResult;
import com.spaceimage.backend.api.aliyunai.model.GetOutPaintingTaskResponse;
import org.springframework.web.multipart.MultipartFile;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.IService;
import com.spaceimage.backend.api.aliyunai.model.CreateOutPaintingTaskResponse;
import com.spaceimage.backend.model.dto.picture.*;
import com.spaceimage.backend.model.entity.Picture;
import com.spaceimage.backend.model.entity.User;
import com.spaceimage.backend.model.vo.PictureVO;

import java.util.List;

/**
 * @description 针对表【picture(图片)】的数据库操作Service
 * @createDate 2024-12-11 20:45:51
 */
public interface PictureService extends IService<Picture> {

    /**
     * 校验图片
     *
     * @param picture
     */
    void validPicture(Picture picture);

    PictureVO uploadFile(MultipartFile file, PictureUploadRequest request, User loginUser);

    PictureVO uploadUrl(String url, PictureUploadRequest request, User loginUser);

    /**
     * 获取图片包装类（单条）
     *
     * @param picture
     * @return
     */
    PictureVO getPictureVO(Picture picture);

    /**
     * 获取图片包装类（分页）
     *
     * @param picturePage
     * @return
     */
    Page<PictureVO> getPictureVOPage(Page<Picture> picturePage);

    /**
     * 获取查询对象
     *
     * @param pictureQueryRequest
     * @return
     */
    QueryWrapper<Picture> getQueryWrapper(PictureQueryRequest pictureQueryRequest);


    /**
     * 图片审核
     *
     * @param pictureReviewRequest
     * @param loginUser
     */
    void doPictureReview(PictureReviewRequest pictureReviewRequest, User loginUser);

    /**
     * 填充审核参数
     *
     * @param picture
     * @param loginUser
     */
    void fillReviewParams(Picture picture, User loginUser);

    /**
     * 批量抓取和创建图片
     *
     * @param pictureUploadByBatchRequest
     * @param loginUser
     * @return 成功创建的图片数
     */
    Integer uploadPictureByBatch(PictureUploadByBatchRequest pictureUploadByBatchRequest,
                                 User loginUser);

    /**
     * 清理图片文件
     *
     * @param oldPicture
     */
    void clearPictureFile(Picture oldPicture);

    /**
     * 删除图片
     *
     * @param pictureId
     * @param loginUser
     */
    void deletePicture(long pictureId, User loginUser);

    /**
     * 编辑图片
     *
     * @param pictureEditRequest
     * @param loginUser
     */
    void editPicture(PictureEditRequest pictureEditRequest, User loginUser);

    /**
     * 根据颜色搜索图片
     *
     * @param spaceId
     * @param picColor
     * @param loginUser
     * @return
     */
    List<PictureVO> searchPictureByColor(Long spaceId, String picColor, User loginUser);

    /**
     * 批量编辑图片
     *
     * @param pictureEditByBatchRequest
     * @param loginUser
     */
    void editPictureByBatch(PictureEditByBatchRequest pictureEditByBatchRequest, User loginUser);

    /**
     * 创建扩图任务
     *
     * @param createPictureOutPaintingTaskRequest
     * @param loginUser
     */
    CreateOutPaintingTaskResponse createPictureOutPaintingTask(CreatePictureOutPaintingTaskRequest createPictureOutPaintingTaskRequest, User loginUser);
    Boolean updatePicture(PictureUpdateRequest pictureUpdateRequest);

    Picture getPictureById(long id);

    java.io.InputStream openOriginalForEdit(long id);

    PictureVO getPictureVOById(long id);

    Page<Picture> listPictureByPage(PictureQueryRequest pictureQueryRequest);

    Page<PictureVO> listPictureVOByPage(PictureQueryRequest pictureQueryRequest);

    PictureTagCategory listPictureTagCategory();

    List<ImageSearchResult> searchPictureByPicture(SearchPictureByPictureRequest searchPictureByPictureRequest);

    GetOutPaintingTaskResponse getPictureOutPaintingTask(String taskId);

}
