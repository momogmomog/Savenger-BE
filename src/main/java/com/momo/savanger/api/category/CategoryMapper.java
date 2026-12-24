package com.momo.savanger.api.category;

import org.mapstruct.Mapper;
import org.mapstruct.MappingTarget;

@Mapper(componentModel = "spring")
public interface CategoryMapper {

    Category toCategory(CreateCategoryDto categoryCreateDto);

    void mergeIntoCategory(UpdateCategoryDto updateCategoryDto, @MappingTarget Category category);

    CategoryDto toCategoryDto(Category category);

}
