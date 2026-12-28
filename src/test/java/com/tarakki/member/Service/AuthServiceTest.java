package com.tarakki.member.Service;

import com.tarakki.common.dto.MemberDTO;
import com.tarakki.common.entity.Role;
import com.tarakki.common.security.PermissionCodes;
import com.tarakki.common.security.RoleCodes;
import com.tarakki.member.dto.AuthPermissionsResponseDTO;
import com.tarakki.member.dto.LoginRequestDTO;
import com.tarakki.member.dto.LoginResponseDTO;
import com.tarakki.member.entity.Member;
import com.tarakki.member.exception.InvalidCredentialsException;
import com.tarakki.member.repository.MemberRepository;
import com.tarakki.member.repository.RoleRepository;
import com.tarakki.member.service.JwtService;
import com.tarakki.member.serviceImpl.AuthServiceImpl;
import com.tarakki.member.util.MemberTestDataFactory;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.modelmapper.ModelMapper;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.authentication.AuthenticationCredentialsNotFoundException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static com.tarakki.common.security.RoleCodes.PLATFORM_ADMIN;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AuthServiceTest {

    @Mock
    private MemberRepository memberRepository;

    @Mock
    private RoleRepository roleRepository;

    @Mock
    private PasswordEncoder passwordEncoder;

    @Mock
    private JwtService jwtService;

    @Mock
    private ModelMapper modelMapper;

    @InjectMocks
    private AuthServiceImpl authService;

    private LoginRequestDTO loginRequestDTO;
    private Member member;
    private MemberDTO memberDTO;

    @BeforeEach
    void setUp() {
        SecurityContextHolder.clearContext();
        loginRequestDTO = MemberTestDataFactory.createLoginRequestDTO();
        member = MemberTestDataFactory.createMemberEntity();
        memberDTO = MemberTestDataFactory.createMemberDTO();
        ReflectionTestUtils.setField(authService, "expirationMs", 3600000L);
    }

    @AfterEach
    void tearDown() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void login_shouldGenerateTokenWithPlatformMemberRoleWhenMemberRoleIdIsNull() {
        member.setMemberRoleId(null);
        when(memberRepository.findByEmail(loginRequestDTO.getEmail())).thenReturn(Optional.of(member));
        when(passwordEncoder.matches(loginRequestDTO.getPassword(), member.getPasswordHash())).thenReturn(true);
        when(jwtService.generateToken(member, "PLATFORM_MEMBER")).thenReturn("mock-jwt-token");
        when(modelMapper.map(member, MemberDTO.class)).thenReturn(memberDTO);

        LoginResponseDTO result = authService.login(loginRequestDTO);

        assertNotNull(result);
        assertEquals("mock-jwt-token", result.getToken());
        assertEquals("Bearer", result.getTokenType());
        assertEquals(3600L, result.getExpiresIn());
        assertEquals(memberDTO.getEmail(), result.getMember().getEmail());

        verify(memberRepository).findByEmail(loginRequestDTO.getEmail());
        verify(passwordEncoder).matches(loginRequestDTO.getPassword(), member.getPasswordHash());
        verify(roleRepository, never()).findByRoleId(any());
        verify(jwtService).generateToken(member, "PLATFORM_MEMBER");
        verify(modelMapper).map(member, MemberDTO.class);
    }

    @Test
    void login_shouldGenerateTokenWithPlatformAdminRoleWhenMemberRoleIdMapsToAdmin() {
        member.setMemberRoleId(1L);
        Role adminRole = MemberTestDataFactory.createAdminRole();
        when(memberRepository.findByEmail(loginRequestDTO.getEmail())).thenReturn(Optional.of(member));
        when(passwordEncoder.matches(loginRequestDTO.getPassword(), member.getPasswordHash())).thenReturn(true);
        when(roleRepository.findByRoleId(1L)).thenReturn(Optional.of(adminRole));
        when(jwtService.generateToken(member, "PLATFORM_ADMIN")).thenReturn("admin-jwt-token");
        when(modelMapper.map(member, MemberDTO.class)).thenReturn(memberDTO);

        LoginResponseDTO result = authService.login(loginRequestDTO);

        assertNotNull(result);
        assertEquals("admin-jwt-token", result.getToken());

        verify(roleRepository).findByRoleId(1L);
        verify(jwtService).generateToken(member, "PLATFORM_ADMIN");
        verify(modelMapper).map(member, MemberDTO.class);
    }

    @Test
    void login_shouldDefaultToPlatformMemberWhenRoleIdNotFoundInRepository() {
        member.setMemberRoleId(99L);
        when(memberRepository.findByEmail(loginRequestDTO.getEmail())).thenReturn(Optional.of(member));
        when(passwordEncoder.matches(loginRequestDTO.getPassword(), member.getPasswordHash())).thenReturn(true);
        when(roleRepository.findByRoleId(99L)).thenReturn(Optional.empty());
        when(jwtService.generateToken(member, "PLATFORM_MEMBER")).thenReturn("mock-jwt-token");
        when(modelMapper.map(member, MemberDTO.class)).thenReturn(memberDTO);

        LoginResponseDTO result = authService.login(loginRequestDTO);

        assertNotNull(result);
        assertEquals("mock-jwt-token", result.getToken());

        verify(roleRepository).findByRoleId(99L);
        verify(jwtService).generateToken(member, "PLATFORM_MEMBER");
        verify(modelMapper).map(member, MemberDTO.class);
    }

    @Test
    void login_shouldThrowInvalidCredentialsWhenEmailNotFound() {
        when(memberRepository.findByEmail(loginRequestDTO.getEmail())).thenReturn(Optional.empty());

        assertThrows(InvalidCredentialsException.class, () -> authService.login(loginRequestDTO));

        verify(memberRepository).findByEmail(loginRequestDTO.getEmail());
        verify(passwordEncoder, never()).matches(anyString(), anyString());
        verify(jwtService, never()).generateToken(any(), anyString());
    }

    @Test
    void login_shouldThrowInvalidCredentialsWhenPasswordDoesNotMatch() {
        when(memberRepository.findByEmail(loginRequestDTO.getEmail())).thenReturn(Optional.of(member));
        when(passwordEncoder.matches(loginRequestDTO.getPassword(), member.getPasswordHash())).thenReturn(false);

        assertThrows(InvalidCredentialsException.class, () -> authService.login(loginRequestDTO));

        verify(memberRepository).findByEmail(loginRequestDTO.getEmail());
        verify(passwordEncoder).matches(loginRequestDTO.getPassword(), member.getPasswordHash());
        verify(jwtService, never()).generateToken(any(), anyString());
    }

    @Test
    void getCurrentMemberPermissions_shouldReturnRoleAndSortedPermissions() {
        UUID memberId = member.getMemberId();
        SecurityContextHolder.getContext().setAuthentication(new UsernamePasswordAuthenticationToken(
                memberId.toString(),
                null,
                List.of(
                        new SimpleGrantedAuthority("ROLE_" + RoleCodes.PLATFORM_ADMIN),
                        new SimpleGrantedAuthority(PermissionCodes.CAN_READ_ANY_MEMBER_PROFILE),
                        new SimpleGrantedAuthority(PermissionCodes.CAN_LIST_ANY_MEMBER))));

        AuthPermissionsResponseDTO result = authService.getCurrentMemberPermissions();

        assertEquals(memberId, result.getMemberId());
        assertEquals(RoleCodes.PLATFORM_ADMIN, result.getPlatformRole());
        assertEquals(
                List.of(PermissionCodes.CAN_LIST_ANY_MEMBER, PermissionCodes.CAN_READ_ANY_MEMBER_PROFILE),
                result.getPermissions());
    }

    @Test
    void getCurrentMemberPermissions_shouldDefaultToPlatformMemberWhenNoRoleAuthorityPresent() {
        UUID memberId = member.getMemberId();
        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken(memberId.toString(), null, List.of()));

        AuthPermissionsResponseDTO result = authService.getCurrentMemberPermissions();

        assertEquals(memberId, result.getMemberId());
        assertEquals(RoleCodes.PLATFORM_MEMBER, result.getPlatformRole());
        assertTrue(result.getPermissions().isEmpty());
    }

    @Test
    void getCurrentMemberPermissions_shouldThrowWhenUnauthenticated() {
        assertThrows(AuthenticationCredentialsNotFoundException.class,
                () -> authService.getCurrentMemberPermissions());
    }
}

