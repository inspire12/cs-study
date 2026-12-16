# CS Study

CS 개념을 하나씩 읽고, 질문에 답하고, 내 말로 설명해 완성하는 학습 공간입니다. 면접과 실무에서 원리와 선택 근거를 엄밀하게 이야기할 수 있도록 학습합니다.

## 목차

- [학습 방식](#학습-방식)
- [CS 영역](#cs-영역)
  - [자료구조](자료구조/README.md)
  - [알고리즘과 자료구조 선택 사례](알고리즘/README.md)
  - [Java](Java/README.md)
    - [Java 기본기](Java/기본기/README.md)
      - [`volatile`, `synchronized`, `transient`](Java/기본기/volatile-transient/volatile-transient_개념.md)
    - [객체 동등성과 hashCode](Java/객체동등성/객체동등성_개념.md)
  - [운영체제](운영체제/README.md)
  - [네트워크](네트워크/README.md)
  - [데이터베이스](데이터베이스/README.md)
  - [JVM](JVM/README.md)
  - [SW 테스팅](SW-테스팅/README.md)
  - [Spring](Spring/README.md)
  - [Spring LLM](Spring-LLM/README.md)
  - [AI Engineer](AI-Engineer/README.md)
  - [분산시스템](분산시스템/README.md)
  - [시스템설계](시스템설계/README.md)
- [현재 학습과 복습 목록](.study/PROGRESS.md)
- [HashMap 질문 목록](자료구조/HashMap/HashMap_질문.md)
- [전체 진도](.study/PROGRESS.md)
- [저장소 구조](#저장소-구조)
- [다시 시작하기](#다시-시작하기)

## 학습 방식

1. 먼저 현재 이해한 내용을 말합니다.
2. 답변에서 맞는 점과 오개념을 구분합니다.
3. 틀린 핵심 모델은 고치고, 사용자가 다시 설명해 이해를 확인합니다.
4. 확인이 끝난 뒤에만 다음 질문으로 넘어갑니다.
5. 개념과 질문 이력을 해당 CS 영역의 주제 폴더에 기록합니다.

정답을 읽었다는 사실만으로 주제를 완료 처리하지 않습니다. 자동으로 떠오르는 오개념을 정확한 모델로 바꾸고 설명할 수 있는지 확인합니다.

## CS 영역

각 CS 분야는 루트 폴더로 나눕니다. 주제 폴더 안에서는 폴더 이름을 그대로 사용해 `주제_개념.md`, `주제_질문.md`, `주제_심화.md`로 저장합니다.

```text
자료구조/HashMap/
  HashMap_개념.md
  HashMap_질문.md
```

새 영역과 주제의 순서는 [전체 진도](.study/PROGRESS.md)에서 관리합니다.

## 저장소 구조

```text
AGENTS.md                 에이전트 규칙 진입점
.study/AGENTS.md          상세 학습 및 기록 규칙
.study/PROGRESS.md        전체 진도와 현재 질문
.study/sessions/          날짜별 학습 대화 기록
자료구조/                 자료구조별 주제와 질문
Java/                     Java 언어와 객체 계약
운영체제/                  프로세스, 메모리, 동시성
네트워크/                  TCP, TLS, HTTP, DNS
데이터베이스/              인덱스, 트랜잭션, 복구
JVM/                      메모리, 클래스 로딩, GC
SW-테스팅/                테스트 설계와 동시성, 장애 재현
Spring/                   핵심 컨테이너와 프레임워크
Spring-LLM/               Spring AI 요청 흐름과 도구 연동
AI-Engineer/              모델 추론, 검색, 평가와 운영
분산시스템/                캐시, 메시징, 정합성, 장애 대응
시스템설계/                요구사항, 모델링, 확장성
templates/                개념 문서와 질문 문서 템플릿
```

## 다시 시작하기

대화에서 **“CS Study 시작하자”**라고 말하면 [전체 진도](.study/PROGRESS.md)와 현재 주제의 `주제_질문.md`를 확인한 뒤 미완료 질문부터 이어갑니다. 특정 주제를 말하면 해당 폴더의 `주제_개념.md`와 `주제_질문.md`를 기준으로 진행합니다.
