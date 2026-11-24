package com.ruralareas.controller;

import com.ruralareas.support.FileStorage;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import org.springframework.core.io.Resource;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class FileController {

  private final FileStorage fileStorage;

  public FileController(FileStorage fileStorage) {
    this.fileStorage = fileStorage;
  }

  @GetMapping("/file/download")
  public ResponseEntity<Resource> download(@RequestParam String fileName) throws Exception {
    Resource resource = fileStorage.loadByFileName(fileName);
    String contentType;
    try {
      contentType = Files.probeContentType(resource.getFile().toPath());
    } catch (Exception ex) {
      contentType = null;
    }
    if (contentType == null) {
      contentType = MediaType.APPLICATION_OCTET_STREAM_VALUE;
    }
    String encoded = URLEncoder.encode(resource.getFilename(), StandardCharsets.UTF_8).replace("+", "%20");
    return ResponseEntity.ok()
        .contentType(MediaType.parseMediaType(contentType))
        .header("Content-Disposition", "inline; filename*=UTF-8''" + encoded)
        .body(resource);
  }
}
