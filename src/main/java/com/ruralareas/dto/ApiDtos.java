package com.ruralareas.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import java.util.List;

public final class ApiDtos {

  private ApiDtos() {
  }

  public record LoginRequest(
      @NotBlank String mobile,
      @NotBlank String password) {
  }

  public record UserPageRequest(String keyword, Integer pageNum, Integer pageSize) {
  }

  public record UserCreateRequest(
      @NotBlank String username,
      @NotBlank String mobile,
      @NotBlank @Size(min = 6, max = 72) String password,
      @NotNull Long roleId,
      Long projectId,
      Long tenderId) {
  }

  public record UserUpdateRequest(
      @NotNull Long id,
      @NotBlank String username,
      @NotBlank String mobile,
      @NotNull Long roleId,
      Long projectId,
      Long tenderId) {
  }

  public record PasswordResetRequest(
      @NotNull Long id,
      @NotBlank @Size(min = 6, max = 72) String password) {
  }

  public record IdRequest(@NotNull Long id) {
  }

  public record ProjectRequest(
      @NotBlank @Size(max = 128) String projectName) {
  }

  public record ProjectUpdateRequest(
      @NotNull Long id,
      @NotBlank @Size(max = 128) String projectName) {
  }

  public record TenderRequest(
      @NotBlank @Size(max = 128) String tenderName,
      @NotNull Long projectId,
      String company,
      String leader,
      String phone) {
  }

  public record TenderUpdateRequest(
      @NotNull Long id,
      @NotBlank @Size(max = 128) String tenderName,
      @NotNull Long projectId,
      String company,
      String leader,
      String phone) {
  }

  public record ProjectTypeRequest(
      @NotBlank String type,
      @NotBlank @Size(max = 128) String name,
      String standards,
      String quantity,
      BigDecimal contractPrice,
      String description,
      @NotNull Long tenderId,
      @NotNull Long projectId) {
  }

  public record ProjectTypeUpdateRequest(
      @NotNull Long id,
      @NotBlank String type,
      @NotBlank @Size(max = 128) String name,
      String standards,
      String quantity,
      BigDecimal contractPrice,
      String description,
      @NotNull Long tenderId,
      @NotNull Long projectId) {
  }

  public record ProgressValueRequest(
      @NotBlank String key,
      BigDecimal dayNum,
      BigDecimal totalNum) {
  }

  public record ProgressUpdateRequest(
      @NotNull Long proTypeId,
      @NotNull @Valid List<ProgressValueRequest> items) {
  }

  public record VideoAddRequest(
      @NotBlank String title,
      String type,
      String remark) {
  }

  public record TenderDataAddRequest(
      @NotBlank String title,
      @NotNull Long projectId,
      @NotNull Long tenderId,
      String type,
      String remark) {
  }
}
