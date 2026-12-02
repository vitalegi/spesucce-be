package it.vitalegi.spesucce.category;

import lombok.Data;

@Data
public class Category {
    private Long id;
    private Long boardId;
    private String name;
    private CategoryType type;
}
