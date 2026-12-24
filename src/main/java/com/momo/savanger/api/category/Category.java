package com.momo.savanger.api.category;

import com.momo.savanger.api.transaction.TransactionType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

@Entity
@Table(name = "categories")
@Getter
@Setter
@ToString
public class Category {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String categoryName;

    private BigDecimal budgetCap;

    @Column(nullable = false)
    private Long budgetId;

    @Column(nullable = false, columnDefinition = "boolean default true")
    private Boolean active = true;

    @Enumerated(EnumType.STRING)
    private TransactionType transactionType;

}
