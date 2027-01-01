package com.momo.savanger.api.category;

import java.util.Collection;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface CategoryRepository extends JpaRepository<Category, Long>,
        CategoryRepositoryFragment {

    long countByBudgetIdAndIdIn(Long budgetId, Collection<Long> ids);
}
