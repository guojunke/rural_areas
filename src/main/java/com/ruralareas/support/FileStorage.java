package com.ruralareas.support;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.ruralareas.common.BizException;
import com.ruralareas.config.RuralProperties;
import com.ruralareas.entity.FileAttachment;
import com.ruralareas.mapper.FileAttachmentMapper;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Stream;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.core.io.FileSystemResource;
import org.springframework.core.io.Resource;
import org.springframework.stereotype.Component;
import org.springframework.web.multipart.MultipartFile;

/**
 * 上传附件的磁盘读写，目录来自 rural.upload.dir。
 *
 * <p>落盘布局 {@code <dir>/<businessType>/<yyyy-MM>/<uuid>/<fileName>}：fileName 保持上传时的
 * 原始名称，不追加 uuid、不截断、不改写；uuid 只用于独占子目录，避免同名文件互相覆盖。
 * client 传给 /file/download 的名字与磁盘名一致，便于没有字典记录的遗留文件直接命中。
 *
 * <p><b>路径穿越防护</b>：/file/download 免鉴权且接收任意 fileName 查询参数，因此任何外部传入的
 * 名字都先做字符集白名单清洗，再用 {@code normalize()} + {@code startsWith(root)} 校验解析结果
 * 仍在上传根目录内；不通过一律按“文件不存在”处理，不区分“无权限”与“不存在”，避免探测目录结构。
 */
@Component
public class FileStorage {

  private static final Logger log = LoggerFactory.getLogger(FileStorage.class);

  private static final DateTimeFormatter MONTH = DateTimeFormatter.ofPattern("yyyy-MM");

  /** file_attachment.file_name 列宽上限；原始文件名超长时直接拒绝，不做静默截断。 */
  private static final int MAX_FILE_NAME_LENGTH = 255;

  private final RuralProperties properties;
  private final FileAttachmentMapper fileAttachmentMapper;

  public FileStorage(RuralProperties properties, FileAttachmentMapper fileAttachmentMapper) {
    this.properties = properties;
    this.fileAttachmentMapper = fileAttachmentMapper;
  }

  /** 一次落盘的结果，字段与 file_attachment 的列一一对应，由 service 决定何时入库。 */
  public record Stored(String fileName, String storedPath, long size, String contentType) {
  }

  /**
   * 保存上传文件，返回下载用的文件名与相对路径。
   *
   * <p>不写 file_attachment：通知单/资料/影音要先有业务行才能拿到 businessId，
   * 入库由 service 在同一事务里完成。
   */
  public Stored store(MultipartFile file, String businessType, Long businessId) {
    if (file == null || file.isEmpty()) {
      throw new BizException("上传文件为空");
    }
    String type = safeSegment(businessType, "other");
    Path root = root();
    String fileName = originalNameOf(file.getOriginalFilename());
    if (fileName.length() > MAX_FILE_NAME_LENGTH) {
      throw new BizException("文件名过长（最多 255 字符）");
    }
    // 文件名保持原样；同名文件用独占子目录隔离，不改写文件名本身。
    Path dir = root.resolve(type).resolve(LocalDate.now().format(MONTH))
        .resolve(UUID.randomUUID().toString().replace("-", ""));
    Path target = dir.resolve(fileName).normalize();
    if (!target.startsWith(root)) {
      throw new BizException("非法的文件名");
    }
    try {
      Files.createDirectories(dir);
      try (InputStream in = file.getInputStream()) {
        Files.copy(in, target, StandardCopyOption.REPLACE_EXISTING);
      }
    } catch (IOException ex) {
      log.error("保存上传文件失败 type={} name={}", type, fileName, ex);
      throw new BizException("文件保存失败");
    }
    String storedPath = root.relativize(target).toString().replace('\\', '/');
    String contentType = file.getContentType();
    if (contentType == null || contentType.isBlank()) {
      contentType = probeContentType(target);
    }
    // businessId 允许为空：先上传、后随表单一起落库的场景（标段资料、影音）
    log.info("已保存上传文件 {} ({}, businessId={})", storedPath, contentType, businessId);
    return new Stored(fileName, storedPath, file.getSize(), contentType);
  }

  public FileAttachment attach(MultipartFile file, String businessType, Long businessId) {
    Stored stored = store(file, businessType, businessId);
    FileAttachment attachment = new FileAttachment();
    attachment.setBusinessType(businessType);
    attachment.setBusinessId(businessId);
    attachment.setFileName(stored.fileName());
    attachment.setStoredPath(stored.storedPath());
    attachment.setFileSize(stored.size());
    attachment.setContentType(stored.contentType());
    fileAttachmentMapper.insert(attachment);
    return attachment;
  }

  /**
   * 按下载文件名读取资源。
   *
   * <p>先查 file_attachment 的 stored_path（最准确），查不到再在上传目录内按文件名匹配一次，
   * 兼容移动端直接写入文件但没有字典记录的情况。找不到抛 BizException("文件不存在")。
   */
  public Resource loadByFileName(String fileName) {
    String safeName = safeDownloadName(fileName);
    Path root = root();

    FileAttachment attachment = fileAttachmentMapper.selectOne(
        new QueryWrapper<FileAttachment>().eq("file_name", safeName).orderByDesc("id").last("LIMIT 1"));
    if (attachment != null && attachment.getStoredPath() != null && !attachment.getStoredPath().isBlank()) {
      Path resolved = resolveInside(root, attachment.getStoredPath());
      if (resolved != null && Files.isRegularFile(resolved)) {
        return new FileSystemResource(resolved);
      }
    }

    Path scanned = scanFor(root, safeName);
    if (scanned != null) {
      return new FileSystemResource(scanned);
    }
    throw new BizException("文件不存在");
  }

  /** 按 file_attachment 记录里的相对路径直接读取文件，供需要精确到某条附件的接口使用。 */
  public Resource loadByStoredPath(String storedPath) {
    Path root = root();
    Path resolved = storedPath == null ? null : resolveInside(root, storedPath);
    if (resolved == null || !Files.isRegularFile(resolved)) {
      throw new BizException("文件不存在");
    }
    return new FileSystemResource(resolved);
  }

  /**
   * 按对外下载名查找附件字典记录，供下载接口做标段归属校验。
   * 同名文件以最新一条为准，与 {@link #loadByFileName(String)} 的解析顺序保持一致。
   */
  public FileAttachment findAttachmentByFileName(String fileName) {
    if (fileName == null || fileName.isBlank()) {
      return null;
    }
    return fileAttachmentMapper.selectOne(new QueryWrapper<FileAttachment>()
        .eq("file_name", safeDownloadName(fileName))
        .orderByDesc("id").last("LIMIT 1"));
  }

  /** 某业务对象下的全部文件名，供列表接口的 fileNameList / roadIconList 使用。 */
  public List<String> fileNamesOf(String businessType, Long businessId) {
    if (businessType == null || businessType.isBlank() || businessId == null) {
      return new ArrayList<>();
    }
    List<FileAttachment> rows = fileAttachmentMapper.selectList(
        new QueryWrapper<FileAttachment>()
            .select("file_name")
            .eq("business_type", businessType)
            .eq("business_id", businessId)
            .orderByAsc("id"));
    List<String> names = new ArrayList<>(rows.size());
    for (FileAttachment row : rows) {
      if (row.getFileName() != null) {
        names.add(row.getFileName());
      }
    }
    return names;
  }

  /** 批量取多个业务对象的附件，返回按 businessId 分组的文件名，避免列表接口 N+1 查询。 */
  public Map<Long, List<String>> fileNamesByBusinessIds(String businessType, List<Long> businessIds) {
    Map<Long, List<String>> grouped = new LinkedHashMap<>();
    if (businessType == null || businessType.isBlank() || businessIds == null || businessIds.isEmpty()) {
      return grouped;
    }
    for (Long id : businessIds) {
      if (id != null) {
        grouped.put(id, new ArrayList<>());
      }
    }
    List<FileAttachment> rows = fileAttachmentMapper.selectList(
        new QueryWrapper<FileAttachment>()
            .select("file_name", "business_id")
            .eq("business_type", businessType)
            .in("business_id", grouped.keySet())
            .orderByAsc("id"));
    for (FileAttachment row : rows) {
      List<String> names = grouped.get(row.getBusinessId());
      if (names != null && row.getFileName() != null) {
        names.add(row.getFileName());
      }
    }
    return grouped;
  }

  /** 删除落盘文件，路径同样受上传根目录约束；文件不存在时静默返回。 */
  public void deleteStored(String storedPath) {
    if (storedPath == null || storedPath.isBlank()) {
      return;
    }
    Path root = root();
    Path target = resolveInside(root, storedPath);
    if (target == null) {
      log.warn("忽略越界的删除路径: {}", storedPath);
      return;
    }
    try {
      Files.deleteIfExists(target);
    } catch (IOException ex) {
      log.warn("删除文件失败: {}", target, ex);
    }
  }

  /** 上传根目录的绝对规范化路径。 */
  public Path root() {
    return Paths.get(properties.getUpload().getDir()).toAbsolutePath().normalize();
  }

  /** 把相对路径解析到根目录内；越界或解析结果就是根目录本身时返回 null（由调用方决定忽略还是报错）。 */
  private Path resolveInside(Path root, String relative) {
    Path candidate = root.resolve(relative.replace('\\', '/')).normalize();
    if (!candidate.startsWith(root) || candidate.equals(root)) {
      return null;
    }
    return candidate;
  }

  /**
   * 在上传目录内按文件名搜索一次。
   * 深度 4 同时覆盖新布局 {@code <root>/<businessType>/<yyyy-MM>/<uuid>/<file>} 与旧布局
   * {@code <root>/<businessType>/<yyyy-MM>/<file>}。
   */
  private Path scanFor(Path root, String fileName) {
    if (!Files.isDirectory(root)) {
      return null;
    }
    try (Stream<Path> walk = Files.walk(root, 4)) {
      List<Path> hits = new ArrayList<>();
      walk.filter(Files::isRegularFile)
          .filter(p -> p.getFileName().toString().equals(fileName))
          .forEach(hits::add);
      if (hits.isEmpty()) {
        return null;
      }
      return hits.stream().max(Comparator.comparingLong(p -> p.getNameCount())).orElse(null);
    } catch (IOException ex) {
      log.warn("扫描上传目录失败: {}", root, ex);
      return null;
    }
  }

  /** 使用上传时的原始文件名；只做最小安全清洗，不追加 uuid、不截断、不改写。 */
  private String originalNameOf(String originalFilename) {
    String name = cleanFileName(originalFilename);
    if (name.isEmpty()) {
      throw new BizException("上传文件缺少有效文件名");
    }
    return name;
  }

  /**
   * 文件名最小安全清洗：去掉路径前缀、控制字符和路径分隔符，保留原始名称中的空格、
   * 中文、括号等常见字符；不使用字符集白名单，因此展示给用户的名字保持原样。
   */
  private String cleanFileName(String raw) {
    if (raw == null) {
      return "";
    }
    String stripped = raw.replace('\\', '/');
    int slash = stripped.lastIndexOf('/');
    if (slash >= 0) {
      stripped = stripped.substring(slash + 1);
    }
    StringBuilder sb = new StringBuilder(stripped.length());
    for (int i = 0; i < stripped.length(); i++) {
      char c = stripped.charAt(i);
      if (c < 0x20 || c == 0x7f || c == '/' || c == '\\') {
        continue;
      }
      sb.append(c);
    }
    String cleaned = sb.toString();
    if (cleaned.isEmpty() || cleaned.startsWith(".") || cleaned.contains("..")) {
      return "";
    }
    return cleaned;
  }

  /**
   * 清洗业务类型等单个路径片段：只保留字母、数字、下划线、连字符、点，
   * 且不允许出现连续的点或开头的点，这样结果不可能包含 {@code ..} 或路径分隔符。
   */
  private String safeSegment(String raw, String fallback) {
    if (raw == null) {
      return fallback;
    }
    String stripped = raw.replace('\\', '/');
    int slash = stripped.lastIndexOf('/');
    if (slash >= 0) {
      stripped = stripped.substring(slash + 1);
    }
    String cleaned = stripped.replaceAll("[^\\p{L}\\p{N}_\\-.]", "");
    cleaned = cleaned.replaceAll("\\.{2,}", ".");
    while (cleaned.startsWith(".")) {
      cleaned = cleaned.substring(1);
    }
    while (cleaned.endsWith(".")) {
      cleaned = cleaned.substring(0, cleaned.length() - 1);
    }
    return cleaned.isBlank() ? fallback : cleaned;
  }

  /**
   * 校验外部传入的下载文件名：只去掉路径前缀/控制字符后必须与入参完全一致，
   * 即必须是上传时保存的原始名称；含分隔符或 {@code ..} 一律视为非法。
   */
  private String safeDownloadName(String fileName) {
    if (fileName == null || fileName.isBlank()) {
      throw new BizException("文件不存在");
    }
    String cleaned = cleanFileName(fileName);
    if (!cleaned.equals(fileName) || cleaned.isEmpty()) {
      throw new BizException("文件不存在");
    }
    return cleaned;
  }

  private String probeContentType(Path path) {
    try {
      return Files.probeContentType(path);
    } catch (IOException ex) {
      return null;
    }
  }
}
