package com.example.challenge.library;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class Member {

    private String memberId;
    private String name;

    @Builder.Default
    private List<Book> borrowedBooks = new ArrayList<>();

    @Builder.Default
    private BigDecimal fineBalance = BigDecimal.ZERO;
}

