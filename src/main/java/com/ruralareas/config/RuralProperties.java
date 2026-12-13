package com.ruralareas.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "rural")
public class RuralProperties {

  private Upload upload = new Upload();
  private Jwt jwt = new Jwt();
  private Cors cors = new Cors();

  public Upload getUpload() {
    return upload;
  }

  public void setUpload(Upload upload) {
    this.upload = upload;
  }

  public Jwt getJwt() {
    return jwt;
  }

  public void setJwt(Jwt jwt) {
    this.jwt = jwt;
  }

  public Cors getCors() {
    return cors;
  }

  public void setCors(Cors cors) {
    this.cors = cors;
  }

  public static class Upload {
    private String dir = "./uploads";

    public String getDir() {
      return dir;
    }

    public void setDir(String dir) {
      this.dir = dir;
    }
  }

  public static class Jwt {
    private String secret;
    private long expireMinutes = 720;

    public String getSecret() {
      return secret;
    }

    public void setSecret(String secret) {
      this.secret = secret;
    }

    public long getExpireMinutes() {
      return expireMinutes;
    }

    public void setExpireMinutes(long expireMinutes) {
      this.expireMinutes = expireMinutes;
    }
  }

  public static class Cors {
    private String allowedOrigins = "http://localhost:5173";

    public String getAllowedOrigins() {
      return allowedOrigins;
    }

    public void setAllowedOrigins(String allowedOrigins) {
      this.allowedOrigins = allowedOrigins;
    }
  }
}
