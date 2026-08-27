package com.donatrack.incentivos.config;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

@Component
@ConfigurationProperties(prefix = "app")
public class AppProperties {

    private String baseUrlPublic;

    public String getBaseUrlPublic() {
        return baseUrlPublic;
    }

    public void setBaseUrlPublic(String baseUrlPublic) {
        this.baseUrlPublic = baseUrlPublic;
    }
}
