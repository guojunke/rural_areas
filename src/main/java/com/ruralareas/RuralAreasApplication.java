package com.ruralareas;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import com.ruralareas.config.RuralProperties;

@SpringBootApplication
@EnableConfigurationProperties(RuralProperties.class)
public class RuralAreasApplication {

  public static void main(String[] args) {
    SpringApplication.run(RuralAreasApplication.class, args);
  }
}
