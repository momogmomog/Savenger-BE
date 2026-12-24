package com.momo.savanger.api.tag.constraints;

import com.momo.savanger.api.category.Category;
import com.momo.savanger.api.category.CategoryService;
import com.momo.savanger.api.tag.IModifyTagDto;
import com.momo.savanger.api.util.ValidationUtil;
import com.momo.savanger.constants.ValidationMessages;
import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.util.CollectionUtils;

@Component
@RequiredArgsConstructor
public class ValidTagCategoriesValidator implements
        ConstraintValidator<ValidTagCategories, IModifyTagDto> {

    private final CategoryService categoryService;

    @Override
    public boolean isValid(IModifyTagDto dto,
            ConstraintValidatorContext constraintValidatorContext) {
        if (dto == null || dto.getBudgetId() == null || CollectionUtils.isEmpty(
                dto.getCategoryIds())) {
            return true;
        }

        final List<Long> categoryIds = dto.getCategoryIds();
        final List<Category> validCategories = this.categoryService.findAll(
                dto.getBudgetId(),
                categoryIds
        );

        if (validCategories.size() != categoryIds.size()) {
            final List<Long> invalidIds = categoryIds.stream()
                    .filter(cid -> validCategories.stream()
                            .noneMatch(cat -> cat.getId().equals(cid)))
                    .toList();

            return ValidationUtil.fail(
                    constraintValidatorContext,
                    "categoryIds",
                    String.format(ValidationMessages.INVALID_CATEGORY_IDS, invalidIds)
            );
        }

        return true;
    }
}
