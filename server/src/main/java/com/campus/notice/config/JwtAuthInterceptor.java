package com.campus.notice.config;

import cn.hutool.json.JSONUtil;
import com.campus.notice.common.JwtUtil;
import com.campus.notice.common.Result;
import com.campus.notice.common.ResultCode;
import com.campus.notice.common.SecurityUserContext;
import com.campus.notice.mapper.SysSchoolMapper;
import com.campus.notice.mapper.SysUserMapper;
import com.campus.notice.model.entity.SysSchool;
import com.campus.notice.model.entity.SysUser;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;

import java.io.IOException;

/**
 * JWT 鉴权与租户上下文注入拦截器
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class JwtAuthInterceptor implements HandlerInterceptor {

    private final SysUserMapper userMapper;
    private final SysSchoolMapper schoolMapper;

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) throws Exception {
        // 放行 OPTIONS 预检请求
        if ("OPTIONS".equalsIgnoreCase(request.getMethod())) {
            return true;
        }

        String authHeader = request.getHeader("Authorization");
        String token = null;

        if (authHeader != null && authHeader.startsWith("Bearer ")) {
            token = authHeader.substring(7).trim();
        } else {
            token = request.getParameter("token");
        }

        if (token != null && !token.isBlank()) {
            SecurityUserContext.LoginUser loginUser = JwtUtil.parseToken(token);
            if (loginUser != null) {
                // 1. 强校验：查询数据库该用户是否真实存在且存活
                SysUser user = userMapper.selectById(loginUser.getUserId());
                if (user == null) {
                    log.warn("[鉴权拦截] 令牌中用户不存在或已被删除: userId = {}", loginUser.getUserId());
                    return sendUnauthorized(response, "账号不存在或已被删除，请重新登录");
                }

                // 2. 强校验：账号是否被冻结停用
                if (user.getStatus() == null || user.getStatus() != 1) {
                    log.warn("[鉴权拦截] 用户已被冻结停用: userId = {}", loginUser.getUserId());
                    return sendUnauthorized(response, "账号已被冻结停用，请联系管理员");
                }

                // 3. 强校验：非超管必须所属学校正常运行
                if (user.getSchoolId() != null && user.getSchoolId() > 0) {
                    SysSchool school = schoolMapper.selectById(user.getSchoolId());
                    if (school == null || school.getStatus() == null || school.getStatus() != 1) {
                        log.warn("[鉴权拦截] 所属学校不存在或已停用: schoolId = {}", user.getSchoolId());
                        return sendUnauthorized(response, "所属学校不存在或已停用，请联系平台管理员");
                    }
                }

                // 注入实时用户状态信息
                loginUser.setRealName(user.getRealName());
                loginUser.setUsername(user.getUsername());
                loginUser.setRole(user.getRole());
                loginUser.setSchoolId(user.getSchoolId());

                SecurityUserContext.set(loginUser);
                return true;
            }
        }

        // 拦截未授权访问
        log.warn("[鉴权拦截] 访问未携带有效令牌: URI = {}", request.getRequestURI());
        return sendUnauthorized(response, "未授权或登录令牌已过期，请重新登录");
    }

    private boolean sendUnauthorized(HttpServletResponse response, String message) throws IOException {
        response.setContentType("application/json;charset=UTF-8");
        response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
        response.getWriter().write(JSONUtil.toJsonStr(Result.error(ResultCode.UNAUTHORIZED.getCode(), message)));
        return false;
    }

    @Override
    public void afterCompletion(HttpServletRequest request, HttpServletResponse response, Object handler, Exception ex) {
        // 请求完毕必须清理 ThreadLocal，防止线程池复用污染
        SecurityUserContext.clear();
    }
}
