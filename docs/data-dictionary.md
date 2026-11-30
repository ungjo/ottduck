# 데이터 명세서

OTTDuck의 MySQL 데이터베이스는 31개 테이블로 구성됩니다. 아래 표의 `PK`는 기본 키, `FK`는 외래 키, `UNIQUE`는 중복을 허용하지 않는 키입니다.

## 회원과 장르

### 회원 · `member`

| 컬럼 | 의미 | 자료형 | NULL 허용 | 기본값·속성 | 키·참조 |
|---|---|---|:---:|---|---|
| `member_id` | 회원 ID | `INT` | 아니오 | `AUTO_INCREMENT` | PK |
| `member_loginid` | 로그인 아이디 | `VARCHAR(20)` | 예 | — | UNIQUE |
| `member_pwd` | 비밀번호 | `VARCHAR(255)` | 예 | — | — |
| `member_name` | 표시 이름 | `VARCHAR(20)` | 아니오 | — | — |
| `member_email` | 이메일 | `VARCHAR(100)` | 아니오 | — | UNIQUE |
| `member_phone` | 전화번호 | `VARCHAR(20)` | 예 | — | — |
| `member_grade` | 회원 등급 | `ENUM('시청자','평론가','관리자')` | 아니오 | `시청자` | — |
| `member_point` | 보유 포인트 | `INT` | 아니오 | `0` | — |
| `member_delete_status` | 탈퇴 상태 | `ENUM('정상','탈퇴')` | 아니오 | `정상` | — |
| `member_created_at` | 가입 일시 | `DATETIME` | 아니오 | `CURRENT_TIMESTAMP` | — |
| `member_deleted_at` | 탈퇴 일시 | `DATETIME` | 예 | — | — |
| `member_profile_img` | 프로필 이미지 파일명 | `VARCHAR(500)` | 예 | — | — |
| `member_grade_status` | 등급 신청 상태 | `ENUM('미신청','신청','승인','반려')` | 아니오 | `미신청` | — |

### 소셜 로그인 · `member_social`

| 컬럼 | 의미 | 자료형 | NULL 허용 | 기본값·속성 | 키·참조 |
|---|---|---|:---:|---|---|
| `member_social_id` | 소셜 로그인 ID | `INT` | 아니오 | `AUTO_INCREMENT` | PK |
| `member_id` | 연결된 회원 | `INT` | 아니오 | — | FK → `member.member_id` (CASCADE) |
| `member_social_type` | 소셜 로그인 제공자 | `VARCHAR(20)` | 아니오 | — | — |
| `member_social_key` | 제공자 측 사용자 식별값 | `VARCHAR(200)` | 아니오 | — | — |

중복 불가 조합 `(member_social_type, member_social_key)`

### 장르 · `genre_category`

| 컬럼 | 의미 | 자료형 | NULL 허용 | 기본값·속성 | 키·참조 |
|---|---|---|:---:|---|---|
| `genre_category_id` | 장르 ID | `INT` | 아니오 | `AUTO_INCREMENT` | PK |
| `genre_category_name` | 장르 이름 | `VARCHAR(20)` | 아니오 | — | — |

### 회원 선호 장르 · `member_mapping`

| 컬럼 | 의미 | 자료형 | NULL 허용 | 기본값·속성 | 키·참조 |
|---|---|---|:---:|---|---|
| `member_mapping_id` | 선호 장르 등록 ID | `INT` | 아니오 | `AUTO_INCREMENT` | PK |
| `member_id` | 회원 | `INT` | 아니오 | — | FK → `member.member_id` (CASCADE) |
| `genre_category_id` | 선호 장르 | `INT` | 아니오 | — | FK → `genre_category.genre_category_id` (NO ACTION) |

중복 불가 조합 `(member_id, genre_category_id)`

### 회원 탈퇴 이력 · `member_withdrawal_log`

| 컬럼 | 의미 | 자료형 | NULL 허용 | 기본값·속성 | 키·참조 |
|---|---|---|:---:|---|---|
| `member_withdrawal_log_id` | 탈퇴 이력 ID | `INT` | 아니오 | `AUTO_INCREMENT` | PK |
| `member_id` | 탈퇴 당시 회원 ID | `INT` | 아니오 | — | — |
| `member_name` | 탈퇴 당시 회원 이름 | `VARCHAR(20)` | 아니오 | — | — |
| `withdrawn_at` | 탈퇴 처리 일시 | `DATETIME` | 아니오 | `CURRENT_TIMESTAMP` | — |

## 리뷰 게시판

### 리뷰 · `review`

| 컬럼 | 의미 | 자료형 | NULL 허용 | 기본값·속성 | 키·참조 |
|---|---|---|:---:|---|---|
| `review_id` | 리뷰 ID | `INT` | 아니오 | `AUTO_INCREMENT` | PK |
| `member_id` | 작성자 | `INT` | 아니오 | — | FK → `member.member_id` (CASCADE) |
| `review_platform` | OTT 플랫폼 | `VARCHAR(50)` | 아니오 | — | — |
| `review_related` | 관련 작품 | `VARCHAR(50)` | 예 | — | — |
| `review_title` | 제목 | `VARCHAR(200)` | 아니오 | — | — |
| `review_content` | 본문 | `TEXT` | 아니오 | — | — |
| `review_img` | 대표 이미지 파일명 | `VARCHAR(500)` | 예 | — | — |
| `review_hit` | 조회 수 | `INT` | 아니오 | `0` | — |
| `review_rating` | 작성자 평점 | `DECIMAL(2,1)` | 예 | — | — |
| `review_rewarded_like_count` | 포인트 지급 기준에 마지막으로 도달한 좋아요 수 | `INT` | 아니오 | `0` | — |
| `review_highlighted` | 하이라이트 여부 | `ENUM('N','Y')` | 아니오 | `N` | — |
| `review_highlight_started_at` | 하이라이트 시작 일시 | `DATETIME` | 예 | — | — |
| `review_highlight_expired_at` | 하이라이트 종료 일시 | `DATETIME` | 예 | — | — |
| `review_created_at` | 작성 일시 | `DATETIME` | 아니오 | `CURRENT_TIMESTAMP` | — |
| `review_updated_at` | 수정 일시 | `DATETIME` | 예 | — | — |

### 리뷰 장르 · `review_mapping`

| 컬럼 | 의미 | 자료형 | NULL 허용 | 기본값·속성 | 키·참조 |
|---|---|---|:---:|---|---|
| `review_id` | 리뷰 | `INT` | 아니오 | — | FK → `review.review_id` (CASCADE)<br>복합 PK |
| `genre_category_id` | 장르 | `INT` | 아니오 | — | FK → `genre_category.genre_category_id` (NO ACTION)<br>복합 PK |

복합 기본 키 `(review_id, genre_category_id)`

### 임시저장 글 · `review_draft`

| 컬럼 | 의미 | 자료형 | NULL 허용 | 기본값·속성 | 키·참조 |
|---|---|---|:---:|---|---|
| `review_draft_id` | 임시글 ID | `INT` | 아니오 | `AUTO_INCREMENT` | PK |
| `member_id` | 작성자 | `INT` | 아니오 | — | FK → `member.member_id` (CASCADE) |
| `review_draft_title` | 제목 | `VARCHAR(200)` | 예 | — | — |
| `review_draft_related` | 관련 작품 | `VARCHAR(50)` | 예 | — | — |
| `review_draft_content` | 본문 | `TEXT` | 예 | — | — |
| `review_draft_saved_at` | 마지막 저장 일시 | `DATETIME` | 아니오 | `CURRENT_TIMESTAMP` | — |

### 리뷰 좋아요 · `review_like`

| 컬럼 | 의미 | 자료형 | NULL 허용 | 기본값·속성 | 키·참조 |
|---|---|---|:---:|---|---|
| `review_like_id` | 좋아요 ID | `INT` | 아니오 | `AUTO_INCREMENT` | PK |
| `review_id` | 리뷰 | `INT` | 아니오 | — | FK → `review.review_id` (CASCADE) |
| `member_id` | 좋아요를 누른 회원 | `INT` | 아니오 | — | FK → `member.member_id` (CASCADE) |
| `review_like_created_at` | 좋아요 등록 일시 | `DATETIME` | 아니오 | `CURRENT_TIMESTAMP` | — |

중복 불가 조합 `(review_id, member_id)`

### 북마크 · `bookmark`

| 컬럼 | 의미 | 자료형 | NULL 허용 | 기본값·속성 | 키·참조 |
|---|---|---|:---:|---|---|
| `bookmark_id` | 북마크 ID | `INT` | 아니오 | `AUTO_INCREMENT` | PK |
| `review_id` | 저장한 리뷰 | `INT` | 아니오 | — | FK → `review.review_id` (CASCADE) |
| `member_id` | 저장한 회원 | `INT` | 아니오 | — | FK → `member.member_id` (CASCADE) |
| `bookmark_created_at` | 저장 일시 | `DATETIME` | 아니오 | `CURRENT_TIMESTAMP` | — |

중복 불가 조합 `(review_id, member_id)`

### 리뷰 신고 · `review_report`

| 컬럼 | 의미 | 자료형 | NULL 허용 | 기본값·속성 | 키·참조 |
|---|---|---|:---:|---|---|
| `review_report_id` | 신고 ID | `INT` | 아니오 | `AUTO_INCREMENT` | PK |
| `review_id` | 신고 대상 리뷰 | `INT` | 예 | — | FK → `review.review_id` (SET NULL) |
| `member_id` | 신고자 | `INT` | 아니오 | — | FK → `member.member_id` (CASCADE) |
| `review_report_reason` | 신고 사유 | `VARCHAR(200)` | 아니오 | — | — |
| `review_report_status` | 처리 상태 | `ENUM('접수','처리중','처리완료')` | 아니오 | `접수` | — |
| `review_report_created_at` | 접수 일시 | `DATETIME` | 아니오 | `CURRENT_TIMESTAMP` | — |
| `review_report_content` | 신고 상세 내용 | `VARCHAR(200)` | 아니오 | — | — |

## 댓글과 대댓글

### 댓글과 대댓글 · `comment`

| 컬럼 | 의미 | 자료형 | NULL 허용 | 기본값·속성 | 키·참조 |
|---|---|---|:---:|---|---|
| `comment_id` | 댓글 ID | `INT` | 아니오 | `AUTO_INCREMENT` | PK |
| `member_id` | 작성자 | `INT` | 아니오 | — | FK → `member.member_id` (CASCADE) |
| `review_id` | 리뷰 | `INT` | 아니오 | — | FK → `review.review_id` (CASCADE) |
| `parent_id` | 상위 댓글 ID. 최상위 댓글은 NULL | `INT` | 예 | — | FK → `comment.comment_id` (CASCADE) |
| `comment_content` | 내용 | `TEXT` | 아니오 | — | — |
| `comment_delete_status` | 삭제 상태 | `ENUM('정상','삭제')` | 아니오 | `정상` | — |
| `comment_created_at` | 작성 일시 | `DATETIME` | 아니오 | `CURRENT_TIMESTAMP` | — |
| `comment_updated_at` | 수정 일시 | `DATETIME` | 아니오 | `CURRENT_TIMESTAMP` | — |

### 댓글 좋아요 · `comment_like`

| 컬럼 | 의미 | 자료형 | NULL 허용 | 기본값·속성 | 키·참조 |
|---|---|---|:---:|---|---|
| `comment_like_id` | 좋아요 ID | `INT` | 아니오 | `AUTO_INCREMENT` | PK |
| `comment_id` | 대상 댓글 또는 대댓글 | `INT` | 아니오 | — | FK → `comment.comment_id` (CASCADE) |
| `member_id` | 좋아요를 누른 회원 | `INT` | 아니오 | — | FK → `member.member_id` (CASCADE) |

중복 불가 조합 `(comment_id, member_id)`

### 댓글 신고 · `comment_report`

| 컬럼 | 의미 | 자료형 | NULL 허용 | 기본값·속성 | 키·참조 |
|---|---|---|:---:|---|---|
| `comment_report_id` | 신고 ID | `INT` | 아니오 | `AUTO_INCREMENT` | PK |
| `comment_id` | 신고 대상 댓글 | `INT` | 예 | — | FK → `comment.comment_id` (SET NULL) |
| `member_id` | 신고자 | `INT` | 아니오 | — | FK → `member.member_id` (CASCADE) |
| `comment_report_reason` | 신고 사유 | `VARCHAR(200)` | 아니오 | — | — |
| `comment_report_status` | 처리 상태 | `ENUM('접수','처리중','처리완료')` | 아니오 | `접수` | — |
| `comment_report_created_at` | 접수 일시 | `DATETIME` | 아니오 | `CURRENT_TIMESTAMP` | — |
| `comment_report_content` | 신고 상세 내용 | `VARCHAR(200)` | 아니오 | — | — |

## 채팅

### 채팅방 · `chatroom`

| 컬럼 | 의미 | 자료형 | NULL 허용 | 기본값·속성 | 키·참조 |
|---|---|---|:---:|---|---|
| `chatroom_id` | 채팅방 ID | `INT` | 아니오 | `AUTO_INCREMENT` | PK |
| `member_id` | 개설자 | `INT` | 아니오 | — | FK → `member.member_id` (CASCADE) |
| `chatroom_title` | 채팅방 이름 | `VARCHAR(100)` | 아니오 | — | — |
| `chatroom_max_member` | 최대 인원 | `INT` | 아니오 | `30` | — |
| `chatroom_created_at` | 개설 일시 | `DATETIME` | 아니오 | `CURRENT_TIMESTAMP` | — |

### 채팅방 참여 · `chat_member`

| 컬럼 | 의미 | 자료형 | NULL 허용 | 기본값·속성 | 키·참조 |
|---|---|---|:---:|---|---|
| `chat_member_id` | 참여 ID | `INT` | 아니오 | `AUTO_INCREMENT` | PK |
| `member_id` | 회원 | `INT` | 아니오 | — | FK → `member.member_id` (CASCADE) |
| `chatroom_id` | 채팅방 | `INT` | 아니오 | — | FK → `chatroom.chatroom_id` (CASCADE) |
| `active_member_id` | 참여 중인 회원 ID | `INT` | 예 | 참여 중이면 `member_id`, 그 외에는 `NULL` (가상 컬럼) | UNIQUE |
| `chat_member_created_at` | 참여 등록 일시 | `DATETIME` | 아니오 | `CURRENT_TIMESTAMP` | — |
| `chat_member_role` | 방에서의 역할 | `ENUM('방장','참여자')` | 아니오 | `참여자` | — |
| `chat_member_status` | 참여 상태 | `ENUM('참여중','퇴장','강퇴')` | 아니오 | `참여중` | — |

중복 불가 조합 `(member_id, chatroom_id)`

### 채팅 메시지 · `chat_message`

| 컬럼 | 의미 | 자료형 | NULL 허용 | 기본값·속성 | 키·참조 |
|---|---|---|:---:|---|---|
| `chat_message_id` | 메시지 ID | `INT` | 아니오 | `AUTO_INCREMENT` | PK |
| `chatroom_id` | 채팅방 | `INT` | 아니오 | — | FK → `chatroom.chatroom_id` (CASCADE) |
| `member_id` | 보낸 회원 | `INT` | 아니오 | — | FK → `member.member_id` (CASCADE) |
| `chat_message_content` | 메시지 내용 | `TEXT` | 아니오 | — | — |
| `chat_message_created_at` | 전송 일시 | `DATETIME` | 아니오 | `CURRENT_TIMESTAMP` | — |

### 채팅 경고 · `chat_warning`

| 컬럼 | 의미 | 자료형 | NULL 허용 | 기본값·속성 | 키·참조 |
|---|---|---|:---:|---|---|
| `chat_warning_id` | 채팅 경고 ID | `INT` | 아니오 | `AUTO_INCREMENT` | PK |
| `member_id` | 경고 대상 회원 | `INT` | 아니오 | — | FK → `member.member_id` (CASCADE) |
| `chatroom_id` | 채팅방 | `INT` | 아니오 | — | FK → `chatroom.chatroom_id` (CASCADE) |
| `chat_message_id` | 대상 메시지 | `INT` | 아니오 | — | FK → `chat_message.chat_message_id` (CASCADE) |
| `chat_warning_reason` | 경고 사유 | `VARCHAR(200)` | 아니오 | — | — |
| `chat_warning_created_at` | 경고 일시 | `DATETIME` | 아니오 | `CURRENT_TIMESTAMP` | — |

## 퀴즈와 포인트

### 퀴즈 문항 · `quiz`

| 컬럼 | 의미 | 자료형 | NULL 허용 | 기본값·속성 | 키·참조 |
|---|---|---|:---:|---|---|
| `quiz_id` | 퀴즈 ID | `INT` | 아니오 | `AUTO_INCREMENT` | PK |
| `quiz_content` | 문제 내용 | `TEXT` | 아니오 | — | — |
| `quiz_type` | 문제 유형 | `ENUM('객관식','ox')` | 아니오 | — | — |
| `quiz_option1` | 객관식 보기 1 | `VARCHAR(200)` | 예 | — | — |
| `quiz_option2` | 객관식 보기 2 | `VARCHAR(200)` | 예 | — | — |
| `quiz_option3` | 객관식 보기 3 | `VARCHAR(200)` | 예 | — | — |
| `quiz_option4` | 객관식 보기 4 | `VARCHAR(200)` | 예 | — | — |
| `quiz_answer` | 객관식 정답 번호 | `INT` | 예 | — | — |
| `quiz_explanation` | 정답 해설 | `TEXT` | 예 | — | — |
| `quiz_ox` | OX 문항 | `TEXT` | 예 | — | — |
| `quiz_ox_answer` | OX 정답 (1은 O, 0은 X) | `INT` | 예 | — | — |
| `quiz_point` | 정답 보상 포인트 | `INT` | 아니오 | `100` | — |

### 퀴즈 응답 이력 · `quiz_attempt`

| 컬럼 | 의미 | 자료형 | NULL 허용 | 기본값·속성 | 키·참조 |
|---|---|---|:---:|---|---|
| `quiz_attempt_id` | 응답 ID | `INT` | 아니오 | `AUTO_INCREMENT` | PK |
| `quiz_id` | 퀴즈 | `INT` | 아니오 | — | FK → `quiz.quiz_id` (CASCADE) |
| `member_id` | 응답한 회원 | `INT` | 아니오 | — | FK → `member.member_id` (CASCADE) |
| `quiz_attempt_check` | 정답 여부 (1은 정답, 0은 오답) | `INT` | 아니오 | — | — |
| `quiz_attempt_attempted_at` | 응답 일시 | `DATETIME` | 아니오 | `CURRENT_TIMESTAMP` | — |
| `quiz_attempt_date` | 응답 날짜 | `DATE` | 아니오 | — | — |

### 포인트 이력 · `point_history`

| 컬럼 | 의미 | 자료형 | NULL 허용 | 기본값·속성 | 키·참조 |
|---|---|---|:---:|---|---|
| `point_history_id` | 포인트 이력 ID | `INT` | 아니오 | `AUTO_INCREMENT` | PK |
| `member_id` | 회원 | `INT` | 아니오 | — | FK → `member.member_id` (CASCADE) |
| `point_history_amount` | 포인트 수량 | `INT` | 아니오 | — | — |
| `point_history_type` | 변동 유형 | `ENUM('적립','사용','만료')` | 아니오 | — | — |
| `point_history_reason` | 변동 사유 | `VARCHAR(100)` | 아니오 | — | — |
| `point_history_created_at` | 기록 일시 | `DATETIME` | 아니오 | `CURRENT_TIMESTAMP` | — |
| `point_history_updated_at` | 수정 일시 | `DATETIME` | 아니오 | `CURRENT_TIMESTAMP` | — |

## 공지와 문의

### 공지사항 · `notice`

| 컬럼 | 의미 | 자료형 | NULL 허용 | 기본값·속성 | 키·참조 |
|---|---|---|:---:|---|---|
| `notice_id` | 공지 ID | `INT` | 아니오 | `AUTO_INCREMENT` | PK |
| `notice_title` | 제목 | `VARCHAR(200)` | 아니오 | — | — |
| `notice_content` | 내용 | `TEXT` | 아니오 | — | — |
| `notice_hit` | 조회 수 | `INT` | 아니오 | `0` | — |
| `notice_created_at` | 작성 일시 | `DATETIME` | 아니오 | `CURRENT_TIMESTAMP` | — |
| `notice_updated_at` | 수정 일시 | `DATETIME` | 아니오 | `CURRENT_TIMESTAMP` | — |

### 문의 글 · `qna`

| 컬럼 | 의미 | 자료형 | NULL 허용 | 기본값·속성 | 키·참조 |
|---|---|---|:---:|---|---|
| `qna_id` | 문의 ID | `INT` | 아니오 | `AUTO_INCREMENT` | PK |
| `member_id` | 작성자 | `INT` | 아니오 | — | FK → `member.member_id` (CASCADE) |
| `qna_title` | 제목 | `VARCHAR(200)` | 아니오 | — | — |
| `qna_content` | 내용 | `TEXT` | 아니오 | — | — |
| `qna_hit` | 조회 수 | `INT` | 아니오 | `0` | — |
| `qna_created_at` | 작성 일시 | `DATETIME` | 아니오 | `CURRENT_TIMESTAMP` | — |
| `qna_updated_at` | 수정 일시 | `DATETIME` | 아니오 | `CURRENT_TIMESTAMP` | — |
| `qna_status` | 답변 상태 | `ENUM('답변대기','답변완료')` | 아니오 | `답변대기` | — |
| `qna_is_secret` | 공개 여부 | `ENUM('공개','비밀')` | 아니오 | `공개` | — |

### 문의 댓글 · `qna_comment`

| 컬럼 | 의미 | 자료형 | NULL 허용 | 기본값·속성 | 키·참조 |
|---|---|---|:---:|---|---|
| `qna_comment_id` | 문의 댓글 ID | `INT` | 아니오 | `AUTO_INCREMENT` | PK |
| `qna_id` | 문의 | `INT` | 아니오 | — | FK → `qna.qna_id` (CASCADE) |
| `member_id` | 작성자 | `INT` | 아니오 | — | FK → `member.member_id` (CASCADE) |
| `qna_comment_content` | 댓글 내용 | `TEXT` | 아니오 | — | — |
| `qna_comment_created_at` | 작성 일시 | `DATETIME` | 아니오 | `CURRENT_TIMESTAMP` | — |
| `qna_comment_updated_at` | 수정 일시 | `DATETIME` | 아니오 | `CURRENT_TIMESTAMP` | — |

### 관리자 답변 · `admin_answer`

| 컬럼 | 의미 | 자료형 | NULL 허용 | 기본값·속성 | 키·참조 |
|---|---|---|:---:|---|---|
| `admin_answer_id` | 답변 ID | `INT` | 아니오 | `AUTO_INCREMENT` | PK |
| `qna_id` | 문의 | `INT` | 아니오 | — | FK → `qna.qna_id` (CASCADE) |
| `admin_answer_content` | 답변 내용 | `TEXT` | 아니오 | — | — |
| `admin_answer_created_at` | 작성 일시 | `DATETIME` | 아니오 | `CURRENT_TIMESTAMP` | — |
| `admin_answer_updated_at` | 수정 일시 | `DATETIME` | 아니오 | `CURRENT_TIMESTAMP` | — |

### 문의 글 신고 · `qna_report`

| 컬럼 | 의미 | 자료형 | NULL 허용 | 기본값·속성 | 키·참조 |
|---|---|---|:---:|---|---|
| `qna_report_id` | 신고 ID | `INT` | 아니오 | `AUTO_INCREMENT` | PK |
| `qna_id` | 신고 대상 문의 | `INT` | 예 | — | FK → `qna.qna_id` (SET NULL) |
| `member_id` | 신고자 | `INT` | 아니오 | — | FK → `member.member_id` (CASCADE) |
| `qna_report_reason` | 신고 사유 | `VARCHAR(200)` | 아니오 | — | — |
| `qna_report_status` | 처리 상태 | `ENUM('접수','처리중','처리완료')` | 아니오 | `접수` | — |
| `qna_report_created_at` | 접수 일시 | `DATETIME` | 아니오 | `CURRENT_TIMESTAMP` | — |
| `qna_report_content` | 신고 상세 내용 | `VARCHAR(200)` | 아니오 | — | — |

### 문의 댓글 신고 · `qna_comment_report`

| 컬럼 | 의미 | 자료형 | NULL 허용 | 기본값·속성 | 키·참조 |
|---|---|---|:---:|---|---|
| `qna_comment_report_id` | 신고 ID | `INT` | 아니오 | `AUTO_INCREMENT` | PK |
| `qna_comment_id` | 신고 대상 문의 댓글 | `INT` | 예 | — | FK → `qna_comment.qna_comment_id` (SET NULL) |
| `member_id` | 신고자 | `INT` | 아니오 | — | FK → `member.member_id` (CASCADE) |
| `qna_comment_report_reason` | 신고 사유 | `VARCHAR(200)` | 아니오 | — | — |
| `qna_comment_report_status` | 처리 상태 | `ENUM('접수','처리중','처리완료')` | 아니오 | `접수` | — |
| `qna_comment_report_created_at` | 접수 일시 | `DATETIME` | 아니오 | `CURRENT_TIMESTAMP` | — |
| `qna_comment_report_content` | 신고 상세 내용 | `VARCHAR(200)` | 아니오 | — | — |

## 운영과 알림

### 회원 경고 · `warning`

| 컬럼 | 의미 | 자료형 | NULL 허용 | 기본값·속성 | 키·참조 |
|---|---|---|:---:|---|---|
| `warning_id` | 경고 ID | `INT` | 아니오 | `AUTO_INCREMENT` | PK |
| `member_id` | 경고 대상 회원 | `INT` | 아니오 | — | FK → `member.member_id` (CASCADE) |
| `warning_reason` | 경고 사유 | `VARCHAR(200)` | 아니오 | — | — |
| `warning_status` | 경고 상태 | `ENUM('유효','포인트차감취소')` | 아니오 | `유효` | — |
| `warning_created_at` | 경고 일시 | `DATETIME` | 아니오 | `CURRENT_TIMESTAMP` | — |

### 금칙어 · `bad_word`

| 컬럼 | 의미 | 자료형 | NULL 허용 | 기본값·속성 | 키·참조 |
|---|---|---|:---:|---|---|
| `bad_word_id` | 금칙어 ID | `INT` | 아니오 | `AUTO_INCREMENT` | PK |
| `bad_word_content` | 금칙어 | `VARCHAR(50)` | 아니오 | — | — |

### 메인 배너 · `banner`

| 컬럼 | 의미 | 자료형 | NULL 허용 | 기본값·속성 | 키·참조 |
|---|---|---|:---:|---|---|
| `banner_id` | 배너 ID | `INT` | 아니오 | `AUTO_INCREMENT` | PK |
| `banner_title` | 제목 | `VARCHAR(100)` | 아니오 | — | — |
| `banner_content` | 소개 문구 | `TEXT` | 아니오 | — | — |
| `banner_img` | 배너 이미지 | `VARCHAR(500)` | 아니오 | — | — |
| `banner_badge` | 배지 문구 | `VARCHAR(50)` | 아니오 | `''` | — |

### 회원 알림 · `notifications`

| 컬럼 | 의미 | 자료형 | NULL 허용 | 기본값·속성 | 키·참조 |
|---|---|---|:---:|---|---|
| `notifications_id` | 알림 ID | `INT` | 아니오 | `AUTO_INCREMENT` | PK |
| `member_id` | 수신 회원 | `INT` | 아니오 | — | FK → `member.member_id` (CASCADE) |
| `notifications_type` | 알림 유형 | `VARCHAR(50)` | 아니오 | — | — |
| `notifications_content` | 알림 내용 | `VARCHAR(200)` | 아니오 | — | — |
| `notifications_target_type` | 이동할 대상 유형 | `VARCHAR(20)` | 예 | — | — |
| `notifications_read_status` | 읽음 상태 | `ENUM('안읽음','읽음')` | 아니오 | `안읽음` | — |
| `notifications_created_at` | 생성 일시 | `DATETIME` | 아니오 | `CURRENT_TIMESTAMP` | — |
