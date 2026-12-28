package com.breezystall.platform.demo.mapper;

import com.breezystall.platform.demo.dto.res.DemoRequestResponse;
import com.breezystall.platform.demo.entity.DemoRequest;
import org.mapstruct.Mapper;
import org.mapstruct.MappingConstants;

import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;

@Mapper(componentModel = MappingConstants.ComponentModel.SPRING)
public interface DemoRequestMapper {

    DemoRequestResponse toResponse(DemoRequest demoRequest);


    default LocalDateTime map(Instant instant) {
        if (instant == null) {
            return null;
        }

        return LocalDateTime.ofInstant(
                instant,
                ZoneId.systemDefault()
        );
    }
}
