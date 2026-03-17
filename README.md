# Inventory Service

재고 등록, 조회, 수정을 담당하는 서비스입니다. 주문 생성 이벤트를 받아 재고를 차감하고, 결과에 따라 성공 또는 재고 부족 이벤트를 발행합니다. 주문 취소 이벤트를 받으면 차감된 재고를 복원합니다.

## 기술 정보

- Java: `21`
- Spring Boot: `3.4.3`
- Database: `H2 In-Memory`
- Messaging: `Kafka`
- Port: `8082`

## API 목록

- `POST /inventories`
  - 재고 등록
- `GET /inventories/{productId}`
  - 재고 조회
- `PATCH /inventories/{productId}/stock`
  - 재고 수정

## 이벤트 목록

- 구독
  - `order.created`
  - `order.cancelled`
- 발행
  - `inventory.deducted`
  - `inventory.insufficient`

## 프로젝트 구조

- `src/main/java/com/toy/inventory/application`
  - 재고 유스케이스 처리
- `src/main/java/com/toy/inventory/domain`
  - 재고 도메인 모델과 저장소 인터페이스
- `src/main/java/com/toy/inventory/infrastructure`
  - Kafka 설정, 이벤트 처리, JPA 기반 영속성 구현
- `src/main/java/com/toy/inventory/presentation`
  - REST API Controller와 DTO
- `src/main/resources/application.yml`
  - 실행 포트, H2, Kafka 설정

## 실행 메모

- 주문 생성 이벤트 수신 후 재고 차감 성공 시 `inventory.deducted`를 발행합니다.
- 재고가 부족하거나 상품 재고가 없으면 `inventory.insufficient`를 발행합니다.

