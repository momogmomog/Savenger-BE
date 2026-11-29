package com.momo.savanger.web;

import com.momo.savanger.api.revision.CreateRevisionDto;
import com.momo.savanger.api.revision.RevisionDto;
import com.momo.savanger.api.revision.RevisionMapper;
import com.momo.savanger.api.revision.RevisionQuery;
import com.momo.savanger.api.revision.RevisionService;
import com.momo.savanger.api.revision.constraints.CanAccessRevision;
import com.momo.savanger.constants.Endpoints;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.web.PagedModel;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

@Validated
@RestController
@RequiredArgsConstructor
@PreAuthorize("isFullyAuthenticated()")
public class RevisionController {

    private final RevisionService revisionService;

    private final RevisionMapper revisionMapper;

    @PostMapping(Endpoints.REVISIONS)
    public RevisionDto create(@Valid @RequestBody CreateRevisionDto dto) {

        return this.revisionMapper.toRevisionDto(this.revisionService.create(dto));
    }

    @GetMapping(Endpoints.REVISION)
    public RevisionDto getRevision(@PathVariable @CanAccessRevision Long id) {
        return this.revisionMapper.toRevisionDto(this.revisionService.findById(id));
    }

    @PostMapping(Endpoints.REVISIONS_SEARCH)
    public PagedModel<RevisionDto> searchRevisions(@Valid @RequestBody RevisionQuery query) {
        return new PagedModel<>(
                this.revisionService
                        .search(query)
                        .map(this.revisionMapper::toRevisionDto)
        );
    }
}
