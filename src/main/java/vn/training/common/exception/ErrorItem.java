package vn.training.common.exception;

import com.fasterxml.jackson.annotation.JsonInclude;

// Một phần tử trong mảng errors của ProblemDetail, field dạng members[0].userId
@JsonInclude(JsonInclude.Include.NON_NULL)
public record ErrorItem(String field, String code, String message) {}
