package com.tarakki.member.filter;

import com.tarakki.member.service.JwtService;
import jakarta.servlet.FilterChain;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;

import java.util.Collection;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class JwtAuthenticationFilterTest {

    @Mock
    private JwtService jwtService;

    @Mock
    private FilterChain filterChain;

    @InjectMocks
    private JwtAuthenticationFilter jwtAuthenticationFilter;

    private MockHttpServletRequest request;
    private MockHttpServletResponse response;

    @BeforeEach
    void setUp() {
        request = new MockHttpServletRequest();
        response = new MockHttpServletResponse();
        SecurityContextHolder.clearContext();
    }

    @Test
    void shouldPopulateSecurityContextWhenTokenIsValid() throws Exception {
        UUID memberId = UUID.randomUUID();
        request.addHeader("Authorization", "Bearer valid-token");
        when(jwtService.isTokenValid("valid-token")).thenReturn(true);
        when(jwtService.extractMemberId("valid-token")).thenReturn(memberId);
        when(jwtService.extractPlatformRole("valid-token")).thenReturn("PLATFORM_MEMBER");

        jwtAuthenticationFilter.doFilter(request, response, filterChain);

        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        assertNotNull(authentication);
        assertEquals(memberId.toString(), authentication.getPrincipal());
        Collection<? extends GrantedAuthority> authorities = authentication.getAuthorities();
        assertEquals(1, authorities.size());
        assertEquals("ROLE_PLATFORM_MEMBER", authorities.iterator().next().getAuthority());
        verify(filterChain).doFilter(request, response);
        verify(jwtService).extractPlatformRole("valid-token");
    }

    @Test
    void shouldPopulateSecurityContextWithAdminRole() throws Exception {
        UUID memberId = UUID.randomUUID();
        request.addHeader("Authorization", "Bearer admin-token");
        when(jwtService.isTokenValid("admin-token")).thenReturn(true);
        when(jwtService.extractMemberId("admin-token")).thenReturn(memberId);
        when(jwtService.extractPlatformRole("admin-token")).thenReturn("PLATFORM_ADMIN");

        jwtAuthenticationFilter.doFilter(request, response, filterChain);

        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        assertNotNull(authentication);
        assertEquals(memberId.toString(), authentication.getPrincipal());
        Collection<? extends GrantedAuthority> authorities = authentication.getAuthorities();
        assertEquals(1, authorities.size());
        assertEquals("ROLE_PLATFORM_ADMIN", authorities.iterator().next().getAuthority());
        verify(filterChain).doFilter(request, response);
        verify(jwtService).extractPlatformRole("admin-token");
    }

    @Test
    void shouldPopulateSecurityContextWithEmptyAuthoritiesWhenPlatformRoleIsNull() throws Exception {
        UUID memberId = UUID.randomUUID();
        request.addHeader("Authorization", "Bearer legacy-token");
        when(jwtService.isTokenValid("legacy-token")).thenReturn(true);
        when(jwtService.extractMemberId("legacy-token")).thenReturn(memberId);
        when(jwtService.extractPlatformRole("legacy-token")).thenReturn(null);

        jwtAuthenticationFilter.doFilter(request, response, filterChain);

        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        assertNotNull(authentication);
        assertEquals(memberId.toString(), authentication.getPrincipal());
        assertTrue(authentication.getAuthorities().isEmpty());
        verify(filterChain).doFilter(request, response);
        verify(jwtService).extractPlatformRole("legacy-token");
    }

    @Test
    void shouldLeaveSecurityContextEmptyWhenHeaderIsAbsent() throws Exception {
        jwtAuthenticationFilter.doFilter(request, response, filterChain);

        assertNull(SecurityContextHolder.getContext().getAuthentication());
        verify(filterChain).doFilter(request, response);
        verifyNoInteractions(jwtService);
    }

    @Test
    void shouldLeaveSecurityContextEmptyWhenTokenIsInvalid() throws Exception {
        request.addHeader("Authorization", "Bearer bad-token");
        when(jwtService.isTokenValid("bad-token")).thenReturn(false);

        jwtAuthenticationFilter.doFilter(request, response, filterChain);

        assertNull(SecurityContextHolder.getContext().getAuthentication());
        verify(filterChain).doFilter(request, response);
        verify(jwtService, never()).extractMemberId(anyString());
        verify(jwtService, never()).extractPlatformRole(anyString());
    }

    @Test
    void shouldLeaveSecurityContextEmptyWhenHeaderIsMalformed() throws Exception {
        request.addHeader("Authorization", "NotBearer token");

        jwtAuthenticationFilter.doFilter(request, response, filterChain);

        assertNull(SecurityContextHolder.getContext().getAuthentication());
        verify(filterChain).doFilter(request, response);
        verifyNoInteractions(jwtService);
    }
}

