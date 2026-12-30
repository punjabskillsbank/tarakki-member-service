package com.tarakki.member.Service;

import com.tarakki.common.entity.Role;
import com.tarakki.common.security.PermissionCodes;
import com.tarakki.common.security.RoleCodes;
import com.tarakki.member.entity.Member;
import com.tarakki.member.repository.MemberRepository;
import com.tarakki.member.repository.RoleRepository;
import com.tarakki.member.serviceImpl.PlatformAuthorityServiceImpl;
import com.tarakki.member.util.MemberTestDataFactory;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.core.GrantedAuthority;

import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class PlatformAuthorityServiceTest {

    @Mock
    private MemberRepository memberRepository;

    @Mock
    private RoleRepository roleRepository;

    @InjectMocks
    private PlatformAuthorityServiceImpl platformAuthorityService;

    private Member member;
    private UUID memberId;

    @BeforeEach
    void setUp() {
        member = MemberTestDataFactory.createMemberEntity();
        memberId = member.getMemberId();
    }

    @Test
    void getAuthoritiesForMember_shouldReturnEmptyListWhenMemberNotFound() {
        when(memberRepository.findById(memberId)).thenReturn(Optional.empty());

        List<GrantedAuthority> result = platformAuthorityService.getAuthoritiesForMember(memberId);

        assertTrue(result.isEmpty());
        verify(memberRepository).findById(memberId);
        verifyNoInteractions(roleRepository);
    }

    @Test
    void getAuthoritiesForMember_shouldReturnDefaultPlatformMemberRoleWhenRoleIdIsNull() {
        member.setMemberRoleId(null);
        when(memberRepository.findById(memberId)).thenReturn(Optional.of(member));

        List<GrantedAuthority> result = platformAuthorityService.getAuthoritiesForMember(memberId);

        assertEquals(List.of("ROLE_" + RoleCodes.PLATFORM_MEMBER),
                result.stream().map(authority -> authority.getAuthority()).toList());
        verify(memberRepository).findById(memberId);
        verifyNoInteractions(roleRepository);
    }

    @Test
    void getAuthoritiesForMember_shouldReturnDefaultPlatformMemberRoleWhenRoleNotFound() {
        member.setMemberRoleId(99L);
        when(memberRepository.findById(memberId)).thenReturn(Optional.of(member));
        when(roleRepository.findByRoleId(99L)).thenReturn(Optional.empty());

        List<GrantedAuthority> result = platformAuthorityService.getAuthoritiesForMember(memberId);

        assertEquals(List.of("ROLE_" + RoleCodes.PLATFORM_MEMBER),
                result.stream().map(authority -> authority.getAuthority()).toList());
        verify(roleRepository).findByRoleId(99L);
        verify(roleRepository, never()).findPermissionNamesByRoleId(anyLong());
    }

    @Test
    void getAuthoritiesForMember_shouldReturnRoleAndDbPermissionsWhenRoleExists() {
        member.setMemberRoleId(1L);
        Role adminRole = new Role(1L, RoleCodes.PLATFORM_ADMIN, "Full administrative access", Set.of());
        when(memberRepository.findById(memberId)).thenReturn(Optional.of(member));
        when(roleRepository.findByRoleId(1L)).thenReturn(Optional.of(adminRole));
        when(roleRepository.findPermissionNamesByRoleId(1L))
                .thenReturn(List.of(PermissionCodes.CAN_READ_ANY_MEMBER_PROFILE, PermissionCodes.CAN_LIST_ANY_MEMBER));

        List<String> authorities = platformAuthorityService.getAuthoritiesForMember(memberId).stream()
                .map(authority -> authority.getAuthority())
                .toList();

        assertEquals(List.of(
                "ROLE_" + RoleCodes.PLATFORM_ADMIN,
                PermissionCodes.CAN_READ_ANY_MEMBER_PROFILE,
                PermissionCodes.CAN_LIST_ANY_MEMBER), authorities);
        verify(roleRepository).findByRoleId(1L);
        verify(roleRepository).findPermissionNamesByRoleId(1L);
    }
}
