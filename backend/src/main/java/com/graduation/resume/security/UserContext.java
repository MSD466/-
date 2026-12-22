package com.graduation.resume.security;

public class UserContext {
    private static final ThreadLocal<LoginUser> HOLDER = new ThreadLocal<>();

    public static class LoginUser {
        private final Long userId;
        private final String username;
        private final String role;

        public LoginUser(Long userId, String username, String role) {
            this.userId = userId;
            this.username = username;
            this.role = role;
        }

        public Long getUserId() { return userId; }
        public String getUsername() { return username; }
        public String getRole() { return role; }
    }

    public static void set(LoginUser user) {
        HOLDER.set(user);
    }

    public static LoginUser get() {
        return HOLDER.get();
    }

    public static Long getUserId() {
        LoginUser u = HOLDER.get();
        return u != null ? u.getUserId() : null;
    }

    public static String getRole() {
        LoginUser u = HOLDER.get();
        return u != null ? u.getRole() : null;
    }

    public static void clear() {
        HOLDER.remove();
    }
}
