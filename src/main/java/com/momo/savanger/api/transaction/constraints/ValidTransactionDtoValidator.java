package com.momo.savanger.api.transaction.constraints;

import com.momo.savanger.api.category.Category;
import com.momo.savanger.api.category.CategoryService;
import com.momo.savanger.api.tag.Tag;
import com.momo.savanger.api.tag.TagService;
import com.momo.savanger.api.transaction.dto.IModifyTransactionDto;
import com.momo.savanger.api.util.ValidationUtil;
import com.momo.savanger.constants.ValidationMessages;
import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;
import java.util.List;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.util.CollectionUtils;

@Component
@RequiredArgsConstructor
public class ValidTransactionDtoValidator implements
        ConstraintValidator<ValidTransactionDto, IModifyTransactionDto> {

    private final TagService tagService;

    private final CategoryService categoryService;

    @Override
    public void initialize(ValidTransactionDto constraintAnnotation) {
        ConstraintValidator.super.initialize(constraintAnnotation);
    }

    @Override
    public boolean isValid(IModifyTransactionDto dto,
            ConstraintValidatorContext constraintValidatorContext) {

        if (dto.getBudgetId() == null) {
            return true;
        }

        final Optional<Category> categoryOpt = this.categoryService.findByIdAndBudgetId(
                dto.getCategoryId(),
                dto.getBudgetId()
        );
        if (categoryOpt.isEmpty()) {
            return ValidationUtil.fail(constraintValidatorContext, "categoryId",
                    ValidationMessages.CATEGORY_DOES_NOT_EXIST_OR_BUDGET_IS_NOT_VALID);
        }

        final Category category = categoryOpt.get();
        if (category.getTransactionType() != null
                && dto.getType() != null
                && category.getTransactionType() != dto.getType()) {
            return ValidationUtil.fail(constraintValidatorContext, "categoryId",
                    ValidationMessages.CATEGORY_TRANSACTION_TYPE_MISMATCH);
        }

        final List<Long> tagIds = dto.getTagIds();
        if (CollectionUtils.isEmpty(tagIds)) {
            return true;
        }

        final List<Tag> tags = this.tagService.findByBudgetAndIdContainingFetchCategories(
                tagIds,
                dto.getBudgetId()
        );

        if (tags.size() != tagIds.size()) {
            final List<Long> invalidIds = tagIds
                    .stream()
                    .filter(tid -> tags.stream().noneMatch(tag -> tag.getId().equals(tid)))
                    .toList();

            return ValidationUtil.fail(constraintValidatorContext, "tagIds",
                    String.format("Invalid tags: %s", invalidIds));
        }

        if (dto.getType() != null) {
            final List<Long> mismatchedTypeTagIds = tags.stream()
                    .filter(tag -> tag.getTransactionType() != null
                            && tag.getTransactionType() != dto.getType())
                    .map(Tag::getId)
                    .toList();

            if (!mismatchedTypeTagIds.isEmpty()) {
                return ValidationUtil.fail(
                        constraintValidatorContext,
                        "tagIds",
                        String.format(
                                ValidationMessages.TAG_TRANSACTION_TYPE_MISMATCH,
                                mismatchedTypeTagIds
                        )
                );
            }
        }

        final List<Long> mismatchedCategoryTagIds = tags.stream()
                .filter(tag -> !CollectionUtils.isEmpty(tag.getCategories())
                        && tag.getCategories().stream()
                        .noneMatch(cat -> cat.getId().equals(dto.getCategoryId())))
                .map(Tag::getId)
                .toList();

        if (!mismatchedCategoryTagIds.isEmpty()) {
            return ValidationUtil.fail(
                    constraintValidatorContext,
                    "tagIds",
                    String.format(
                            ValidationMessages.TAG_CATEGORY_MISMATCH,
                            mismatchedCategoryTagIds
                    )
            );
        }

        return true;
    }
}
