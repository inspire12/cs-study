# AtomicInteger와 CAS

- 영역: Java 동시성
- 상태: 재시도와 경합 비용 확인, ABA 스택 핵심 확인, 지역 변수와 필드 구분 복습
- 기준 버전 또는 범위: Java SE 21, 직접 작성한 CAS 반복문
- 연결할 실무 경험: 단일 JVM의 요청 카운터와 노드를 재사용하는 스택

## 왜 배우는가

두 스레드가 모두 0을 읽고 각각 1을 쓰면 증가가 누락된다. CAS는 읽어 둔 값을 조건으로 갱신한다.

## 먼저 설명해보기

현재 값과 기대값을 비교한다고 설명했고 별도 버전도 검사하는지 궁금해했다.

## 핵심 개념과 동작 순서

```java
int increment(AtomicInteger count) {
    while (true) {
        int current = count.get();
        int next = current + 1;
        if (count.compareAndSet(current, next)) {
            return next;
        }
    }
}
```

compareAndSet은 현재 정수 값이 기대값과 같은지 검사하고 같으면 새 값을 쓰는 일을 원자적으로 수행한다. 실패 시 false를 반환한다. 재시도는 위 반복문이 담당한다. 이 예제는 incrementAndGet의 특정 JVM 구현을 가정하지 않는다.

## 비용과 트레이드오프

경합이 적으면 한 번에 성공할 수 있다. 여러 스레드가 같은 값을 읽으면 하나가 갱신한 뒤 나머지는 실패할 수 있다. 재시도마다 읽기, 계산, CAS에 CPU 시간이 들므로 성공한 갱신 한 건당 비용이 커질 수 있다.

## 내 말로 다시 설명하기

A가 먼저 1을 쓰면 B는 CAS(0, 1)에 실패한다. B는 다시 1을 읽고 CAS(1, 2)를 시도한다.

## 면접 답변

기대값과 현재 값이 일치할 때만 원자적으로 갱신합니다. 충돌하면 최신 값으로 다시 계산하므로 경합이 심할수록 재시도 비용이 커질 수 있습니다.

## 기술사형 서술

CAS는 비교와 조건부 쓰기를 단일 원자 연산으로 수행한다. 공유 카운터에 적용하면 현재 카운터가 기대값과 다를 때 갱신을 거부한다. 경합 비용은 성공 건당 시도 횟수와 처리량으로 평가한다.

## 선착순 100명 제한

단일 JVM에서 하나의 카운터를 공유하며 true 반환을 발급으로 간주한다. 99일 때 두 요청이 모두 검사를 통과하면 각각 100, 101로 증가시키고 둘 다 성공할 수 있다. 증가 후 100 이하인지 검사하면 거절도 집계되므로 발급 수를 기록하려면 다음처럼 처리한다.

```java
boolean issueCoupon() {
    while (true) {
        int current = issuedCount.get();
        if (current >= 100) return false;
        if (issuedCount.compareAndSet(current, current + 1)) return true;
    }
}
```

같은 락으로 검사와 증가 전체를 감싸도 된다. CAS 반복문에서는 다른 스레드가 계속 성공해도 특정 스레드가 반복해서 실패하며 진행하지 못하는 기아 상태가 가능하다.

## ABA가 실제 오류가 되는 조건

**현재 값이 처음과 같다면, 그때 계산해 둔 결과도 여전히 유효한가?** 이 질문으로 ABA가 실제로 문제를 일으키는지 판단할 수 있다.

### 단순 카운터에서 10 → 11 → 10이 괜찮은 이유

스레드 1이 10을 읽고 11을 계산했다. 그동안 스레드 2가 1을 더했다가 1을 빼면 다시 10이다. 이제 스레드 1의 `compareAndSet(10, 11)`이 성공해도 올바르다. 지금 다시 계산해도 10 + 1은 11이기 때문이다. 세 연산을 차례로 적용한 결과와 일치한다. 나중에 값이 수렴한다는 의미의 최종적 일관성과는 구분한다.

### 스택에서는 같은 A가 돌아와도 다음 노드가 달라진다

아래는 ABA 오류를 보여 주는 예제다. `top`은 `AtomicReference<Node>`다. 꺼낸 노드 자체를 다시 넣을 수 있고, 넣을 때 그 노드의 `next`를 현재 맨 위 노드로 바꾼다. 이 예시에서는 꺼낼 때 연결을 지우지 않아 `B.next`는 계속 C다.

```java
Node pop() {
    while (true) {
        Node current = top.get();
        if (current == null) return null;
        Node next = current.next;   // ① 스레드 1은 B를 저장하고 잠시 멈춘다.

        if (top.compareAndSet(current, next)) { // ② 재개하면 CAS(A, B)
            return current;
        }
    }
}
```

| 단계 | 실행한 작업 | 스택 (맨 위부터) | 스레드 1의 지역 변수 |
|---|---|---|---|
| 1 | 스레드 1이 ①까지 실행 | A → B → C | current = A, next = B |
| 2 | 스레드 2가 A를 꺼냄 | B → C | 그대로 |
| 3 | 스레드 2가 B도 꺼냄 | C | 그대로 |
| 4 | 스레드 2가 같은 A를 다시 넣음 | A → C | 그대로 |
| 5 | 스레드 1이 ②를 실행해 A를 반환 | **B → C** | 저장해 둔 B를 top에 기록 |

**4단계에서 객체의 필드 `A.next`는 C로 바뀌었지만, 이미 복사한 지역 변수 `next`는 여전히 B를 가리킨다.** 아래 그림은 ②를 실행하기 직전이다.

```mermaid
flowchart LR
    T["공유 top"] --> A["노드 A"]
    X["스레드 1의 current"] --> A
    A -->|"현재 A.next"| C["노드 C"]
    Y["스레드 1의 next"] --> B["이미 꺼낸 노드 B"]
    B -->|"B.next"| C
```

`compareAndSet(A, B)`의 첫 인자 A는 검사 대상이고 두 번째 인자 B는 성공하면 쓸 값이다. **CAS는 top이 A인지만 검사한다. B가 여전히 A 다음에 있는지는 검사하지 않는다.** A를 꺼내면 C만 남아야 하는데 이미 반환한 B가 다시 나타난다. 다음 호출자가 같은 B를 한 번 더 꺼낼 수 있다.

### 참조 비교와 버전 비교

`AtomicReference`는 참조를 `==`로 비교한다. 같은 A가 돌아오면 `equals()`로 비교해도 중간 변경을 감지할 수 없다. ID가 같은 새 객체라면 ID 기반 `equals()`는 그 교체마저 구분하지 못한다.

- **매번 새 노드 생성** — 같은 데이터를 다시 넣더라도 새 노드로 감싸면 이전 A를 기대한 CAS가 실패한다. 노드 할당 비용이 든다.
- **참조와 버전을 함께 비교** — `AtomicStampedReference`로 top이 바뀔 때마다 버전도 함께 증가시킨다. 위 과정은 (A, 0) → (B, 1) → (C, 2) → (A, 3)이다. 스레드 1이 (A, 0)을 기대한 갱신은 실패한다. 다시 읽으면 이번에는 C가 다음 노드다. 모든 변경 경로에서 버전을 갱신해야 한다.

### 면접에서 설명하기

CAS는 현재 값과 기대값을 비교하므로 중간 변경 이력을 놓칠 수 있습니다. 단순 증가는 현재 값만으로 새 값을 정할 수 있습니다. 반면 스택의 pop은 미리 읽은 다음 노드에도 의존합니다. 같은 노드가 다른 연결로 돌아오면 CAS가 성공해도 이미 꺼낸 노드를 되살릴 수 있어, 노드 재사용을 피하거나 버전까지 함께 비교합니다.

## 오답과 남은 질문

AtomicInteger는 별도 버전을 검사하지 않는다. [질문 목록](AtomicInteger-CAS_질문.md)에서 스택의 top과 지역 변수 next를 구분해 설명한다.

## 복습

- 1일 후: 첫 시도 실패 후 기대값을 다시 읽는 이유
- 1주 후: 경합 비용 설명
- 1개월 후: 조건부 갱신 사례 설명

## 참고 자료

- [Java SE 21 AtomicInteger](https://docs.oracle.com/en/java/javase/21/docs/api/java.base/java/util/concurrent/atomic/AtomicInteger.html)
- [Java SE 21 AtomicReference](https://docs.oracle.com/en/java/javase/21/docs/api/java.base/java/util/concurrent/atomic/AtomicReference.html)
- [Java SE 21 AtomicStampedReference](https://docs.oracle.com/en/java/javase/21/docs/api/java.base/java/util/concurrent/atomic/AtomicStampedReference.html)
