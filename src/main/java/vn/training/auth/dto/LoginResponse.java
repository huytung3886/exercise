package vn.training.auth.dto;

// Token nằm trong cookie, body chỉ báo access token còn sống bao nhiêu giây
public record LoginResponse(long expiresIn) {}
