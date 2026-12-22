package app.wardrobequest.storage;

import org.springframework.stereotype.Component;
import software.amazon.awssdk.core.sync.RequestBody;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.model.NoSuchBucketException;

@Component
public class FileStorage {

    private final S3Client s3;
    private final String bucket;

    FileStorage(final S3Client s3, final StorageProperties properties) {
        this.s3 = s3;
        this.bucket = properties.bucket();
    }

    public void put(final String key, final byte[] content) {
        try {
            upload(key, content);
        } catch (final NoSuchBucketException exception) {
            s3.createBucket(request -> request.bucket(bucket));
            upload(key, content);
        }
    }

    public byte[] get(final String key) {
        return s3.getObjectAsBytes(request -> request.bucket(bucket).key(key)).asByteArray();
    }

    public void delete(final String key) {
        s3.deleteObject(request -> request.bucket(bucket).key(key));
    }

    private void upload(final String key, final byte[] content) {
        s3.putObject(request -> request.bucket(bucket).key(key), RequestBody.fromBytes(content));
    }
}
