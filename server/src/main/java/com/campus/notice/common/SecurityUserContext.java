package com.campus.notice.common;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 当前请求用户上下文 (ThreadLocal 隔离)
 */
public class SecurityUserContext {

    private static final ThreadLocal<LoginUser> CONTEXT = new ThreadLocal<>();

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class LoginUser {
        private Long userId;
        private Long schoolId;
        private String username;
        private String realName;
        private String role; // SUPER_ADMIN / SCHOOL_ADMIN / TEACHER
    }

    public static void set(LoginUser user) {
        CONTEXT.set(user);
    }

    public static LoginUser get() {
        return CONTEXT.get();
    }

    public static Long getUserId() {
        LoginUser u = CONTEXT.get();
        return u != null ? u.getUserId() : null;
    }

    public static Long getSchoolId() {
        LoginUser u = CONTEXT.get();
        return u != null ? u.getSchoolId() : null;
    }

    public static String getRole() {
        LoginUser u = CONTEXT.get();
        return u != null ? u.getRole() : null;
    }

    public static boolean isSuperAdmin() {
        return "SUPER_ADMIN".equalsIgnoreCase(getRole());
    }

    public static boolean isSchoolAdmin() {
        return "SCHOOL_ADMIN".equalsIgnoreCase(getRole());
    }

    public static void clear() {
        CONTEXT.remove();
    }
}
