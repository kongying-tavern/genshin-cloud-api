package site.yuanshen.genshin.core.sao;

import org.springframework.web.multipart.MultipartFile;
import site.yuanshen.common.core.exception.s3.BucketNotFoundException;
import site.yuanshen.common.core.exception.s3.ObjectPutException;
import software.amazon.awssdk.services.s3.S3Client;

public interface S3Sao {

    /**
     * 创建 S3 客户端连接
     */
    S3Client createClient(String endpoint, String key, String secret);

    /**
     * 检查存储桶是否存在
     */
    boolean bucketExist(S3Client client, String bucket) throws BucketNotFoundException;

    /**
     * 检查对象是否存在
     */
    boolean objectExists(S3Client client, String bucket, String object);

    String putObject(S3Client client, String bucket, String object, MultipartFile file) throws ObjectPutException;
}
