package com.omnistock.shared.mapper;

import com.omnistock.shared.domain.Outlet;
import com.omnistock.shared.dto.OutletResponse;
import org.mapstruct.Mapper;

import java.util.List;

@Mapper(componentModel = "spring")
public interface OutletMapper {

    OutletResponse toResponse(Outlet outlet);

    List<OutletResponse> toResponseList(List<Outlet> outlets);
}
