package com.tarakki.member.controller;

import com.tarakki.common.security.RoleCodes;
import com.tarakki.member.dto.PlatformRoleResponseDTO;
import com.tarakki.member.dto.PlatformRoleUpdateDTO;
import com.tarakki.member.exception.GlobalExceptionHandler;
import com.tarakki.member.exception.InvalidPlatformRoleException;
import com.tarakki.member.exception.MemberNotFoundException;
import com.tarakki.member.service.MemberService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import tools.jackson.databind.ObjectMapper;

import java.util.UUID;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(AdminMemberController.class)
@Import(GlobalExceptionHandler.class)
class AdminMemberControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private MemberService memberService;

    private final ObjectMapper objectMapper = new ObjectMapper();

    @Test
    void shouldUpdatePlatformRoleSuccessfully() throws Exception {
        UUID memberId = UUID.randomUUID();
        PlatformRoleUpdateDTO request = new PlatformRoleUpdateDTO(RoleCodes.PLATFORM_ADMIN);
        PlatformRoleResponseDTO response = new PlatformRoleResponseDTO(memberId, RoleCodes.PLATFORM_ADMIN);
        when(memberService.updateMemberPlatformRole(eq(memberId), any(PlatformRoleUpdateDTO.class)))
                .thenReturn(response);

        mockMvc.perform(patch("/api/admin/members/" + memberId + "/platform-role")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.memberId").value(memberId.toString()))
                .andExpect(jsonPath("$.platformRole").value(RoleCodes.PLATFORM_ADMIN));

        verify(memberService).updateMemberPlatformRole(eq(memberId), any(PlatformRoleUpdateDTO.class));
    }

    @Test
    void shouldReturn400WhenRoleNameIsBlank() throws Exception {
        UUID memberId = UUID.randomUUID();
        PlatformRoleUpdateDTO request = new PlatformRoleUpdateDTO(" ");

        mockMvc.perform(patch("/api/admin/members/" + memberId + "/platform-role")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.roleName").value("Role name must not be blank"));

        verifyNoInteractions(memberService);
    }

    @Test
    void shouldReturn400WhenRoleNameIsInvalid() throws Exception {
        UUID memberId = UUID.randomUUID();
        PlatformRoleUpdateDTO request = new PlatformRoleUpdateDTO(RoleCodes.ORG_OWNER);
        when(memberService.updateMemberPlatformRole(eq(memberId), any(PlatformRoleUpdateDTO.class)))
                .thenThrow(new InvalidPlatformRoleException(RoleCodes.ORG_OWNER));

        mockMvc.perform(patch("/api/admin/members/" + memberId + "/platform-role")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest())
                .andExpect(content().string(
                        "Invalid platform role: ORG_OWNER. Allowed values: PLATFORM_ADMIN, PLATFORM_MEMBER"));

        verify(memberService).updateMemberPlatformRole(eq(memberId), any(PlatformRoleUpdateDTO.class));
    }

    @Test
    void shouldReturn404WhenMemberNotFound() throws Exception {
        UUID memberId = UUID.randomUUID();
        PlatformRoleUpdateDTO request = new PlatformRoleUpdateDTO(RoleCodes.PLATFORM_ADMIN);
        when(memberService.updateMemberPlatformRole(eq(memberId), any(PlatformRoleUpdateDTO.class)))
                .thenThrow(new MemberNotFoundException(memberId));

        mockMvc.perform(patch("/api/admin/members/" + memberId + "/platform-role")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isNotFound())
                .andExpect(content().string("User not found at id:" + memberId));

        verify(memberService).updateMemberPlatformRole(eq(memberId), any(PlatformRoleUpdateDTO.class));
    }
}
