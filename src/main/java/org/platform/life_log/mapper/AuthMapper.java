package org.platform.life_log.mapper;

import org.mapstruct.Context;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.ReportingPolicy;
import org.platform.life_log.entity.AppUser;
import org.platform.life_log.payload.api.AuthDTO;
import org.platform.life_log.utils.Emails;
import org.springframework.security.crypto.password.PasswordEncoder;

/**
 * Created by: Abdulbosit
 * DateTime: 12/17/26 22:00
 */
@Mapper(componentModel = "spring", unmappedTargetPolicy = ReportingPolicy.IGNORE, imports = Emails.class)
public interface AuthMapper {

    @Mapping(target = "email", expression = "java(Emails.normalize(dto.getEmail()))")
    @Mapping(target = "passwordHash", expression = "java(passwordEncoder.encode(dto.getPassword()))")
    @Mapping(target = "role", constant = "USER")
    AppUser toEntity(AuthDTO.RegisterDTO dto, @Context PasswordEncoder passwordEncoder);

    AuthDTO.TokenDTO toDTO(String accessToken, String refreshToken, long expiresIn);
}
