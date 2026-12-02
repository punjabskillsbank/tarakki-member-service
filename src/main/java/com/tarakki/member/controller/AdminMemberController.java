package com.tarakki.member.controller;

import com.tarakki.member.dto.PlatformRoleResponseDTO;
import com.tarakki.member.dto.PlatformRoleUpdateDTO;
import com.tarakki.member.service.MemberService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

@RestController
@RequestMapping("/api/admin/members")
@RequiredArgsConstructor
public class AdminMemberController {

    private final MemberService memberService;

    @PreAuthorize("hasRole(T(com.tarakki.common.security.RoleCodes).PLATFORM_ADMIN)")
    @PatchMapping("/{memberId}/platform-role")
    public ResponseEntity<PlatformRoleResponseDTO> updatePlatformRole(
            @PathVariable UUID memberId,
            @Valid @RequestBody PlatformRoleUpdateDTO platformRoleUpdateDTO) {
        PlatformRoleResponseDTO result = memberService.updateMemberPlatformRole(memberId, platformRoleUpdateDTO);
        return new ResponseEntity<>(result, HttpStatus.OK);
    }
}
