package app.wardrobequest;

import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.test.context.DynamicPropertyRegistrar;
import org.testcontainers.containers.GenericContainer;
import org.testcontainers.containers.wait.strategy.Wait;
import org.testcontainers.containers.wait.strategy.WaitAllStrategy;
import org.testcontainers.utility.DockerImageName;

@TestConfiguration(proxyBeanMethods = false)
public final class TestStorageConfiguration {

    private static final int S3_PORT = 8333;
    private static final int MASTER_PORT = 9333;

    @Bean
    public static GenericContainer<?> storage() {
        return new GenericContainer<>(DockerImageName.parse("chrislusf/seaweedfs:4.59"))
                .withCommand("server", "-s3", "-dir=/data", "-ip.bind=0.0.0.0")
                .withEnv("AWS_ACCESS_KEY_ID", "wardrobe")
                .withEnv("AWS_SECRET_ACCESS_KEY", "wardrobe-local")
                .withExposedPorts(S3_PORT, MASTER_PORT)
                .waitingFor(new WaitAllStrategy()
                        .withStrategy(Wait.forHttp("/cluster/status").forPort(MASTER_PORT))
                        .withStrategy(Wait.forListeningPorts(S3_PORT)));
    }

    @Bean
    public static DynamicPropertyRegistrar storageProperties(final GenericContainer<?> storage) {
        return registry -> registry.add("app.storage.endpoint",
                () -> "http://" + storage.getHost() + ":" + storage.getMappedPort(S3_PORT));
    }
}
