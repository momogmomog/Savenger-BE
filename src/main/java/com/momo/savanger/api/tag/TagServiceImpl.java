package com.momo.savanger.api.tag;

import com.momo.savanger.api.category.Category;
import com.momo.savanger.api.category.CategoryService;
import com.momo.savanger.constants.EntityGraphs;
import com.momo.savanger.error.ApiErrorCode;
import com.momo.savanger.error.ApiException;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.CollectionUtils;

@Service
@RequiredArgsConstructor
public class TagServiceImpl implements TagService {

    private final TagRepository tagRepository;
    private final TagMapper tagMapper;
    private final CategoryService categoryService;

    @Override
    public Tag findById(Long id) {
        return this.tagRepository.findById(id)
                .orElseThrow(() -> ApiException.with(ApiErrorCode.ERR_0006));
    }

    @Override
    public Tag findByIdFetchCategories(Long id) {
        return this.tagRepository.findAll(
                        TagSpecification.idEquals(id),
                        EntityGraphs.TAG_CATEGORIES
                )
                .stream()
                .findFirst()
                .orElseThrow(() -> ApiException.with(ApiErrorCode.ERR_0006));
    }

    @Override
    @Transactional
    public Tag create(CreateTagDto createTagDto) {
        final Tag tag = this.tagMapper.toTag(createTagDto);

        if (tag.getBudgetCap() == null) {
            tag.setBudgetCap(BigDecimal.ZERO);
        }
        if (tag.getActive() == null) {
            tag.setActive(true);
        }

        if (!CollectionUtils.isEmpty(createTagDto.getCategoryIds())) {
            final List<Category> categories = this.categoryService.findAll(
                    createTagDto.getBudgetId(),
                    createTagDto.getCategoryIds()
            );
            tag.setCategories(new ArrayList<>(categories));
        } else {
            tag.setCategories(new ArrayList<>());
        }

        this.tagRepository.saveAndFlush(tag);

        return this.findByIdFetchCategories(tag.getId());
    }

    @Override
    @Transactional
    public Tag update(Long id, UpdateTagDto updateTagDto) {
        final Tag tag = this.findByIdFetchCategories(id);

        if (updateTagDto.getBudgetId() != null
                && !updateTagDto.getBudgetId().equals(tag.getBudgetId())) {
            throw ApiException.with(ApiErrorCode.ERR_0024);
        }

        this.tagMapper.mergeIntoTag(updateTagDto, tag);

        if (tag.getBudgetCap() == null) {
            tag.setBudgetCap(BigDecimal.ZERO);
        }

        if (!CollectionUtils.isEmpty(updateTagDto.getCategoryIds())) {
            final List<Category> categories = this.categoryService.findAll(
                    tag.getBudgetId(),
                    updateTagDto.getCategoryIds()
            );
            tag.setCategories(new ArrayList<>(categories));
        } else {
            tag.setCategories(new ArrayList<>());
        }

        this.tagRepository.saveAndFlush(tag);

        return this.findByIdFetchCategories(tag.getId());
    }

    @Override
    public List<Tag> findByBudgetAndIdContaining(List<Long> tagIds, Long budgetId) {
        if (CollectionUtils.isEmpty(tagIds)) {
            return List.of();
        }

        final Specification<Tag> specification = TagSpecification.idIn(tagIds)
                .and(TagSpecification.budgetIdEquals(budgetId));

        return this.tagRepository.findAll(specification, null);
    }

    @Override
    public List<Tag> findByBudgetAndIdContainingFetchCategories(List<Long> tagIds, Long budgetId) {
        if (CollectionUtils.isEmpty(tagIds)) {
            return List.of();
        }

        final Specification<Tag> specification = TagSpecification.idIn(tagIds)
                .and(TagSpecification.budgetIdEquals(budgetId));

        return this.tagRepository.findAll(specification, EntityGraphs.TAG_CATEGORIES);
    }

    @Override
    public Page<Tag> searchTags(TagQuery query) {
        final Specification<Tag> specification = TagSpecification
                .budgetIdEquals(query.getBudgetId())
                .and(TagSpecification.nameContains(query.getTagName()))
                .and(TagSpecification.capBetween(query.getBudgetCap()))
                .and(TagSpecification.activeEquals(query.getActive()))
                .and(TagSpecification.compatibleWithTransactionType(query.getTransactionType()))
                .and(TagSpecification.compatibleWithCategory(
                        query.getCategoryId(),
                        query.getIncludeCategorySpecific()
                ))
                .and(TagSpecification.idNotIn(query.getExcludeIds()))
                .and(TagSpecification.sort(query.getSort()));

        return this.tagRepository.findAll(specification, query.getPage(),
                EntityGraphs.TAG_CATEGORIES);
    }
}
