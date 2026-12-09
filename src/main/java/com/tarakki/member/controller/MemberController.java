package com.tarakki.member.controller;

import com.tarakki.common.audit.annotation.Auditable;
import com.tarakki.common.dto.MemberDTO;
import com.tarakki.common.security.PermissionCodes;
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

    @PreAuthorize("@access.isSelf(#memberId) or hasAuthority('" + PermissionCodes.CAN_READ_ANY_MEMBER_PROFILE + "')")
    @GetMapping("/{memberId}")
    public ResponseEntity<MemberDTO> getMemberDetailsByMemberId(@PathVariable UUID memberId) {
        MemberDTO memberDTO = memberService.getMemberDetailsByMemberId(memberId);
        return new ResponseEntity<>(memberDTO, HttpStatus.OK);
    }

    @GetMapping("/email/{email}")
    public ResponseEntity<MemberDTO> getMemberByEmail(@PathVariable String email) {
        MemberDTO result = memberService.getMemberByEmail(email);
        return new ResponseEntity<>(result, HttpStatus.OK);
    }

    @PreAuthorize("hasAuthority('" + PermissionCodes.CAN_LIST_ANY_MEMBER + "')")
    @GetMapping
    public ResponseEntity<List<MemberDTO>> getAllMembers() {
        List<MemberDTO> members = memberService.getAllMembers();
        return new ResponseEntity<>(members, HttpStatus.OK);
    }

    @PreAuthorize("@access.isSelf(#memberId) or hasAuthority('CAN_DELETE_MEMBER')")
    @Auditable(eventName = "MEMBER_DELETED" , entityName = "MEMBER" , entityClass = Member.class , entityIdArgSpel = "#memberId")
    @DeleteMapping("/{memberId}")
    public ResponseEntity<String> deleteMember(@PathVariable UUID memberId) {
        memberService.deleteMember(memberId);
        return new ResponseEntity<>("Member deleted successfully with id: " + memberId, HttpStatus.OK);
    }

    @PreAuthorize("@access.isSelf(#memberId) or hasAuthority('CAN_UPDATE_MEMBER')")
    @Auditable(eventName = "MEMBER_UPDATED" , entityName = "MEMBER" , entityClass = Member.class , entityIdArgSpel = "#memberId")
    @PatchMapping("/{memberId}")
    public ResponseEntity<MemberDTO> updateMemberByMemberId(@PathVariable UUID memberId, @Valid @RequestBody MemberUpdateDTO memberRequestDTO) {
        MemberDTO memberDTO = memberService.updateMemberByMemberId(memberId, memberRequestDTO);
        return new ResponseEntity<>(memberDTO, HttpStatus.OK);
    }
}
