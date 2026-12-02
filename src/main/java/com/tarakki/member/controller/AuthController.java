package com.tarakki.member.controller;

import com.tarakki.common.dto.MemberDTO;
import com.tarakki.common.security.RoleCodes;
import com.tarakki.member.dto.AuthPermissionsResponseDTO;
import com.tarakki.member.dto.LoginRequestDTO;
import com.tarakki.member.dto.LoginResponseDTO;
import com.tarakki.member.service.AuthService;
import com.tarakki.member.service.MemberService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/auth")
@RequiredArgsConstructor
public class AuthController {

    private static final String ROLE_PREFIX = "ROLE_";

    private final AuthService authService;
    private final MemberService memberService;

    @PostMapping("/login")
    public ResponseEntity<LoginResponseDTO> login(@Valid @RequestBody LoginRequestDTO loginRequestDTO) {
        LoginResponseDTO result = authService.login(loginRequestDTO);
        return new ResponseEntity<>(result, HttpStatus.OK);
    }

    @PreAuthorize("isAuthenticated()")
    @GetMapping("/me")
    public ResponseEntity<MemberDTO> getCurrentMember(Authentication authentication) {
        MemberDTO result = memberService.getMemberDetailsByMemberId(UUID.fromString(authentication.getName()));
        return new ResponseEntity<>(result, HttpStatus.OK);
    }

    @PreAuthorize("isAuthenticated()")
    @GetMapping("/me/permissions")
    public ResponseEntity<AuthPermissionsResponseDTO> getCurrentMemberPermissions(Authentication authentication) {
        UUID memberId = UUID.fromString(authentication.getName());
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

        return new ResponseEntity<>(
                new AuthPermissionsResponseDTO(memberId, platformRole, permissions),
                HttpStatus.OK);
    }
}
