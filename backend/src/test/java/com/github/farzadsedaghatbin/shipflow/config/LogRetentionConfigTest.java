package com.github.farzadsedaghatbin.shipflow.config;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.util.HashMap;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.core.env.MapPropertySource;
import org.springframework.core.env.MutablePropertySources;
import org.springframework.core.env.PropertySourcesPropertyResolver;
import org.springframework.core.io.support.ResourcePropertySource;

/**
 * Guards the diagnostics contract: a self-hosted install keeps at least 30 days of rolling
 * application logs in a file by default, and an operator can change or switch that off.
 */
class LogRetentionConfigTest {

  private PropertySourcesPropertyResolver resolver(Map<String, Object> env) throws IOException {
    MutablePropertySources sources = new MutablePropertySources();
    sources.addLast(new MapPropertySource("env", env));
    sources.addLast(new ResourcePropertySource("classpath:application.properties"));
    return new PropertySourcesPropertyResolver(sources);
  }

  @Test
  void keepsThirtyDaysOfLogsInAFileByDefault() throws IOException {
    PropertySourcesPropertyResolver props = resolver(new HashMap<>());
    assertEquals("./logs/shipflow.log", props.getProperty("logging.file.name"));
    assertEquals("30", props.getProperty("logging.logback.rollingpolicy.max-history"));
    assertTrue(props.getProperty("logging.logback.rollingpolicy.file-name-pattern").endsWith(".%d{yyyy-MM-dd}.%i.gz"));
  }

  @Test
  void retentionAndFileCanBeConfiguredOrDisabled() throws IOException {
    Map<String, Object> env = new HashMap<>();
    env.put("LOG_RETENTION_DAYS", "90");
    env.put("LOG_FILE", "");
    PropertySourcesPropertyResolver props = resolver(env);
    assertEquals("90", props.getProperty("logging.logback.rollingpolicy.max-history"));
    assertEquals("", props.getProperty("logging.file.name"));
  }
}
