package com.momo.savanger.web;

import com.momo.savanger.api.budget.permission.BudgetPermission;
import com.momo.savanger.api.tag.CreateTagDto;
import com.momo.savanger.api.tag.TagDetailedDto;
import com.momo.savanger.api.tag.TagMapper;
import com.momo.savanger.api.tag.TagQuery;
import com.momo.savanger.api.tag.TagService;
import com.momo.savanger.api.tag.UpdateTagDto;
import com.momo.savanger.api.tag.constraints.CanAccessTag;
import com.momo.savanger.constants.Endpoints;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.web.PagedModel;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

@Validated
@RestController
@RequiredArgsConstructor
@PreAuthorize("isFullyAuthenticated()")
public class TagController {

    private final TagService tagService;

    private final TagMapper tagMapper;

    @PostMapping(Endpoints.TAGS)
    public TagDetailedDto create(@Valid @RequestBody CreateTagDto createTagDto) {

        return this.tagMapper.toTagDetailedDto(this.tagService.create(createTagDto));
    }

    @GetMapping(Endpoints.TAG)
    public TagDetailedDto get(@PathVariable("id") @CanAccessTag Long id) {
        return this.tagMapper.toTagDetailedDto(this.tagService.findByIdFetchCategories(id));
    }

    @PutMapping(Endpoints.TAG)
    public TagDetailedDto update(
            @PathVariable("id") @CanAccessTag(permission = BudgetPermission.MANAGE_TAGS) Long id,
            @Valid @RequestBody UpdateTagDto updateTagDto) {
        return this.tagMapper.toTagDetailedDto(this.tagService.update(id, updateTagDto));
    }

    @PostMapping(Endpoints.TAGS_SEARCH)
    public PagedModel<TagDetailedDto> searchTags(@Valid @RequestBody TagQuery query) {
        return new PagedModel<>(
                this.tagService.searchTags(query).map(this.tagMapper::toTagDetailedDto)
        );
    }

}
