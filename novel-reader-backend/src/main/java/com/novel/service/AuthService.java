package com.novel.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.novel.dto.LoginDTO;
import com.novel.dto.LoginVO;
import com.novel.dto.RegisterDTO;
import com.novel.dto.SocialLoginDTO;
import com.novel.dto.UserVO;
import com.novel.entity.SocialUser;
import com.novel.entity.User;
import com.novel.enums.UserRoleEnum;
import com.novel.exception.BusinessException;
import com.novel.mapper.SocialUserMapper;
import com.novel.mapper.UserMapper;
import com.novel.util.JwtUtil;
import com.novel.util.SecurityUtil;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.BeanUtils;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;

@Slf4j
@Service
@RequiredArgsConstructor
public class AuthService {
    
    private final UserMapper userMapper;
    private final SocialUserMapper socialUserMapper;
    private final PasswordEncoder passwordEncoder;
    private final AuthenticationManager authenticationManager;
    private final JwtUtil jwtUtil;
    
    @Transactional(rollbackFor = Exception.class)
    public void register(RegisterDTO dto) {
        if (dto.getPhone() == null && dto.getEmail() == null) {
            throw new BusinessException("手机号或邮箱至少填写一个");
        }
        
        LambdaQueryWrapper<User> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(User::getUsername, dto.getUsername());
        if (userMapper.exists(wrapper)) {
            throw new BusinessException("用户名已存在");
        }
        
        if (dto.getPhone() != null) {
            LambdaQueryWrapper<User> phoneWrapper = new LambdaQueryWrapper<>();
            phoneWrapper.eq(User::getPhone, dto.getPhone());
            if (userMapper.exists(phoneWrapper)) {
                throw new BusinessException("手机号已被注册");
            }
        }
        
        if (dto.getEmail() != null) {
            LambdaQueryWrapper<User> emailWrapper = new LambdaQueryWrapper<>();
            emailWrapper.eq(User::getEmail, dto.getEmail());
            if (userMapper.exists(emailWrapper)) {
                throw new BusinessException("邮箱已被注册");
            }
        }
        
        User user = new User();
        user.setUsername(dto.getUsername());
        user.setPassword(passwordEncoder.encode(dto.getPassword()));
        user.setNickname(dto.getUsername());
        user.setPhone(dto.getPhone());
        user.setEmail(dto.getEmail());
        user.setRole(UserRoleEnum.USER.getCode());
        user.setStatus(1);
        user.setDeleted(0);
        userMapper.insert(user);
        
        log.info("用户注册成功: {}", user.getUsername());
    }
    
    public LoginVO login(LoginDTO dto) {
        Authentication authentication = authenticationManager.authenticate(
                new UsernamePasswordAuthenticationToken(dto.getAccount(), dto.getPassword())
        );
        
        org.springframework.security.core.userdetails.User principal = 
                (org.springframework.security.core.userdetails.User) authentication.getPrincipal();
        
        User user = userMapper.selectOne(
                new LambdaQueryWrapper<User>().eq(User::getUsername, principal.getUsername())
        );
        
        user.setLastLoginTime(LocalDateTime.now());
        userMapper.updateById(user);
        
        String token = jwtUtil.generateToken(user.getId(), user.getUsername(), user.getRole());
        
        LoginVO vo = new LoginVO();
        vo.setToken(token);
        
        UserVO userVO = new UserVO();
        BeanUtils.copyProperties(user, userVO);
        vo.setUser(userVO);
        
        log.info("用户登录成功: {}", user.getUsername());
        return vo;
    }
    
    @Transactional(rollbackFor = Exception.class)
    public LoginVO socialLogin(SocialLoginDTO dto) {
        SocialUser socialUser = socialUserMapper.selectOne(
                new LambdaQueryWrapper<SocialUser>()
                        .eq(SocialUser::getSocialType, dto.getSocialType())
                        .eq(SocialUser::getSocialId, dto.getSocialId())
        );
        
        if (socialUser != null) {
            User user = userMapper.selectById(socialUser.getUserId());
            if (user != null && user.getStatus() == 1) {
                user.setLastLoginTime(LocalDateTime.now());
                userMapper.updateById(user);
                
                String token = jwtUtil.generateToken(user.getId(), user.getUsername(), user.getRole());
                
                LoginVO vo = new LoginVO();
                vo.setToken(token);
                
                UserVO userVO = new UserVO();
                BeanUtils.copyProperties(user, userVO);
                vo.setUser(userVO);
                
                return vo;
            }
        }
        
        String username = dto.getSocialType() + "_" + dto.getSocialId().substring(0, Math.min(10, dto.getSocialId().length()));
        User user = new User();
        user.setUsername(username);
        user.setPassword(passwordEncoder.encode(username + System.currentTimeMillis()));
        user.setNickname(dto.getSocialName() != null ? dto.getSocialName() : username);
        user.setAvatar(dto.getSocialAvatar());
        user.setRole(UserRoleEnum.USER.getCode());
        user.setStatus(1);
        user.setDeleted(0);
        userMapper.insert(user);
        
        SocialUser newSocialUser = new SocialUser();
        newSocialUser.setUserId(user.getId());
        newSocialUser.setSocialType(dto.getSocialType());
        newSocialUser.setSocialId(dto.getSocialId());
        newSocialUser.setSocialName(dto.getSocialName());
        newSocialUser.setSocialAvatar(dto.getSocialAvatar());
        newSocialUser.setAccessToken(dto.getAccessToken());
        newSocialUser.setDeleted(0);
        socialUserMapper.insert(newSocialUser);
        
        user.setLastLoginTime(LocalDateTime.now());
        userMapper.updateById(user);
        
        String token = jwtUtil.generateToken(user.getId(), user.getUsername(), user.getRole());
        
        LoginVO vo = new LoginVO();
        vo.setToken(token);
        
        UserVO userVO = new UserVO();
        BeanUtils.copyProperties(user, userVO);
        vo.setUser(userVO);
        
        log.info("第三方登录成功: {}, 类型: {}", user.getUsername(), dto.getSocialType());
        return vo;
    }
    
    public UserVO getCurrentUser() {
        Long userId = SecurityUtil.getCurrentUserId();
        if (userId == null) {
            throw new BusinessException("用户未登录");
        }
        
        User user = userMapper.selectById(userId);
        if (user == null) {
            throw new BusinessException("用户不存在");
        }
        
        UserVO vo = new UserVO();
        BeanUtils.copyProperties(user, vo);
        return vo;
    }
}
