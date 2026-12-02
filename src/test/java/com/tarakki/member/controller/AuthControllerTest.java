package com.tarakki.member.controller;

import com.tarakki.common.dto.MemberDTO;
import com.tarakki.common.security.PermissionCodes;
import com.tarakki.common.security.RoleCodes;
import com.tarakki.member.dto.LoginRequestDTO;
import com.tarakki.member.dto.LoginResponseDTO;
import com.tarakki.member.exception.InvalidCredentialsException;
import com.tarakki.member.service.AuthService;
import com.tarakki.member.service.MemberService;
import com.tarakki.member.util.MemberTestDataFactory;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import tools.jackson.databind.ObjectMapper;

import java.util.List;
import java.util.UUID;

import static org.mockito.ArgumentMatchers.any;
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
        loginRequestDTO = MemberTestDataFactory.createLoginRequestDTO();
        loginResponseDTO = MemberTestDataFactory.createLoginResponseDTO();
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

        UsernamePasswordAuthenticationToken principal =
                new UsernamePasswordAuthenticationToken(memberDTO.getMemberId().toString(), null, List.of());

        mockMvc.perform(get("/api/auth/me").principal(principal))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.email").value(memberDTO.getEmail()));
    }

    @Test
    void shouldReturnCurrentMemberPermissionsWhenAuthenticated() throws Exception {
        UUID memberId = UUID.randomUUID();
        UsernamePasswordAuthenticationToken principal = new UsernamePasswordAuthenticationToken(
                memberId.toString(),
                null,
                List.of(
                        new SimpleGrantedAuthority("ROLE_" + RoleCodes.PLATFORM_ADMIN),
                        new SimpleGrantedAuthority(PermissionCodes.CAN_READ_ANY_MEMBER_PROFILE),
                        new SimpleGrantedAuthority(PermissionCodes.CAN_LIST_ANY_MEMBER)));

        mockMvc.perform(get("/api/auth/me/permissions").principal(principal))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.memberId").value(memberId.toString()))
                .andExpect(jsonPath("$.platformRole").value(RoleCodes.PLATFORM_ADMIN))
                .andExpect(jsonPath("$.permissions[0]").value(PermissionCodes.CAN_LIST_ANY_MEMBER))
                .andExpect(jsonPath("$.permissions[1]").value(PermissionCodes.CAN_READ_ANY_MEMBER_PROFILE));
    }
}
