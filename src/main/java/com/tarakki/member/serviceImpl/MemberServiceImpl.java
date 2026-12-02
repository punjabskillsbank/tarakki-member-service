package com.tarakki.member.serviceImpl;

import com.tarakki.common.dto.MemberDTO;
import com.tarakki.common.entity.Role;
import com.tarakki.common.security.RoleCodes;
import com.tarakki.member.dto.MemberRequestDTO;
import com.tarakki.member.dto.MemberSignupResponseDTO;
import com.tarakki.member.dto.MemberUpdateDTO;
import com.tarakki.member.dto.PlatformRoleResponseDTO;
import com.tarakki.member.dto.PlatformRoleUpdateDTO;
import com.tarakki.member.entity.Member;
import com.tarakki.member.exception.InvalidPlatformRoleException;
import com.tarakki.member.exception.MemberEmailAlreadyExistsException;
import com.tarakki.member.exception.MemberNotFoundException;
import com.tarakki.member.repository.MemberRepository;
import com.tarakki.member.repository.RoleRepository;
import com.tarakki.member.service.JwtService;
import com.tarakki.member.service.MemberService;
import lombok.RequiredArgsConstructor;
import org.modelmapper.ModelMapper;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class MemberServiceImpl implements MemberService {

    private final ModelMapper modelMapper;
    private final MemberRepository memberRepository;
    private final RoleRepository roleRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;

    @Override
    public MemberSignupResponseDTO createMember(MemberRequestDTO memberRequestDTO) {
        try {
            Member member = modelMapper.map(memberRequestDTO, Member.class);
            member.setPasswordHash(passwordEncoder.encode(memberRequestDTO.getPasswordHash()));
            Member savedMember = memberRepository.save(member);
            MemberSignupResponseDTO response = modelMapper.map(savedMember, MemberSignupResponseDTO.class);
            response.setToken(jwtService.generateToken(savedMember, RoleCodes.PLATFORM_MEMBER));
            response.setTokenType("Bearer");
            response.setExpiresIn(jwtService.getExpiresInSeconds());
            return response;
        } catch (DuplicateKeyException e) {
            if (existsByEmail(memberRequestDTO.getEmail())) {
                throw new MemberEmailAlreadyExistsException(memberRequestDTO.getEmail());
            }
        }
        return null;
    }

    @Override
    public boolean existsByEmail(String email) {
        return memberRepository.existsByEmail(email);
    }

    @Override
    public MemberDTO getMemberByEmail(String email) {
        Member member = memberRepository.findByEmail(email)
                .orElseThrow(() -> new MemberNotFoundException(email));
        return modelMapper.map(member, MemberDTO.class);
    }

    @Override
    public MemberDTO getMemberDetailsByMemberId(UUID memberId) {
        Member member = memberRepository.findById(memberId)
                .orElseThrow(() -> new MemberNotFoundException(memberId));

        return modelMapper.map(member, MemberDTO.class);
    }

    @Override
    public List<MemberDTO> getAllMembers() {
        return memberRepository.findAll().stream()
                .map(member -> modelMapper.map(member, MemberDTO.class))
                .toList();
    }

    @Override
    public void deleteMember(UUID memberId) {
        if (!memberRepository.existsById(memberId)) {
            throw new MemberNotFoundException(memberId);
        }

        memberRepository.deleteById(memberId);
    }

    @Override
    public MemberDTO updateMemberByMemberId(UUID memberId, MemberUpdateDTO memberUpdateDTO) {
        Member existingMember = memberRepository.findById(memberId)
                .orElseThrow(() -> new MemberNotFoundException(memberId));

        modelMapper.map(memberUpdateDTO, existingMember);

        return modelMapper.map(memberRepository.save(existingMember), MemberDTO.class);
    }

    @Override
    public PlatformRoleResponseDTO updateMemberPlatformRole(UUID memberId, PlatformRoleUpdateDTO platformRoleUpdateDTO) {
        String requestedRole = platformRoleUpdateDTO.getRoleName();
        if (!RoleCodes.PLATFORM_ADMIN.equals(requestedRole) && !RoleCodes.PLATFORM_MEMBER.equals(requestedRole)) {
            throw new InvalidPlatformRoleException(requestedRole);
        }

        Member existingMember = memberRepository.findById(memberId)
                .orElseThrow(() -> new MemberNotFoundException(memberId));

        if (RoleCodes.PLATFORM_ADMIN.equals(requestedRole)) {
            Role adminRole = roleRepository.findByRoleName(RoleCodes.PLATFORM_ADMIN)
                    .orElseThrow(() -> new InvalidPlatformRoleException(requestedRole));
            existingMember.setMemberRoleId(adminRole.getRoleId());
        } else {
            Long memberRoleId = roleRepository.findByRoleName(RoleCodes.PLATFORM_MEMBER)
                    .map(Role::getRoleId)
                    .orElse(null);
            existingMember.setMemberRoleId(memberRoleId);
        }

        memberRepository.save(existingMember);
        return new PlatformRoleResponseDTO(existingMember.getMemberId(), requestedRole);
    }
}
