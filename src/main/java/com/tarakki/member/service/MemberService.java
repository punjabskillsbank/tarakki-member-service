package com.tarakki.member.service;

import com.tarakki.common.dto.MemberDTO;
import com.tarakki.member.dto.MemberRequestDTO;
import com.tarakki.member.dto.MemberSignupResponseDTO;
import com.tarakki.member.dto.MemberUpdateDTO;
import com.tarakki.member.dto.PlatformRoleResponseDTO;
import com.tarakki.member.dto.PlatformRoleUpdateDTO;

import java.util.List;
import java.util.UUID;

public interface MemberService {

    MemberSignupResponseDTO createMember(MemberRequestDTO memberRequestDTO);

    boolean existsByEmail(String email);

    MemberDTO getMemberByEmail(String email);

    MemberDTO getMemberDetailsByMemberId(UUID memberId);

    List<MemberDTO> getAllMembers();

    void deleteMember(UUID memberId);

    MemberDTO updateMemberByMemberId(UUID memberId, MemberUpdateDTO memberUpdateDTO);

    PlatformRoleResponseDTO updateMemberPlatformRole(UUID memberId, PlatformRoleUpdateDTO platformRoleUpdateDTO);

}
