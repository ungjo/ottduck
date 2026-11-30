# ottduck (OTT덕후)

OTT 콘텐츠에 대한 리뷰와 소통(게시판·댓글·실시간 채팅)을 중심으로, 퀴즈 미니게임을 통해 포인트를 적립하고
이를 활동 혜택(게시글 하이라이트, 경고 차감)으로 소비하는 **포인트 생태계 기반 커뮤니티 서비스**입니다.

## 데이터 명세서

OTTDuck의 MySQL 데이터베이스는 31개 테이블로 구성됩니다. 아래 표의 `PK`는 기본 키, `FK`는 외래 키, `UNIQUE`는 중복을 허용하지 않는 키입니다.

### 회원과 장르

#### 회원 · `member`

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

#### 소셜 로그인 · `member_social`

| 컬럼 | 의미 | 자료형 | NULL 허용 | 기본값·속성 | 키·참조 |
|---|---|---|:---:|---|---|
| `member_social_id` | 소셜 로그인 ID | `INT` | 아니오 | `AUTO_INCREMENT` | PK |
| `member_id` | 연결된 회원 | `INT` | 아니오 | — | FK → `member.member_id` (CASCADE) |
| `member_social_type` | 소셜 로그인 제공자 | `VARCHAR(20)` | 아니오 | — | — |
| `member_social_key` | 제공자 측 사용자 식별값 | `VARCHAR(200)` | 아니오 | — | — |

중복 불가 조합 `(member_social_type, member_social_key)`

#### 장르 · `genre_category`

| 컬럼 | 의미 | 자료형 | NULL 허용 | 기본값·속성 | 키·참조 |
|---|---|---|:---:|---|---|
| `genre_category_id` | 장르 ID | `INT` | 아니오 | `AUTO_INCREMENT` | PK |
| `genre_category_name` | 장르 이름 | `VARCHAR(20)` | 아니오 | — | — |

#### 회원 선호 장르 · `member_mapping`

| 컬럼 | 의미 | 자료형 | NULL 허용 | 기본값·속성 | 키·참조 |
|---|---|---|:---:|---|---|
| `member_mapping_id` | 선호 장르 등록 ID | `INT` | 아니오 | `AUTO_INCREMENT` | PK |
| `member_id` | 회원 | `INT` | 아니오 | — | FK → `member.member_id` (CASCADE) |
| `genre_category_id` | 선호 장르 | `INT` | 아니오 | — | FK → `genre_category.genre_category_id` (NO ACTION) |

중복 불가 조합 `(member_id, genre_category_id)`

#### 회원 탈퇴 이력 · `member_withdrawal_log`

| 컬럼 | 의미 | 자료형 | NULL 허용 | 기본값·속성 | 키·참조 |
|---|---|---|:---:|---|---|
| `member_withdrawal_log_id` | 탈퇴 이력 ID | `INT` | 아니오 | `AUTO_INCREMENT` | PK |
| `member_id` | 탈퇴 당시 회원 ID | `INT` | 아니오 | — | — |
| `member_name` | 탈퇴 당시 회원 이름 | `VARCHAR(20)` | 아니오 | — | — |
| `withdrawn_at` | 탈퇴 처리 일시 | `DATETIME` | 아니오 | `CURRENT_TIMESTAMP` | — |

### 리뷰 게시판

#### 리뷰 · `review`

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

#### 리뷰 장르 · `review_mapping`

| 컬럼 | 의미 | 자료형 | NULL 허용 | 기본값·속성 | 키·참조 |
|---|---|---|:---:|---|---|
| `review_id` | 리뷰 | `INT` | 아니오 | — | FK → `review.review_id` (CASCADE)<br>복합 PK |
| `genre_category_id` | 장르 | `INT` | 아니오 | — | FK → `genre_category.genre_category_id` (NO ACTION)<br>복합 PK |

복합 기본 키 `(review_id, genre_category_id)`

#### 임시저장 글 · `review_draft`

| 컬럼 | 의미 | 자료형 | NULL 허용 | 기본값·속성 | 키·참조 |
|---|---|---|:---:|---|---|
| `review_draft_id` | 임시글 ID | `INT` | 아니오 | `AUTO_INCREMENT` | PK |
| `member_id` | 작성자 | `INT` | 아니오 | — | FK → `member.member_id` (CASCADE) |
| `review_draft_title` | 제목 | `VARCHAR(200)` | 예 | — | — |
| `review_draft_related` | 관련 작품 | `VARCHAR(50)` | 예 | — | — |
| `review_draft_content` | 본문 | `TEXT` | 예 | — | — |
| `review_draft_saved_at` | 마지막 저장 일시 | `DATETIME` | 아니오 | `CURRENT_TIMESTAMP` | — |

#### 리뷰 좋아요 · `review_like`

| 컬럼 | 의미 | 자료형 | NULL 허용 | 기본값·속성 | 키·참조 |
|---|---|---|:---:|---|---|
| `review_like_id` | 좋아요 ID | `INT` | 아니오 | `AUTO_INCREMENT` | PK |
| `review_id` | 리뷰 | `INT` | 아니오 | — | FK → `review.review_id` (CASCADE) |
| `member_id` | 좋아요를 누른 회원 | `INT` | 아니오 | — | FK → `member.member_id` (CASCADE) |
| `review_like_created_at` | 좋아요 등록 일시 | `DATETIME` | 아니오 | `CURRENT_TIMESTAMP` | — |

중복 불가 조합 `(review_id, member_id)`

#### 북마크 · `bookmark`

| 컬럼 | 의미 | 자료형 | NULL 허용 | 기본값·속성 | 키·참조 |
|---|---|---|:---:|---|---|
| `bookmark_id` | 북마크 ID | `INT` | 아니오 | `AUTO_INCREMENT` | PK |
| `review_id` | 저장한 리뷰 | `INT` | 아니오 | — | FK → `review.review_id` (CASCADE) |
| `member_id` | 저장한 회원 | `INT` | 아니오 | — | FK → `member.member_id` (CASCADE) |
| `bookmark_created_at` | 저장 일시 | `DATETIME` | 아니오 | `CURRENT_TIMESTAMP` | — |

중복 불가 조합 `(review_id, member_id)`

#### 리뷰 신고 · `review_report`

| 컬럼 | 의미 | 자료형 | NULL 허용 | 기본값·속성 | 키·참조 |
|---|---|---|:---:|---|---|
| `review_report_id` | 신고 ID | `INT` | 아니오 | `AUTO_INCREMENT` | PK |
| `review_id` | 신고 대상 리뷰 | `INT` | 예 | — | FK → `review.review_id` (SET NULL) |
| `member_id` | 신고자 | `INT` | 아니오 | — | FK → `member.member_id` (CASCADE) |
| `review_report_reason` | 신고 사유 | `VARCHAR(200)` | 아니오 | — | — |
| `review_report_status` | 처리 상태 | `ENUM('접수','처리중','처리완료')` | 아니오 | `접수` | — |
| `review_report_created_at` | 접수 일시 | `DATETIME` | 아니오 | `CURRENT_TIMESTAMP` | — |
| `review_report_content` | 신고 상세 내용 | `VARCHAR(200)` | 아니오 | — | — |

### 댓글과 대댓글

#### 댓글과 대댓글 · `comment`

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

#### 댓글 좋아요 · `comment_like`

| 컬럼 | 의미 | 자료형 | NULL 허용 | 기본값·속성 | 키·참조 |
|---|---|---|:---:|---|---|
| `comment_like_id` | 좋아요 ID | `INT` | 아니오 | `AUTO_INCREMENT` | PK |
| `comment_id` | 대상 댓글 또는 대댓글 | `INT` | 아니오 | — | FK → `comment.comment_id` (CASCADE) |
| `member_id` | 좋아요를 누른 회원 | `INT` | 아니오 | — | FK → `member.member_id` (CASCADE) |

중복 불가 조합 `(comment_id, member_id)`

#### 댓글 신고 · `comment_report`

| 컬럼 | 의미 | 자료형 | NULL 허용 | 기본값·속성 | 키·참조 |
|---|---|---|:---:|---|---|
| `comment_report_id` | 신고 ID | `INT` | 아니오 | `AUTO_INCREMENT` | PK |
| `comment_id` | 신고 대상 댓글 | `INT` | 예 | — | FK → `comment.comment_id` (SET NULL) |
| `member_id` | 신고자 | `INT` | 아니오 | — | FK → `member.member_id` (CASCADE) |
| `comment_report_reason` | 신고 사유 | `VARCHAR(200)` | 아니오 | — | — |
| `comment_report_status` | 처리 상태 | `ENUM('접수','처리중','처리완료')` | 아니오 | `접수` | — |
| `comment_report_created_at` | 접수 일시 | `DATETIME` | 아니오 | `CURRENT_TIMESTAMP` | — |
| `comment_report_content` | 신고 상세 내용 | `VARCHAR(200)` | 아니오 | — | — |

### 채팅

#### 채팅방 · `chatroom`

| 컬럼 | 의미 | 자료형 | NULL 허용 | 기본값·속성 | 키·참조 |
|---|---|---|:---:|---|---|
| `chatroom_id` | 채팅방 ID | `INT` | 아니오 | `AUTO_INCREMENT` | PK |
| `member_id` | 개설자 | `INT` | 아니오 | — | FK → `member.member_id` (CASCADE) |
| `chatroom_title` | 채팅방 이름 | `VARCHAR(100)` | 아니오 | — | — |
| `chatroom_max_member` | 최대 인원 | `INT` | 아니오 | `30` | — |
| `chatroom_created_at` | 개설 일시 | `DATETIME` | 아니오 | `CURRENT_TIMESTAMP` | — |

#### 채팅방 참여 · `chat_member`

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

#### 채팅 메시지 · `chat_message`

| 컬럼 | 의미 | 자료형 | NULL 허용 | 기본값·속성 | 키·참조 |
|---|---|---|:---:|---|---|
| `chat_message_id` | 메시지 ID | `INT` | 아니오 | `AUTO_INCREMENT` | PK |
| `chatroom_id` | 채팅방 | `INT` | 아니오 | — | FK → `chatroom.chatroom_id` (CASCADE) |
| `member_id` | 보낸 회원 | `INT` | 아니오 | — | FK → `member.member_id` (CASCADE) |
| `chat_message_content` | 메시지 내용 | `TEXT` | 아니오 | — | — |
| `chat_message_created_at` | 전송 일시 | `DATETIME` | 아니오 | `CURRENT_TIMESTAMP` | — |

#### 채팅 경고 · `chat_warning`

| 컬럼 | 의미 | 자료형 | NULL 허용 | 기본값·속성 | 키·참조 |
|---|---|---|:---:|---|---|
| `chat_warning_id` | 채팅 경고 ID | `INT` | 아니오 | `AUTO_INCREMENT` | PK |
| `member_id` | 경고 대상 회원 | `INT` | 아니오 | — | FK → `member.member_id` (CASCADE) |
| `chatroom_id` | 채팅방 | `INT` | 아니오 | — | FK → `chatroom.chatroom_id` (CASCADE) |
| `chat_message_id` | 대상 메시지 | `INT` | 아니오 | — | FK → `chat_message.chat_message_id` (CASCADE) |
| `chat_warning_reason` | 경고 사유 | `VARCHAR(200)` | 아니오 | — | — |
| `chat_warning_created_at` | 경고 일시 | `DATETIME` | 아니오 | `CURRENT_TIMESTAMP` | — |

### 퀴즈와 포인트

#### 퀴즈 문항 · `quiz`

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

#### 퀴즈 응답 이력 · `quiz_attempt`

| 컬럼 | 의미 | 자료형 | NULL 허용 | 기본값·속성 | 키·참조 |
|---|---|---|:---:|---|---|
| `quiz_attempt_id` | 응답 ID | `INT` | 아니오 | `AUTO_INCREMENT` | PK |
| `quiz_id` | 퀴즈 | `INT` | 아니오 | — | FK → `quiz.quiz_id` (CASCADE) |
| `member_id` | 응답한 회원 | `INT` | 아니오 | — | FK → `member.member_id` (CASCADE) |
| `quiz_attempt_check` | 정답 여부 (1은 정답, 0은 오답) | `INT` | 아니오 | — | — |
| `quiz_attempt_attempted_at` | 응답 일시 | `DATETIME` | 아니오 | `CURRENT_TIMESTAMP` | — |
| `quiz_attempt_date` | 응답 날짜 | `DATE` | 아니오 | — | — |

#### 포인트 이력 · `point_history`

| 컬럼 | 의미 | 자료형 | NULL 허용 | 기본값·속성 | 키·참조 |
|---|---|---|:---:|---|---|
| `point_history_id` | 포인트 이력 ID | `INT` | 아니오 | `AUTO_INCREMENT` | PK |
| `member_id` | 회원 | `INT` | 아니오 | — | FK → `member.member_id` (CASCADE) |
| `point_history_amount` | 포인트 수량 | `INT` | 아니오 | — | — |
| `point_history_type` | 변동 유형 | `ENUM('적립','사용','만료')` | 아니오 | — | — |
| `point_history_reason` | 변동 사유 | `VARCHAR(100)` | 아니오 | — | — |
| `point_history_created_at` | 기록 일시 | `DATETIME` | 아니오 | `CURRENT_TIMESTAMP` | — |
| `point_history_updated_at` | 수정 일시 | `DATETIME` | 아니오 | `CURRENT_TIMESTAMP` | — |

### 공지와 문의

#### 공지사항 · `notice`

| 컬럼 | 의미 | 자료형 | NULL 허용 | 기본값·속성 | 키·참조 |
|---|---|---|:---:|---|---|
| `notice_id` | 공지 ID | `INT` | 아니오 | `AUTO_INCREMENT` | PK |
| `notice_title` | 제목 | `VARCHAR(200)` | 아니오 | — | — |
| `notice_content` | 내용 | `TEXT` | 아니오 | — | — |
| `notice_hit` | 조회 수 | `INT` | 아니오 | `0` | — |
| `notice_created_at` | 작성 일시 | `DATETIME` | 아니오 | `CURRENT_TIMESTAMP` | — |
| `notice_updated_at` | 수정 일시 | `DATETIME` | 아니오 | `CURRENT_TIMESTAMP` | — |

#### 문의 글 · `qna`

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

#### 문의 댓글 · `qna_comment`

| 컬럼 | 의미 | 자료형 | NULL 허용 | 기본값·속성 | 키·참조 |
|---|---|---|:---:|---|---|
| `qna_comment_id` | 문의 댓글 ID | `INT` | 아니오 | `AUTO_INCREMENT` | PK |
| `qna_id` | 문의 | `INT` | 아니오 | — | FK → `qna.qna_id` (CASCADE) |
| `member_id` | 작성자 | `INT` | 아니오 | — | FK → `member.member_id` (CASCADE) |
| `qna_comment_content` | 댓글 내용 | `TEXT` | 아니오 | — | — |
| `qna_comment_created_at` | 작성 일시 | `DATETIME` | 아니오 | `CURRENT_TIMESTAMP` | — |
| `qna_comment_updated_at` | 수정 일시 | `DATETIME` | 아니오 | `CURRENT_TIMESTAMP` | — |

#### 관리자 답변 · `admin_answer`

| 컬럼 | 의미 | 자료형 | NULL 허용 | 기본값·속성 | 키·참조 |
|---|---|---|:---:|---|---|
| `admin_answer_id` | 답변 ID | `INT` | 아니오 | `AUTO_INCREMENT` | PK |
| `qna_id` | 문의 | `INT` | 아니오 | — | FK → `qna.qna_id` (CASCADE) |
| `admin_answer_content` | 답변 내용 | `TEXT` | 아니오 | — | — |
| `admin_answer_created_at` | 작성 일시 | `DATETIME` | 아니오 | `CURRENT_TIMESTAMP` | — |
| `admin_answer_updated_at` | 수정 일시 | `DATETIME` | 아니오 | `CURRENT_TIMESTAMP` | — |

#### 문의 글 신고 · `qna_report`

| 컬럼 | 의미 | 자료형 | NULL 허용 | 기본값·속성 | 키·참조 |
|---|---|---|:---:|---|---|
| `qna_report_id` | 신고 ID | `INT` | 아니오 | `AUTO_INCREMENT` | PK |
| `qna_id` | 신고 대상 문의 | `INT` | 예 | — | FK → `qna.qna_id` (SET NULL) |
| `member_id` | 신고자 | `INT` | 아니오 | — | FK → `member.member_id` (CASCADE) |
| `qna_report_reason` | 신고 사유 | `VARCHAR(200)` | 아니오 | — | — |
| `qna_report_status` | 처리 상태 | `ENUM('접수','처리중','처리완료')` | 아니오 | `접수` | — |
| `qna_report_created_at` | 접수 일시 | `DATETIME` | 아니오 | `CURRENT_TIMESTAMP` | — |
| `qna_report_content` | 신고 상세 내용 | `VARCHAR(200)` | 아니오 | — | — |

#### 문의 댓글 신고 · `qna_comment_report`

| 컬럼 | 의미 | 자료형 | NULL 허용 | 기본값·속성 | 키·참조 |
|---|---|---|:---:|---|---|
| `qna_comment_report_id` | 신고 ID | `INT` | 아니오 | `AUTO_INCREMENT` | PK |
| `qna_comment_id` | 신고 대상 문의 댓글 | `INT` | 예 | — | FK → `qna_comment.qna_comment_id` (SET NULL) |
| `member_id` | 신고자 | `INT` | 아니오 | — | FK → `member.member_id` (CASCADE) |
| `qna_comment_report_reason` | 신고 사유 | `VARCHAR(200)` | 아니오 | — | — |
| `qna_comment_report_status` | 처리 상태 | `ENUM('접수','처리중','처리완료')` | 아니오 | `접수` | — |
| `qna_comment_report_created_at` | 접수 일시 | `DATETIME` | 아니오 | `CURRENT_TIMESTAMP` | — |
| `qna_comment_report_content` | 신고 상세 내용 | `VARCHAR(200)` | 아니오 | — | — |

### 운영과 알림

#### 회원 경고 · `warning`

| 컬럼 | 의미 | 자료형 | NULL 허용 | 기본값·속성 | 키·참조 |
|---|---|---|:---:|---|---|
| `warning_id` | 경고 ID | `INT` | 아니오 | `AUTO_INCREMENT` | PK |
| `member_id` | 경고 대상 회원 | `INT` | 아니오 | — | FK → `member.member_id` (CASCADE) |
| `warning_reason` | 경고 사유 | `VARCHAR(200)` | 아니오 | — | — |
| `warning_status` | 경고 상태 | `ENUM('유효','포인트차감취소')` | 아니오 | `유효` | — |
| `warning_created_at` | 경고 일시 | `DATETIME` | 아니오 | `CURRENT_TIMESTAMP` | — |

#### 금칙어 · `bad_word`

| 컬럼 | 의미 | 자료형 | NULL 허용 | 기본값·속성 | 키·참조 |
|---|---|---|:---:|---|---|
| `bad_word_id` | 금칙어 ID | `INT` | 아니오 | `AUTO_INCREMENT` | PK |
| `bad_word_content` | 금칙어 | `VARCHAR(50)` | 아니오 | — | — |

#### 메인 배너 · `banner`

| 컬럼 | 의미 | 자료형 | NULL 허용 | 기본값·속성 | 키·참조 |
|---|---|---|:---:|---|---|
| `banner_id` | 배너 ID | `INT` | 아니오 | `AUTO_INCREMENT` | PK |
| `banner_title` | 제목 | `VARCHAR(100)` | 아니오 | — | — |
| `banner_content` | 소개 문구 | `TEXT` | 아니오 | — | — |
| `banner_img` | 배너 이미지 | `VARCHAR(500)` | 아니오 | — | — |
| `banner_badge` | 배지 문구 | `VARCHAR(50)` | 아니오 | `''` | — |

#### 회원 알림 · `notifications`

| 컬럼 | 의미 | 자료형 | NULL 허용 | 기본값·속성 | 키·참조 |
|---|---|---|:---:|---|---|
| `notifications_id` | 알림 ID | `INT` | 아니오 | `AUTO_INCREMENT` | PK |
| `member_id` | 수신 회원 | `INT` | 아니오 | — | FK → `member.member_id` (CASCADE) |
| `notifications_type` | 알림 유형 | `VARCHAR(50)` | 아니오 | — | — |
| `notifications_content` | 알림 내용 | `VARCHAR(200)` | 아니오 | — | — |
| `notifications_target_type` | 이동할 대상 유형 | `VARCHAR(20)` | 예 | — | — |
| `notifications_read_status` | 읽음 상태 | `ENUM('안읽음','읽음')` | 아니오 | `안읽음` | — |
| `notifications_created_at` | 생성 일시 | `DATETIME` | 아니오 | `CURRENT_TIMESTAMP` | — |

## 서비스 목적

1. 파편화된 OTT 플랫폼(넷플릭스·티빙·디즈니플러스 등)별 감상평을 한 곳에 모아 정보 탐색 비용을 절감한다.
2. 실시간 채팅과 퀴즈 미니게임을 통해 커뮤니티의 자발적 참여와 체류율을 높인다.
3. 등급·포인트 제도를 통해 지속적인 참여를 유도하고, 비속어 필터·신고·경고 제도로 건전한 커뮤니티 환경을 조성한다.

> 공통 필수 원칙: 모든 게시글·댓글·실시간 채팅 메시지에 **비속어 필터링 시스템**을 일괄 적용한다.

자세한 기획 배경은 [프로젝트 기획서](docs/project-plan.md)를 참고하세요.

## 타겟 유저 및 기대효과

| 구분 | 특징 |
| --- | --- |
| 1차 타겟 | 다수의 OTT(넷플릭스·디즈니플러스·티빙·웨이브 등)를 구독 중이고, 콘텐츠 선택을 위해 리뷰를 참고하는 20대~30대 이용자 |
| 2차 타겟 | 다른 이용자와 실시간으로 소감을 나누고 싶은 커뮤니티 참여형 이용자 |
| 3차 타겟 | 게임·퀴즈 요소를 통해 재미를 느끼며 서비스에 머물러 있고 싶은 이용자 |

- 파편된 OTT 정보 탐색 비용 절감 → 이용자 체류시간 증가
- 퀴즈·포인트 제도를 통한 재방문율(리텐션) 확보
- 비속어 필터·신고·경고 제도로 논란이 적고 건전한 커뮤니티 형성

## 기술 스택

| 분류 | 기술 |
| --- | --- |
| 백엔드 | Java 21, Spring Boot 4, MyBatis |
| 화면 | Thymeleaf, HTML/CSS/JS |
| 실시간 통신 | WebSocket (STOMP over SockJS) |
| 데이터베이스 | MySQL |
| 비동기 통신 | fetch API (중복확인, 댓글 등록·삭제 등) |
| 빌드 | Gradle |

## 핵심 기능

### 회원 관리

| 기능 | 설명 | 접근 권한 | 비고 |
| --- | --- | --- | --- |
| 회원가입 | 아이디·비번·이름·이메일·전화번호 입력 | 비회원 | 이용약관 동의 필수, 아이디·이메일 중복 확인 |
| 비번 실시간 유효성 검사 | 비번 입력 시 조건(4자 이상) 충족 여부 실시간 표시 | 비회원 | 프론트 JS 검증 + 서버 재검증 |
| 로그인 / 로그아웃 / 소셜로그인 | 아이디·비번 일치 확인 후 세션 생성 | 회원 | 카카오·구글 로그인, 로그인 아이디 기억(쿠키) |
| 마이페이지 | 내 정보, 내 글 목록, 북마크, 포인트 내역, 등업신청, 취향 변경 | 회원 | |
| 회원정보 수정 | 마이페이지에서 아이디 제외 정보 수정 | 회원 | |
| 회원탈퇴신청 | 계정 삭제, 작성글/댓글 삭제 | 회원 | 관리자 승인 후 최종 삭제 |
| 등업 신청 | 마이페이지 등업신청 버튼으로 신청 | 시청자 | 게시글 작성 3회·경고 0회·게시글 좋아요 총합 100회 이상 시 신청 가능, 승인/반려는 관리자 수동 심사 |

### 리뷰 게시판

| 기능 | 설명 | 접근 권한 | 비고 |
| --- | --- | --- | --- |
| 게시글 작성/수정/삭제 | 제목·내용·카테고리(장르) 입력, 수정/삭제는 작성자만 | 회원/작성자 | 카테고리 예: 액션·SF·호러·로맨스 등 |
| 임시저장 | 작성 중 이탈 시 내용 유실 방지 | 회원 | 수동 저장 |
| 전체검색 / 상세검색 | 전체는 헤더, 상세는 카테고리 목록 내 기간·제목·작성자 조건 | 모두 | |
| 목록 조회 / 상세페이지 | 페이징, 조회수 +1(새로고침 중복 방지) | 모두 | |
| 별점 평가 | 최대 5점(반칸 가능) | 회원 | |
| 좋아요 / 북마크 | 토글 방식, 1인 1회 제한 | 회원 | |
| 베스트글 | 좋아요·점수 기준 자동 선정, 플랫폼별 top5 | 모두/운영자 | 메인화면 노출 |
| 신고하기 | 게시글/댓글 신고, 모달창으로 접수 | 회원 | 관리자가 처리 |
| 공지사항 게시판 | 운영자 등록, 목록 최상단 고정 | 모두(조회)/운영자(등록) | |
| Q&A 게시판 | 회원이 등록하는 질문 게시판 | 회원 | 관리자가 답변 |
| 비속어 필터 | 자바 내장 함수 + DB 금칙어 기반 필터링 | 운영자 | |

### 댓글 시스템

| 기능 | 설명 | 접근 권한 | 비고 |
| --- | --- | --- | --- |
| 댓글 작성/수정/삭제 | AJAX 처리, 수정/삭제는 작성자만 | 회원/작성자 | |
| 대댓글 작성/수정/삭제 | parent_id로 1단계 구조, AJAX 처리 | 회원/작성자 | 삭제 시 "삭제된 댓글입니다" 소프트삭제 |
| 신고하기 | 사유 선택 후 접수 | 회원 | 관리자가 처리 |
| 베스트 댓글 | 댓글창 상단 TOP3 배치 | 관리자 | |
| 좋아요 | 토글 방식, 1인 1회 제한 | 회원 | |
| 비속어 필터 | 자바 내장 함수 + DB 금칙어 기반 필터링 | 운영자 | |

### 퀴즈 미니게임

| 기능 | 설명 | 접근 권한 | 비고 |
| --- | --- | --- | --- |
| 객관식 퀴즈 | DB에서 문제 출제, 정답 시 포인트 적립 | 시청자 이상 | DB 기반 문제 출제 |
| OX 퀴즈 | DB에서 문제 출제, 정답 시 포인트 적립 | 시청자 이상 | DB 기반 문제 출제 |
| 한도 관리 | 하루 참여 횟수 제한(객관식+OX 합산 3회), 매일 자정 초기화 | 시청자 이상 | 어뷰징 방지 |

### 실시간 채팅방

비회원 → 구경꾼, 일반회원 → 시청자, 고급회원 → 평론가

| 기능 | 설명 | 접근 권한 | 비고 |
| --- | --- | --- | --- |
| 실시간 소통 | WebSocket(STOMP) 기반 메시지 송수신 | 시청자 이상 | 비속어 필터 필수 |
| 채팅방 개설/관리 | 제목·최대인원(2~30명, 기본 10명) 설정 | 평론가 이상 | |
| 최대 인원제한 | 설정한 인원 초과 시 입장 차단 | 시청자 이상 | 최대 30명 |
| 입·퇴장 시스템 메시지 | "OOO님이 입장/퇴장하셨습니다" 출력 | 시청자 이상 | |
| 참여자 목록 표시 | 현재 접속 인원 목록/수 실시간 표시 | 시청자 이상 | |
| 방장 퇴장 시 채팅방 삭제 | 평론가(방장) 퇴장 시 경고 팝업 후 방 삭제 | 평론가 | 대화내용 전체 상실 |
| 경고 | 방장이 부여, 경고받은 본인 화면에만 문구 표시 | 평론가 이상 | 3회 누적 시 자동 강퇴 |
| 강퇴 | 평론가·운영자가 불량회원 강퇴 | | 강퇴된 방에 재입장 불가 |

### 알림 시스템

헤더에서 전 페이지 공통 슬라이드 패널로 제공되며 별도 페이지는 없습니다. 댓글·대댓글·좋아요·경고·Q&A 답변완료 알림을 다룹니다.

### 관리자 페이지

| 기능 | 설명 | 접근 권한 |
| --- | --- | --- |
| 회원 관리 | 회원 검색, 상태 변경(경고/탈퇴), 등업·탈퇴 신청 승인/반려 | 운영자 |
| 신고 처리 | 게시글·댓글·Q&A·Q&A댓글 신고 통합 확인 후 유지/삭제/경고발송 | 운영자 |
| 공지사항 관리 | 공지사항 등록/삭제 | 운영자 |
| 배너 관리 | 메인 히어로 배너 등록/삭제 | 운영자 |
| 채팅방 강제 삭제 | 해당 채팅방 삭제 | 운영자 |
| 경고 부여 | 특정 회원에게 경고 지급, 3회 누적 시 계정 삭제 | 운영자 |
| 가입/탈퇴 통계 대시보드 | 오늘/이번주 가입자수·탈퇴자수 등 KPI 카드 | 운영자 |
| Q&A 답변 | 질문게시판 답변 처리 | 운영자 |

### 포인트 시스템

| 구분 | 상세 | 어뷰징 방지 장치 |
| --- | --- | --- |
| 획득 - 게시글 좋아요 | 좋아요 수 5개 단위 달성마다 5pt 적립 | 자추 제외, 중복클릭 방지 |
| 획득 - 댓글 좋아요 | 좋아요 즉시 1pt 적립 | 자추 제외, 중복클릭 방지 |
| 획득 - 퀴즈 정답 | 정답 시 즉시 100pt 적립 | 하루 참여 횟수 제한 |
| 사용 - 경고 차감 | 10,000pt 소진 시 경고 1회 차감 | 이미 강제정지된 계정은 불가 |
| 사용 - 게시글 하이라이트 | 1,000pt 소진 시 일정 기간 상단 고정/강조 | 기간 만료 시 자동 해제 |

### 예외 처리

| 기능 | 설명 |
| --- | --- |
| 404 | 잘못된 주소 접근 시 안내 + 메인화면 이동 버튼 |
| 500 | 서버 오류 발생 시 안내 + 메인화면 이동 버튼 |

## 메뉴 구조 (IA)

```
[메인페이지] /
├─ 헤더 통합검색 → 게시글 목록 /review/list?keyword=
├─ 카테고리 네비게이션 (전체·넷플릭스·티빙·디즈니플러스·기타·하이라이트·공지사항·Q&A)
│    └─ 게시글 목록 /review/list → 게시글 상세 /review/{reviewId}
├─ 인기 리뷰(플랫폼별 top5) → 게시글 상세
├─ 공지사항 /notice → 공지 상세, Q&A 탭(상세/작성/수정)
├─ 로그인 /login (일반·카카오·구글)
├─ 회원가입 /join (아이디·이메일 중복확인 AJAX, 취향 장르 선택)
├─ 마이페이지 /mypage (내 정보, 내 리뷰, 북마크, 포인트 내역/상점, 등업·탈퇴 신청)
├─ 🔔 알림 패널 (헤더 공통, 로그인 필요)
├─ 💬 채팅 패널 (헤더 공통, WebSocket, 로그인 필요) — 목록/채팅/개설 탭
├─ 💡 퀴즈 패널 (헤더 공통, 로그인 필요) — 하루 3회 제한
└─ 관리자 페이지 /admin (회원·신고·Q&A·공지·배너·금칙어 관리, KPI 대시보드)
```

## 주요 정책

### 회원 등급

| 등급 | 명칭 | 조건 | 주요 권한 |
| --- | --- | --- | --- |
| Lv.0 | 구경꾼 (비회원) | 미가입 | 게시글 조회만 가능 |
| Lv.1 | 일반회원 (시청자) | 회원가입 완료 | 게시글·댓글 작성, 채팅 참여, 포인트 적립 |
| Lv.2 | 고급회원 (평론가) | 게시글 작성 3회 · 유효 경고 0회 · 게시글 좋아요 총합 100회 이상 | 채팅방 개설/관리 |
| Lv.99 | 관리자 | 운영진 지정 | 전체 관리 권한 |

등업 신청은 신청 접수 후 관리자가 승인/반려하는 수동 심사 방식입니다.

### 경고 및 제재

| 단계 | 조건 | 조치 |
| --- | --- | --- |
| 1차 | 경고 1회 누적 | 경고 1회 누적 표시 |
| 2차 | 경고 2회 누적 | 경고 2회 누적 표시 |
| 3차 | 경고 3회 누적 | 계정 강제정지(탈퇴 처리) |
| 구제 | 포인트 10,000pt 소진 | 경고 1건 차감(단, 이미 강제정지된 계정은 불가) |

회원가입 시 비속어·도배·스팸 등 이용규칙 위반 시 경고가 부여될 수 있으며, 경고 3회 누적 시 계정이 정지될 수 있다는 내용에 동의해야 가입이 완료됩니다.

## 패키지 구조

```
com.ottduck
├── controller   # REST API(@RestController) / 화면 렌더링(*ViewController)
├── service      # 인터페이스 + *ServiceImpl 구현체
├── mapper       # MyBatis 매퍼 인터페이스(@Mapper)
├── dto          # Lombok 기반 데이터 객체
├── exception    # 도메인별 커스텀 예외
└── config       # 설정 클래스
```
