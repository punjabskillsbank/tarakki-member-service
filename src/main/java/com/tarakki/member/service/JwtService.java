package com.tarakki.member.service;

import com.tarakki.member.entity.Member;

import java.util.UUID;

public interface JwtService {

    String generateToken(Member member);

    String generateToken(Member member, String platformRole);

    UUID extractMemberId(String token);

    String extractPlatformRole(String token);

    boolean isTokenValid(String token);

    long getExpiresInSeconds();
}
