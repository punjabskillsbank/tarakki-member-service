package com.tarakki.member.filter;

import com.tarakki.common.security.PermissionCodes;
import com.tarakki.common.security.RoleCodes;
import com.tarakki.member.service.JwtService;
import com.tarakki.member.service.PlatformAuthorityService;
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
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;

import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class JwtAuthenticationFilterTest {

    @Mock
    private JwtService jwtService;

    @Mock
    private PlatformAuthorityService platformAuthorityService;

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
    void shouldPopulateSecurityContextWithMemberRoleWhenTokenIsValid() throws Exception {
        UUID memberId = UUID.randomUUID();
        request.addHeader("Authorization", "Bearer valid-token");
        when(jwtService.isTokenValid("valid-token")).thenReturn(true);
        when(jwtService.extractMemberId("valid-token")).thenReturn(memberId);
        when(platformAuthorityService.getAuthoritiesForMember(memberId))
                .thenReturn(List.of(new SimpleGrantedAuthority("ROLE_" + RoleCodes.PLATFORM_MEMBER)));

        jwtAuthenticationFilter.doFilter(request, response, filterChain);

        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        assertNotNull(authentication);
        assertEquals(memberId.toString(), authentication.getPrincipal());
        List<String> authorities = authentication.getAuthorities().stream()
                .map(GrantedAuthority::getAuthority)
                .toList();
        assertEquals(List.of("ROLE_" + RoleCodes.PLATFORM_MEMBER), authorities);
        verify(filterChain).doFilter(request, response);
        verify(platformAuthorityService).getAuthoritiesForMember(memberId);
    }

    @Test
    void shouldPopulateSecurityContextWithAdminRoleAndPermissions() throws Exception {
        UUID memberId = UUID.randomUUID();
        request.addHeader("Authorization", "Bearer admin-token");
        when(jwtService.isTokenValid("admin-token")).thenReturn(true);
        when(jwtService.extractMemberId("admin-token")).thenReturn(memberId);
        when(platformAuthorityService.getAuthoritiesForMember(memberId))
                .thenReturn(List.of(
                        new SimpleGrantedAuthority("ROLE_" + RoleCodes.PLATFORM_ADMIN),
                        new SimpleGrantedAuthority(PermissionCodes.CAN_LIST_ANY_MEMBER),
                        new SimpleGrantedAuthority(PermissionCodes.CAN_READ_ANY_MEMBER_PROFILE)));

        jwtAuthenticationFilter.doFilter(request, response, filterChain);

        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        assertNotNull(authentication);
        assertEquals(memberId.toString(), authentication.getPrincipal());
        List<String> authorities = authentication.getAuthorities().stream()
                .map(GrantedAuthority::getAuthority)
                .toList();
        assertEquals(3, authorities.size());
        assertTrue(authorities.contains("ROLE_" + RoleCodes.PLATFORM_ADMIN));
        assertTrue(authorities.contains(PermissionCodes.CAN_LIST_ANY_MEMBER));
        assertTrue(authorities.contains(PermissionCodes.CAN_READ_ANY_MEMBER_PROFILE));
        verify(filterChain).doFilter(request, response);
        verify(platformAuthorityService).getAuthoritiesForMember(memberId);
    }

    @Test
    void shouldPopulateSecurityContextWithEmptyAuthoritiesWhenServiceReturnsNone() throws Exception {
        UUID memberId = UUID.randomUUID();
        request.addHeader("Authorization", "Bearer legacy-token");
        when(jwtService.isTokenValid("legacy-token")).thenReturn(true);
        when(jwtService.extractMemberId("legacy-token")).thenReturn(memberId);
        when(platformAuthorityService.getAuthoritiesForMember(memberId)).thenReturn(List.of());

        jwtAuthenticationFilter.doFilter(request, response, filterChain);

        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        assertNotNull(authentication);
        assertEquals(memberId.toString(), authentication.getPrincipal());
        assertTrue(authentication.getAuthorities().isEmpty());
        verify(filterChain).doFilter(request, response);
        verify(platformAuthorityService).getAuthoritiesForMember(memberId);
    }

    @Test
    void shouldLeaveSecurityContextEmptyWhenHeaderIsAbsent() throws Exception {
        jwtAuthenticationFilter.doFilter(request, response, filterChain);

        assertNull(SecurityContextHolder.getContext().getAuthentication());
        verify(filterChain).doFilter(request, response);
        verifyNoInteractions(jwtService, platformAuthorityService);
    }

    @Test
    void shouldLeaveSecurityContextEmptyWhenTokenIsInvalid() throws Exception {
        request.addHeader("Authorization", "Bearer bad-token");
        when(jwtService.isTokenValid("bad-token")).thenReturn(false);

        jwtAuthenticationFilter.doFilter(request, response, filterChain);

        assertNull(SecurityContextHolder.getContext().getAuthentication());
        verify(filterChain).doFilter(request, response);
        verify(jwtService, never()).extractMemberId(anyString());
        verifyNoInteractions(platformAuthorityService);
    }

    @Test
    void shouldLeaveSecurityContextEmptyWhenHeaderIsMalformed() throws Exception {
        request.addHeader("Authorization", "NotBearer token");

        jwtAuthenticationFilter.doFilter(request, response, filterChain);

        assertNull(SecurityContextHolder.getContext().getAuthentication());
        verify(filterChain).doFilter(request, response);
        verifyNoInteractions(jwtService, platformAuthorityService);
    }
}
