package com.hotel.management.filter;

import com.hotel.management.utils.JwtUtils;
import io.jsonwebtoken.Claims;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.authentication.WebAuthenticationDetailsSource;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.Collections;

/**
 * JWT授权过滤器
 */
@Component
public class JwtAuthorizationFilter extends OncePerRequestFilter {

    private final JwtUtils jwtUtils;

    public JwtAuthorizationFilter(JwtUtils jwtUtils) {
        this.jwtUtils = jwtUtils;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain filterChain) throws ServletException, IOException {
        // 获取Authorization头
        String authorizationHeader = request.getHeader("Authorization");
        
        if (authorizationHeader != null && authorizationHeader.startsWith("Bearer ")) {
            // 提取token
            String token = authorizationHeader.substring(7);
            
            try {
                // 验证token
                if (jwtUtils.validateToken(token)) {
                    // 解析token获取用户信息
                    Claims claims = jwtUtils.parseToken(token);
                    Long userId = Long.parseLong(claims.get("userId").toString());
                    String username = claims.get("username").toString();
                    Integer role = Integer.parseInt(claims.get("role").toString());
                    
                    // 创建认证信息
                    UsernamePasswordAuthenticationToken authToken = new UsernamePasswordAuthenticationToken(
                            username,
                            null,
                            Collections.singletonList(new SimpleGrantedAuthority("ROLE_" + getRoleName(role)))
                    );
                    
                    // 设置认证详情
                    authToken.setDetails(new WebAuthenticationDetailsSource().buildDetails(request));
                    
                    // 设置安全上下文
                    SecurityContextHolder.getContext().setAuthentication(authToken);
                }
            } catch (Exception e) {
                // token无效，清除认证信息
                SecurityContextHolder.clearContext();
            }
        }
        
        // 继续过滤链
        filterChain.doFilter(request, response);
    }

    /**
     * 根据角色ID获取角色名称
     */
    private String getRoleName(Integer roleId) {
        switch (roleId) {
            case 1:
                return "ADMIN";
            case 2:
                return "GUEST";
            case 3:
                return "HOST";
            default:
                return "USER";
        }
    }
}