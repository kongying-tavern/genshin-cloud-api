package site.yuanshen.genshin.core.sao.impl;

import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;
import site.yuanshen.common.core.exception.s3.BucketNotFoundException;
import site.yuanshen.common.core.exception.s3.ObjectPutException;
import site.yuanshen.genshin.core.sao.S3Sao;
import software.amazon.awssdk.auth.credentials.AwsBasicCredentials;
import software.amazon.awssdk.auth.credentials.StaticCredentialsProvider;
import software.amazon.awssdk.core.sync.RequestBody;
import software.amazon.awssdk.regions.Region;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.S3Configuration;
import software.amazon.awssdk.services.s3.model.HeadBucketRequest;
import software.amazon.awssdk.services.s3.model.HeadObjectRequest;
import software.amazon.awssdk.services.s3.model.NoSuchBucketException;
import software.amazon.awssdk.services.s3.model.PutObjectRequest;
import software.amazon.awssdk.services.s3.model.S3Exception;

import java.io.InputStream;
import java.net.URI;

@Service
public class S3SaoImpl implements S3Sao {

    @Override
    public S3Client createClient(String endpoint, String key, String secret) {
        return S3Client.builder()
            .endpointOverride(URI.create(endpoint))
            .region(Region.US_EAST_1)
            .credentialsProvider(StaticCredentialsProvider.create(AwsBasicCredentials.create(key, secret)))
            .serviceConfiguration(S3Configuration.builder().pathStyleAccessEnabled(true).build())
            .build();
    }

    @Override
    public boolean bucketExist(S3Client client, String bucket) throws BucketNotFoundException {
        try {
            client.headBucket(HeadBucketRequest.builder().bucket(bucket).build());
            return true;
        } catch (NoSuchBucketException e) {
            return false;
        } catch (S3Exception e) {
            if (e.statusCode() == 404) {
                return false;
            }
            throw new BucketNotFoundException();
        }
    }

    @Override
    public boolean objectExists(S3Client client, String bucket, String object) {
        try {
            client.headObject(HeadObjectRequest.builder().bucket(bucket).key(object).build());
            return true;
        } catch (Exception e) {
            return false;
        }
    }

    @Override
    public String putObject(S3Client client, String bucket, String object, MultipartFile file)
        throws ObjectPutException {
        if (file == null) {
            throw new ObjectPutException("上传文件不能为空");
        }

        try (InputStream inputStream = file.getInputStream()) {
            client.putObject(
                PutObjectRequest.builder()
                    .bucket(bucket)
                    .key(object)
                    .contentType(file.getContentType())
                    .build(),
                RequestBody.fromInputStream(inputStream, file.getSize())
            );
            return object;
        } catch (Exception e) {
            throw new ObjectPutException();
        }
    }
}
