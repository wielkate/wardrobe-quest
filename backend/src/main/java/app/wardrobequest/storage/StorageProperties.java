package app.wardrobequest.storage;

import java.net.URI;
import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties("app.storage")
record StorageProperties(URI endpoint, String accessKey, String secretKey, String bucket) {
}
