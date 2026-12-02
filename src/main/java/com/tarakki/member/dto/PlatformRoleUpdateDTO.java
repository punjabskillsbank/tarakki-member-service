package com.tarakki.member.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@NoArgsConstructor
@AllArgsConstructor
@Getter
@Setter
public class PlatformRoleUpdateDTO {

    @NotBlank(message = "Role name must not be blank")
    private String roleName;
}
