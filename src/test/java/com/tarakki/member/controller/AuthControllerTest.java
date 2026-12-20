package com.tarakki.member.controller;

import com.tarakki.common.dto.MemberDTO;
import com.tarakki.common.security.PermissionCodes;
import com.tarakki.common.security.RoleCodes;
import com.tarakki.member.dto.AuthPermissionsResponseDTO;
import com.tarakki.member.dto.LoginRequestDTO;
import com.tarakki.member.dto.LoginResponseDTO;
import com.tarakki.member.exception.InvalidCredentialsException;
import com.tarakki.member.service.AuthService;
import com.tarakki.member.service.MemberService;
import com.tarakki.member.util.MemberTestDataFactory;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import tools.jackson.databind.ObjectMapper;

import java.util.List;
import java.util.UUID;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(AuthController.class)
class AuthControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private AuthService authService;

    @MockitoBean
    private MemberService memberService;

    private final ObjectMapper objectMapper = new ObjectMapper();

    private LoginRequestDTO loginRequestDTO;
    private LoginResponseDTO loginResponseDTO;

    @BeforeEach
    void setUp() {
        SecurityContextHolder.clearContext();
        loginRequestDTO = MemberTestDataFactory.createLoginRequestDTO();
        loginResponseDTO = MemberTestDataFactory.createLoginResponseDTO();
    }

    @AfterEach
    void tearDown() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void shouldLoginSuccessfully() throws Exception {
        when(authService.login(any(LoginRequestDTO.class))).thenReturn(loginResponseDTO);

        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(loginRequestDTO)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.token").value(loginResponseDTO.getToken()))
                .andExpect(jsonPath("$.tokenType").value("Bearer"))
                .andExpect(jsonPath("$.member.email").value(loginResponseDTO.getMember().getEmail()));
    }

    @Test
    void shouldReturn401WhenCredentialsAreInvalid() throws Exception {
        when(authService.login(any(LoginRequestDTO.class))).thenThrow(new InvalidCredentialsException());

        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(loginRequestDTO)))
                .andExpect(status().isUnauthorized())
                .andExpect(content().string("Invalid email or password"));
    }

    @Test
    void shouldReturn400WhenEmailIsBlank() throws Exception {
        loginRequestDTO.setEmail("");

        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(loginRequestDTO)))
                .andExpect(status().isBadRequest());
    }

    @Test
    void shouldReturnCurrentMemberWhenAuthenticated() throws Exception {
        MemberDTO memberDTO = MemberTestDataFactory.createMemberDTO();
        when(memberService.getMemberDetailsByMemberId(memberDTO.getMemberId())).thenReturn(memberDTO);

        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken(memberDTO.getMemberId().toString(), null, List.of()));

        mockMvc.perform(get("/api/auth/me"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.email").value(memberDTO.getEmail()));

        verify(memberService).getMemberDetailsByMemberId(memberDTO.getMemberId());
    }

    @Test
    void shouldReturnCurrentMemberPermissionsWhenAuthenticated() throws Exception {
        UUID memberId = UUID.randomUUID();
        AuthPermissionsResponseDTO permissionsResponse = new AuthPermissionsResponseDTO(
                memberId,
                RoleCodes.PLATFORM_ADMIN,
                List.of(PermissionCodes.CAN_LIST_ANY_MEMBER, PermissionCodes.CAN_READ_ANY_MEMBER_PROFILE));
        when(authService.getCurrentMemberPermissions()).thenReturn(permissionsResponse);

        mockMvc.perform(get("/api/auth/me/permissions"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.memberId").value(memberId.toString()))
                .andExpect(jsonPath("$.platformRole").value(RoleCodes.PLATFORM_ADMIN))
                .andExpect(jsonPath("$.permissions[0]").value(PermissionCodes.CAN_LIST_ANY_MEMBER))
                .andExpect(jsonPath("$.permissions[1]").value(PermissionCodes.CAN_READ_ANY_MEMBER_PROFILE));

        verify(authService).getCurrentMemberPermissions();
    }
}
