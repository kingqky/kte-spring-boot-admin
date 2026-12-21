package com.kte.basic;

import com.kte.basic.Account;
import com.kte.basic.AccountConfig;
import de.codecentric.boot.admin.server.config.AdminServerProperties;
import org.springframework.boot.actuate.trace.http.InMemoryHttpTraceRepository;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpStatus;
import org.springframework.security.config.annotation.authentication.builders.AuthenticationManagerBuilder;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.WebSecurityConfigurerAdapter;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.access.AccessDeniedHandler;
import org.springframework.security.web.authentication.SavedRequestAwareAuthenticationSuccessHandler;

import javax.annotation.Resource;

/**
 * @author EalenXie create on 2020/11/24 14:16
 */
@Configuration
public class SecurityConfig extends WebSecurityConfigurerAdapter {

    @Bean
    public InMemoryHttpTraceRepository inMemoryHttpTraceRepository() {
        return new InMemoryHttpTraceRepository();
    }

    @Resource
    private AccountConfig accountConfig;

    private final String adminContextPath;

    public SecurityConfig(AdminServerProperties adminServerProperties) {
        this.adminContextPath = adminServerProperties.getContextPath();
    }

    @Override
    protected void configure(HttpSecurity http) throws Exception {
        SavedRequestAwareAuthenticationSuccessHandler successHandler = new SavedRequestAwareAuthenticationSuccessHandler();
        successHandler.setTargetUrlParameter("redirectTo");
        http.authorizeRequests()
                .antMatchers(adminContextPath + "/assets/**").permitAll()
                .antMatchers(adminContextPath + "/actuator/**").permitAll()
                .antMatchers(adminContextPath + "/login").permitAll()
                .antMatchers("/instances/**/actuator/health").permitAll()
                .antMatchers("/instances/**/actuator/metrics/**").permitAll()
                .antMatchers("/instances/**/actuator/info").permitAll()
                .antMatchers("/instances/**/actuator/**").hasAnyRole("user")
                .anyRequest().authenticated()
                .and()
                .formLogin().loginPage(adminContextPath + "/login")
                .successHandler(successHandler)
                .and()
                .logout().logoutUrl(adminContextPath + "/logout")
                .and()
                .httpBasic().and()
                .csrf().disable()
                .exceptionHandling()
                .accessDeniedHandler(accessDeniedHandler())
        ;
    }

    @Bean
    public AccessDeniedHandler accessDeniedHandler() {
        return (httpServletRequest, response, e) -> {
            response.setStatus(HttpStatus.FORBIDDEN.value());
            response.setHeader("Content-Type", "application/json;charset=UTF-8");
            response.getWriter().write("{\"error\":\"no authorities\",\"error_description\":\"你无权限访问此功能\"}");
        };
    }

    @Override
    protected void configure(AuthenticationManagerBuilder auth) throws Exception {
        User.UserBuilder builder = User.builder().passwordEncoder(passwordEncoder()::encode);
        auth.userDetailsService(username -> {
            Account account = accountConfig.getAccounts().get(username);
            if (account == null) throw new UsernameNotFoundException("username : " + username + " not found");
            return builder.username(username).password(account.getPassword()).roles(account.getRoles()).build();
        }).passwordEncoder(passwordEncoder());
    }

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }
}