package com.momo.savanger.api.tag;

import com.momo.savanger.api.category.CategoryDto;
import java.util.List;
import lombok.Data;
import lombok.EqualsAndHashCode;

@Data
@EqualsAndHashCode(callSuper = true)
public class TagDetailedDto extends TagDto {

    private List<CategoryDto> categories;
}
