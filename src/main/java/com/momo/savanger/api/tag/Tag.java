package com.momo.savanger.api.tag;

import com.momo.savanger.api.category.Category;
import com.momo.savanger.api.transaction.TransactionType;
import com.momo.savanger.constants.EntityGraphs;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.JoinTable;
import jakarta.persistence.ManyToMany;
import jakarta.persistence.NamedAttributeNode;
import jakarta.persistence.NamedEntityGraph;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;
import lombok.ToString.Exclude;

@Entity
@Table(name = "tags")
@Getter
@Setter
@ToString
@NamedEntityGraph(name = EntityGraphs.TAG_CATEGORIES, attributeNodes = @NamedAttributeNode("categories"))
public class Tag {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(unique = true, nullable = false)
    private Long id;

    @Column(nullable = false)
    private String tagName;

    private BigDecimal budgetCap;

    @Column(nullable = false)
    private Long budgetId;

    @Column(nullable = false, columnDefinition = "boolean default true")
    private Boolean active = true;

    @Enumerated(EnumType.STRING)
    private TransactionType transactionType;

    @Exclude
    @ManyToMany(fetch = FetchType.LAZY)
    @JoinTable(name = "tags_categories",
            joinColumns = @JoinColumn(name = "tag_id", referencedColumnName = "id"),
            inverseJoinColumns = @JoinColumn(name = "category_id", referencedColumnName = "id"))
    private List<Category> categories = new ArrayList<>();

}
