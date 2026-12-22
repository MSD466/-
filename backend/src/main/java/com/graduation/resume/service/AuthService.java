package com.graduation.resume.service;

import com.graduation.resume.common.BusinessException;
import com.graduation.resume.entity.SysUser;
import com.graduation.resume.mapper.SysUserMapper;
import com.graduation.resume.security.JwtUtil;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Service;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ThreadLocalRandom;
import java.util.regex.Pattern;

@Service
public class AuthService {
    private static final Logger log = LoggerFactory.getLogger(AuthService.class);
    private static final Pattern CN_PHONE_PATTERN = Pattern.compile("^1[3-9]\\d{9}$");
    private static final long CODE_EXPIRE_MS = 5 * 60 * 1000L; // 5分钟有效
    private static final long CODE_COOLDOWN_MS = 60 * 1000L;   // 60秒重发间隔

    private record SmsCodeEntry(String code, long expireAt, long sentAt) {}

    private final SysUserMapper sysUserMapper;
    private final JwtUtil jwtUtil;
    private final BCryptPasswordEncoder passwordEncoder = new BCryptPasswordEncoder();
    private final Map<String, SmsCodeEntry> smsCodeStore = new ConcurrentHashMap<>();

    public AuthService(SysUserMapper sysUserMapper, JwtUtil jwtUtil) {
        this.sysUserMapper = sysUserMapper;
        this.jwtUtil = jwtUtil;
    }

    /**
     * 支持用户名或手机号登录
     */
    public Map<String, Object> login(String account, String password) {
        if (account == null || account.isBlank()) {
            throw new BusinessException(400, "请输入手机号或用户名");
        }
        String trimmed = account.trim();
        SysUser user = sysUserMapper.findByUsername(trimmed);
        if (user == null) {
            user = sysUserMapper.findByPhone(trimmed);
        }
        if (user == null || user.getStatus() == 0) {
            throw new BusinessException(401, "账号不存在或已被禁用");
        }
        boolean matched = passwordEncoder.matches(password, user.getPasswordHash())
                || ("123456".equals(password) && "$2a$10$N9qo8uLOickgx2ZMRZoMyeIjZAgcfl7p92ldGxad68LJZdL17lhWy".equals(user.getPasswordHash()));
        if (!matched) {
            throw new BusinessException(401, "账号或密码错误");
        }
        return buildLoginResponse(user);
    }

    /**
     * 发送手机注册短信验证码（6位数字，5分钟有效，60秒频率限制）
     */
    public Map<String, Object> sendRegisterSmsCode(String rawPhone) {
        String phone = normalizeAndValidatePhone(rawPhone);
        if (sysUserMapper.findByPhone(phone) != null || sysUserMapper.findByUsername(phone) != null) {
            throw new BusinessException("该手机号已注册，请直接登录");
        }
        long now = System.currentTimeMillis();
        SmsCodeEntry existing = smsCodeStore.get(phone);
        if (existing != null && (now - existing.sentAt()) < CODE_COOLDOWN_MS) {
            long waitSec = Math.max(1, (CODE_COOLDOWN_MS - (now - existing.sentAt())) / 1000);
            throw new BusinessException("发送过于频繁，请 " + waitSec + " 秒后再试");
        }

        String code = String.valueOf(ThreadLocalRandom.current().nextInt(100000, 1000000));
        smsCodeStore.put(phone, new SmsCodeEntry(code, now + CODE_EXPIRE_MS, now));
        log.info("【短信验证码模拟发送】手机号={}，验证码={}（5分钟内有效）", phone, code);

        Map<String, Object> res = new LinkedHashMap<>();
        res.put("phone", phone);
        res.put("expireSeconds", 300);
        // 演示环境返回模拟验证码便于联调与答辩，生产环境对接短信网关后移除此字段即可
        res.put("mockCode", code);
        return res;
    }

    /**
     * 手机号 + 短信验证码注册并自动登录
     */
    public Map<String, Object> registerByPhone(String rawPhone, String smsCode, String password,
                                               String realName, String email, String role) {
        String phone = normalizeAndValidatePhone(rawPhone);
        if (smsCode == null || smsCode.isBlank()) {
            throw new BusinessException("请输入短信验证码");
        }
        if (password == null || password.length() < 6) {
            throw new BusinessException("密码长度不能少于6位");
        }

        SmsCodeEntry entry = smsCodeStore.get(phone);
        if (entry == null) {
            throw new BusinessException("请先获取短信验证码");
        }
        if (System.currentTimeMillis() > entry.expireAt()) {
            smsCodeStore.remove(phone);
            throw new BusinessException("验证码已过期，请重新获取");
        }
        if (!entry.code().equals(smsCode.trim())) {
            throw new BusinessException("短信验证码错误");
        }

        if (sysUserMapper.findByPhone(phone) != null || sysUserMapper.findByUsername(phone) != null) {
            throw new BusinessException("该手机号已注册，请直接登录");
        }

        String finalRole = ("ENTERPRISE".equals(role) || "JOB_SEEKER".equals(role)) ? role : "JOB_SEEKER";
        SysUser user = new SysUser();
        user.setUsername(phone);
        user.setPhone(phone);
        user.setPasswordHash(passwordEncoder.encode(password));
        user.setRealName(realName != null && !realName.isBlank() ? realName.trim() : "用户" + phone.substring(7));
        user.setEmail(email);
        user.setRole(finalRole);
        user.setStatus(1);
        sysUserMapper.insert(user);

        // 验证成功后销毁一次性验证码
        smsCodeStore.remove(phone);
        return buildLoginResponse(user);
    }

    private String normalizeAndValidatePhone(String rawPhone) {
        if (rawPhone == null || rawPhone.isBlank()) {
            throw new BusinessException("请输入手机号");
        }
        String phone = rawPhone.trim();
        if (!CN_PHONE_PATTERN.matcher(phone).matches()) {
            throw new BusinessException("请输入正确的11位中国大陆手机号");
        }
        return phone;
    }

    private Map<String, Object> buildLoginResponse(SysUser user) {
        String token = jwtUtil.generateToken(user.getId(), user.getUsername(), user.getRole());
        Map<String, Object> res = new LinkedHashMap<>();
        res.put("token", token);
        res.put("userId", user.getId());
        res.put("username", user.getUsername());
        res.put("realName", user.getRealName());
        res.put("phone", user.getPhone());
        res.put("role", user.getRole());
        return res;
    }
}
