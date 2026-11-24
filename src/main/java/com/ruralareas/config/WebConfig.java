package com.ruralareas.config;

import java.util.List;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.CorsRegistry;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;
import com.ruralareas.security.AuthInterceptor;

@Configuration
public class WebConfig implements WebMvcConfigurer {

  private final AuthInterceptor authInterceptor;
  private final RuralProperties properties;

  public WebConfig(AuthInterceptor authInterceptor, RuralProperties properties) {
    this.authInterceptor = authInterceptor;
    this.properties = properties;
  }

  @Override
  public void addInterceptors(InterceptorRegistry registry) {
    registry.addInterceptor(authInterceptor)
        .addPathPatterns("/**")
        .excludePathPatterns(
            "/api/user/login",
            "/file/download",
            "/error");
  }

  @Override
  public void addCorsMappings(CorsRegistry registry) {
    List<String> origins = List.of(properties.getCors().getAllowedOrigins().split(","));
    registry.addMapping("/**")
        .allowedOriginPatterns(origins.toArray(String[]::new))
        .allowedMethods("GET", "POST", "PUT", "DELETE", "OPTIONS")
        .allowedHeaders("*")
        .exposedHeaders("Content-Disposition")
        .allowCredentials(true)
        .maxAge(3600);
  }
}
