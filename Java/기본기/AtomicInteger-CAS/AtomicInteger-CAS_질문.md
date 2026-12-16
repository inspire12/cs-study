# 질문: AtomicInteger와 CAS

## 현재 질문

### Q-001 · 두 스레드가 같은 값을 읽어도 증가가 누락되지 않는 이유는?

- 상태: 정리 완료
- 질문: CAS로 증가를 구현할 때 두 스레드가 0을 읽고 A가 먼저 1을 기록했다. B는 어떻게 처리해야 할까?
- 사용자 답변 요약: 현재 값 1과 처음 읽은 0을 비교하며 버전도 확인할 수 있다고 추측했다.
- 정확히 이해한 점: 현재 값과 기대값을 구분하고 실패 후 1을 다시 읽어 CAS(1, 2)를 시도한다고 설명했다.
- 오개념 또는 보완할 점: AtomicInteger의 CAS는 별도 버전을 검사하지 않는다. 비교와 조건부 갱신은 하나의 원자 연산이다.
- 확인할 다음 설명: [세션](../../.study/sessions/2026-12-15-atomic-cas.md)에서 재시도 확인 완료. Q-002로 연결.
- 근거와 관련 문서: [AtomicInteger](https://docs.oracle.com/en/java/javase/21/docs/api/java.base/java/util/concurrent/atomic/AtomicInteger.html), [이전 학습](../volatile-transient/volatile-transient_개념.md)

### Q-002 · 경합이 커지면 CAS 반복문의 비용은 어떻게 변할까?

- 상태: 정리 완료
- 질문: 100개 스레드가 한 카운터를 CAS 반복문으로 증가시키면 실패한 스레드들이 어떤 작업을 반복하며 CPU 사용량에 어떤 영향을 줄까?
- 사용자 답변 요약: 경합으로 CAS가 실패할 때마다 다시 읽고 계산하므로 CPU가 중복 작업을 한다고 정확히 설명했다.
- 근거와 관련 문서: [AtomicInteger](https://docs.oracle.com/en/java/javase/21/docs/api/java.base/java/util/concurrent/atomic/AtomicInteger.html)

### Q-003 · 단일 JVM에서 선착순 100명을 어떻게 제한할까?

- 상태: 원인 확인, 카운터 의미는 복습으로 보류
- 질문: used.get() < 100 검사 후 별도로 incrementAndGet()하면 한도를 지킬 수 있을까? 99에서 두 요청이 동시에 들어오는 경우를 설명한다.
- 사용자 답변 요약: 검사와 증가 전체를 보호해야 한다고 설명했다. incrementAndGet() <= 100도 제안했다. 감소와 오버플로가 없으면 성공은 100건으로 제한되지만 거절도 집계된다. 발급 수를 유지하는 조건부 CAS를 보완했다. 기아 상태는 다음 복습에서 직접 설명할 예정.
- 확인할 다음 설명: 발급 수가 99일 때 증가 후 비교하는 방식에서 두 요청을 처리한 뒤의 성공 건수와 카운터 값은?
- 근거와 관련 문서: [개념](AtomicInteger-CAS_개념.md), [세션](../../.study/sessions/2026-12-15-atomic-cas.md)

### Q-004 · ABA 문제에서 CAS는 어떤 변경을 감지할까?

- 상태: 핵심 확인 완료
- 질문: A가 10을 읽은 뒤 B가 10에서 20으로, 다시 10으로 변경했다. 다른 변경 없이 A가 compareAndSet(10, 11)을 호출하면 결과는 무엇이며 그 이유는 무엇인가?
- 사용자 답변 요약: 정수 CAS 성공을 맞혔고 equals가 같아도 다른 객체일 수 있다고 답했다. AtomicReference는 ==로 비교한다. 동일 객체가 돌아온 경우를 확인했다.
- [AtomicReference](https://docs.oracle.com/en/java/javase/21/docs/api/java.base/java/util/concurrent/atomic/AtomicReference.html)에서 A → B → A와 A → B → A2의 CAS 결과 비교하기.
- [12월 16일 후속 질문](../../.study/sessions/2026-12-16-atomic-cas.md) — equals로 비교하면 ABA가 해결되는가? ID가 같다는 정보만으로 중간 변경을 알 수 없다. 매번 갱신하는 버전을 함께 비교하는 경우를 확인한다.
- 근거와 관련 문서: [AtomicInteger.compareAndSet](https://docs.oracle.com/en/java/javase/21/docs/api/java.base/java/util/concurrent/atomic/AtomicInteger.html#compareAndSet(int,int))

- 현재 값만 쓰는 카운터에서 ABA가 무슨 문제인지 질문했다. 순차 실행과 일치하는 카운터와 재사용 스택의 오래된 next를 비교했다. 같은 참조 A가 다시 top에 있어 CAS가 성공하고 다음 연결이 달라졌다고 설명했다. 바뀐 A.next는 C이고 지역 변수 next는 B로 남아 B가 다시 top이 됨을 보완했다.
- [스택 사례 복습](AtomicInteger-CAS_개념.md#aba가-실제-오류가-되는-조건) — 스레드 2가 A를 다시 넣은 직후 A.next와 스레드 1의 next는 각각 무엇이며 왜 B가 다시 나타날까?
