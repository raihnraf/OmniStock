package com.omnistock.shared.mapper;

import com.omnistock.shared.domain.User;
import com.omnistock.shared.dto.UserResponse;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

@Mapper(componentModel = "spring", uses = {OutletMapper.class})
public interface UserMapper {

    @Mapping(target = "outlets", source = "outlets")
    UserResponse toResponse(User user);
}
