package com.ottduck.dto.comment;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

@JsonIgnoreProperties(ignoreUnknown = true)
public record CommentUpdateRequest(String commentContent) {
}
