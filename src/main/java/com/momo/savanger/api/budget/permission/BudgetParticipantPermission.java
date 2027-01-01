package com.momo.savanger.api.budget.permission;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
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
        name = "budget_participant_permissions",
        uniqueConstraints = @UniqueConstraint(
                name = "UK_Budget_Participant_Permission",
                columnNames = {"budget_id", "user_id", "permission"}
        )
)
@Getter
@Setter
@ToString
@NoArgsConstructor
@AllArgsConstructor
public class BudgetParticipantPermission {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "budget_id", nullable = false)
    private Long budgetId;

    @Column(name = "user_id", nullable = false)
    private Long userId;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 64)
    private BudgetPermission permission;

    public BudgetParticipantPermission(Long budgetId, Long userId, BudgetPermission permission) {
        this.budgetId = budgetId;
        this.userId = userId;
        this.permission = permission;
    }
}
