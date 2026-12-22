package site.yuanshen.genshin.core.service;

import cn.hutool.core.util.StrUtil;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;
import site.yuanshen.common.core.exception.GenshinApiException;
import site.yuanshen.common.core.exception.s3.BucketNotFoundException;
import site.yuanshen.common.core.exception.s3.ObjectPutException;
import site.yuanshen.data.dto.ResourceUploadDto;
import site.yuanshen.data.vo.ResourceUploadVo;
import site.yuanshen.genshin.core.sao.S3Sao;
import software.amazon.awssdk.services.s3.S3Client;

@Service
@RequiredArgsConstructor
public class ResourceService {

    @Value("${image.s3.key}")
    private String s3Key = "";

    @Value("${image.s3.secret}")
    private String s3Secret = "";

    @Value("${image.s3.endpoint}")
    private String s3Endpoint = "";

    @Value("${image.s3.bucket}")
    private String s3Bucket = "";

    @Value("${image.s3.public-url-base}")
    private String publicUrlBase = "";

    private final S3Sao s3Sao;

    public ResourceUploadVo getResource(String filePath) {
        final ResourceUploadVo fileInfo = new ResourceUploadVo();

        try {
            S3Client s3Client = s3Sao.createClient(s3Endpoint, s3Key, s3Secret);
            boolean bucketFound = s3Sao.bucketExist(s3Client, s3Bucket);
            if (!bucketFound) {
                throw new BucketNotFoundException();
            }

            boolean objectFound = s3Sao.objectExists(s3Client, s3Bucket, filePath);
            if (objectFound) {
                // 处理返回数据
                final String outputPathParam = StrUtil.removePrefix(filePath, "/");
                final String outputUrl = StrUtil.removeSuffix(publicUrlBase, "/")
                    + "/" + s3Bucket + "/" + outputPathParam;

                fileInfo.setFilePath(outputPathParam);
                fileInfo.setFileUrl(outputUrl);
            }
        } catch (BucketNotFoundException e) {
            throw new GenshinApiException("存储空间不存在，无法读取文件");
        } catch (RuntimeException e) {
            throw new GenshinApiException(e.getMessage());
        }

        return fileInfo;
    }

    public ResourceUploadVo uploadImage(ResourceUploadDto uploadDto) {
        final ResourceUploadVo fileInfo = new ResourceUploadVo();

        final MultipartFile file = uploadDto.getFile();
        if (file == null) {
            throw new GenshinApiException("请上传有效图片文件");
        }
        if (!StrUtil.isAllNotBlank(s3Endpoint, s3Key, s3Secret, s3Bucket)) {
            throw new GenshinApiException("服务器参数错误，无法上传图片");
        }
        final String filePath = StrUtil.blankToDefault(uploadDto.getFilePath(), "");
        if (StrUtil.isBlank(filePath)) {
            throw new GenshinApiException("文件路径不能为空");
        }

        try {
            S3Client s3Client = s3Sao.createClient(s3Endpoint, s3Key, s3Secret);
            boolean bucketFound = s3Sao.bucketExist(s3Client, s3Bucket);
            if (!bucketFound) {
                throw new BucketNotFoundException();
            }

            boolean objectFound = s3Sao.objectExists(s3Client, s3Bucket, filePath);
            if (objectFound) {
                throw new RuntimeException("当前文件已存在，请更换文件路径");
            }

            String objectPutPath = s3Sao.putObject(s3Client, s3Bucket, filePath, file);
            objectPutPath = StrUtil.blankToDefault(objectPutPath, "");
            if (StrUtil.isBlank(objectPutPath)) {
                throw new ObjectPutException();
            }

            // 处理返回数据
            final String outputPathParam = StrUtil.removePrefix(objectPutPath, "/");
            final String outputUrl = StrUtil.removeSuffix(publicUrlBase, "/")
                + "/" + s3Bucket + "/" + outputPathParam;

            fileInfo.setFilePath(outputPathParam);
            fileInfo.setFileUrl(outputUrl);
        } catch (BucketNotFoundException e) {
            throw new GenshinApiException("存储空间不存在，无法上传文件");
        } catch (ObjectPutException e) {
            throw new GenshinApiException(StrUtil.blankToDefault(e.getMessage(), "文件上传失败"));
        } catch (RuntimeException e) {
            throw new GenshinApiException(e.getMessage());
        }

        return fileInfo;
    }
}
