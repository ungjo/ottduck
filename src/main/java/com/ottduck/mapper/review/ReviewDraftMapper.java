package com.ottduck.mapper.review;

import java.util.List;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param; // Param : MyBatis에서 제공하는 어노테이션. Mapper.xml에서 어떤 이름으로 사용할지 지정하는 역할.
import com.ottduck.dto.review.ReviewDraftDTO;

@Mapper
public interface ReviewDraftMapper {
	
	// 1. 해당 회원의 현재 임시저장 개수 조회
	int countDraftByMemberId(int memberId);
	
	// 2. 신규 임시저장 INSERT
	void insertDraft(ReviewDraftDTO draftDTO);
	
	// 3. 임시저장 글 수정 처리된 행의 개수 반환
	int updateDraft(ReviewDraftDTO draftDTO);
	
	// 4. 회원의 임시저장 목록 조회
	List<ReviewDraftDTO> selectDraftListByMemberId(int memberId);
	
	// 5. 임시저장 글 번호와 회원 번호를 이용한 상세 조회
	ReviewDraftDTO selectDraftById(
			@Param("reviewDraftId") int reviewDraftId,
			@Param("memberId") int memberId
	);
	
	// 6. 임시저장 글 번호와 회원 번호가 일치하는 글 삭제
	int deleteDraftById(
		@Param("reviewDraftId") int reviewDraftId,
		@Param("memberId") int memberId
	);
}
