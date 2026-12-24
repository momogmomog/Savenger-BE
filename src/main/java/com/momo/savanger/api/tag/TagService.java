package com.momo.savanger.api.tag;

import java.util.List;
import org.springframework.data.domain.Page;

public interface TagService {

    Tag findById(Long id);

    Tag findByIdFetchCategories(Long id);

    Tag create(CreateTagDto createTagDto);

    Tag update(Long id, UpdateTagDto updateTagDto);

    List<Tag> findByBudgetAndIdContaining(List<Long> tagsId, Long budgetId);

    List<Tag> findByBudgetAndIdContainingFetchCategories(List<Long> tagsId, Long budgetId);

    Page<Tag> searchTags(TagQuery query);
}
