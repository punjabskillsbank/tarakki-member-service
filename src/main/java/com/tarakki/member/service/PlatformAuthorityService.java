package com.tarakki.member.service;

import org.springframework.security.core.GrantedAuthority;

import java.util.List;
import java.util.UUID;

public interface PlatformAuthorityService {

    List<GrantedAuthority> getAuthoritiesForMember(UUID memberId);
}
