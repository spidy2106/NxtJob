package com.jobs.job;

import com.jobs.job.repository.UserRepository;
import org.springframework.context.annotation.*;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.core.userdetails.*;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;

@Configuration
public class SecurityConfig {
    @Bean BCryptPasswordEncoder encoder() { return new BCryptPasswordEncoder(12); }

    @Bean UserDetailsService accounts(UserRepository users) {
        return email -> {
            var account = users.findByEmailIgnoreCase(email.trim())
                    .filter(u -> u.getPasswordHash()!=null && Boolean.TRUE.equals(u.getActive()))
                    .orElseThrow(() -> new UsernameNotFoundException("Invalid credentials"));
            return User.withUsername(account.getEmail()).password(account.getPasswordHash())
                    .roles("USER").build();
        };
    }

    @Bean SecurityFilterChain security(HttpSecurity http) throws Exception {
        return http.authorizeHttpRequests(auth -> auth
                .requestMatchers("/api/health","/api/options","/api/csrf","/api/register","/api/login","/api/google/login","/api/google/callback","/error").permitAll()
                .requestMatchers("/api/**").authenticated()
                .anyRequest().denyAll())
            .requestCache(cache -> cache.disable())
            .exceptionHandling(e -> e.authenticationEntryPoint((req,res,err) -> res.setStatus(401)))
            .formLogin(login -> login.loginProcessingUrl("/api/login").usernameParameter("email")
                .successHandler((req,res,auth) -> res.setStatus(204))
                .failureHandler((req,res,err) -> res.setStatus(401)))
            .logout(out -> out.logoutUrl("/api/logout").invalidateHttpSession(true)
                .deleteCookies("JSESSIONID").logoutSuccessHandler((req,res,auth) -> res.setStatus(204)))
            .build();
    }
}
