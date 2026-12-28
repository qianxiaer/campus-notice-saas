package com.campus.notice.common;

import cn.hutool.core.date.DateField;
import cn.hutool.core.date.DateTime;
import cn.hutool.jwt.JWT;
import cn.hutool.jwt.JWTPayload;
import cn.hutool.jwt.JWTUtil;

import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Map;

/**
 * JWT Token 生成与验证工具类
 */
public class JwtUtil {

    private static final byte[] SECRET_KEY = "CampusNoticeSecretKey2026SaaSIndustrial".getBytes(StandardCharsets.UTF_8);
    private static final int EXPIRE_DAYS = 1;

    /**
     * 生成 JWT Token
     */
    public static String createToken(SecurityUserContext.LoginUser user) {
        DateTime now = DateTime.now();
        DateTime exp = now.offsetNew(DateField.DAY_OF_YEAR, EXPIRE_DAYS);

        Map<String, Object> payload = new HashMap<>();
        payload.put(JWTPayload.ISSUED_AT, now);
        payload.put(JWTPayload.EXPIRES_AT, exp);
        payload.put("userId", user.getUserId());
        payload.put("schoolId", user.getSchoolId());
        payload.put("username", user.getUsername());
        payload.put("realName", user.getRealName());
        payload.put("role", user.getRole());

        return JWTUtil.createToken(payload, SECRET_KEY);
    }

    /**
     * 校验并解析 Token 为当前用户信息
     */
    public static SecurityUserContext.LoginUser parseToken(String token) {
        if (token == null || token.isBlank()) {
            return null;
        }

        try {
            if (!JWTUtil.verify(token, SECRET_KEY)) {
                return null;
            }

            JWT jwt = JWTUtil.parseToken(token);
            // 校验签名与过期时间（exp）
            if (!jwt.setKey(SECRET_KEY).validate(0)) {
                return null;
            }

            JWTPayload payload = jwt.getPayload();

            Long userId = Long.valueOf(payload.getClaim("userId").toString());
            Long schoolId = Long.valueOf(payload.getClaim("schoolId").toString());
            String username = (String) payload.getClaim("username");
            String realName = (String) payload.getClaim("realName");
            String role = (String) payload.getClaim("role");

            return SecurityUserContext.LoginUser.builder()
                    .userId(userId)
                    .schoolId(schoolId)
                    .username(username)
                    .realName(realName)
                    .role(role)
                    .build();
        } catch (Exception e) {
            return null;
        }
    }
}
