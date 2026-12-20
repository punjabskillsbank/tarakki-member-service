package com.tarakki.member.serviceImpl;

import com.tarakki.common.entity.Role;
import com.tarakki.common.security.RoleCodes;
import com.tarakki.member.entity.Member;
import com.tarakki.member.repository.MemberRepository;
import com.tarakki.member.repository.RoleRepository;
import com.tarakki.member.service.PlatformAuthorityService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class PlatformAuthorityServiceImpl implements PlatformAuthorityService {

    private static final String ROLE_PREFIX = "ROLE_";

    private final MemberRepository memberRepository;
    private final RoleRepository roleRepository;

    @Override
    public List<GrantedAuthority> getAuthoritiesForMember(UUID memberId) {
        Optional<Member> memberOptional = memberRepository.findById(memberId);
        if (memberOptional.isEmpty()) {
            return List.of();
        }

        Long memberRoleId = memberOptional.get().getMemberRoleId();
        if (memberRoleId == null) {
            return List.of(new SimpleGrantedAuthority(ROLE_PREFIX + RoleCodes.PLATFORM_MEMBER));
        }

        Optional<Role> roleOptional = roleRepository.findByRoleId(memberRoleId);
        if (roleOptional.isEmpty()) {
            return List.of(new SimpleGrantedAuthority(ROLE_PREFIX + RoleCodes.PLATFORM_MEMBER));
        }

        List<GrantedAuthority> authorities = new ArrayList<>();
        authorities.add(new SimpleGrantedAuthority(ROLE_PREFIX + roleOptional.get().getRoleName()));

        List<String> permissionNames = roleRepository.findPermissionNamesByRoleId(memberRoleId);
        for (String permissionName : permissionNames) {
            authorities.add(new SimpleGrantedAuthority(permissionName));
        }

        return authorities;
    }
}
