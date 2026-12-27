package com.ottduck.service.review;

import java.util.List;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.ottduck.dto.review.ReviewDraftDTO;
import com.ottduck.mapper.review.ReviewDraftMapper;

@Service
public class ReviewDraftService {

	@Autowired
	private ReviewDraftMapper reviewDraftMapper;

	@Transactional
	public String saveOrUpdateDraft(ReviewDraftDTO draftDTO) {
		// 신규 임시저장인 경우
		if (draftDTO.getReviewDraftId() == 0) {
			int currentCount = reviewDraftMapper.countDraftByMemberId(draftDTO.getMemberId());
			
			// 최대 5개 제한
			if (currentCount >= 5) {
				return "MAX_LIMIT_EXCEEDED";
			}
			// 신규 저장 (INSERT)
			reviewDraftMapper.insertDraft(draftDTO);
		} else {
			
			// 기존 임시저장 글 수정 후 처리된 행의 개수를 반환받음
			int updatedCount = reviewDraftMapper.updateDraft(draftDTO);
			
			// 수정할 수 있는 임시저장 글이 없는 경우
			if (updatedCount == 0) {
				return "DRAFT_NOT_FOUND";
			}
		}
		
		// 정상 저장된 임시저장 글 번호 반환
		return String.valueOf(draftDTO.getReviewDraftId());
	}
	
	// 필요 시 컨트롤러에서 임시저장 개수만 따로 조회할 수 있도록 하는 메서드
	public int countDraftByMemberId(int memberId) {
		return reviewDraftMapper.countDraftByMemberId(memberId);
	}

	public List<ReviewDraftDTO> getDraftList(int memberId) {
        return reviewDraftMapper.selectDraftListByMemberId(memberId);
    }

	// 임시저장 글 번호와 로그인한 회원 번호를 이용하여 상세 조회
	public ReviewDraftDTO getDraftDetail(int reviewDraftId, int memberId) {
        return reviewDraftMapper.selectDraftById(reviewDraftId, memberId);
    }

	public boolean deleteDraft(int reviewDraftId, int memberId) {
		// 삭제된 행의 개수 반환 받은 후 1개 이상인지 확인. '1>0'이 되면 true가 되서 controller의 'isDeleted'변수에 true가 대입됨.
		return reviewDraftMapper.deleteDraftById(reviewDraftId, memberId) > 0;
    }
}