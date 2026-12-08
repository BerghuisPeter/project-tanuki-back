package io.github.peterberghuis.goshuin.pubsub;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.context.annotation.Configuration;

@Data
@Configuration
@ConfigurationProperties(prefix = "gcp.pubsub")
public class GcpPubSubProperties {
    private String projectId;
    private String credentialsJson;
    private String topicName = "enrichment-requests";
    private boolean enabled = true;
    private String emulatorHost;
}
