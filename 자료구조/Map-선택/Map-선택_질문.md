# Map 자료구조 선택 질문

## Q-001 · HashMap과 TreeMap은 언제 선택할까?

- 상태: **정리 완료**
- 질문: 둘 다 키로 값을 찾는 Map인데, `HashMap`과 `TreeMap`은 어떤 차이가 있고 어떤 요구사항일 때 각각 선택할까? 조회 성능만이 아니라 키의 순서가 필요한지도 고려해 설명해보자.
- 첫 답변: `HashMap`은 해시 계산으로 위치를 찾고, `TreeMap`은 키를 트리에 저장해 정렬된 순서로 검색한다고 설명했다. 큰 차이는 맞게 잡았지만, 정렬되는 것은 값이 아니라 키이며 선택 기준으로 키 순서와 연산 성능을 함께 설명하면 된다.
- 재설명: 사용자는 `TreeMap`은 키를 트리에서 정렬하고 O(log N)으로 찾으며 키 기반 범위 검색에 적합하다고 정확히 설명했다. HashMap에서 `hashCode()`를 보정하고 버킷 인덱스를 계산한다는 흐름도 맞게 연결했지만, 용량 자체와 마스크를 구분해야 한다.
- 이번 표현: 사용자가 HashMap 인덱스를 “버킷 사이즈만큼 `&`”로 표현했다. 마스크는 용량 자체가 아니라 `capacity - 1`이므로 식을 정확히 다시 말할 차례다.
- 재확인할 점: OpenJDK는 `spread = h ^ (h >>> 16)`, `index = spread & (capacity - 1)`로 계산한다. 용량이 16이면 `& 15`다. `& 16`이나 `& capacity`가 아니다. `TreeMap`은 키 정렬을 유지하고 `HashMap`은 순서를 보장하지 않는다.
- 최종 확인: 사용자가 용량 16일 때 마스크가 `15`라고 답했다. 큰 차이인 해시 기반 위치 탐색과 키 정렬 트리 탐색, 평균 O(1)과 O(log n), 범위 검색 기준을 이해했다. 단일 비트마스크 수치를 반복 확인하지 않고 완료 처리한다.
- 기록: [2026-12-15 학습 기록](../../.study/sessions/2026-12-15-hashmap-hash-spread.md)

## Q-002 · `TreeMap`의 내부 트리는 어떤 구조일까?

- 상태: **답변함**
- 질문: `TreeMap` 내부의 트리는 어떤 자료구조로 구현되어 있을까?
- 답변 요약: Java `TreeMap`은 Red-Black Tree 기반이다. 각 노드는 키와 값을 가지며, 키 정렬을 유지하면서 삽입·삭제 때 색 재조정과 회전으로 균형을 맞춘다.
- 근거: [Java API 문서](https://docs.oracle.com/en/java/javase/25/docs/api/java.base/java/util/TreeMap.html), [OpenJDK TreeMap 소스](https://github.com/openjdk/jdk/blob/master/src/java.base/share/classes/java/util/TreeMap.java)
- 기록: [2026-12-15 학습 기록](../../.study/sessions/2026-12-15-hashmap-hash-spread.md)

## Q-003 · Red-Black Tree는 왜 노드 색을 둘까?

- 상태: **답변함**
- 질문: 빨강·검정 색 규칙이 트리의 균형을 어떻게 제한하고, 회전과 색 변경은 그 규칙을 어떻게 복구할까?
- 답변 요약: 색은 균형 상태를 표현하는 정보다. 루트부터 각 리프까지의 검은 노드 수를 같게 하고, 빨강 노드가 연속될 수 없게 해 높이가 한쪽으로 길게 늘어나는 것을 제한한다. 삽입·삭제 뒤 회전과 재색칠로 규칙을 복구한다.
- 관련 자료: [OpenJDK TreeMap 소스](https://github.com/openjdk/jdk/blob/master/src/java.base/share/classes/java/util/TreeMap.java), [Red-Black Tree invariants and height bound](https://www.cs.princeton.edu/~appel/papers/redblack.pdf)
- 기록: [2026-12-15 학습 기록](../../.study/sessions/2026-12-15-hashmap-hash-spread.md)

## Q-004 · AVL Tree 대신 Red-Black Tree를 쓰는 이유는?

- 상태: **답변함**
- 질문: AVL Tree와 Red-Black Tree의 균형 기준은 어떻게 다르고, 삽입·삭제가 섞이는 자료구조에서 Red-Black Tree를 선택할 때의 장점은 무엇일까?
- 보정: AVL의 균형 인수(`balance factor`)는 각 노드에서 왼쪽·오른쪽 **서브트리 높이의 차**다. 일반적으로 -1, 0, 1을 유지한다. 노드 depth 차가 아니며 `load factor`도 아니다.
- 답변 요약: AVL은 더 엄격하게 균형을 유지해 탐색 경로를 짧게 만드는 데 유리할 수 있다. Red-Black Tree는 균형 조건이 더 느슨해 높이 O(log n)을 보장하면서 갱신 시 재균형 작업을 줄이는 선택이 될 수 있다. 실제 성능은 조회·삽입·삭제 비율과 입력 패턴에 따라 달라지며 한쪽이 항상 빠른 것은 아니다.
- 근거: [TreeMap Java API](https://docs.oracle.com/en/java/javase/24/docs/api/java.base/java/util/TreeMap.html), [BST variants performance study](https://stanford.edu/~blp/papers/libavl.pdf), [AVL and Red-Black comparison (2025)](https://onlinelibrary.wiley.com/doi/10.1002/spe.3437)
- 기록: [2026-12-15 학습 기록](../../.study/sessions/2026-12-15-hashmap-hash-spread.md)

## Q-005 · Red-Black Tree에서 색은 어떻게 정하고 데이터도 바뀔까?

- 상태: **답변함**
- 질문: 정렬된 트리에서 노드가 red인지 black인지는 어떻게 정할까? 재균형할 때 키·값 데이터도 바뀔까?
- 답변 요약: 노드 색은 키 정렬과 별개인 균형 메타데이터다. 삽입·삭제 후 색 변경과 회전으로 Red-Black 규칙을 복구하며, 회전은 노드 연결 관계를 바꾸고 키·값 자체는 보존한다.
- 기록: [2026-12-15 학습 기록](../../.study/sessions/2026-12-15-hashmap-hash-spread.md)

## Q-006 · OpenJDK에서 Red-Black Tree 삽입은 어떻게 구현할까?

- 상태: **답변함**
- 질문: 개념 규칙이 실제 `TreeMap` 구현 코드에서 노드 삽입, 재색칠, 회전으로 어떻게 이어질까?
- 답변 요약: `put`은 키 비교로 부모 위치를 찾고 새 Entry를 자식으로 연결한 뒤 `fixAfterInsertion`을 호출한다. 복구는 red 부모와 삼촌의 색을 확인해 재색칠하거나 회전하고, 루트 색을 black으로 고정한다.
- 코드 안내: [심화 자료의 OpenJDK 삽입 흐름](심화.md#openjdk-treemapput-삽입-코드), [OpenJDK TreeMap 원본](https://github.com/openjdk/jdk/blob/master/src/java.base/share/classes/java/util/TreeMap.java)
- 기록: [2026-12-15 학습 기록](../../.study/sessions/2026-12-15-hashmap-hash-spread.md)
