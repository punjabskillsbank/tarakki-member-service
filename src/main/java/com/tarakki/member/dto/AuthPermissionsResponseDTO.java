package com.tarakki.member.dto;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.util.List;
import java.util.UUID;

@NoArgsConstructor
@AllArgsConstructor
@Getter
@Setter
public class AuthPermissionsResponseDTO {

    private UUID memberId;
    private String platformRole;
    private List<String> permissions;
}
