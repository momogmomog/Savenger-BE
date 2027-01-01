package com.momo.savanger.api.budget.permission;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.ToString;

@Entity
@Table(
        name = "budget_participant_allowed_categories",
        uniqueConstraints = @UniqueConstraint(
                name = "UK_Budget_Participant_Category",
                columnNames = {"budget_id", "user_id", "category_id"}
        )
)
@Getter
@Setter
@ToString
@NoArgsConstructor
@AllArgsConstructor
public class BudgetParticipantAllowedCategory {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "budget_id", nullable = false)
    private Long budgetId;

    @Column(name = "user_id", nullable = false)
    private Long userId;

    @Column(name = "category_id", nullable = false)
    private Long categoryId;

    public BudgetParticipantAllowedCategory(Long budgetId, Long userId, Long categoryId) {
        this.budgetId = budgetId;
        this.userId = userId;
        this.categoryId = categoryId;
    }
}
