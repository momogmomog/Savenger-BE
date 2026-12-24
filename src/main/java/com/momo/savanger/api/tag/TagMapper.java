package com.momo.savanger.api.tag;

import com.momo.savanger.api.category.CategoryMapper;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.MappingTarget;

@Mapper(componentModel = "spring", uses = {CategoryMapper.class})
public interface TagMapper {

    @Mapping(target = "categories", ignore = true)
    @Mapping(target = "active", ignore = true)
    Tag toTag(CreateTagDto tagDto);

    @Mapping(target = "categories", ignore = true)
    @Mapping(target = "budgetId", ignore = true)
    void mergeIntoTag(UpdateTagDto tagDto, @MappingTarget Tag tag);

    TagDto toTagDto(Tag tag);

    TagDetailedDto toTagDetailedDto(Tag tag);
}
