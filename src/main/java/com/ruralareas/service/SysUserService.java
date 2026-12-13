package com.ruralareas.service;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.ruralareas.common.PageResult;
import com.ruralareas.dto.ApiDtos.LoginRequest;
import com.ruralareas.dto.ApiDtos.PasswordResetRequest;
import com.ruralareas.dto.ApiDtos.UserCreateRequest;
import com.ruralareas.dto.ApiDtos.UserUpdateRequest;
import com.ruralareas.entity.SysUser;
import com.ruralareas.vo.LoginVo;
import com.ruralareas.vo.SysUserVo;
import java.util.Map;

public interface SysUserService {

  LoginVo login(LoginRequest request);

  SysUser getById(Long id);

  PageResult<SysUserVo> page(String keyword, long pageNum, long pageSize);

  void create(UserCreateRequest request);

  void update(UserUpdateRequest request);

  void resetPassword(PasswordResetRequest request);

  void delete(Long id);

  Map<Long, String> roles();
}
