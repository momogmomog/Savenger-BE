package com.momo.savanger.api.transaction.constraints;

import com.momo.savanger.api.transaction.dto.TransactionSearchQueryForAnalytics;
import com.momo.savanger.api.util.ValidationUtil;
import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;
import org.springframework.stereotype.Component;

@Component
public class ValidAnalyticsQueryValidator
        implements ConstraintValidator<ValidAnalyticsQuery, TransactionSearchQueryForAnalytics> {

    @Override
    public boolean isValid(
            TransactionSearchQueryForAnalytics query,
            ConstraintValidatorContext context) {
        if (query == null) {
            return true;
        }

        if (query.getRevisionId() != null) {
            return true;
        }

        final boolean requiresDateCreated =
                query.getRevised() == null || Boolean.TRUE.equals(query.getRevised());

        if (requiresDateCreated && query.getDateCreated() == null) {
            return ValidationUtil.fail(
                    context,
                    "dateCreated",
                    "Field 'dateCreated' is required when querying revised transactions without a revisionId."
            );
        }

        return true;
    }
}
