package com.tarakki.member.serviceImpl;

import com.tarakki.common.dto.MemberDTO;
import com.tarakki.common.entity.Role;
import com.tarakki.common.security.CurrentMember;
import com.tarakki.common.security.RoleCodes;
import com.tarakki.member.dto.AuthPermissionsResponseDTO;
import com.tarakki.member.dto.LoginRequestDTO;
import com.tarakki.member.dto.LoginResponseDTO;
import com.tarakki.member.entity.Member;
import com.tarakki.member.exception.InvalidCredentialsException;
import com.tarakki.member.repository.MemberRepository;
import com.tarakki.member.repository.RoleRepository;
import com.tarakki.member.service.AuthService;
import com.tarakki.member.service.JwtService;
import lombok.RequiredArgsConstructor;
import org.modelmapper.ModelMapper;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import com.tarakki.common.config.MapperConfig;

import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class AuthServiceImpl implements AuthService {

    private static final String ROLE_PREFIX = "ROLE_";

    private final MemberRepository memberRepository;
    private final RoleRepository roleRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;
    private final ModelMapper modelMapper;

    @Value("${jwt.expiration-ms}")
    private long expirationMs;

    @Override
    public LoginResponseDTO login(LoginRequestDTO loginRequestDTO) {
        Member member = memberRepository.findByEmail(loginRequestDTO.getEmail())
                .orElseThrow(InvalidCredentialsException::new);

        if (!passwordEncoder.matches(loginRequestDTO.getPassword(), member.getPasswordHash())) {
            throw new InvalidCredentialsException();
        }

        String platformRole = resolvePlatformRole(member);
        String token = jwtService.generateToken(member, platformRole);
        MemberDTO memberDTO = modelMapper.map(member, MemberDTO.class);

        return new LoginResponseDTO(token, "Bearer", expirationMs / 1000, memberDTO);
    }

    @Override
    public AuthPermissionsResponseDTO getCurrentMemberPermissions() {
        UUID memberId = CurrentMember.require();
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();

        String platformRole = authentication.getAuthorities().stream()
                .map(GrantedAuthority::getAuthority)
                .filter(authority -> authority.startsWith(ROLE_PREFIX))
                .map(authority -> authority.substring(ROLE_PREFIX.length()))
                .findFirst()
                .orElse(RoleCodes.PLATFORM_MEMBER);

        List<String> permissions = authentication.getAuthorities().stream()
                .map(GrantedAuthority::getAuthority)
                .filter(authority -> !authority.startsWith(ROLE_PREFIX))
                .sorted()
                .toList();

        return new AuthPermissionsResponseDTO(memberId, platformRole, permissions);
    }

    private String resolvePlatformRole(Member member) {
        if (member.getMemberRoleId() == null) {
            return RoleCodes.PLATFORM_MEMBER;
        }
        return roleRepository.findByRoleId(member.getMemberRoleId())
                .map(Role::getRoleName)
                .orElse(RoleCodes.PLATFORM_MEMBER);
    }
}
