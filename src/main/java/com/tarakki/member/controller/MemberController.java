package com.tarakki.member.controller;

import com.tarakki.common.audit.annotation.Auditable;
import com.tarakki.common.dto.MemberDTO;
import com.tarakki.member.dto.MemberRequestDTO;
import com.tarakki.member.dto.MemberSignupResponseDTO;
import com.tarakki.member.dto.MemberUpdateDTO;
import com.tarakki.member.entity.Member;
import com.tarakki.member.service.MemberService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/members")
@RequiredArgsConstructor
public class MemberController {

    private final MemberService memberService;

    @PostMapping
    public ResponseEntity<MemberSignupResponseDTO> createMember(@Valid @RequestBody MemberRequestDTO memberRequestDTO) {
        MemberSignupResponseDTO result = memberService.createMember(memberRequestDTO);
        return new ResponseEntity<>(result, HttpStatus.CREATED);
    }

    @PreAuthorize("@access.isSelf(#memberId) or hasAuthority(T(com.tarakki.common.security.PermissionCodes).CAN_READ_ANY_MEMBER_PROFILE)")
    @GetMapping("/{memberId}")
    public ResponseEntity<MemberDTO> getMemberDetailsByMemberId(@PathVariable UUID memberId) {
        MemberDTO memberDTO = memberService.getMemberDetailsByMemberId(memberId);
        return ResponseEntity.ok(memberDTO);
    }

    @GetMapping("/email/{email}")
    public ResponseEntity<MemberDTO> getMemberByEmail(@PathVariable String email) {
        MemberDTO result = memberService.getMemberByEmail(email);
        return ResponseEntity.ok(result);
    }

    @PreAuthorize("hasAuthority(T(com.tarakki.common.security.PermissionCodes).CAN_LIST_ANY_MEMBER)")
    @GetMapping
    public ResponseEntity<List<MemberDTO>> getAllMembers() {
        List<MemberDTO> members = memberService.getAllMembers();
        return ResponseEntity.ok(members);
    }

    @PreAuthorize("@access.isSelf(#memberId) or hasRole(T(com.tarakki.common.security.RoleCodes).PLATFORM_ADMIN)")
    @Auditable(eventName = "MEMBER_DELETED" , entityName = "MEMBER" , entityClass = Member.class , entityIdArgSpel = "#memberId")
    @DeleteMapping("/{memberId}")
    public ResponseEntity<String> deleteMember(@PathVariable UUID memberId) {
        memberService.deleteMember(memberId);
        return ResponseEntity.ok("Member deleted successfully with id: " + memberId);
    }

    @PreAuthorize("@access.isSelf(#memberId) or hasRole(T(com.tarakki.common.security.RoleCodes).PLATFORM_ADMIN)")
    @Auditable(eventName = "MEMBER_UPDATED" , entityName = "MEMBER" , entityClass = Member.class , entityIdArgSpel = "#memberId")
    @PatchMapping("/{memberId}")
    public ResponseEntity<MemberDTO> updateMemberByMemberId(@PathVariable UUID memberId, @Valid @RequestBody MemberUpdateDTO memberRequestDTO) {
        MemberDTO memberDTO = memberService.updateMemberByMemberId(memberId, memberRequestDTO);
        return new ResponseEntity<>(memberDTO, HttpStatus.OK);
    }
}
