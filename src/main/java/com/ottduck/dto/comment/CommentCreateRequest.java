package com.ottduck.dto.comment;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

@JsonIgnoreProperties(ignoreUnknown = true)
public record CommentCreateRequest(String commentContent, Integer parentId) {
}
