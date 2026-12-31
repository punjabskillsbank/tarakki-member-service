package com.tarakki.member.util;

import com.tarakki.member.dto.LoginRequestDTO;
import com.tarakki.member.dto.LoginResponseDTO;
import com.tarakki.member.dto.MemberUpdateDTO;
import com.tarakki.member.entity.Member;
import com.tarakki.common.dto.MemberDTO;
import com.tarakki.common.entity.Role;
import com.tarakki.common.enums.AccountStatus;
import com.tarakki.common.security.RoleCodes;
import com.tarakki.member.dto.MemberRequestDTO;
import com.tarakki.member.dto.MemberSignupResponseDTO;

import java.util.UUID;

public class MemberTestDataFactory {
    public static MemberDTO createMemberDTO() {
        MemberDTO dto = new MemberDTO();
        dto.setMemberId(UUID.randomUUID());
        dto.setFirstName("Sahib");
        dto.setLastName("Singh");
        dto.setEmail("sahib@gmail.com");
        dto.setAccountStatus(AccountStatus.ACTIVE);
        return dto;
    }

    public static MemberSignupResponseDTO createMemberSignupResponseDTO() {
        MemberSignupResponseDTO dto = new MemberSignupResponseDTO();
        dto.setMemberId(UUID.randomUUID());
        dto.setFirstName("Sahib");
        dto.setLastName("Singh");
        dto.setEmail("sahib@gmail.com");
        dto.setAccountStatus(AccountStatus.ACTIVE);
        dto.setToken("mock-signup-jwt");
        dto.setTokenType("Bearer");
        dto.setExpiresIn(3600L);
        return dto;
    }

    public static MemberRequestDTO createMemberRequestDTO() {
        MemberRequestDTO dto = new MemberRequestDTO();
        dto.setFirstName("Sahib");
        dto.setLastName("Singh");
        dto.setEmail("sahib@gmail.com");
        dto.setPasswordHash("securePassword123");
        dto.setAccountStatus(AccountStatus.ACTIVE);
        return dto;
    }

    public static Member createMemberEntity() {
        Member member = new Member();
        member.setMemberId(UUID.randomUUID());
        member.setFirstName("Sahib");
        member.setLastName("Singh");
        member.setEmail("sahib@gmail.com");
        member.setPasswordHash("encodedPassword123");
        member.setAccountStatus(AccountStatus.ACTIVE);
        return member;
    }

    public static MemberUpdateDTO createMemberUpdateDTO() {
        MemberUpdateDTO dto = new MemberUpdateDTO();
        dto.setFirstName("Sahib");
        dto.setLastName("Singh");
        dto.setEmail("sahib@gmail.com");
        return dto;
    }

    public static LoginRequestDTO createLoginRequestDTO() {
        LoginRequestDTO dto = new LoginRequestDTO();
        dto.setEmail("sahib@gmail.com");
        dto.setPassword("securePassword123");
        return dto;
    }

    public static LoginResponseDTO createLoginResponseDTO() {
        return new LoginResponseDTO("mock-jwt-token", "Bearer", 3600L, createMemberDTO());
    }

    public static Role createAdminRole() {
        return Role.builder()
                .roleId(1L)
                .roleName(RoleCodes.PLATFORM_ADMIN)
                .roleDescription("Full administrative access")
                .build();
    }
}
