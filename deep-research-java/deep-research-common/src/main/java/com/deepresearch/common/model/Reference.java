package com.deepresearch.common.model;

import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
public class Reference {
    private Integer id;
    private String title;
    private String url;
    private String author;
    private String date;
}
