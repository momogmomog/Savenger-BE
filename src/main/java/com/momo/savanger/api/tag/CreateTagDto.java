package com.momo.savanger.api.tag;

import com.momo.savanger.api.budget.constraints.CanAccessBudget;
import com.momo.savanger.api.budget.permission.BudgetPermission;
import com.momo.savanger.api.tag.constraints.ValidTagCategories;
import com.momo.savanger.api.transaction.TransactionType;
import com.momo.savanger.constants.ValidationMessages;
import com.momo.savanger.constraints.LengthName;
import com.momo.savanger.constraints.MinValueZero;
import com.momo.savanger.constraints.NotNull;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import lombok.Data;
import org.hibernate.validator.constraints.UniqueElements;

@Data
@ValidTagCategories
public class CreateTagDto implements IModifyTagDto {

    @NotNull
    @LengthName
    private String tagName;

    @MinValueZero
    private BigDecimal budgetCap;

    @NotNull
    @CanAccessBudget(permission = BudgetPermission.MANAGE_TAGS)
    private Long budgetId;

    private TransactionType transactionType;

    @UniqueElements(message = ValidationMessages.VALUES_MUST_BE_UNIQUE)
    private List<Long> categoryIds;

    @Override
    public List<Long> getCategoryIds() {
        return Objects.requireNonNullElse(this.categoryIds, new ArrayList<>());
    }

}
