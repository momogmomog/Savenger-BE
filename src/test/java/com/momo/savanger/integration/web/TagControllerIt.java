package com.momo.savanger.integration.web;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.is;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;

import com.momo.savanger.api.tag.CreateTagDto;
import com.momo.savanger.api.tag.Tag;
import com.momo.savanger.api.tag.TagQuery;
import com.momo.savanger.api.tag.TagRepository;
import com.momo.savanger.api.tag.UpdateTagDto;
import com.momo.savanger.api.transaction.TransactionType;
import com.momo.savanger.api.util.BetweenQuery;
import com.momo.savanger.api.util.PageQuery;
import com.momo.savanger.api.util.SortDirection;
import com.momo.savanger.api.util.SortQuery;
import com.momo.savanger.constants.Endpoints;
import java.math.BigDecimal;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.HttpStatus;
import org.springframework.test.context.jdbc.Sql;
import org.springframework.test.context.jdbc.Sql.ExecutionPhase;
import org.springframework.test.context.junit.jupiter.SpringExtension;

@ExtendWith(SpringExtension.class)
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@AutoConfigureMockMvc
@Sql("classpath:/sql/user-it-data.sql")
@Sql("classpath:/sql/budget-it-data.sql")
@Sql("classpath:/sql/category-it-data.sql")
@Sql("classpath:/sql/tag-it-data.sql")
@Sql("classpath:/sql/budgets_participants-it-data.sql")
@Sql(value = "classpath:/sql/del-budgets_participants-it-data.sql", executionPhase = ExecutionPhase.AFTER_TEST_METHOD)
@Sql(value = "classpath:/sql/del-tag-it-data.sql", executionPhase = ExecutionPhase.AFTER_TEST_METHOD)
@Sql(value = "classpath:/sql/del-category-it-data.sql", executionPhase = ExecutionPhase.AFTER_TEST_METHOD)
@Sql(value = "classpath:/sql/del-budget-it-data.sql", executionPhase = ExecutionPhase.AFTER_TEST_METHOD)
@Sql(value = "classpath:/sql/del-user-it-data.sql", executionPhase = ExecutionPhase.AFTER_TEST_METHOD)
public class TagControllerIt extends BaseControllerIt {

    @Autowired
    private TagRepository tagRepository;

    @Test
    @WithLocalMockedUser(username = Constants.FIRST_USER_USERNAME)
    public void testCreate_validPayloadWithLoggedOwner_shouldSaveTag() throws Exception {

        CreateTagDto tagDto = new CreateTagDto();
        tagDto.setTagName("Test");
        tagDto.setBudgetCap(BigDecimal.valueOf(323));
        tagDto.setBudgetId(1001L);

        super.postOK(Endpoints.TAGS, tagDto);

        List<Tag> tags = this.tagRepository.findAll();

        assertThat(List.of("DM", "Test", "Tok", "Kotki"))
                .hasSameElementsAs(
                        tags.stream().map(Tag::getTagName).toList()
                );
    }

    @Test
    @WithLocalMockedUser(username = Constants.SECOND_USER_USERNAME)
    public void testCreate_validPayloadWithLoggedParticipant_shouldSaveTag() throws Exception {

        CreateTagDto tagDto = new CreateTagDto();
        tagDto.setTagName("Test");
        tagDto.setBudgetCap(BigDecimal.valueOf(323));
        tagDto.setBudgetId(1001L);

        super.postOK(Endpoints.TAGS, tagDto);

        List<Tag> tags = this.tagRepository.findAll();

        assertThat(List.of("DM", "Test", "Tok", "Kotki"))
                .hasSameElementsAs(
                        tags.stream().map(Tag::getTagName).toList()
                );
    }

    @Test
    @WithLocalMockedUser(username = Constants.SECOND_USER_USERNAME)
    public void testCreate_EmptyPayload() throws Exception {
        CreateTagDto tagDto = new CreateTagDto();

        super.post(
                Endpoints.TAGS,
                tagDto,
                HttpStatus.BAD_REQUEST,
                jsonPath("fieldErrors.length()", is(3)),
                jsonPath(
                        "fieldErrors.[?(@.field == \"tagName\" && @.constraintName == \"NotNull\")]").exists(),
                jsonPath(
                        "fieldErrors.[?(@.field == \"tagName\" && @.constraintName == \"LengthName\")]").exists(),
                jsonPath(
                        "fieldErrors.[?(@.field == \"budgetId\" && @.constraintName == \"NotNull\")]").exists()
        );

    }

    @Test
    @WithLocalMockedUser(username = Constants.THIRD_USER_USERNAME)
    public void testCreate_InvalidPayload() throws Exception {
        CreateTagDto tagDto = new CreateTagDto();
        tagDto.setTagName("");
        tagDto.setBudgetId(1001L);
        tagDto.setBudgetCap(BigDecimal.valueOf(-43));

        super.post(
                Endpoints.TAGS,
                tagDto,
                HttpStatus.BAD_REQUEST,
                jsonPath("fieldErrors.length()", is(3)),
                jsonPath(
                        "fieldErrors.[?(@.field == \"budgetCap\" && @.constraintName == \"MinValueZero\")]").exists(),

                jsonPath(
                        "fieldErrors.[?(@.field == \"tagName\" && @.constraintName == \"LengthName\")]").exists(),
                jsonPath(
                        "fieldErrors.[?(@.field == \"budgetId\" && @.constraintName == \"CanAccessBudget\")]").exists()
        );

    }

    @Test
    @WithLocalMockedUser(username = Constants.THIRD_USER_USERNAME)
    public void testCreate_zeroBudgetCap() throws Exception {
        CreateTagDto tagDto = new CreateTagDto();
        tagDto.setTagName("");
        tagDto.setBudgetId(1001L);
        tagDto.setBudgetCap(BigDecimal.valueOf(0));

        super.post(
                Endpoints.TAGS,
                tagDto,
                HttpStatus.BAD_REQUEST,
                jsonPath("fieldErrors.length()", is(2)),
                jsonPath(
                        "fieldErrors.[?(@.field == \"tagName\" && @.constraintName == \"LengthName\")]").exists(),
                jsonPath(
                        "fieldErrors.[?(@.field == \"budgetId\" && @.constraintName == \"CanAccessBudget\")]").exists()
        );

    }

    @Test
    @WithLocalMockedUser(username = Constants.FIRST_USER_USERNAME)
    public void testSearchTags_validPayload_shouldReturnTags() throws Exception {

        TagQuery query = new TagQuery();

        PageQuery pageQuery = new PageQuery(0, 1);

        SortQuery sortQuery = new SortQuery("id", SortDirection.ASC);

        BetweenQuery<BigDecimal> budgetCap = new BetweenQuery<>(BigDecimal.valueOf(0),
                BigDecimal.valueOf(1000));

        query.setSort(sortQuery);
        query.setPage(pageQuery);
        query.setBudgetId(1001L);
        query.setTagName("Home");
        query.setBudgetCap(budgetCap);

        super.postOK(Endpoints.TAGS_SEARCH, query);
    }

    @Test
    @WithLocalMockedUser(username = Constants.FIRST_USER_USERNAME)
    public void testSearchTags_invalidPayload_shouldThrowExceptions() throws Exception {

        //Test empty query
        TagQuery query = new TagQuery();

        super.post(Endpoints.TAGS_SEARCH,
                query,
                HttpStatus.BAD_REQUEST,
                jsonPath("fieldErrors.length()", is(3)),
                jsonPath(
                        "fieldErrors.[?(@.field == \"page\" && @.constraintName == \"NotNull\")]").exists(),
                jsonPath(
                        "fieldErrors.[?(@.field == \"sort\" && @.constraintName == \"NotNull\")]").exists(),
                jsonPath(
                        "fieldErrors.[?(@.field == \"budgetId\" && @.constraintName == \"NotNull\")]").exists()
        );

        //Test negative page and invalid budget id
        PageQuery pageQuery = new PageQuery(-1, 0);

        SortQuery sortQuery = new SortQuery("id", SortDirection.ASC);

        query.setPage(pageQuery);
        query.setSort(sortQuery);
        query.setBudgetId(1007L);

        super.post(Endpoints.TRANSACTIONS_SEARCH,
                query,
                HttpStatus.BAD_REQUEST,
                jsonPath("fieldErrors.length()", is(3)),
                jsonPath(
                        "fieldErrors.[?(@.field == \"page.pageNumber\" && @.constraintName == \"Min\")]").exists(),
                jsonPath(
                        "fieldErrors.[?(@.field == \"page.pageSize\" && @.constraintName == \"Min\")]").exists(),
                jsonPath(
                        "fieldErrors.[?(@.field == \"budgetId\" && @.constraintName == \"CanAccessBudget\")]").exists()
        );

        pageQuery.setPageNumber(0);
        pageQuery.setPageSize(1);
        query.setBudgetId(1001L);

        //Test empty sort
        sortQuery = new SortQuery();

        query.setSort(sortQuery);

        super.post(Endpoints.TRANSACTIONS_SEARCH,
                query,
                HttpStatus.BAD_REQUEST,
                jsonPath("fieldErrors.length()", is(2)),
                jsonPath(
                        "fieldErrors.[?(@.field == \"sort.field\" && @.constraintName == \"NotEmpty\")]").exists(),
                jsonPath(
                        "fieldErrors.[?(@.field == \"sort.direction\" && @.constraintName == \"NotNull\")]").exists()
        );
    }

    @Test
    @WithLocalMockedUser(username = Constants.FIRST_USER_USERNAME)
    public void testUpdateTag_validPayload_shouldUpdateHideAndScope() throws Exception {
        UpdateTagDto updateDto = new UpdateTagDto();
        updateDto.setTagName("DM Updated");
        updateDto.setBudgetId(1001L);
        updateDto.setBudgetCap(BigDecimal.valueOf(120));
        updateDto.setActive(false);
        updateDto.setTransactionType(TransactionType.EXPENSE);
        updateDto.setCategoryIds(List.of(1001L));

        super.pathVariables.add(1001L);
        super.putOK(Endpoints.TAG, updateDto);

        Tag updated = this.tagRepository.findById(1001L).orElseThrow();
        assertThat(updated.getTagName()).isEqualTo("DM Updated");
        assertThat(updated.getActive()).isFalse();
        assertThat(updated.getTransactionType()).isEqualTo(TransactionType.EXPENSE);
    }

    @Test
    @WithLocalMockedUser(username = Constants.FIRST_USER_USERNAME)
    public void testUpdateTag_invalidCategoryFromOtherBudget_shouldReturnBadRequest()
            throws Exception {
        UpdateTagDto updateDto = new UpdateTagDto();
        updateDto.setTagName("DM Invalid Cat");
        updateDto.setBudgetId(1001L);
        updateDto.setActive(true);
        updateDto.setCategoryIds(List.of(1002L));

        super.pathVariables.add(1001L);
        super.put(
                Endpoints.TAG,
                updateDto,
                HttpStatus.BAD_REQUEST,
                jsonPath(
                        "fieldErrors.[?(@.field == \"categoryIds\" && @.constraintName == \"ValidTagCategories\")]").exists()
        );
    }
}
